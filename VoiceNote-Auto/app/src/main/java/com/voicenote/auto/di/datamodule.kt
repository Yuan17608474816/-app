package com.voicenote.auto.di

import com.voicenote.auto.data.repository.AudioRepositoryImpl
import com.voicenote.auto.data.repository.SttRepositoryImpl
import com.voicenote.auto.data.repository.ClassificationRepositoryImpl
import com.voicenote.auto.data.repository.DocumentRepositoryImpl
import com.voicenote.auto.data.repository.CloudRepositoryImpl
import com.voicenote.auto.data.repository.TaskRepositoryImpl
import com.voicenote.auto.domain.repository.AudioRepository
import com.voicenote.auto.domain.repository.SttRepository
import com.voicenote.auto.domain.repository.ClassificationRepository
import com.voicenote.auto.domain.repository.DocumentRepository
import com.voicenote.auto.domain.repository.CloudRepository
import com.voicenote.auto.domain.repository.TaskRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindAudioRepository(impl: AudioRepositoryImpl): AudioRepository

    @Binds
    @Singleton
    abstract fun bindSttRepository(impl: SttRepositoryImpl): SttRepository

    @Binds
    @Singleton
    abstract fun bindClassificationRepository(impl: ClassificationRepositoryImpl): ClassificationRepository

    @Binds
    @Singleton
    abstract fun bindDocumentRepository(impl: DocumentRepositoryImpl): DocumentRepository

    @Binds
    @Singleton
    abstract fun bindCloudRepository(impl: CloudRepositoryImpl): CloudRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository
}
