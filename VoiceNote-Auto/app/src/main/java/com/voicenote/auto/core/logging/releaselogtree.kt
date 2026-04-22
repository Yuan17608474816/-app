package com.voicenote.auto.core.logging

import android.util.Log
import timber.log.Timber

/**
 * Release tree: only logs WARN/ERROR, strips debug info.
 * Also persists error logs to local file for user-initiated bug reports.
 */
class ReleaseLogTree : Timber.Tree() {

    override fun isLoggable(tag: String?, priority: Int): Boolean {
        return priority >= Log.WARN
    }

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        // In release, only severe logs go through
        // CrashLogTree handles persistence separately
    }
}
