package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AudioFile
import kotlinx.coroutines.flow.Flow

/**
 * Repository for audio file detection and management.
 *
 * Responsibilities:
 * - Monitor file system for new recordings
 * - Read audio file metadata
 * - Compute file hashes for deduplication
 * - Manage audio file lifecycle
 */
interface AudioRepository {

    /** Observe new audio files in watched directories */
    fun observeNewAudio(): Flow<AudioFile>

    /** Get all detected audio files */
    suspend fun getAllAudio(): AppResult<List<AudioFile>>

    /** Get a single audio file by path */
    suspend fun getAudioByPath(path: String): AppResult<AudioFile>

    /** Compute MD5 hash of an audio file for deduplication */
    suspend fun computeHash(path: String): AppResult<String>

    /** Check if an audio file (by hash) has already been processed */
    suspend fun isAlreadyProcessed(hash: String): Boolean

    /** Delete audio file record */
    suspend fun deleteAudio(path: String): AppResult<Unit>

    /** Get audio file duration in milliseconds */
    suspend fun getDuration(path: String): AppResult<Long>

    /** Add a watch directory */
    suspend fun addWatchDirectory(path: String)

    /** Remove a watch directory */
    suspend fun removeWatchDirectory(path: String)

    /** Get current watch directories */
    fun getWatchDirectories(): Flow<Set<String>>
}
