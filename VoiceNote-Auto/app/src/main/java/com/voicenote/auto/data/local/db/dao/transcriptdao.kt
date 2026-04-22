package com.voicenote.auto.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.voicenote.auto.data.local.db.entity.TranscriptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transcript: TranscriptEntity)

    @Query("SELECT * FROM transcript WHERE taskId = :taskId")
    suspend fun getByTaskId(taskId: String): TranscriptEntity?

    @Query("SELECT * FROM transcript WHERE taskId = :taskId")
    fun observeByTaskId(taskId: String): Flow<TranscriptEntity?>

    @Query("DELETE FROM transcript WHERE taskId = :taskId")
    suspend fun deleteByTaskId(taskId: String)
}
