package com.voicenote.auto

import android.app.Application
import com.voicenote.auto.core.crash.CrashLogTree
import com.voicenote.auto.core.logging.ReleaseLogTree
import com.voicenote.auto.core.logging.VoicenoteDebugTree
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

/**
 * Application entry point.
 *
 * Responsibilities:
 * - Initialize logging (Timber)
 * - Initialize crash reporting
 * - Hilt DI entry point
 */
@HiltAndroidApp
class VoiceNoteApp : Application() {

    override fun onCreate() {
        super.onCreate()
        initLogging()
        initCrashReporting()
        Timber.i("VoiceNote-Auto v${BuildConfig.VERSION_NAME} started")
    }

    private fun initLogging() {
        if (BuildConfig.DEBUG) {
            Timber.plant(VoicenoteDebugTree())
        } else {
            Timber.plant(ReleaseLogTree())
        }
    }

    private fun initCrashReporting() {
        if (BuildConfig.ENABLE_CRASH_LOG) {
            Timber.plant(CrashLogTree(this))
        }
    }
}
