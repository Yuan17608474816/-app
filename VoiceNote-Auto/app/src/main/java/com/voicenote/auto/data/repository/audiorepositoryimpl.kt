package com.voicenote.auto.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.provider.MediaStore
import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.AudioFile
import com.voicenote.auto.domain.model.AudioFormat
import com.voicenote.auto.domain.repository.AudioRepository
import com.voicenote.auto.domain.repository.TaskRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appConfig: AppConfig,
    private val taskRepository: TaskRepository
) : AudioRepository {

    private val _newAudioFlow = MutableSharedFlow<AudioFile>()
    private val _watchDirs = MutableStateFlow(appConfig.audioWatchDirs)

    override fun observeNewAudio(): Flow<AudioFile> = _newAudioFlow.asSharedFlow()

    override suspend fun getAllAudio(): AppResult<List<AudioFile>> = try {
        withContext(Dispatchers.IO) {
            val audioFiles = mutableListOf<AudioFile>()
            val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.DATE_ADDED
            )

            context.contentResolver.query(uri, projection, null, null, "${MediaStore.Audio.Media.DATE_ADDED} DESC")?.use { cursor ->
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)

                while (cursor.moveToNext()) {
                    val path = cursor.getString(dataColumn)
                    val name = cursor.getString(nameColumn)
                    val size = cursor.getLong(sizeColumn)
                    val ext = path.substringAfterLast('.', "")

                    if (ext.lowercase() in AudioFormat.supportedExtensions) {
                        val duration = getDurationFromMediaStore(path).getOrDefault(0L)
                        audioFiles.add(
                            AudioFile(
                                path = path,
                                name = name,
                                size = size,
                                durationMs = duration,
                                format = AudioFormat.fromExtension(ext)
                            )
                        )
                    }
                }
            }

            VLog.d("AudioRepo") { "Found ${audioFiles.size} audio files" }
            AppResult.Success(audioFiles)
        }
    } catch (e: Exception) {
        VLog.e("AudioRepo") { "Failed to scan audio files: ${e.message}" }
        AppResult.Error(AppError.FileError.ReadFailed("/", e.message ?: "Unknown"))
    }

    override suspend fun getAudioByPath(path: String): AppResult<AudioFile> = try {
        withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists()) {
                AppResult.Error(AppError.FileError.NotFound(path))
            } else {
                val ext = path.substringAfterLast('.', "")
                val duration = getDurationFromMediaStore(path).getOrDefault(0L)
                AppResult.Success(
                    AudioFile(
                        path = path,
                        name = file.name,
                        size = file.length(),
                        durationMs = duration,
                        format = AudioFormat.fromExtension(ext),
                        hash = computeHash(path).let { (it as? AppResult.Success)?.data ?: "" }
                    )
                )
            }
        }
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.ReadFailed(path, e.message ?: "Unknown"))
    }

    override suspend fun computeHash(path: String): AppResult<String> = try {
        withContext(Dispatchers.IO) {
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
        }
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.ReadFailed(path, e.message ?: "Hash failed"))
    }

    override suspend fun isAlreadyProcessed(hash: String): Boolean {
        return when (val result = taskRepository.getTaskByHash(hash)) {
            is AppResult.Success -> result.data != null
            else -> false
        }
    }

    override suspend fun deleteAudio(path: String): AppResult<Unit> = try {
        withContext(Dispatchers.IO) {
            val file = File(path)
            if (file.delete()) AppResult.Success(Unit)
            else AppResult.Error(AppError.FileError.WriteFailed(path, "Delete failed"))
        }
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.WriteFailed(path, e.message ?: "Unknown"))
    }

    override suspend fun getDuration(path: String): AppResult<Long> =
        getDurationFromMediaStore(path)

    override suspend fun addWatchDirectory(path: String) {
        val current = appConfig.audioWatchDirs.toMutableSet()
        current.add(path)
        appConfig.audioWatchDirs = current
        _watchDirs.value = current
        VLog.i("AudioRepo") { "Added watch directory: $path" }
    }

    override suspend fun removeWatchDirectory(path: String) {
        val current = appConfig.audioWatchDirs.toMutableSet()
        current.remove(path)
        appConfig.audioWatchDirs = current
        _watchDirs.value = current
        VLog.i("AudioRepo") { "Removed watch directory: $path" }
    }

    override fun getWatchDirectories(): Flow<Set<String>> = _watchDirs.asStateFlow()

    suspend fun notifyNewAudio(audioFile: AudioFile) {
        _newAudioFlow.emit(audioFile)
    }

    private fun getDurationFromMediaStore(path: String): AppResult<Long> = try {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(path)
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        retriever.release()
        AppResult.Success(duration)
    } catch (e: Exception) {
        AppResult.Success(0L)
    }
}
