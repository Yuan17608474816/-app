package com.voicenote.auto.domain.usecase

import com.voicenote.auto.core.extension.retryWithBackoff
import com.voicenote.auto.core.extension.toAppError
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.model.Transcript
import com.voicenote.auto.domain.repository.SttRepository
import com.voicenote.auto.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Use case: Transcribe audio file to text.
 *
 * Strategy:
 * 1. Try default engine (based on config)
 * 2. If accuracy < threshold, try alternative engine
 * 3. If all fail, mark task as failed with retry info
 *
 * Respects the task state machine:
 * PENDING → TRANSCRIBING → (next) or FAILED
 */
class TranscribeUseCase @Inject constructor(
    private val sttRepository: SttRepository,
    private val taskRepository: TaskRepository
) {
    companion object {
        private const val MIN_ACCURACY = 0.80f
    }

    /**
     * Transcribe audio for a given task.
     * Updates task status throughout the process.
     */
    suspend operator fun invoke(taskId: String): AppResult<Transcript> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        // Transition to TRANSCRIBING
        taskRepository.transitionStatus(taskId, TaskStatus.TRANSCRIBING)
        VLog.i("Transcribe") { "Starting transcription for task: $taskId" }

        val startTime = System.currentTimeMillis()

        // Step 1: Try default engine with retry
        val defaultEngine = sttRepository.getDefaultEngine()
        val result = transcribeWithRetry(task.audioPath, defaultEngine)

        if (result is AppResult.Success) {
            val transcript = result.data
            val elapsed = System.currentTimeMillis() - startTime
            VLog.timing("Transcribe", "STT [${transcript.engine}]", elapsed)

            // Check accuracy
            if (transcript.estimatedAccuracy < MIN_ACCURACY) {
                VLog.w("Transcribe") {
                    "Low accuracy ${(transcript.estimatedAccuracy * 100).toInt()}% from ${transcript.engine}, trying fallback"
                }
                // Step 2: Try fallback engine
                val fallback = getFallbackEngine(defaultEngine)
                if (fallback != null) {
                    val fallbackResult = transcribeWithRetry(task.audioPath, fallback)
                    if (fallbackResult is AppResult.Success &&
                        fallbackResult.data.estimatedAccuracy >= transcript.estimatedAccuracy
                    ) {
                        VLog.i("Transcribe") { "Fallback ${fallback.displayName} gave better result" }
                        return AppResult.Success(fallbackResult.data)
                    }
                }
            }
            return AppResult.Success(transcript)
        }

        // All attempts failed
        val error = (result as AppResult.Error).error
        taskRepository.markFailed(taskId, "Transcription failed: ${error.userMessage()}")
        return AppResult.Error(error)
    }

    private suspend fun transcribeWithRetry(
        audioPath: String,
        engine: SttEngineType
    ): AppResult<Transcript> {
        return try {
            val transcript = retryWithBackoff(
                maxRetries = 2,
                initialDelayMs = 2000L,
                predicate = { it is java.io.IOException || it is java.util.concurrent.TimeoutException }
            ) {
                when (val r = sttRepository.transcribeWithEngine(audioPath, engine)) {
                    is AppResult.Success -> r.data
                    is AppResult.Error -> throw r.error
                    is AppResult.Loading -> throw IllegalStateException("Unexpected loading state")
                }
            }
            AppResult.Success(transcript)
        } catch (e: Exception) {
            VLog.e("Transcribe") { "Engine ${engine.displayName} failed: ${e.message}" }
            AppResult.Error(e.toAppError())
        }
    }

    private suspend fun getFallbackEngine(current: SttEngineType): SttEngineType? {
        val fallbackOrder = when (current) {
            SttEngineType.LOCAL -> listOf(SttEngineType.XFYUN, SttEngineType.TONGYI)
            SttEngineType.XFYUN -> listOf(SttEngineType.LOCAL, SttEngineType.TONGYI)
            SttEngineType.TONGYI -> listOf(SttEngineType.LOCAL, SttEngineType.XFYUN)
            SttEngineType.AUTO -> listOf(SttEngineType.XFYUN, SttEngineType.LOCAL)
        }
        return fallbackOrder.firstOrNull { sttRepository.isEngineAvailable(it) }
    }
}
