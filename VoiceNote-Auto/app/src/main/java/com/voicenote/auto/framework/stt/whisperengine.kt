package com.voicenote.auto.framework.stt

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.Segment
import com.voicenote.auto.domain.model.Speaker
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.Transcript
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local Whisper STT engine.
 *
 * TODO: Integrate whisper.cpp NDK for real on-device inference.
 * Currently returns simulated results for development and testing.
 */
@Singleton
class WhisperEngine @Inject constructor() : SttEngine {

    override val engineType = SttEngineType.LOCAL
    override val displayName = "本地 Whisper"

    override suspend fun isAvailable(): Boolean = true

    override suspend fun transcribe(audioPath: String, config: SttConfig): AppResult<Transcript> {
        val file = File(audioPath)
        if (!file.exists()) {
            return AppResult.Error(AppError.FileError.NotFound(audioPath))
        }

        VLog.i("Whisper") { "Starting local transcription: ${file.name} (${file.length()} bytes)" }
        val startTime = System.currentTimeMillis()

        // TODO: Replace with real whisper.cpp NDK call
        // Simulated transcription for development
        val simulatedText = generateSimulatedTranscript(audioPath)
        val segments = buildSimulatedSegments(simulatedText)

        val elapsed = System.currentTimeMillis() - startTime
        VLog.timing("Whisper", "Local transcription", elapsed)

        return AppResult.Success(
            Transcript(
                id = UUID.randomUUID().toString(),
                taskId = "",
                engine = engineType.name,
                fullText = simulatedText,
                segments = segments,
                speakers = if (config.enableDiarization) listOf(
                    Speaker(id = "spk1", label = "说话人1"),
                    Speaker(id = "spk2", label = "说话人2")
                ) else null,
                estimatedAccuracy = 0.90f
            )
        )
    }

    override suspend fun estimateAccuracy(audioPath: String): Float? = 0.90f

    private fun generateSimulatedTranscript(audioPath: String): String {
        // TODO: Replace with real whisper.cpp output
        val fileName = File(audioPath).nameWithoutExtension.lowercase()
        return when {
            fileName.contains("meeting") || fileName.contains("会议") ->
                "今天我们召开Q2规划会议。首先回顾上季度的业绩，整体完成率达到95%。接下来讨论本季度的重点方向。产品方面，我们需要在五月底前完成2.0版本的发布。技术方面，微服务架构的迁移需要加快推进。资源分配上，建议增加两名前端工程师。最后，各部门需要在周五前提交详细计划。"
            fileName.contains("study") || fileName.contains("学习") || fileName.contains("笔记") ->
                "今天学习线性代数第三章矩阵运算。首先讲矩阵加法，两个同阶矩阵对应元素相加。然后是矩阵乘法，注意不满足交换律。转置矩阵的性质：(AB)转置等于B转置乘A转置。单位矩阵在乘法中相当于1的作用。逆矩阵存在的充要条件是行列式不为零。"
            fileName.contains("interview") || fileName.contains("采访") || fileName.contains("访谈") ->
                "请问您当时是怎么想到这个创意的？其实这个想法来源于一次偶然的旅行经历。在那个小镇上，我看到了一种完全不同的生活方式。您觉得这次经历对您后来的创业有什么影响？影响非常大，它让我意识到用户体验的核心不是功能，而是情感连接。"
            else ->
                "这是一段录音的转写内容。包含了多个要点和讨论。需要进一步分析和整理。这段录音主要涉及一些想法和计划。"
        }
    }

    private fun buildSimulatedSegments(text: String): List<Segment> {
        val sentences = text.split("(?<=。|？|！)".toRegex()).filter { it.isNotBlank() }
        return sentences.mapIndexed { index, sentence ->
            Segment(
                index = index,
                text = sentence.trim(),
                startTimeMs = index * 3000L,
                endTimeMs = (index + 1) * 3000L,
                speakerId = if (index % 2 == 0) "spk1" else "spk2"
            )
        }
    }
}
