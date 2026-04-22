package com.voicenote.auto.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cloud_backup",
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
data class CloudBackupEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val provider: String,
    val remotePath: String,
    val status: String,       // PENDING / UPLOADING / DONE / FAILED
    val uploadedAt: Long? = null,
    val errorMsg: String? = null
)
