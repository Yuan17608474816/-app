package com.voicenote.auto.data.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.EngineStatus
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.Transcript
import com.voicenote.auto.domain.repository.SttRepository
import com.voicenote.auto.framework.stt.SttEngineRegistry
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SttRepositoryImpl @Inject constructor(
    private val engineRegistry: SttEngineRegistry
) : SttRepository {

    override suspend fun transcribe(audioPath: String, config: SttConfig): AppResult<Transcript> {
        val engine = getDefaultEngine()
        return transcribeWithEngine(audioPath, engine, config)
    }

    override suspend fun transcribeWithEngine(
        audioPath: String,
        engine: SttEngineType,
        config: SttConfig
    ): AppResult<Transcript> {
        val sttEngine = engineRegistry.get(engine)
            ?: return AppResult.Error(AppError.SttError.EngineUnavailable(
                engine.displayName,
                "Engine not registered"
            ))

        if (!sttEngine.isAvailable()) {
            return AppResult.Error(AppError.SttError.EngineUnavailable(
                engine.displayName,
                "Engine not available"
            ))
        }

        return sttEngine.transcribe(audioPath, config)
    }

    override suspend fun isEngineAvailable(engine: SttEngineType): Boolean {
        return engineRegistry.get(engine)?.isAvailable() ?: false
    }

    override suspend fun getDefaultEngine(): SttEngineType {
        // TODO: Read from AppConfig, fallback to AUTO
        val available = engineRegistry.getAvailable()
        return when {
            available.isEmpty() -> SttEngineType.AUTO
            available.any { it.engineType == SttEngineType.LOCAL } -> SttEngineType.LOCAL
            else -> available.first().engineType
        }
    }

    override suspend fun getAvailableEngines(): List<EngineStatus> {
        return SttEngineType.entries.map { type ->
            val engine = engineRegistry.get(type)
            EngineStatus(
                engine = type,
                isAvailable = engine?.isAvailable() ?: false,
                reason = if (engine == null) "Not registered" else null
            )
        }
    }
}
