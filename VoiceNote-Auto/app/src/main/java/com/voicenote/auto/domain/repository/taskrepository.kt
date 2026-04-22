package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

/**
 * Repository for processing task persistence and state management.
 *
 * Single source of truth for task state machine.
 * All task state transitions go through this repository.
 */
interface TaskRepository {

    /** Observe all tasks */
    fun observeAllTasks(): Flow<List<ProcessingTask>>

    /** Observe tasks by status */
    fun observeByStatus(status: TaskStatus): Flow<List<ProcessingTask>>

    /** Observe a single task by ID */
    fun observeTask(taskId: String): Flow<ProcessingTask?>

    /** Get task by ID */
    suspend fun getTask(taskId: String): AppResult<ProcessingTask>

    /** Get task by audio hash (for dedup check) */
    suspend fun getTaskByHash(hash: String): AppResult<ProcessingTask?>

    /** Create a new task */
    suspend fun createTask(task: ProcessingTask): AppResult<ProcessingTask>

    /** Update task (enforces valid state transitions) */
    suspend fun updateTask(task: ProcessingTask): AppResult<ProcessingTask>

    /** Transition task to next status */
    suspend fun transitionStatus(taskId: String, newStatus: TaskStatus, error: String? = null): AppResult<ProcessingTask>

    /** Mark task as failed */
    suspend fun markFailed(taskId: String, error: String): AppResult<ProcessingTask>

    /** Retry a failed task */
    suspend fun retryTask(taskId: String): AppResult<ProcessingTask>

    /** Delete a task and its associated files */
    suspend fun deleteTask(taskId: String): AppResult<Unit>

    /** Get active (non-terminal) tasks — for recovery after restart */
    suspend fun getActiveTasks(): AppResult<List<ProcessingTask>>

    /** Get failed tasks that can be retried */
    suspend fun getRetryableTasks(): AppResult<List<ProcessingTask>>

    /** Count tasks by status */
    suspend fun countByStatus(): Map<TaskStatus, Int>
}
