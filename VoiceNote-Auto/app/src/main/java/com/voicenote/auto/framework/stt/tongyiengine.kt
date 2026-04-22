package com.voicenote.auto.framework.stt

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.Segment
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.Transcript
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tongyi Tingwu (通义听悟) cloud STT engine.
 *
 * Uses Alibaba Cloud Tongyi Tingwu API.
 * API docs: https://tingwu.aliyun.com/document
 */
@Singleton
class TongyiEngine @Inject constructor(
    private val appConfig: AppConfig,
    private val okHttpClient: OkHttpClient
) : SttEngine {

    override val engineType = SttEngineType.TONGYI
    override val displayName = "通义听悟"

    override suspend fun isAvailable(): Boolean = appConfig.tongyiToken.isNotEmpty()

    override suspend fun transcribe(audioPath: String, config: SttConfig): AppResult<Transcript> {
        if (!isAvailable()) {
            return AppResult.Error(AppError.SttError.EngineUnavailable(
                displayName, "未配置通义听悟 Token"
            ))
        }

        val file = File(audioPath)
        if (!file.exists()) {
            return AppResult.Error(AppError.FileError.NotFound(audioPath))
        }

        VLog.i("Tongyi") { "Starting cloud transcription: ${file.name}" }
        val startTime = System.currentTimeMillis()

        return try {
            withContext(Dispatchers.IO) {
                // Step 1: Create transcription task
                val taskId = createTask(file)
                VLog.d("Tongyi") { "Task created: $taskId" }

                // Step 2: Poll for result
                val resultText = pollTask(taskId)

                val elapsed = System.currentTimeMillis() - startTime
                VLog.timing("Tongyi", "Cloud transcription", elapsed)

                AppResult.Success(
                    Transcript(
                        id = UUID.randomUUID().toString(),
                        taskId = "",
                        engine = engineType.name,
                        fullText = resultText,
                        segments = parseSegments(resultText),
                        speakers = null,
                        estimatedAccuracy = 0.93f
                    )
                )
            }
        } catch (e: Exception) {
            VLog.e("Tongyi") { "Transcription failed: ${e.message}" }
            AppResult.Error(AppError.SttError.TranscriptionFailed(displayName, e.message ?: "Unknown"))
        }
    }

    override suspend fun estimateAccuracy(audioPath: String): Float? = 0.93f

    private fun createTask(file: File): String {
        val jsonBody = JSONObject().apply {
            put("input", JSONObject().apply {
                put("source", JSONObject().apply {
                    put("fileUrl", "") // TODO: Upload file to OSS first
                    put("fileType", getFileType(file.name))
                })
            })
            put("parameters", JSONObject().apply {
                put("format", getFileFormat(file.name))
            })
        }

        val requestBody = jsonBody.toString()
            .toRequestBody okhttp3.MediaType.Companion.toMediaType("application/json")

        val request = Request.Builder()
            .url("$BASE_URL/openapi/tingwu/create-task")
            .addHeader("Authorization", "Bearer ${appConfig.tongyiToken}")
            .addHeader("Content-Type", "application/json")
            .post(requestBody)
            .build()

        val response = okHttpClient.newCall(request).execute()
        val body = response.body?.string() ?: throw Exception("Empty response")
        val json = JSONObject(body)

        if (json.optString("code") != "200") {
            throw Exception("Tongyi create task failed: ${json.optString("message")}")
        }

        return json.getJSONObject("data").optString("taskId", "")
    }

    private fun pollTask(taskId: String): String {
        var attempts = 0
        val maxAttempts = 60

        while (attempts < maxAttempts) {
            val request = Request.Builder()
                .url("$BASE_URL/openapi/tingwu/query-task?taskId=$taskId")
                .addHeader("Authorization", "Bearer ${appConfig.tongyiToken}")
                .get()
                .build()

            val response = okHttpClient.newCall(request).execute()
            val body = response.body?.string() ?: continue
            val json = JSONObject(body)

            val taskStatus = json.optJSONObject("data")?.optString("taskStatus") ?: "unknown"

            when (taskStatus) {
                "SUCCEEDED" -> {
                    val results = json.optJSONObject("data")?.optJSONObject("results")
                    return results?.optString("transcript", "") ?: ""
                }
                "FAILED" -> {
                    throw Exception("Tongyi task failed: $json")
                }
                else -> {
                    Thread.sleep(5000)
                    attempts++
                }
            }
        }
        throw Exception("Tongyi polling timeout")
    }

    private fun getFileType(fileName: String): String = when {
        fileName.endsWith(".mp3", true) -> "mp3"
        fileName.endsWith(".wav", true) -> "wav"
        fileName.endsWith(".m4a", true) -> "m4a"
        fileName.endsWith(".aac", true) -> "aac"
        fileName.endsWith(".flac", true) -> "flac"
        fileName.endsWith(".ogg", true) -> "ogg"
        else -> "wav"
    }

    private fun getFileFormat(fileName: String): String = getFileType(fileName)

    private fun parseSegments(text: String): List<Segment> {
        val sentences = text.split("(?<=。|？|！)".toRegex()).filter { it.isNotBlank() }
        return sentences.mapIndexed { index, sentence ->
            Segment(
                index = index,
                text = sentence.trim(),
                startTimeMs = index * 3000L,
                endTimeMs = (index + 1) * 3000L
            )
        }
    }

    companion object {
        private const val BASE_URL = "https://tingwu.aliyuncs.com"
    }
}

private fun String.toRequestBody(mediaType: okhttp3.MediaType) =
    okhttp3.RequestBody.Companion.create(mediaType, this.toByteArray())
