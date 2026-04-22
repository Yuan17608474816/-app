package com.voicenote.auto.domain.usecase

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.CloudRepository
import com.voicenote.auto.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Use case: Upload processed documents to cloud storage.
 *
 * Flow:
 * 1. Check if cloud backup is enabled and configured
 * 2. Upload the task's output folder to cloud
 * 3. Handle auth failures, network issues, quota exceeded
 * 4. Update task status
 */
class BackupUseCase @Inject constructor(
    private val cloudRepository: CloudRepository,
    private val taskRepository: TaskRepository
) {

    suspend operator fun invoke(taskId: String, localOutputDir: String): AppResult<Unit> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        val provider = cloudRepository.getConfiguredProvider()
        if (provider == null || !provider.isConfigured) {
            VLog.i("Backup") { "Cloud backup not configured, skipping" }
            // No backup = still mark as done
            taskRepository.transitionStatus(taskId, TaskStatus.DONE)
            return AppResult.Success(Unit)
        }

        taskRepository.transitionStatus(taskId, TaskStatus.BACKING_UP)
        VLog.i("Backup") { "Uploading to ${provider.displayName}: $localOutputDir" }

        val startTime = System.currentTimeMillis()

        val result = cloudRepository.uploadFolder(localOutputDir, buildRemotePath(task.coreTopic))
        when (result) {
            is AppResult.Success -> {
                val elapsed = System.currentTimeMillis() - startTime
                VLog.timing("Backup", "Cloud upload [${provider.displayName}]", elapsed)
                taskRepository.transitionStatus(taskId, TaskStatus.DONE)
                VLog.i("Backup") { "Upload complete for task: $taskId" }
                return AppResult.Success(Unit)
            }
            is AppResult.Error -> {
                VLog.e("Backup") { "Upload failed: ${result.error.userMessage()}" }
                // Don't fail the whole task — backup failure is non-critical
                // Mark as DONE but log the error
                taskRepository.transitionStatus(taskId, TaskStatus.DONE)
                return AppResult.Error(result.error)
            }
            is AppResult.Loading -> return AppResult.Loading
        }
    }

    private fun buildRemotePath(coreTopic: String): String {
        val date = com.voicenote.auto.core.extension.currentIsoDate()
        return "/VoiceNote/$date${coreTopic}/"
    }
}
