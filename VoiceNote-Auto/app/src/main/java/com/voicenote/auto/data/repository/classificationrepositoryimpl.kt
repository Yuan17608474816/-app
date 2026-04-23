package com.voicenote.auto.data.repository

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.data.remote.llm.ClassifyLlmResult
import com.voicenote.auto.data.remote.llm.LlmApiClient
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.repository.ClassificationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClassificationRepositoryImpl @Inject constructor(
    private val llmApiClient: LlmApiClient,
    private val appConfig: AppConfig
) : ClassificationRepository {

    override suspend fun classify(text: String): AppResult<ClassifyResult> {
        val llmResult = llmApiClient.classify(text)

        return if (llmResult.isSuccess) {
            val result = llmResult.getOrThrow()
            val category = Category.fromName(result.category)
            VLog.i("ClassifyRepo") {
                "LLM classified: ${result.category} (${(result.confidence * 100).toInt()}%) topic: ${result.coreTopic}"
            }
            AppResult.Success(
                ClassifyResult(
                    category = category,
                    confidence = result.confidence,
                    coreTopic = result.coreTopic.take(10),
                    suggestedDocFormats = getSuggestedFormats(category)
                )
            )
        } else {
            VLog.w("ClassifyRepo") {
                "LLM classification failed, falling back to keywords: ${llmResult.exceptionOrNull()?.message}"
            }
            val category = classifyByKeywords(text)
            val coreTopic = extractCoreTopic(text)
            AppResult.Success(
                ClassifyResult(
                    category = category,
                    confidence = 0.6f,
                    coreTopic = coreTopic,
                    suggestedDocFormats = getSuggestedFormats(category)
                )
            )
        }
    }

    override suspend fun reclassify(
        text: String,
        correctedCategory: Category
    ): AppResult<ClassifyResult> {
        return AppResult.Success(
            ClassifyResult(
                category = correctedCategory,
                confidence = 1.0f,
                coreTopic = extractCoreTopic(text),
                suggestedDocFormats = getSuggestedFormats(correctedCategory),
                needsConfirmation = false
            )
        )
    }

    override suspend fun setConfidenceThreshold(threshold: Float) {
        appConfig.classificationConfidenceThreshold = threshold
    }

    override suspend fun getConfidenceThreshold(): Float =
        appConfig.classificationConfidenceThreshold

    private fun classifyByKeywords(text: String): Category {
        return Category.entries
            .filter { it != Category.OTHER }
            .maxByOrNull { category ->
                category.keywords.count { keyword -> text.contains(keyword) }
            }?.takeIf { category ->
                category.keywords.any { keyword -> text.contains(keyword) }
            } ?: Category.OTHER
    }

    private fun extractCoreTopic(text: String): String {
        val firstLine = text.lines().firstOrNull()?.trim() ?: "未命名"
        return firstLine.take(10)
    }

    private fun getSuggestedFormats(category: Category): List<DocFormat> = when (category) {
        Category.MEETING -> listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.TODO)
        Category.STUDY -> listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.ANKI)
        Category.INTERVIEW -> listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.INSIGHT_SUMMARY)
        Category.INSPIRATION -> listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.ACTION_ITEMS)
        Category.OTHER -> listOf(DocFormat.WORD, DocFormat.XMIND)
    }
}
