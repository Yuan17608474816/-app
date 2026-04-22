package com.voicenote.auto.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.voicenote.auto.data.local.db.dao.GeneratedDocDao
import com.voicenote.auto.data.local.db.dao.ProcessingTaskDao
import com.voicenote.auto.data.local.db.dao.TranscriptDao
import com.voicenote.auto.data.local.db.entity.CloudBackupEntity
import com.voicenote.auto.data.local.db.entity.GeneratedDocEntity
import com.voicenote.auto.data.local.db.entity.ProcessingTaskEntity
import com.voicenote.auto.data.local.db.entity.TranscriptEntity

@Database(
    entities = [
        ProcessingTaskEntity::class,
        TranscriptEntity::class,
        GeneratedDocEntity::class,
        CloudBackupEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun processingTaskDao(): ProcessingTaskDao
    abstract fun transcriptDao(): TranscriptDao
    abstract fun generatedDocDao(): GeneratedDocDao

    companion object {
        const val DATABASE_NAME = "voicenote.db"
    }
}
