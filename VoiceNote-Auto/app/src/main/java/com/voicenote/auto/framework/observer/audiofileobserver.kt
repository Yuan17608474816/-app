package com.voicenote.auto.framework.observer

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AudioFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Audio file observer using MediaStore ContentObserver.
 *
 * Monitors the system media store for new audio files.
 * More reliable than FileObserver for broad directory monitoring.
 *
 * Also supports watching specific directories via [watchDirectory].
 */
@Singleton
class AudioFileObserver @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val handler = Handler(Looper.getMainLooper())
    private var contentObserver: ContentObserver? = null
    private val listeners = mutableListOf<(String) -> Unit>()

    /** Start observing media store for new audio files */
    fun startObserving() {
        if (contentObserver != null) {
            VLog.w("Observer") { "Already observing" }
            return
        }

        contentObserver = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                uri?.let { detectedUri ->
                    val path = resolvePath(detectedUri)
                    if (path != null && isSupportedAudio(path)) {
                        VLog.d("Observer") { "New audio detected: $path" }
                        listeners.forEach { it(path) }
                    }
                }
            }
        }

        context.contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            true,
            contentObserver!!
        )

        VLog.i("Observer") { "Started observing media store" }
    }

    /** Stop observing */
    fun stopObserving() {
        contentObserver?.let {
            context.contentResolver.unregisterContentObserver(it)
            VLog.i("Observer") { "Stopped observing" }
        }
        contentObserver = null
    }

    /** Add listener for new audio file detection */
    fun addOnAudioDetectedListener(listener: (String) -> Unit) {
        listeners.add(listener)
    }

    /** Remove listener */
    fun removeOnAudioDetectedListener(listener: (String) -> Unit) {
        listeners.remove(listener)
    }

    private fun resolvePath(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(0)
                    } else null
                }
        } catch (e: Exception) {
            VLog.e("Observer") { "Failed to resolve URI: $uri" }
            null
        }
    }

    private fun isSupportedAudio(path: String): Boolean {
        val ext = path.substringAfterLast('.', "").lowercase()
        return ext in AudioFormat.supportedExtensions
    }
}
