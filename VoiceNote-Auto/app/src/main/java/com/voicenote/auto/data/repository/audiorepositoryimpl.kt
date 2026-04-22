package com.voicenote.auto.data.repository

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.AudioFile
import com.voicenote.auto.domain.model.AudioFormat
import com.voicenote.auto.domain.repository.AudioRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioRepositoryImpl @Inject constructor() : AudioRepository {

    private val _newAudioFlow = MutableSharedFlow<AudioFile>()

    override fun observeNewAudio(): Flow<AudioFile> = _newAudioFlow.asSharedFlow()

    override suspend fun getAllAudio(): AppResult<List<AudioFile>> = try {
        // TODO: Scan watched directories for audio files
        AppResult.Success(emptyList())
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.ReadFailed("/", e.message ?: "Unknown"))
    }

    override suspend fun getAudioByPath(path: String): AppResult<AudioFile> = try {
        val file = File(path)
        if (!file.exists()) {
            AppResult.Error(AppError.FileError.NotFound(path))
        } else {
            val ext = path.substringAfterLast('.', "")
            AppResult.Success(
                AudioFile(
                    path = path,
                    name = file.name,
                    size = file.length(),
                    durationMs = 0,  // TODO: use MediaMetadataRetriever
                    format = AudioFormat.fromExtension(ext),
                    hash = computeHash(path).let { (it as? AppResult.Success)?.data ?: "" }
                )
            )
        }
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.ReadFailed(path, e.message ?: "Unknown"))
    }

    override suspend fun computeHash(path: String): AppResult<String> = try {
        val file = File(path)
        val digest = MessageDigest.getInstance("MD5")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        AppResult.Success(hash)
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.ReadFailed(path, e.message ?: "Hash failed"))
    }

    override suspend fun isAlreadyProcessed(hash: String): Boolean {
        // TODO: Check task repository for existing hash
        return false
    }

    override suspend fun deleteAudio(path: String): AppResult<Unit> = try {
        val file = File(path)
        if (file.delete()) AppResult.Success(Unit)
        else AppResult.Error(AppError.FileError.WriteFailed(path, "Delete failed"))
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.WriteFailed(path, e.message ?: "Unknown"))
    }

    override suspend fun getDuration(path: String): AppResult<Long> = try {
        // TODO: Use MediaMetadataRetriever to get duration
        AppResult.Success(0L)
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.ReadFailed(path, e.message ?: "Unknown"))
    }

    override suspend fun addWatchDirectory(path: String) {
        // TODO: Persist to AppConfig
    }

    override suspend fun removeWatchDirectory(path: String) {
        // TODO: Remove from AppConfig
    }

    override fun getWatchDirectories(): Flow<Set<String>> {
        // TODO: Read from AppConfig
        return kotlinx.coroutines.flow.flowOf(emptySet())
    }

    /** Internal: notify observers of a new audio file */
    suspend fun notifyNewAudio(audioFile: AudioFile) {
        _newAudioFlow.emit(audioFile)
    }
}
