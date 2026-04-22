package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class XmindGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.XMIND

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}.xmind"
        val filePath = File(outputDir, fileName)
        File(outputDir).mkdirs()

        val structure = buildStructure(transcript, classifyResult)
        val xmindContent = json.encodeToString(structure)

        // XMind format: ZIP containing content.json and metadata.json
        ZipOutputStream(FileOutputStream(filePath)).use { zos ->
            zos.putNextEntry(ZipEntry("content.json"))
            zos.write(xmindContent.toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("metadata.json"))
            zos.write("""{"creator":{"name":"VoiceNote-Auto","version":"1.0"}}""".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write("""{"file-entries":{"content.json":{},"metadata.json":{}}}""".toByteArray())
            zos.closeEntry()
        }

        VLog.i("XMindGen") { "Generated: $filePath (${filePath.length()} bytes)" }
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
        VLog.e("XMindGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("xmind", e.message ?: "Unknown"))
    }

    private fun buildStructure(transcript: Transcript, classifyResult: ClassifyResult): XMindSheet {
        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }

        // Group sentences into 3-7 main branches
        val groupSize = maxOf(1, sentences.size / 5)
        val groups = sentences.chunked(groupSize)

        val children = groups.mapIndexed { index, group ->
            XMindNode(
                id = "branch_${index + 1}",
                title = extractBranchTitle(group.first(), index),
                children = group.take(5).mapIndexed { subIndex, sentence ->
                    XMindNode(
                        id = "sub_${index}_${subIndex}",
                        title = sentence.trim().take(50)
                    )
                }
            )
        }

        return XMindSheet(
            id = "sheet_1",
            title = classifyResult.coreTopic,
            rootTopic = XMindNode(
                id = "root",
                title = classifyResult.coreTopic,
                children = children
            )
        )
    }

    private fun extractBranchTitle(firstSentence: String, index: Int): String {
        val keywords = when (index) {
            0 -> listOf("背景", "概述", "引言")
            1 -> listOf("要点", "核心", "主要")
            2 -> listOf("分析", "讨论", "详情")
            3 -> listOf("结论", "总结", "结果")
            else -> listOf("补充", "其他", "附加")
        }
        val keyword = keywords[index % keywords.size]
        return "${keyword}${index + 1}"
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}

@Serializable
data class XMindSheet(
    val id: String,
    val title: String,
    val rootTopic: XMindNode
)

@Serializable
data class XMindNode(
    val id: String,
    val title: String,
    val children: List<XMindNode> = emptyList()
)
