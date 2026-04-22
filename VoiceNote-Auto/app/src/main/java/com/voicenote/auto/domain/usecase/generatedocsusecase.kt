package com.voicenote.auto.domain.usecase

import com.voicenote.auto.core.extension.currentIsoDate
import com.voicenote.auto.core.extension.sanitizeFileName
import com.voicenote.auto.core.extension.truncate
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.GeneratedDoc
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.model.Transcript
import com.voicenote.auto.domain.repository.DocumentRepository
import com.voicenote.auto.domain.repository.TaskRepository
import java.io.File
import javax.inject.Inject

/**
 * Use case: Generate all documents for a processed recording.
 *
 * Flow:
 * 1. Create output directory: {root}/{category}/{date}_{topic}/
 * 2. Save raw transcript text
 * 3. Generate Word document
 * 4. Generate XMind mind map
 * 5. Generate extra formats based on category (todo, anki, etc.)
 * 6. Update task status
 */
class GenerateDocsUseCase @Inject constructor(
    private val documentRepository: DocumentRepository,
    private val taskRepository: TaskRepository
) {

    suspend operator fun invoke(
        taskId: String,
        transcript: Transcript,
        classifyResult: ClassifyResult,
        storageRoot: String
    ): AppResult<List<GeneratedDoc>> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        taskRepository.transitionStatus(taskId, TaskStatus.GENERATING)
        VLog.i("DocGen") { "Generating documents for task: $taskId" }

        val startTime = System.currentTimeMillis()

        // Step 1: Create output directory
        val outputDir = buildOutputPath(storageRoot, classifyResult)
        createOutputDirectory(outputDir)
        VLog.d("DocGen") { "Output dir: $outputDir" }

        // Step 2: Generate all documents
        val result = documentRepository.generateAll(transcript, classifyResult, outputDir)
        when (result) {
            is AppResult.Success -> {
                val docs = result.data
                val elapsed = System.currentTimeMillis() - startTime
                VLog.timing("DocGen", "All documents", elapsed)
                VLog.i("DocGen") {
                    "Generated ${docs.size} documents: ${docs.map { it.docType.displayName }}"
                }
                return AppResult.Success(docs)
            }
            is AppResult.Error -> {
                VLog.e("DocGen") { "Document generation failed: ${result.error.userMessage()}" }
                taskRepository.markFailed(taskId, "Doc gen failed: ${result.error.userMessage()}")
                return AppResult.Error(result.error)
            }
            is AppResult.Loading -> return AppResult.Loading
        }
    }

    /**
     * Build output directory path:
     * {storageRoot}/{categoryFolder}/{YYYY-MM-DD}_{coreTopic}/
     */
    private fun buildOutputPath(storageRoot: String, classifyResult: ClassifyResult): String {
        val date = currentIsoDate()
        val topic = classifyResult.coreTopic.sanitizeFileName().truncate(10)
        val categoryFolder = classifyResult.category.folderName
        return File(storageRoot, "$categoryFolder/${date}_$topic").absolutePath
    }

    private fun createOutputDirectory(path: String) {
        val dir = File(path)
        if (!dir.exists()) {
            val created = dir.mkdirs()
            if (!created) {
                VLog.e("DocGen") { "Failed to create directory: $path" }
            }
        }
    }
}
