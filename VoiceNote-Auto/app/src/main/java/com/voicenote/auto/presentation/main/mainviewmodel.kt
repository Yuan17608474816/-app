package com.voicenote.auto.presentation.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.TaskRepository
import com.voicenote.auto.domain.usecase.ClassifyUseCase
import com.voicenote.auto.domain.usecase.DetectAudioUseCase
import com.voicenote.auto.domain.usecase.ProcessAudioUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MainUiState(
    val tasks: List<ProcessingTask> = emptyList(),
    val isProcessing: Boolean = false,
    val activeTasks: List<ProcessingTask> = emptyList(),
    val pendingConfirmations: List<ProcessingTask> = emptyList(),
    val error: String? = null
)

sealed class MainEvent {
    data class ShowToast(val message: String) : MainEvent()
    data class NavigateToDetail(val taskId: String) : MainEvent()
    data class RequestPermissions(val permissions: List<String>) : MainEvent()
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val detectAudioUseCase: DetectAudioUseCase,
    private val processAudioUseCase: ProcessAudioUseCase,
    private val classifyUseCase: ClassifyUseCase,
    private val taskRepository: TaskRepository
) : ViewModel() {

    var uiState by mutableStateOf(MainUiState())
        private set

    private val _events = MutableSharedFlow<MainEvent>()
    val events: SharedFlow<MainEvent> = _events.asSharedFlow()

    val allTasks = taskRepository.observeAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        observeTasks()
    }

    private fun observeTasks() {
        viewModelScope.launch {
            taskRepository.observeAllTasks().collect { tasks ->
                uiState = uiState.copy(
                    tasks = tasks,
                    isProcessing = tasks.any { it.status.isActive() },
                    activeTasks = tasks.filter { it.status.isActive() },
                    pendingConfirmations = tasks.filter { it.needsConfirmation }
                )
            }
        }
    }

    fun retryTask(taskId: String) {
        viewModelScope.launch {
            processAudioUseCase.retry(taskId)
            _events.emit(MainEvent.ShowToast("正在重试..."))
        }
    }

    fun reclassify(taskId: String, category: Category) {
        viewModelScope.launch {
            classifyUseCase.reclassify(taskId, category)
            _events.emit(MainEvent.ShowToast("已更新分类"))
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
            _events.emit(MainEvent.ShowToast("已删除"))
        }
    }

    fun dismissError() {
        uiState = uiState.copy(error = null)
    }
}
