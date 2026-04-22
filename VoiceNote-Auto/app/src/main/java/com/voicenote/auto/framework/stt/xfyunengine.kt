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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Xfyun (iFLYTEK) cloud STT engine.
 *
 * Uses Xfyun WebAPI for file transcription.
 * API docs: https://www.xfyun.cn/doc/asr/lfasr/API.html
 */
@Singleton
class XfyunEngine @Inject constructor(
    private val appConfig: AppConfig,
    private val okHttpClient: OkHttpClient
) : SttEngine {

    override val engineType = SttEngineType.XFYUN
    override val displayName = "讯飞语音"

    override suspend fun isAvailable(): Boolean {
        return appConfig.xfyunAppId.isNotEmpty() && appConfig.xfyunApiKey.isNotEmpty()
    }

    override suspend fun transcribe(audioPath: String, config: SttConfig): AppResult<Transcript> {
        if (!isAvailable()) {
            return AppResult.Error(AppError.SttError.EngineUnavailable(
                displayName, "未配置讯飞 API Key"
            ))
        }

        val file = File(audioPath)
        if (!file.exists()) {
            return AppResult.Error(AppError.FileError.NotFound(audioPath))
        }

        VLog.i("Xfyun") { "Starting cloud transcription: ${file.name}" }
        val startTime = System.currentTimeMillis()

        return try {
            withContext(Dispatchers.IO) {
                // Step 1: Upload file
                val uploadResult = uploadFile(file)
                if (!uploadResult.optBoolean("ok", false)) {
                    return@withContext AppResult.Error<Transcript>(
                        AppError.SttError.TranscriptionFailed(displayName, uploadResult.optString("failed", "Upload failed"))
                    )
                }
                val orderId = uploadResult.optString("data", "")

                // Step 2: Poll for result
                val result = pollResult(orderId)

                val elapsed = System.currentTimeMillis() - startTime
                VLog.timing("Xfyun", "Cloud transcription", elapsed)

                AppResult.Success(
                    Transcript(
                        id = java.util.UUID.randomUUID().toString(),
                        taskId = "",
                        engine = engineType.name,
                        fullText = result,
                        segments = parseSegments(result),
                        speakers = null,
                        estimatedAccuracy = 0.95f
                    )
                )
            }
        } catch (e: Exception) {
            VLog.e("Xfyun") { "Transcription failed: ${e.message}" }
            AppResult.Error(AppError.SttError.TranscriptionFailed(displayName, e.message ?: "Unknown"))
        }
    }

    override suspend fun estimateAccuracy(audioPath: String): Float? = 0.95f

    private fun uploadFile(file: File): JSONObject {
        val ts = System.currentTimeMillis() / 1000
        val signa = generateSigna(ts)

        val requestBody = file.readBytes().toRequestBody("application/octet-stream".toMediaType())

        val url = buildString {
            append("$BASE_URL/upapi")
            append("?appId=${appConfig.xfyunAppId}")
            append("&signa=${URLEncoder.encode(signa, "UTF-8")}")
            append("&ts=$ts")
            append("&fileName=${URLEncoder.encode(file.name, "UTF-8")}")
            append("&fileSize=${file.length()}")
        }

        val request = Request.Builder().url(url).post(requestBody).build()
        val response = okHttpClient.newCall(request).execute()
        val body = response.body?.string() ?: """{"ok":false,"failed":"Empty response"}"""
        return JSONObject(body)
    }

    private fun pollResult(orderId: String): String {
        val ts = System.currentTimeMillis() / 1000
        val signa = generateSigna(ts)

        var attempts = 0
        val maxAttempts = 60  // 5 min max (5s interval)

        while (attempts < maxAttempts) {
            val url = buildString {
                append("$BASE_URL/getResult")
                append("?appId=${appConfig.xfyunAppId}")
                append("&signa=${URLEncoder.encode(signa, "UTF-8")}")
                append("&ts=$ts")
                append("&orderId=$orderId")
            }

            val request = Request.Builder().url(url).get().build()
            val response = okHttpClient.newCall(request).execute()
            val body = response.body?.string() ?: continue
            val json = JSONObject(body)

            val status = json.optInt("status", -1)
            when (status) {
                4 -> { // Completed
                    val data = json.optString("data", "")
                    return parseXfyunResult(data)
                }
                3 -> { // Processing
                    Thread.sleep(5000)
                    attempts++
                    continue
                }
                else -> {
                    if (status == -1) continue
                    throw Exception("Xfyun error: status=$status, msg=${json.optString("failed")}")
                }
            }
        }
        throw Exception("Xfyun polling timeout")
    }

    private fun generateSigna(ts: Long): String {
        val md5 = MessageDigest.getInstance("MD5")
        val base = "${appConfig.xfyunAppId}${ts}"
        val md5Hex = md5.digest(base.toByteArray()).joinToString("") { "%02x".format(it) }

        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(appConfig.xfyunApiKey.toByteArray(), "HmacSHA1"))
        val hmac = mac.doFinal(md5Hex.toByteArray())

        return Base64.getEncoder().encodeToString(hmac)
    }

    private fun parseXfyunResult(data: String): String {
        return try {
            val results = JSONObject(data).optJSONArray("lfasrResult")
                ?: return data
            val sb = StringBuilder()
            for (i in 0 until results.length()) {
                val item = results.getJSONObject(i)
                sb.append(item.optString("onebest", ""))
            }
            sb.toString()
        } catch (e: Exception) {
            VLog.w("Xfyun") { "Parse result fallback: ${e.message}" }
            data
        }
    }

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
        private const val BASE_URL = "https://raasr.xfyun.cn/v2/api"
    }
}
