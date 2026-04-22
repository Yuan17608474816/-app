package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.Transcript

/**
 * Repository for speech-to-text transcription.
 *
 * Abstracts over different STT engines (Whisper, Xfyun, Tongyi).
 * The caller does not know which engine is used.
 */
interface SttRepository {

    /** Transcribe an audio file using the configured engine */
    suspend fun transcribe(audioPath: String, config: SttConfig = SttConfig()): AppResult<Transcript>

    /** Transcribe with a specific engine */
    suspend fun transcribeWithEngine(
        audioPath: String,
        engine: SttEngineType,
        config: SttConfig = SttConfig()
    ): AppResult<Transcript>

    /** Check if an engine is available (local = model loaded, cloud = network + credentials) */
    suspend fun isEngineAvailable(engine: SttEngineType): Boolean

    /** Get the default engine based on current config and availability */
    suspend fun getDefaultEngine(): SttEngineType

    /** Get list of available engines with their status */
    suspend fun getAvailableEngines(): List<EngineStatus>
}

data class EngineStatus(
    val engine: SttEngineType,
    val isAvailable: Boolean,
    val reason: String? = null
)
