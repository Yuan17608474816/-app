package com.voicenote.auto.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.model.GeneratedDoc

@Entity(
    tableName = "generated_doc",
    foreignKeys = [
        ForeignKey(
            entity = ProcessingTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class GeneratedDocEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val docType: String,
    val filePath: String,
    val fileSize: Long = 0,
    val createdAt: Long
)

fun GeneratedDocEntity.toDomain(): GeneratedDoc = GeneratedDoc(
    id = id,
    taskId = taskId,
    docType = DocFormat.valueOf(docType),
    filePath = filePath,
    fileSize = fileSize,
    createdAt = createdAt
)

fun GeneratedDoc.toEntity(): GeneratedDocEntity = GeneratedDocEntity(
    id = id,
    taskId = taskId,
    docType = docType.name,
    filePath = filePath,
    fileSize = fileSize,
    createdAt = createdAt
)
