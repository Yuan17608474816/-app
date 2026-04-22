package com.voicenote.auto.data.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.model.GeneratedDoc
import com.voicenote.auto.domain.model.Transcript
import com.voicenote.auto.domain.repository.DocumentRepository
import com.voicenote.auto.framework.docgen.DocGeneratorRegistry
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DocumentRepositoryImpl @Inject constructor(
    private val generatorRegistry: DocGeneratorRegistry
) : DocumentRepository {

    override suspend fun generateAll(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<List<GeneratedDoc>> {
        val docs = mutableListOf<GeneratedDoc>()
        val errors = mutableListOf<String>()

        for (format in classifyResult.suggestedDocFormats) {
            val generator = generatorRegistry.get(format)
            if (generator == null) {
                errors.add("No generator for ${format.displayName}")
                continue
            }

            when (val result = generator.generate(transcript, classifyResult, outputDir)) {
                is AppResult.Success -> docs.add(result.data)
                is AppResult.Error -> errors.add("${format.displayName}: ${result.error.userMessage()}")
                is AppResult.Loading -> {}
            }
        }

        return if (docs.isNotEmpty()) AppResult.Success(docs)
        else AppResult.Error(AppError.DocGenError.GenerationFailed("all", errors.joinToString("; ")))
    }

    override suspend fun generateByFormat(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        format: DocFormat,
        outputDir: String
    ): AppResult<GeneratedDoc> {
        val generator = generatorRegistry.get(format)
            ?: return AppResult.Error(AppError.DocGenError.GenerationFailed(
                format.name, "No generator registered"
            ))
        return generator.generate(transcript, classifyResult, outputDir)
    }

    override fun getFormatsForCategory(
        category: com.voicenote.auto.domain.model.Category
    ): List<DocFormat> = when (category) {
        com.voicenote.auto.domain.model.Category.MEETING ->
            listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.TODO)
        com.voicenote.auto.domain.model.Category.STUDY ->
            listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.ANKI)
        com.voicenote.auto.domain.model.Category.INTERVIEW ->
            listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.INSIGHT_SUMMARY)
        com.voicenote.auto.domain.model.Category.INSPIRATION ->
            listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.ACTION_ITEMS)
        com.voicenote.auto.domain.model.Category.OTHER ->
            listOf(DocFormat.WORD, DocFormat.XMIND)
    }

    override suspend fun deleteDocument(docId: String): AppResult<Unit> {
        // TODO: Delete from DB and file system
        return AppResult.Success(Unit)
    }

    override suspend fun getDocumentsForTask(taskId: String): AppResult<List<GeneratedDoc>> {
        // TODO: Query from DB
        return AppResult.Success(emptyList())
    }

    override suspend fun saveTranscriptText(transcript: Transcript, outputDir: String): AppResult<String> {
        return try {
            val file = File(outputDir, "transcript.txt")
            file.parentFile?.mkdirs()
            file.writeText(transcript.fullText)
            AppResult.Success(file.absolutePath)
        } catch (e: Exception) {
            AppResult.Error(AppError.FileError.WriteFailed(
                "$outputDir/transcript.txt", e.message ?: "Write failed"
            ))
        }
    }
}
