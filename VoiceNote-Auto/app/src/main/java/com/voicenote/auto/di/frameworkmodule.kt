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

    // ===== STT Engines =====

    @Provides
    @Singleton
    fun provideSttEngineRegistry(
        // All SttEngine implementations are collected via @IntoSet
        engines: Set<@JvmSuppressWildcards SttEngine>
    ): SttEngineRegistry {
        val registry = SttEngineRegistry()
        engines.forEach { registry.register(it) }
        return registry
    }

    // ===== Document Generators =====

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

/**
 * Separate module for STT engine bindings.
 * Each engine is provided as a Set element for registry consumption.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class SttEngineModule {

    companion object {
        // Placeholder — each engine will have its own @Provides @IntoSet method
        // Example:
        // @Provides @IntoSet @Singleton
        // fun provideWhisperEngine(impl: WhisperEngine): SttEngine = impl
    }
}

/**
 * Separate module for document generator bindings.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DocGeneratorModule {

    companion object {
        // Placeholder — each generator will have its own @Provides @IntoSet method
        // Example:
        // @Provides @IntoSet @Singleton
        // fun provideWordGenerator(impl: WordGenerator): DocumentGenerator = impl
    }
}
