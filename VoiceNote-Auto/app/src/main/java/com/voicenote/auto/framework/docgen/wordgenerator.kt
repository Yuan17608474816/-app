package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import org.apache.poi.xwpf.usermodel.*
import org.apache.poi.util.Units
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WordGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.WORD

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}.docx"
        val filePath = File(outputDir, fileName)

        File(outputDir).mkdirs()

        val doc = XWPFDocument()

        // Page setup
        val pageMargin = 1440 // 1 inch = 1440 twips
        doc.document.body.sectPr?.let { sectPr ->
            val pgMar = sectPr.addNewPgMar()
            pgMar.left = (2.54 * 1440 / 2.54).toInt()
            pgMar.right = (3.17 * 1440 / 2.54).toInt()
            pgMar.top = (2.54 * 1440 / 2.54).toInt()
            pgMar.bottom = (2.54 * 1440 / 2.54).toInt()
        }

        // Header
        val header = doc.createHeaderFooterPolicy().createHeader(XWPFHeaderFooterPolicy.DEFAULT)
        header.createParagraph().apply {
            alignment = ParagraphAlignment.RIGHT
            createRun().apply {
                setText("VoiceNote-Auto | ${classifyResult.category.displayName} | ${transcript.createdAt}")
                fontSize = 9
                color = "999999"
            }
        }

        // Footer
        val footer = doc.createHeaderFooterPolicy().createFooter(XWPFHeaderFooterPolicy.DEFAULT)
        footer.createParagraph().apply {
            alignment = ParagraphAlignment.CENTER
            createRun().apply {
                setText("第 1 页")
                fontSize = 9
                color = "999999"
            }
        }

        // Title
        doc.createParagraph().apply {
            alignment = ParagraphAlignment.CENTER
            spacingAfter = 200
            createRun().apply {
                setText(getTitle(classifyResult))
                bold = true
                fontSize = 16
                fontFamily = "微软雅黑"
            }
        }

        // Divider line
        doc.createParagraph().apply {
            spacingAfter = 200
            createRun().apply {
                setText("─".repeat(40))
                color = "CCCCCC"
            }
        }

        // Meta info
        addMetaInfo(doc, transcript, classifyResult)

        // Content based on category template
        when (classifyResult.category) {
            Category.MEETING -> addMeetingTemplate(doc, transcript)
            Category.STUDY -> addStudyTemplate(doc, transcript)
            Category.INTERVIEW -> addInterviewTemplate(doc, transcript)
            Category.INSPIRATION -> addInspirationTemplate(doc, transcript)
            Category.OTHER -> addGenericTemplate(doc, transcript)
        }

        // Write file
        FileOutputStream(filePath).use { doc.write(it) }
        doc.close()

        VLog.i("WordGen") { "Generated: $filePath (${filePath.length()} bytes)" }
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
        VLog.e("WordGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("docx", e.message ?: "Unknown"))
    }

    private fun getTitle(classifyResult: ClassifyResult): String = when (classifyResult.category) {
        Category.MEETING -> "📋 会议纪要"
        Category.STUDY -> "📚 学习笔记"
        Category.INTERVIEW -> "🎤 采访记录"
        Category.INSPIRATION -> "💡 灵感记录"
        Category.OTHER -> "📝 记录"
    }

    private fun addMetaInfo(doc: XWPFDocument, transcript: Transcript, classifyResult: ClassifyResult) {
        val metaPara = doc.createParagraph()
        metaPara.spacingAfter = 100
        with(metaPara.createRun()) {
            setText("📌 主题：${classifyResult.coreTopic}    📅 日期：${transcript.createdAt}    ⏱ 引擎：${transcript.engine}")
            fontSize = 10
            color = "666666"
        }
    }

    private fun addMeetingTemplate(doc: XWPFDocument, transcript: Transcript) {
        addSection(doc, "一、会议背景", transcript.fullText.take(200))
        addSection(doc, "二、讨论要点", formatAsList(transcript))
        addSection(doc, "三、决议事项", "（请根据录音内容补充）")
        addSection(doc, "四、待办事项", "☐ _______________ — 负责人: _______")
    }

    private fun addStudyTemplate(doc: XWPFDocument, transcript: Transcript) {
        addSection(doc, "一、核心知识点", formatAsList(transcript))
        addSection(doc, "二、重点公式/概念", "（请根据录音内容补充）")
        addSection(doc, "三、学习总结", transcript.fullText.take(300))
    }

    private fun addInterviewTemplate(doc: XWPFDocument, transcript: Transcript) {
        addSection(doc, "采访内容", transcript.fullText)
        addSection(doc, "💡 关键洞察", "1. （请根据录音内容提取）")
    }

    private fun addInspirationTemplate(doc: XWPFDocument, transcript: Transcript) {
        addSection(doc, "灵感内容", transcript.fullText)
        addSection(doc, "🔗 可能关联", "（请根据录音内容补充）")
    }

    private fun addGenericTemplate(doc: XWPFDocument, transcript: Transcript) {
        addSection(doc, "内容", transcript.fullText)
    }

    private fun addSection(doc: XWPFDocument, title: String, content: String) {
        // Section title
        doc.createParagraph().apply {
            spacingBefore = 200
            spacingAfter = 100
            createRun().apply {
                setText(title)
                bold = true
                fontSize = 14
                fontFamily = "微软雅黑"
            }
        }

        // Section content
        val lines = content.split("\n")
        for (line in lines) {
            doc.createParagraph().apply {
                spacingAfter = 80
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@apply

                val isListItem = trimmed.matches(Regex("^[\\d一二三四五六七八九十]+[.、．].*"))
                if (isListItem) {
                    createRun().apply {
                        setText("  $trimmed")
                        fontSize = 12
                        fontFamily = "微软雅黑"
                    }
                } else {
                    createRun().apply {
                        setText(trimmed)
                        fontSize = 12
                        fontFamily = "微软雅黑"
                    }
                }
            }
        }
    }

    private fun formatAsList(transcript: Transcript): String {
        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }
            .take(10)
        return sentences.mapIndexed { i, s -> "${i + 1}. ${s.trim()}" }.joinToString("\n")
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}
