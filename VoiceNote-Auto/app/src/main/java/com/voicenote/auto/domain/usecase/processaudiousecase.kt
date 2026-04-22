package com.voicenote.auto.domain.usecase

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Orchestrator use case: Full audio processing pipeline.
 *
 * Chains all sub-use-cases in order:
 *   Detect → Transcribe → Classify → Generate Docs → Backup
 *
 * Each step updates the task status.
 * On failure, the task is marked FAILED and can be retried from the failed step.
 *
 * This is the main entry point for the processing service.
 */
class ProcessAudioUseCase @Inject constructor(
    private val transcribeUseCase: TranscribeUseCase,
    private val classifyUseCase: ClassifyUseCase,
    private val generateDocsUseCase: GenerateDocsUseCase,
    private val backupUseCase: BackupUseCase,
    private val taskRepository: TaskRepository,
    private val appConfig: AppConfig
) {

    /**
     * Execute the full pipeline for a task.
     * Resumes from the current task status (supports retry from mid-pipeline).
     */
    suspend operator fun invoke(taskId: String): AppResult<ProcessingTask> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        VLog.i("Pipeline") { "=== Starting pipeline for task: $taskId (status: ${task.status}) ===" }
        val pipelineStart = System.currentTimeMillis()

        // Resume from current status — allows retry from mid-pipeline
        var currentTask = task
        var transcript: com.voicenote.auto.domain.model.Transcript? = null
        var classifyResult: com.voicenote.auto.domain.model.ClassifyResult? = null

        // Step 1: Transcribe (if not yet classified or later)
        if (currentTask.status.ordinal <= TaskStatus.TRANSCRIBING.ordinal) {
            when (val r = transcribeUseCase(taskId)) {
                is AppResult.Success -> transcript = r.data
                is AppResult.Error -> return AppResult.Error(r.error)
                is AppResult.Loading -> return AppResult.Loading
            }
        }

        // Step 2: Classify (if not yet generating or later)
        if (currentTask.status.ordinal <= TaskStatus.CLASSIFYING.ordinal && transcript != null) {
            when (val r = classifyUseCase(taskId, transcript.fullText)) {
                is AppResult.Success -> classifyResult = r.data
                is AppResult.Error -> return AppResult.Error(r.error)
                is AppResult.Loading -> return AppResult.Loading
            }
        }

        // Step 3: Generate documents
        if (currentTask.status.ordinal <= TaskStatus.GENERATING.ordinal &&
            transcript != null && classifyResult != null
        ) {
            val outputDir = buildOutputDir(classifyResult)
            when (val r = generateDocsUseCase(taskId, transcript, classifyResult, appConfig.storageRootPath)) {
                is AppResult.Success -> { /* docs generated */ }
                is AppResult.Error -> return AppResult.Error(r.error)
                is AppResult.Loading -> return AppResult.Loading
            }
        }

        // Step 4: Cloud backup
        if (currentTask.status.ordinal <= TaskStatus.BACKING_UP.ordinal) {
            if (classifyResult != null) {
                val outputDir = buildOutputDir(classifyResult)
                backupUseCase(taskId, outputDir)  // Non-critical, don't fail pipeline
            } else {
                taskRepository.transitionStatus(taskId, TaskStatus.DONE)
            }
        }

        // Final
        val finalTask = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        val elapsed = System.currentTimeMillis() - pipelineStart
        VLog.timing("Pipeline", "Full processing", elapsed)
        VLog.i("Pipeline") { "=== Pipeline complete for task: $taskId (${finalTask.status}) ===" }

        return AppResult.Success(finalTask)
    }

    /**
     * Retry a failed task from its last failed step.
     */
    suspend fun retry(taskId: String): AppResult<ProcessingTask> {
        val retryTask = when (val r = taskRepository.retryTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }
        VLog.i("Pipeline") { "Retrying task: $taskId from status: ${retryTask.status}" }
        return invoke(taskId)
    }

    /**
     * Process all active/retryable tasks (for recovery after app restart).
     */
    suspend fun recoverActiveTasks(): List<AppResult<ProcessingTask>> {
        val activeTasks = when (val r = taskRepository.getActiveTasks()) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return listOf(AppResult.Error(r.error))
            is AppResult.Loading -> return listOf(AppResult.Loading)
        }

        val retryableTasks = when (val r = taskRepository.getRetryableTasks()) {
            is AppResult.Success -> r.data
            else -> emptyList()
        }

        val allTasks = (activeTasks + retryableTasks).distinctBy { it.id }
        VLog.i("Pipeline") { "Recovering ${allTasks.size} tasks after restart" }

        return allTasks.map { invoke(it.id) }
    }

    private fun buildOutputDir(classifyResult: com.voicenote.auto.domain.model.ClassifyResult): String {
        val date = com.voicenote.auto.core.extension.currentIsoDate()
        val topic = classifyResult.coreTopic.take(10)
        return "${appConfig.storageRootPath}/${classifyResult.category.folderName}/${date}_$topic"
    }
}
