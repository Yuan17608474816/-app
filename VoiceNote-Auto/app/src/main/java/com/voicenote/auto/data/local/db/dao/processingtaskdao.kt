package com.voicenote.auto.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.voicenote.auto.data.local.db.entity.ProcessingTaskEntity
import com.voicenote.auto.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ProcessingTaskDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: ProcessingTaskEntity)

    @Update
    suspend fun update(task: ProcessingTaskEntity)

    @Delete
    suspend fun delete(task: ProcessingTaskEntity)

    @Query("SELECT * FROM processing_task WHERE id = :taskId")
    suspend fun getById(taskId: String): ProcessingTaskEntity?

    @Query("SELECT * FROM processing_task WHERE audioHash = :hash")
    suspend fun getByHash(hash: String): ProcessingTaskEntity?

    @Query("SELECT * FROM processing_task ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ProcessingTaskEntity>>

    @Query("SELECT * FROM processing_task WHERE status = :status ORDER BY createdAt DESC")
    fun observeByStatus(status: String): Flow<List<ProcessingTaskEntity>>

    @Query("SELECT * FROM processing_task WHERE id = :taskId")
    fun observeById(taskId: String): Flow<ProcessingTaskEntity?>

    @Query("SELECT * FROM processing_task WHERE status NOT IN ('DONE', 'FAILED') ORDER BY createdAt")
    suspend fun getActiveTasks(): List<ProcessingTaskEntity>

    @Query("SELECT * FROM processing_task WHERE status = 'FAILED' AND retryCount < maxRetries")
    suspend fun getRetryableTasks(): List<ProcessingTaskEntity>

    @Query("DELETE FROM processing_task WHERE id = :taskId")
    suspend fun deleteById(taskId: String)

    @Query("SELECT status, COUNT(*) as count FROM processing_task GROUP BY status")
    suspend fun countByStatus(): List<StatusCount>

    data class StatusCount(val status: String, val count: Int)
}
