package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActionItemsGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.ACTION_ITEMS

    override fun supportsCategory(category: Category): Boolean =
        category == Category.INSPIRATION || category == Category.MEETING

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}_行动项.md"
        val filePath = File(outputDir, fileName)
        File(outputDir).mkdirs()

        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }

        val actionKeywords = listOf(
            "需要", "必须", "应该", "计划", "安排", "完成",
            "推进", "提交", "确认", "负责", "跟进", "落实",
            "可以试试", "不如", "也许", "如果", "试试"
        )
        val actionItems = sentences.filter { s -> actionKeywords.any { s.contains(it) } }

        val sb = StringBuilder()
        sb.appendLine("# 🎯 行动项 — ${classifyResult.coreTopic}")
        sb.appendLine()
        sb.appendLine("> 自动生成于 VoiceNote-Auto | ${transcript.createdAt}")
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()

        if (actionItems.isNotEmpty()) {
            sb.appendLine("## 自动提取的行动项")
            sb.appendLine()
            actionItems.forEachIndexed { index, item ->
                sb.appendLine("- [ ] ${item.trim()}")
            }
        } else {
            sb.appendLine("## 建议行动项")
            sb.appendLine()
            sb.appendLine("- [ ] （请根据录音内容手动添加行动项）")
        }

        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()
        sb.appendLine("## 手动添加")
        sb.appendLine()
        sb.appendLine("- [ ] _______________")
        sb.appendLine("- [ ] _______________")
        sb.appendLine("- [ ] _______________")
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()
        sb.appendLine("## 原始文本")
        sb.appendLine()
        sb.appendLine(transcript.fullText)

        filePath.writeText(sb.toString(), Charsets.UTF_8)

        VLog.i("ActionGen") { "Generated: $filePath" }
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
        VLog.e("ActionGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("md", e.message ?: "Unknown"))
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}
