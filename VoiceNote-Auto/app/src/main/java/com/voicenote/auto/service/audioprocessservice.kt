package com.voicenote.auto.service

import android.content.Intent
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.usecase.ProcessAudioUseCase
import com.voicenote.auto.domain.repository.TaskRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground service that orchestrates audio processing.
 *
 * Lifecycle:
 * 1. Start foreground with persistent notification
 * 2. Observe for pending tasks
 * 3. Process each task through the pipeline
 * 4. Stop self when no more tasks
 *
 * Survives app being backgrounded.
 * Recovers in-progress tasks on restart.
 */
@AndroidEntryPoint
class AudioProcessService : LifecycleService() {

    @Inject lateinit var processAudioUseCase: ProcessAudioUseCase
    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var notificationHelper: NotificationHelper

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing = _isProcessing.asStateFlow()

    private var processingJob: Job? = null
    private val activeTasks = mutableSetOf<String>()

    override fun onCreate() {
        super.onCreate()
        VLog.i("Service") { "AudioProcessService created" }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        VLog.d("Service") { "onStartCommand: action=${intent?.action}" }

        when (intent?.action) {
            ACTION_START -> startProcessing()
            ACTION_STOP -> stopProcessing()
            ACTION_RETRY -> {
                val taskId = intent.getStringExtra(EXTRA_TASK_ID)
                if (taskId != null) retryTask(taskId)
                else startProcessing()
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        processingJob?.cancel()
        VLog.i("Service") { "AudioProcessService destroyed" }
        super.onDestroy()
    }

    private fun startProcessing() {
        startForeground(
            NotificationHelper.FOREGROUND_NOTIFICATION_ID,
            notificationHelper.buildForegroundNotification()
        )
        _isProcessing.value = true

        // Recover any interrupted tasks first
        lifecycleScope.launch {
            VLog.i("Service") { "Recovering active tasks" }
            processAudioUseCase.recoverActiveTasks()
        }

        // Then observe for new tasks
        lifecycleScope.launch {
            taskRepository.observeByStatus(TaskStatus.PENDING).collect { tasks ->
                tasks.forEach { task ->
                    if (task.id !in activeTasks) {
                        processTask(task)
                    }
                }
            }
        }
    }

    private fun processTask(task: ProcessingTask) {
        if (task.id in activeTasks) return
        activeTasks.add(task.id)

        lifecycleScope.launch {
            VLog.i("Service") { "Processing task: ${task.id}" }
            notificationHelper.notifyProcessingStarted(task)

            val result = processAudioUseCase(task.id)
            activeTasks.remove(task.id)

            when (result) {
                is com.voicenote.auto.domain.model.AppResult.Success -> {
                    val finalTask = result.data
                    when (finalTask.status) {
                        TaskStatus.DONE -> notificationHelper.notifyProcessingComplete(finalTask)
                        TaskStatus.FAILED -> notificationHelper.notifyProcessingFailed(finalTask)
                        else -> {}
                    }
                    if (finalTask.needsConfirmation) {
                        notificationHelper.notifyClassifyNeedsConfirmation(finalTask)
                    }
                }
                is com.voicenote.auto.domain.model.AppResult.Error -> {
                    notificationHelper.notifyProcessingFailed(
                        task.copy(status = TaskStatus.FAILED, errorMsg = result.error.userMessage())
                    )
                }
                is com.voicenote.auto.domain.model.AppResult.Loading -> {}
            }

            // Stop service if no more active tasks
            if (activeTasks.isEmpty()) {
                stopSelf()
            }
        }
    }

    private fun retryTask(taskId: String) {
        lifecycleScope.launch {
            VLog.i("Service") { "Retrying task: $taskId" }
            processAudioUseCase.retry(taskId)
        }
    }

    private fun stopProcessing() {
        processingJob?.cancel()
        _isProcessing.value = false
        stopSelf()
        VLog.i("Service") { "Processing stopped" }
    }

    companion object {
        const val ACTION_START = "com.voicenote.auto.ACTION_START"
        const val ACTION_STOP = "com.voicenote.auto.ACTION_STOP"
        const val ACTION_RETRY = "com.voicenote.auto.ACTION_RETRY"
        const val EXTRA_TASK_ID = "task_id"
    }
}
