package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InsightSummaryGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.INSIGHT_SUMMARY

    override fun supportsCategory(category: Category): Boolean = category == Category.INTERVIEW

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}_洞察摘要.md"
        val filePath = File(outputDir, fileName)
        File(outputDir).mkdirs()

        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }

        val sb = StringBuilder()
        sb.appendLine("# 💡 关键洞察 — ${classifyResult.coreTopic}")
        sb.appendLine()
        sb.appendLine("> 自动生成于 VoiceNote-Auto | ${transcript.createdAt}")
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()

        // Extract insights (sentences with opinion/value keywords)
        val insightKeywords = listOf("关键", "重要", "核心", "根本", "发现", "意义", "影响", "启示", "本质", "实际上", "其实")
        val insights = sentences.filter { s -> insightKeywords.any { s.contains(it) } }

        if (insights.isNotEmpty()) {
            insights.forEachIndexed { index, insight ->
                sb.appendLine("${index + 1}. ${insight.trim()}")
            }
        } else {
            // Fallback: pick most substantial sentences
            sentences.sortedByDescending { it.length }.take(5).forEachIndexed { index, s ->
                sb.appendLine("${index + 1}. ${s.trim()}")
            }
        }

        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()
        sb.appendLine("## 完整文本")
        sb.appendLine()
        sb.appendLine(transcript.fullText)

        filePath.writeText(sb.toString(), Charsets.UTF_8)

        VLog.i("InsightGen") { "Generated: $filePath" }
        AppResult.Success(
            GeneratedDoc(
                id = UUID.randomUUID().toString(),
                taskId = transcript.taskId,
                docType = format,
                filePath = filePath.absolutePath,
                fileSize = filePath.length()
            )
        )
    } catch (e: Exception) {
        VLog.e("InsightGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("md", e.message ?: "Unknown"))
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}
