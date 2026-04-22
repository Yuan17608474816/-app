package com.voicenote.auto.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.voicenote.auto.data.local.db.entity.GeneratedDocEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GeneratedDocDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: GeneratedDocEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(docs: List<GeneratedDocEntity>)

    @Delete
    suspend fun delete(doc: GeneratedDocEntity)

    @Query("SELECT * FROM generated_doc WHERE taskId = :taskId")
    suspend fun getByTaskId(taskId: String): List<GeneratedDocEntity>

    @Query("SELECT * FROM generated_doc WHERE taskId = :taskId")
    fun observeByTaskId(taskId: String): Flow<List<GeneratedDocEntity>>

    @Query("DELETE FROM generated_doc WHERE id = :docId")
    suspend fun deleteById(docId: String)

    @Query("DELETE FROM generated_doc WHERE taskId = :taskId")
    suspend fun deleteByTaskId(taskId: String)
}
