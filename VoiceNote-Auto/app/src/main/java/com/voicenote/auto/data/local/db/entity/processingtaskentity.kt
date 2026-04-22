package com.voicenote.auto.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus

@Entity(
    tableName = "processing_task",
    indices = [
        Index(value = ["audioHash"], unique = true),
        Index(value = ["status"]),
        Index(value = ["createdAt"])
    ]
)
data class ProcessingTaskEntity(
    @PrimaryKey val id: String,
    val audioPath: String,
    val audioHash: String,
    val status: String,
    val category: String? = null,
    val confidence: Float = 0f,
    val coreTopic: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val errorMsg: String? = null,
    val retryCount: Int = 0,
    val maxRetries: Int = 3
)

fun ProcessingTaskEntity.toDomain(): ProcessingTask = ProcessingTask(
    id = id,
    audioPath = audioPath,
    audioHash = audioHash,
    status = TaskStatus.valueOf(status),
    category = category?.let { Category.fromName(it) },
    confidence = confidence,
    coreTopic = coreTopic,
    createdAt = createdAt,
    updatedAt = updatedAt,
    errorMsg = errorMsg,
    retryCount = retryCount,
    maxRetries = maxRetries
)

fun ProcessingTask.toEntity(): ProcessingTaskEntity = ProcessingTaskEntity(
    id = id,
    audioPath = audioPath,
    audioHash = audioHash,
    status = status.name,
    category = category?.name,
    confidence = confidence,
    coreTopic = coreTopic,
    createdAt = createdAt,
    updatedAt = updatedAt,
    errorMsg = errorMsg,
    retryCount = retryCount,
    maxRetries = maxRetries
)
