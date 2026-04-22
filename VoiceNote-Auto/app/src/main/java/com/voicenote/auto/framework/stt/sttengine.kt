package com.voicenote.auto.framework.stt

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.Transcript

/**
 * STT engine abstraction.
 * Each engine (Whisper, Xfyun, Tongyi) implements this interface.
 *
 * Engines are registered via [SttEngineRegistry] and selected by [com.voicenote.auto.domain.model.SttEngineType].
 */
interface SttEngine {

    /** Engine identifier */
    val engineType: com.voicenote.auto.domain.model.SttEngineType

    /** Human-readable name */
    val displayName: String

    /** Check if this engine is currently available */
    suspend fun isAvailable(): Boolean

    /** Transcribe an audio file */
    suspend fun transcribe(audioPath: String, config: SttConfig): AppResult<Transcript>

    /** Get estimated accuracy for a given audio file (quick check, may return null) */
    suspend fun estimateAccuracy(audioPath: String): Float?
}

/**
 * Registry for STT engines.
 * Allows dynamic registration and lookup of engines.
 */
class SttEngineRegistry {

    private val engines = mutableMapOf<com.voicenote.auto.domain.model.SttEngineType, SttEngine>()

    fun register(engine: SttEngine) {
        engines[engine.engineType] = engine
    }

    fun get(type: com.voicenote.auto.domain.model.SttEngineType): SttEngine? =
        engines[type]

    fun getAll(): List<SttEngine> = engines.values.toList()

    fun getAvailable(): List<SttEngine> = engines.values.filter { runCatching { it.isAvailable() }.getOrDefault(false) }
}
