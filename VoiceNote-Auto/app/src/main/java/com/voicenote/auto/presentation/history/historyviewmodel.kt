package com.voicenote.auto.presentation.history

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryUiState(
    val allTasks: List<ProcessingTask> = emptyList(),
    val filteredTasks: List<ProcessingTask> = emptyList(),
    val selectedFilter: TaskStatusFilter = TaskStatusFilter.ALL,
    val selectedCategory: CategoryFilter = CategoryFilter.ALL
)

enum class TaskStatusFilter(val label: String) {
    ALL("全部"), DONE("已完成"), FAILED("失败"), ACTIVE("处理中")
}

enum class CategoryFilter(val label: String) {
    ALL("全部"), MEETING("会议"), STUDY("学习"), INTERVIEW("采访"), INSPIRATION("灵感"), OTHER("其他")
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val taskRepository: TaskRepository
) : ViewModel() {

    var uiState by mutableStateOf(HistoryUiState())
        private set

    init {
        observeTasks()
    }

    private fun observeTasks() {
        viewModelScope.launch {
            taskRepository.observeAllTasks().collect { tasks ->
                uiState = uiState.copy(
                    allTasks = tasks,
                    filteredTasks = applyFilters(tasks, uiState.selectedFilter, uiState.selectedCategory)
                )
            }
        }
    }

    fun setFilter(filter: TaskStatusFilter) {
        uiState = uiState.copy(
            selectedFilter = filter,
            filteredTasks = applyFilters(uiState.allTasks, filter, uiState.selectedCategory)
        )
    }

    fun setCategoryFilter(filter: CategoryFilter) {
        uiState = uiState.copy(
            selectedCategory = filter,
            filteredTasks = applyFilters(uiState.allTasks, uiState.selectedFilter, filter)
        )
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
        }
    }

    private fun applyFilters(
        tasks: List<ProcessingTask>,
        statusFilter: TaskStatusFilter,
        categoryFilter: CategoryFilter
    ): List<ProcessingTask> {
        var result = tasks
        result = when (statusFilter) {
            TaskStatusFilter.ALL -> result
            TaskStatusFilter.DONE -> result.filter { it.status == TaskStatus.DONE }
            TaskStatusFilter.FAILED -> result.filter { it.status == TaskStatus.FAILED }
            TaskStatusFilter.ACTIVE -> result.filter { it.status.isActive() }
        }
        result = when (categoryFilter) {
            CategoryFilter.ALL -> result
            CategoryFilter.MEETING -> result.filter { it.category == Category.MEETING }
            CategoryFilter.STUDY -> result.filter { it.category == Category.STUDY }
            CategoryFilter.INTERVIEW -> result.filter { it.category == Category.INTERVIEW }
            CategoryFilter.INSPIRATION -> result.filter { it.category == Category.INSPIRATION }
            CategoryFilter.OTHER -> result.filter { it.category == Category.OTHER }
        }
        return result.sortedByDescending { it.updatedAt }
    }
}
