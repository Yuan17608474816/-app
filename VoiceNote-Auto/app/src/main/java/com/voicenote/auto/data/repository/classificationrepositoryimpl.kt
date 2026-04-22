package com.voicenote.auto.data.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.repository.ClassificationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClassificationRepositoryImpl @Inject constructor() : ClassificationRepository {

    override suspend fun classify(text: String): AppResult<ClassifyResult> {
        // TODO: Call LLM API for classification
        // Placeholder: keyword-based classification
        val category = classifyByKeywords(text)
        val coreTopic = extractCoreTopic(text)
        val suggestedFormats = getSuggestedFormats(category)

        return AppResult.Success(
            ClassifyResult(
                category = category,
                confidence = 0.85f,
                coreTopic = coreTopic,
                suggestedDocFormats = suggestedFormats
            )
        )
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
        // TODO: Persist to AppConfig
    }

    override suspend fun getConfidenceThreshold(): Float = 0.7f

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
        // TODO: Use LLM to extract ≤10 char summary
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
