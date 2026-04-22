package com.voicenote.auto.domain.model

/**
 * Content category classification.
 */
enum class Category(
    val folderName: String,
    val displayName: String,
    val icon: String,
    val keywords: List<String>
) {
    MEETING(
        folderName = "会议纪要",
        displayName = "会议纪要",
        icon = "📋",
        keywords = listOf("会议", "讨论", "决议", "待办", "汇报", "同步", "评审", "周会", "复盘", "对齐")
    ),
    STUDY(
        folderName = "学习笔记",
        displayName = "学习笔记",
        icon = "📚",
        keywords = listOf("课程", "笔记", "公式", "定理", "讲解", "知识点", "复习", "考试", "章节", "练习")
    ),
    INTERVIEW(
        folderName = "采访访谈",
        displayName = "采访/访谈",
        icon = "🎤",
        keywords = listOf("采访", "受访者", "请问", "您觉得", "感受", "经历", "当时", "背景", "故事")
    ),
    INSPIRATION(
        folderName = "个人灵感",
        displayName = "个人灵感",
        icon = "💡",
        keywords = listOf("想法", "觉得", "突然", "灵感", "也许", "可以试试", "如果", "不如", "说不定")
    ),
    OTHER(
        folderName = "其他",
        displayName = "其他",
        icon = "📁",
        keywords = emptyList()
    );

    companion object {
        fun fromFolderName(name: String): Category =
            entries.find { it.folderName == name } ?: OTHER

        fun fromName(name: String): Category =
            entries.find { it.name.equals(name, ignoreCase = true) } ?: OTHER
    }
}

/**
 * Classification result with confidence and extracted topic.
 */
data class ClassifyResult(
    val category: Category,
    val confidence: Float,
    val coreTopic: String,
    val suggestedDocFormats: List<DocFormat>,
    val needsConfirmation: Boolean = confidence < 0.7f
)

/**
 * Document output format types.
 */
enum class DocFormat(val extension: String, val displayName: String) {
    WORD("docx", "Word 文档"),
    XMIND("xmind", "思维导图"),
    TODO("docx", "待办清单"),
    ANKI("apkg", "Anki 卡片"),
    INSIGHT_SUMMARY("md", "洞察摘要"),
    ACTION_ITEMS("md", "行动项");
}
