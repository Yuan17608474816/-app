package com.voicenote.auto.data.remote.llm

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.Category
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * LLM API client for GLM-4 classification and content extraction.
 *
 * Used for:
 * - Classifying transcript text into categories
 * - Extracting core topic (≤10 chars) for folder naming
 * - Generating structured content for document templates
 */
@Singleton
class LlmApiClient @Inject constructor(
    private val appConfig: AppConfig,
    private val okHttpClient: OkHttpClient
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    /**
     * Classify transcript text and extract core topic.
     */
    suspend fun classify(text: String): Result<ClassifyLlmResult> = withContext(Dispatchers.IO) {
        if (appConfig.llmApiKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("LLM API Key not configured"))
        }

        val prompt = buildClassifyPrompt(text)
        VLog.d("LLM") { "Sending classification request (${text.length} chars)" }
        val startTime = System.currentTimeMillis()

        try {
            val response = callLlm(prompt)
            val elapsed = System.currentTimeMillis() - startTime
            VLog.timing("LLM", "Classification", elapsed)

            val result = parseClassifyResult(response)
            VLog.i("LLM") { "Classified as: ${result.category} (${(result.confidence * 100).toInt()}%)" }
            Result.success(result)
        } catch (e: Exception) {
            VLog.e("LLM") { "Classification failed: ${e.message}" }
            Result.failure(e)
        }
    }

    /**
     * Extract structured content for document generation.
     */
    suspend fun extractStructure(text: String, category: Category): Result<String> =
        withContext(Dispatchers.IO) {
            val prompt = buildStructurePrompt(text, category)
            VLog.d("LLM") { "Sending structure extraction request" }

            try {
                val response = callLlm(prompt)
                Result.success(response)
            } catch (e: Exception) {
                VLog.e("LLM") { "Structure extraction failed: ${e.message}" }
                Result.failure(e)
            }
        }

    private fun callLlm(userContent: String): String {
        val request = LlmChatRequest(
            model = appConfig.llmModel,
            messages = listOf(
                LlmMessage(role = "system", content = SYSTEM_PROMPT),
                LlmMessage(role = "user", content = userContent)
            ),
            temperature = 0.1f,
            responseFormat = LlmResponseFormat("json_object")
        )

        val requestBody = json.encodeToString(request)
            .toRequestBody("application/json".toMediaType())

        val httpRequest = Request.Builder()
            .url("${appConfig.llmBaseUrl}chat/completions")
            .addHeader("Authorization", "Bearer ${appConfig.llmApiKey}")
            .addHeader("Content-Type", "application/json")
            .post(requestBody)
            .build()

        val httpResponse = okHttpClient.newCall(httpRequest).execute()
        val body = httpResponse.body?.string()
            ?: throw Exception("Empty response from LLM")

        if (!httpResponse.isSuccessful) {
            throw Exception("LLM API error: ${httpResponse.code} - $body")
        }

        val responseJson = JSONObject(body)
        val choices = responseJson.optJSONArray("choices")
        if (choices == null || choices.length() == 0) {
            throw Exception("No choices in LLM response")
        }

        return choices.getJSONObject(0)
            .getJSONObject("message")
            .optString("content", "")
    }

    private fun buildClassifyPrompt(text: String): String {
        val truncatedText = text.take(3000)
        return """
            请分析以下录音转写文本，完成两个任务：

            1. 分类：将文本归入以下5个类别之一：
               - MEETING（会议纪要）：包含会议、讨论、决议、汇报、评审等内容
               - STUDY（学习笔记）：包含课程、知识点、公式、讲解、复习等内容
               - INTERVIEW（采访访谈）：包含采访、访谈、问答、经历分享等内容
               - INSPIRATION（个人灵感）：包含个人想法、灵感、创意、计划等内容
               - OTHER（其他）：不属于以上任何类别

            2. 提取核心主题：用不超过10个中文字符概括这段录音的核心内容，用于文件夹命名。

            请以JSON格式返回结果：
            {
              "category": "MEETING",
              "confidence": 0.95,
              "coreTopic": "Q2规划会议",
              "keywords": ["会议", "规划", "Q2"]
            }

            转写文本：
            $truncatedText
        """.trimIndent()
    }

    private fun buildStructurePrompt(text: String, category: Category): String {
        val truncatedText = text.take(3000)
        val categoryInstruction = when (category) {
            Category.MEETING -> "请提取：会议主题、参会人、讨论要点（列表）、决议事项、待办事项（含负责人）"
            Category.STUDY -> "请提取：学习主题、核心知识点（列表，含详解）、重点公式/概念、学习总结"
            Category.INTERVIEW -> "请提取：采访主题、问答要点（按Q&A格式）、关键洞察"
            Category.INSPIRATION -> "请提取：灵感主题、核心想法、可能关联、行动建议"
            Category.OTHER -> "请提取：主要话题、关键要点、总结"
        }

        return """
            请分析以下文本，提取结构化内容。

            $categoryInstruction

            请以JSON格式返回，适合生成思维导图和文档：
            {
              "title": "标题",
              "sections": [
                {
                  "title": "章节标题",
                  "points": ["要点1", "要点2"]
                }
              ]
            }

            转写文本：
            $truncatedText
        """.trimIndent()
    }

    private fun parseClassifyResult(response: String): ClassifyLlmResult {
        return try {
            json.decodeFromString<ClassifyLlmResult>(response)
        } catch (e: Exception) {
            VLog.w("LLM") { "JSON parse failed, trying fallback: ${e.message}" }
            try {
                val jo = JSONObject(response)
                ClassifyLlmResult(
                    category = jo.optString("category", "OTHER"),
                    confidence = jo.optDouble("confidence", 0.5).toFloat(),
                    coreTopic = jo.optString("coreTopic", "未分类"),
                    keywords = jo.optJSONArray("keywords")?.let { arr ->
                        (0 until arr.length()).map { arr.getString(it) }
                    } ?: emptyList()
                )
            } catch (e2: Exception) {
                ClassifyLlmResult("OTHER", 0.3f, "未分类", emptyList())
            }
        }
    }

    companion object {
        private const val SYSTEM_PROMPT = """你是一个专业的中文录音内容分析助手。你的任务是准确分类录音内容并提取核心主题。你总是以JSON格式返回结果，字段包括category、confidence、coreTopic和keywords。coreTopic必须不超过10个中文字符。"""
    }
}
