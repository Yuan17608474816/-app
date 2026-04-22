package com.voicenote.auto.domain.usecase

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.ClassificationRepository
import com.voicenote.auto.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Use case: Classify transcript text and extract core topic.
 *
 * Flow:
 * 1. Send transcript to LLM for classification
 * 2. Extract core topic (≤10 chars) for folder naming
 * 3. Determine suggested document formats
 * 4. If confidence < threshold → mark as "needs confirmation"
 * 5. Update task with classification result
 */
class ClassifyUseCase @Inject constructor(
    private val classificationRepository: ClassificationRepository,
    private val taskRepository: TaskRepository
) {

    suspend operator fun invoke(taskId: String, transcriptText: String): AppResult<ClassifyResult> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        taskRepository.transitionStatus(taskId, TaskStatus.CLASSIFYING)
        VLog.i("Classify") { "Classifying transcript for task: $taskId (${transcriptText.length} chars)" }

        val startTime = System.currentTimeMillis()

        val result = classificationRepository.classify(transcriptText)
        when (result) {
            is AppResult.Success -> {
                val classifyResult = result.data
                val elapsed = System.currentTimeMillis() - startTime
                VLog.timing("Classify", "LLM classification", elapsed)

                VLog.i("Classify") {
                    "Result: ${classifyResult.category.displayName} " +
                        "(${(classifyResult.confidence * 100).toInt()}%) " +
                        "topic: ${classifyResult.coreTopic}"
                }

                if (classifyResult.needsConfirmation) {
                    VLog.w("Classify") { "Low confidence, needs user confirmation" }
                }

                // Update task with classification
                taskRepository.updateTask(
                    task.copy(
                        category = classifyResult.category,
                        confidence = classifyResult.confidence,
                        coreTopic = classifyResult.coreTopic
                    )
                )

                return AppResult.Success(classifyResult)
            }
            is AppResult.Error -> {
                VLog.e("Classify") { "Classification failed: ${result.error.userMessage()}" }
                // Fallback: put in "OTHER" category
                val fallback = ClassifyResult(
                    category = Category.OTHER,
                    confidence = 0f,
                    coreTopic = "未分类",
                    suggestedDocFormats = com.voicenote.auto.domain.model.DocFormat.entries
                        .filter { it == com.voicenote.auto.domain.model.DocFormat.WORD || it == com.voicenote.auto.domain.model.DocFormat.XMIND },
                    needsConfirmation = true
                )
                taskRepository.updateTask(
                    task.copy(
                        category = Category.OTHER,
                        confidence = 0f,
                        coreTopic = "未分类"
                    )
                )
                return AppResult.Success(fallback)
            }
            is AppResult.Loading -> return AppResult.Loading
        }
    }

    /** Re-classify with user correction */
    suspend fun reclassify(taskId: String, correctedCategory: Category): AppResult<ClassifyResult> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        VLog.i("Classify") { "Re-classifying task $taskId to ${correctedCategory.displayName}" }

        val result = classificationRepository.reclassify(
            text = "",  // In real impl, fetch transcript text from repository
            correctedCategory = correctedCategory
        )

        if (result is AppResult.Success) {
            taskRepository.updateTask(
                task.copy(
                    category = correctedCategory,
                    confidence = 1.0f,  // User-confirmed = full confidence
                    coreTopic = result.data.coreTopic
                )
            )
        }
        return result
    }
}
