package com.voicenote.auto.data.remote.llm

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * GLM API Retrofit service interface.
 */
interface LlmApiService {

    @POST("chat/completions")
    suspend fun chatCompletions(
        @Header("Authorization") authorization: String,
        @Body request: LlmChatRequest
    ): LlmChatResponse
}

@Serializable
data class LlmChatRequest(
    val model: String,
    val messages: List<LlmMessage>,
    val temperature: Float = 0.1f,
    val responseFormat: LlmResponseFormat? = LlmResponseFormat("json_object")
)

@Serializable
data class LlmMessage(
    val role: String,
    val content: String
)

@Serializable
data class LlmResponseFormat(
    val type: String
)

@Serializable
data class LlmChatResponse(
    val id: String = "",
    val choices: List<LlmChoice> = emptyList(),
    val usage: LlmUsage? = null
)

@Serializable
data class LlmChoice(
    val index: Int = 0,
    val message: LlmMessage = LlmMessage("", ""),
    val finishReason: String = ""
)

@Serializable
data class LlmUsage(
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val totalTokens: Int = 0
)

@Serializable
data class ClassifyLlmResult(
    val category: String,
    val confidence: Float,
    val coreTopic: String,
    val keywords: List<String> = emptyList()
)
