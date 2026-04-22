package com.voicenote.auto.framework.docgen

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.model.GeneratedDoc
import com.voicenote.auto.domain.model.Transcript

/**
 * Document generator abstraction.
 * Each format (Word, XMind, Anki, etc.) implements this interface.
 */
interface DocumentGenerator {

    /** Document format this generator handles */
    val format: DocFormat

    /** Generate a document from transcript and classification data */
    suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc>

    /** Check if this generator supports the given category */
    fun supportsCategory(category: com.voicenote.auto.domain.model.Category): Boolean = true
}

/**
 * Registry for document generators.
 */
class DocGeneratorRegistry {

    private val generators = mutableMapOf<DocFormat, DocumentGenerator>()

    fun register(generator: DocumentGenerator) {
        generators[generator.format] = generator
    }

    fun get(format: DocFormat): DocumentGenerator? = generators[format]

    fun getAll(): List<DocumentGenerator> = generators.values.toList()

    fun getForCategory(category: com.voicenote.auto.domain.model.Category): List<DocumentGenerator> =
        generators.values.filter { it.supportsCategory(category) }
}
