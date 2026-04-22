package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.model.GeneratedDoc
import com.voicenote.auto.domain.model.Transcript

/**
 * Repository for document generation.
 *
 * Generates various document formats (Word, XMind, Anki, etc.)
 * based on transcript content and classification result.
 */
interface DocumentRepository {

    /** Generate all documents for a processed recording */
    suspend fun generateAll(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<List<GeneratedDoc>>

    /** Generate a single document by format */
    suspend fun generateByFormat(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        format: DocFormat,
        outputDir: String
    ): AppResult<GeneratedDoc>

    /** Get supported formats for a category */
    fun getFormatsForCategory(category: com.voicenote.auto.domain.model.Category): List<DocFormat>

    /** Delete a generated document */
    suspend fun deleteDocument(docId: String): AppResult<Unit>

    /** Get all generated documents for a task */
    suspend fun getDocumentsForTask(taskId: String): AppResult<List<GeneratedDoc>>

    /** Save transcript raw text to file */
    suspend fun saveTranscriptText(transcript: Transcript, outputDir: String): AppResult<String>
}
