package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ClassifyResult

/**
 * Repository for content classification and topic extraction.
 *
 * Uses LLM to analyze transcript text and determine:
 * - Content category (meeting, study, interview, etc.)
 * - Confidence score
 * - Core topic summary (≤10 chars for folder naming)
 * - Suggested document formats
 */
interface ClassificationRepository {

    /** Classify transcript text and extract core topic */
    suspend fun classify(text: String): AppResult<ClassifyResult>

    /** Re-classify with user correction (for learning/fine-tuning) */
    suspend fun reclassify(text: String, correctedCategory: Category): AppResult<ClassifyResult>

    /** Update classification confidence threshold */
    suspend fun setConfidenceThreshold(threshold: Float)

    /** Get current confidence threshold */
    suspend fun getConfidenceThreshold(): Float
}
