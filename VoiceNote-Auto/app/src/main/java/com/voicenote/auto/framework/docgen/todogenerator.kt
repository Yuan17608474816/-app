package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import org.apache.poi.xwpf.usermodel.*
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TodoGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.TODO

    override fun supportsCategory(category: Category): Boolean = category == Category.MEETING

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}_待办清单.docx"
        val filePath = File(outputDir, fileName)
        File(outputDir).mkdirs()

        val doc = XWPFDocument()

        // Title
        doc.createParagraph().apply {
            alignment = ParagraphAlignment.CENTER
            createRun().apply {
                setText("📋 待办清单 — ${classifyResult.coreTopic}")
                bold = true
                fontSize = 16
                fontFamily = "微软雅黑"
            }
        }

        // Divider
        doc.createParagraph().apply {
            createRun().apply { setText("─".repeat(40)); color = "CCCCCC" }
        }

        // Extract potential todo items from transcript
        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }

        val todoKeywords = listOf("需要", "要", "必须", "应该", "计划", "安排", "完成", "推进", "提交", "确认", "负责", "跟进", "落实")
        val todos = sentences.filter { s -> todoKeywords.any { s.contains(it) } }
        val speakers = transcript.speakers?.map { it.label } ?: listOf("待指定")

        if (todos.isEmpty()) {
            doc.createParagraph().apply {
                createRun().apply {
                    setText("（未自动检测到待办事项，请根据录音内容手动添加）")
                    fontSize = 12; color = "999999"; fontFamily = "微软雅黑"
                }
            }
        } else {
            todos.forEachIndexed { index, todo ->
                val speaker = speakers.getOrNull(index % speakers.size) ?: "待指定"
                doc.createParagraph().apply {
                    spacingAfter = 120
                    createRun().apply {
                        setText("☐ ${todo.trim()}")
                        fontSize = 12; fontFamily = "微软雅黑"
                    }
                    createRun().apply {
                        setText("  — 负责人: $speaker")
                        fontSize = 10; color = "666666"; fontFamily = "微软雅黑"
                    }
                }
            }
        }

        // Blank lines for manual additions
        doc.createParagraph().apply {
            spacingBefore = 200
            createRun().apply { setText("手动添加："); bold = true; fontSize = 12; fontFamily = "微软雅黑" }
        }
        repeat(5) {
            doc.createParagraph().apply {
                createRun().apply { setText("☐ _______________  — 负责人: _______"); fontSize = 12; fontFamily = "微软雅黑" }
            }
        }

        FileOutputStream(filePath).use { doc.write(it) }
        doc.close()

        VLog.i("TodoGen") { "Generated: $filePath" }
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
        VLog.e("TodoGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("todo", e.message ?: "Unknown"))
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}
