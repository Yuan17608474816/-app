package com.voicenote.auto.data.repository

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.data.local.db.dao.ProcessingTaskDao
import com.voicenote.auto.data.local.db.entity.toDomain
import com.voicenote.auto.data.local.db.entity.toEntity
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: ProcessingTaskDao
) : TaskRepository {

    override fun observeAllTasks(): Flow<List<ProcessingTask>> =
        taskDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByStatus(status: TaskStatus): Flow<List<ProcessingTask>> =
        taskDao.observeByStatus(status.name).map { list -> list.map { it.toDomain() } }

    override fun observeTask(taskId: String): Flow<ProcessingTask?> =
        taskDao.observeById(taskId).map { it?.toDomain() }

    override suspend fun getTask(taskId: String): AppResult<ProcessingTask> = try {
        val entity = taskDao.getById(taskId)
        if (entity != null) AppResult.Success(entity.toDomain())
        else AppResult.Error(AppError.FileError.NotFound("Task: $taskId"))
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "DB error", e))
    }

    override suspend fun getTaskByHash(hash: String): AppResult<ProcessingTask?> = try {
        val entity = taskDao.getByHash(hash)
        AppResult.Success(entity?.toDomain())
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "DB error", e))
    }

    override suspend fun createTask(task: ProcessingTask): AppResult<ProcessingTask> = try {
        taskDao.insert(task.toEntity())
        VLog.i("TaskRepo") { "Task created: ${task.id}" }
        AppResult.Success(task)
    } catch (e: Exception) {
        VLog.e("TaskRepo") { "Failed to create task: ${e.message}" }
        AppResult.Error(AppError.UnknownError(e.message ?: "Insert failed", e))
    }

    override suspend fun updateTask(task: ProcessingTask): AppResult<ProcessingTask> = try {
        taskDao.update(task.toEntity())
        AppResult.Success(task)
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Update failed", e))
    }

    override suspend fun transitionStatus(
        taskId: String,
        newStatus: TaskStatus,
        error: String?
    ): AppResult<ProcessingTask> = try {
        val entity = taskDao.getById(taskId) ?: return AppResult.Error(
            AppError.FileError.NotFound("Task: $taskId")
        )
        val updated = entity.copy(
            status = newStatus.name,
            updatedAt = System.currentTimeMillis(),
            errorMsg = error
        )
        taskDao.update(updated)
        VLog.d("TaskRepo") { "Task $taskId: ${entity.status} → ${newStatus.name}" }
        AppResult.Success(updated.toDomain())
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Transition failed", e))
    }

    override suspend fun markFailed(taskId: String, error: String): AppResult<ProcessingTask> =
        transitionStatus(taskId, TaskStatus.FAILED, error)

    override suspend fun retryTask(taskId: String): AppResult<ProcessingTask> = try {
        val entity = taskDao.getById(taskId) ?: return AppResult.Error(
            AppError.FileError.NotFound("Task: $taskId")
        )
        val domain = entity.toDomain()
        val retry = domain.forRetry() ?: return AppResult.Error(
            AppError.UnknownError("Task cannot be retried (max retries reached)")
        )
        taskDao.update(retry.toEntity())
        VLog.i("TaskRepo") { "Task $taskId: retry #${retry.retryCount}" }
        AppResult.Success(retry)
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Retry failed", e))
    }

    override suspend fun deleteTask(taskId: String): AppResult<Unit> = try {
        taskDao.deleteById(taskId)
        VLog.i("TaskRepo") { "Task deleted: $taskId" }
        AppResult.Success(Unit)
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Delete failed", e))
    }

    override suspend fun getActiveTasks(): AppResult<List<ProcessingTask>> = try {
        AppResult.Success(taskDao.getActiveTasks().map { it.toDomain() })
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Query failed", e))
    }

    override suspend fun getRetryableTasks(): AppResult<List<ProcessingTask>> = try {
        AppResult.Success(taskDao.getRetryableTasks().map { it.toDomain() })
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Query failed", e))
    }

    override suspend fun countByStatus(): Map<TaskStatus, Int> = try {
        taskDao.countByStatus().associate { TaskStatus.valueOf(it.status) to it.count }
    } catch (e: Exception) {
        emptyMap()
    }
}
