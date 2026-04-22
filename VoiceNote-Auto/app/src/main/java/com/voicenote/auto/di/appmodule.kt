package com.voicenote.auto.di

import android.content.Context
import androidx.room.Room
import com.voicenote.auto.data.local.db.AppDatabase
import com.voicenote.auto.data.local.db.dao.GeneratedDocDao
import com.voicenote.auto.data.local.db.dao.ProcessingTaskDao
import com.voicenote.auto.data.local.db.dao.TranscriptDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideProcessingTaskDao(db: AppDatabase): ProcessingTaskDao =
        db.processingTaskDao()

    @Provides
    fun provideTranscriptDao(db: AppDatabase): TranscriptDao =
        db.transcriptDao()

    @Provides
    fun provideGeneratedDocDao(db: AppDatabase): GeneratedDocDao =
        db.generatedDocDao()
}
