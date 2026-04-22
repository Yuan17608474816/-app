package com.voicenote.auto.domain.model

/**
 * Transcription result from STT engine.
 */
data class Transcript(
    val id: String,
    val taskId: String,
    val engine: String,
    val fullText: String,
    val segments: List<Segment>,
    val speakers: List<Speaker>?,
    val estimatedAccuracy: Float,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Timestamped text segment.
 */
data class Segment(
    val index: Int,
    val text: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val speakerId: String? = null
)

/**
 * Identified speaker.
 */
data class Speaker(
    val id: String,
    val label: String,
    val totalDurationMs: Long = 0
)

/**
 * STT configuration.
 */
data class SttConfig(
    val language: String = "zh-CN",
    val enablePunctuation: Boolean = true,
    val enableDiarization: Boolean = true,
    val enableTimestamps: Boolean = true
)

/**
 * STT engine type enum.
 */
enum class SttEngineType(val value: String, val displayName: String) {
    AUTO("auto", "自动选择"),
    LOCAL("local", "本地 Whisper"),
    XFYUN("xfyun", "讯飞语音"),
    TONGYI("tongyi", "通义听悟");

    companion object {
        fun fromString(value: String): SttEngineType =
            entries.find { it.value == value } ?: AUTO
    }
}
