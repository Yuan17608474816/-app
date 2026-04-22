package com.voicenote.auto.domain.usecase

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AudioFile
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.AudioRepository
import com.voicenote.auto.domain.repository.TaskRepository
import com.voicenote.auto.core.logging.VLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Use case: Detect new audio files and create processing tasks.
 *
 * Flow:
 * 1. Observe file system for new recordings
 * 2. Deduplicate by file hash
 * 3. Create a PENDING ProcessingTask
 * 4. Return task for pipeline consumption
 */
class DetectAudioUseCase @Inject constructor(
    private val audioRepository: AudioRepository,
    private val taskRepository: TaskRepository
) {

    /** Observe new audio files and auto-create tasks */
    fun observeAndEnqueue(): Flow<ProcessingTask> = audioRepository.observeNewAudio()
        .map { audioFile ->
            val existing = taskRepository.getTaskByHash(audioFile.hash)
            if (existing is AppResult.Success && existing.data != null) {
                VLog.d("Detect") { "Skipping duplicate: ${audioFile.name}" }
                null
            } else {
                val task = ProcessingTask(
                    id = java.util.UUID.randomUUID().toString(),
                    audioPath = audioFile.path,
                    audioHash = audioFile.hash
                )
                val result = taskRepository.createTask(task)
                when (result) {
                    is AppResult.Success -> {
                        VLog.i("Detect") { "New task created: ${task.id} for ${audioFile.name}" }
                        result.data
                    }
                    is AppResult.Error -> {
                        VLog.e("Detect") { "Failed to create task: ${result.error.userMessage()}" }
                        null
                    }
                    is AppResult.Loading -> null
                }
            }
        }.map { it ?: ProcessingTask(id = "", audioPath = "", audioHash = "") }
        // Filter out empty placeholder tasks
        .let { flow ->
            kotlinx.coroutines.flow.transform { value ->
                if (value.id.isNotEmpty()) emit(value)
            }
        }

    /** Manually select and enqueue audio files */
    suspend fun enqueueManual(audioPaths: List<String>): AppResult<List<ProcessingTask>> {
        val tasks = mutableListOf<ProcessingTask>()
        val errors = mutableListOf<String>()

        for (path in audioPaths) {
            val audioResult = audioRepository.getAudioByPath(path)
            when (audioResult) {
                is AppResult.Success -> {
                    val audio = audioResult.data
                    if (audioRepository.isAlreadyProcessed(audio.hash)) {
                        VLog.d("Detect") { "Skipping already processed: ${audio.name}" }
                        continue
                    }
                    val task = ProcessingTask(
                        id = java.util.UUID.randomUUID().toString(),
                        audioPath = audio.path,
                        audioHash = audio.hash
                    )
                    when (val createResult = taskRepository.createTask(task)) {
                        is AppResult.Success -> tasks.add(createResult.data)
                        is AppResult.Error -> errors.add("${audio.name}: ${createResult.error.userMessage()}")
                        is AppResult.Loading -> {}
                    }
                }
                is AppResult.Error -> errors.add("$path: ${audioResult.error.userMessage()}")
                is AppResult.Loading -> {}
            }
        }

        return if (tasks.isNotEmpty()) AppResult.Success(tasks)
        else AppResult.Error(com.voicenote.auto.domain.model.AppError.FileError.ReadFailed(
            path = audioPaths.firstOrNull() ?: "",
            message = errors.joinToString("; ")
        ))
    }
}
