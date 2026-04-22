package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnkiGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.ANKI

    override fun supportsCategory(category: Category): Boolean = category == Category.STUDY

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}_anki.csv"
        val filePath = File(outputDir, fileName)
        File(outputDir).mkdirs()

        // Generate CSV that Anki can import
        // Format: front;back;tags (semicolon-separated for Anki)
        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }

        val cards = mutableListOf<String>()
        // Header
        cards.add("#separator:semicolon")
        cards.add("#html:false")
        cards.add("#tags column:3")

        for ((index, sentence) in sentences.withIndex()) {
            val trimmed = sentence.trim()
            if (trimmed.length < 5) continue
            // Create Q&A style card
            val question = "知识点${index + 1}：${trimmed.take(20)}..."
            val answer = trimmed
            val tags = classifyResult.coreTopic.replace(" ", "_")
            cards.add("$question;$answer;$tags")
        }

        filePath.writeText(cards.joinToString("\n"), Charsets.UTF_8)

        VLog.i("AnkiGen") { "Generated ${cards.size - 3} cards: $filePath" }
        AppResult.Success(
            GeneratedDoc(
                id = UUID.randomUUID().toString(),
                taskId = transcript.taskId,
                docType = format,
                filePath = filePath.absolutePath,
                fileSize = filePath.length()
            )
        )
    } catch (e: Exception) {
        VLog.e("AnkiGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("apkg", e.message ?: "Unknown"))
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}
