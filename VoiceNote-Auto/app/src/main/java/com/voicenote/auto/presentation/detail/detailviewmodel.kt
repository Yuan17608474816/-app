package com.voicenote.auto.presentation.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.TaskRepository
import com.voicenote.auto.domain.usecase.ClassifyUseCase
import com.voicenote.auto.domain.usecase.ProcessAudioUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailUiState(
    val task: ProcessingTask? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

sealed class DetailEvent {
    data class ShowToast(val message: String) : DetailEvent()
    data object NavigateBack : DetailEvent()
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val processAudioUseCase: ProcessAudioUseCase,
    private val classifyUseCase: ClassifyUseCase
) : ViewModel() {

    var uiState by mutableStateOf(DetailUiState())
        private set

    private val _events = MutableSharedFlow<DetailEvent>()
    val events: SharedFlow<DetailEvent> = _events.asSharedFlow()

    fun loadTask(taskId: String) {
        viewModelScope.launch {
            when (val result = taskRepository.getTask(taskId)) {
                is AppResult.Success -> {
                    uiState = uiState.copy(task = result.data, isLoading = false)
                }
                is AppResult.Error -> {
                    uiState = uiState.copy(error = result.error.userMessage(), isLoading = false)
                }
                is AppResult.Loading -> {}
            }
        }
    }

    fun retryTask() {
        val taskId = uiState.task?.id ?: return
        viewModelScope.launch {
            processAudioUseCase.retry(taskId)
            _events.emit(DetailEvent.ShowToast("正在重试..."))
            loadTask(taskId)
        }
    }

    fun reclassify(category: Category) {
        val taskId = uiState.task?.id ?: return
        viewModelScope.launch {
            classifyUseCase.reclassify(taskId, category)
            _events.emit(DetailEvent.ShowToast("分类已更新"))
            loadTask(taskId)
        }
    }

    fun deleteTask() {
        val taskId = uiState.task?.id ?: return
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
            _events.emit(DetailEvent.NavigateBack)
        }
    }
}
