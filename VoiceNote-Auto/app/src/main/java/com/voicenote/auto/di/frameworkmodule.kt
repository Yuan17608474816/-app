package com.voicenote.auto.di

import com.voicenote.auto.framework.stt.SttEngine
import com.voicenote.auto.framework.stt.SttEngineRegistry
import com.voicenote.auto.framework.stt.WhisperEngine
import com.voicenote.auto.framework.stt.XfyunEngine
import com.voicenote.auto.framework.stt.TongyiEngine
import com.voicenote.auto.framework.docgen.DocumentGenerator
import com.voicenote.auto.framework.docgen.DocGeneratorRegistry
import com.voicenote.auto.framework.docgen.WordGenerator
import com.voicenote.auto.framework.docgen.XmindGenerator
import com.voicenote.auto.framework.docgen.AnkiGenerator
import com.voicenote.auto.framework.docgen.TodoGenerator
import com.voicenote.auto.framework.docgen.InsightSummaryGenerator
import com.voicenote.auto.framework.docgen.ActionItemsGenerator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FrameworkModule {

    @Provides
    @Singleton
    fun provideSttEngineRegistry(
        engines: Set<@JvmSuppressWildcards SttEngine>
    ): SttEngineRegistry {
        val registry = SttEngineRegistry()
        engines.forEach { registry.register(it) }
        return registry
    }

    @Provides
    @Singleton
    fun provideDocGeneratorRegistry(
        generators: Set<@JvmSuppressWildcards DocumentGenerator>
    ): DocGeneratorRegistry {
        val registry = DocGeneratorRegistry()
        generators.forEach { registry.register(it) }
        return registry
    }
}

@Module
@InstallIn(SingletonComponent::class)
object SttEngineModule {

    @Provides
    @IntoSet
    @Singleton
    fun provideWhisperEngine(impl: WhisperEngine): SttEngine = impl

    @Provides
    @IntoSet
    @Singleton
    fun provideXfyunEngine(impl: XfyunEngine): SttEngine = impl

    @Provides
    @IntoSet
    @Singleton
    fun provideTongyiEngine(impl: TongyiEngine): SttEngine = impl
}

@Module
@InstallIn(SingletonComponent::class)
object DocGeneratorModule {

    @Provides
    @IntoSet
    @Singleton
    fun provideWordGenerator(impl: WordGenerator): DocumentGenerator = impl

    @Provides
    @IntoSet
    @Singleton
    fun provideXmindGenerator(impl: XmindGenerator): DocumentGenerator = impl

    @Provides
    @IntoSet
    @Singleton
    fun provideAnkiGenerator(impl: AnkiGenerator): DocumentGenerator = impl

    @Provides
    @IntoSet
    @Singleton
    fun provideTodoGenerator(impl: TodoGenerator): DocumentGenerator = impl

    @Provides
    @IntoSet
    @Singleton
    fun provideInsightSummaryGenerator(impl: InsightSummaryGenerator): DocumentGenerator = impl

    @Provides
    @IntoSet
    @Singleton
    fun provideActionItemsGenerator(impl: ActionItemsGenerator): DocumentGenerator = impl
}
