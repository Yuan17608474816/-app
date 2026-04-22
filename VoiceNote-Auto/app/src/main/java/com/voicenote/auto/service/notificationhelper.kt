package com.voicenote.auto.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.voicenote.auto.R
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.presentation.main.MainActivity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralized notification manager.
 *
 * Handles all app notifications with consistent styling.
 * Creates notification channels on init.
 */
@Singleton
class NotificationHelper @Inject constructor(
    private val context: Context
) {
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createChannels()
    }

    // ===== Foreground Service Notification =====

    fun buildForegroundNotification(): Notification {
        return NotificationCompat.Builder(context, CHANNEL_PROCESSING)
            .setContentTitle("VoiceNote 正在处理录音")
            .setContentText("请勿关闭应用")
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPendingIntent())
            .build()
    }

    // ===== Processing Notifications =====

    fun notifyProcessingStarted(task: ProcessingTask) {
        val name = task.coreTopic.ifEmpty { "录音文件" }
        notify(
            id = task.id.hashCode(),
            channel = CHANNEL_PROCESSING,
            title = "正在处理：$name",
            text = statusText(task.status),
            priority = NotificationCompat.PRIORITY_LOW,
            ongoing = true
        )
    }

    fun notifyProcessingProgress(task: ProcessingTask) {
        val name = task.coreTopic.ifEmpty { "录音文件" }
        notify(
            id = task.id.hashCode(),
            channel = CHANNEL_PROCESSING,
            title = "正在处理：$name",
            text = statusText(task.status),
            priority = NotificationCompat.PRIORITY_LOW,
            ongoing = true
        )
    }

    fun notifyProcessingComplete(task: ProcessingTask) {
        val name = task.coreTopic.ifEmpty { "录音文件" }
        val category = task.category?.displayName ?: ""
        notify(
            id = task.id.hashCode(),
            channel = CHANNEL_RESULT,
            title = "处理完成：$name",
            text = "已归入「$category」",
            priority = NotificationCompat.PRIORITY_DEFAULT,
            ongoing = false,
            autoCancel = true
        )
    }

    fun notifyProcessingFailed(task: ProcessingTask) {
        val name = task.coreTopic.ifEmpty { "录音文件" }
        val action = if (task.canRetry) "点击重试" else "处理失败"
        notify(
            id = task.id.hashCode(),
            channel = CHANNEL_ERROR,
            title = "处理失败：$name",
            text = "${task.errorMsg ?: "未知错误"} — $action",
            priority = NotificationCompat.PRIORITY_HIGH,
            ongoing = false,
            autoCancel = true
        )
    }

    fun notifyClassifyNeedsConfirmation(task: ProcessingTask) {
        val name = task.coreTopic.ifEmpty { "录音文件" }
        notify(
            id = task.id.hashCode() + 1000,
            channel = CHANNEL_RESULT,
            title = "分类待确认：$name",
            text = "AI 分类不确定，请点击确认",
            priority = NotificationCompat.PRIORITY_DEFAULT,
            ongoing = false,
            autoCancel = true
        )
    }

    // ===== Helpers =====

    private fun notify(
        id: Int,
        channel: String,
        title: String,
        text: String,
        priority: Int,
        ongoing: Boolean = false,
        autoCancel: Boolean = false
    ) {
        val notification = NotificationCompat.Builder(context, channel)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(priority)
            .setOngoing(ongoing)
            .setAutoCancel(autoCancel)
            .setContentIntent(openAppPendingIntent())
            .build()

        notificationManager.notify(id, notification)
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun statusText(status: TaskStatus): String = when (status) {
        TaskStatus.PENDING -> "等待处理"
        TaskStatus.TRANSCRIBING -> "正在转写文字"
        TaskStatus.CLASSIFYING -> "正在智能分类"
        TaskStatus.GENERATING -> "正在生成文档"
        TaskStatus.BACKING_UP -> "正在云端备份"
        TaskStatus.DONE -> "处理完成"
        TaskStatus.FAILED -> "处理失败"
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_PROCESSING,
                    "处理进度",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "录音处理进度通知"
                    setShowBadge(false)
                },
                NotificationChannel(
                    CHANNEL_RESULT,
                    "处理结果",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "录音处理完成通知"
                },
                NotificationChannel(
                    CHANNEL_ERROR,
                    "处理异常",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "录音处理失败通知"
                }
            )
            notificationManager.createNotificationChannels(channels)
        }
    }

    companion object {
        const val CHANNEL_PROCESSING = "voicenote_processing"
        const val CHANNEL_RESULT = "voicenote_result"
        const val CHANNEL_ERROR = "voicenote_error"
        const val FOREGROUND_NOTIFICATION_ID = 10001
    }
}
