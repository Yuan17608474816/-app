package com.voicenote.auto.core.logging

import timber.log.Timber

/**
 * Structured logging helper.
 * Provides consistent log format across the app.
 *
 * Usage:
 *   VLog.d("AudioDetect") { "New file detected: $path" }
 *   VLog.e("STT") { "Transcription failed" } exception=e
 */
object VLog {

    /** Debug log — tagged by module */
    inline fun d(module: String, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).d(lazyMessage())
    }

    /** Info log */
    inline fun i(module: String, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).i(lazyMessage())
    }

    /** Warning log */
    inline fun w(module: String, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).w(lazyMessage())
    }

    /** Warning log with throwable */
    inline fun w(module: String, throwable: Throwable, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).w(throwable, lazyMessage())
    }

    /** Error log */
    inline fun e(module: String, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).e(lazyMessage())
    }

    /** Error log with throwable */
    inline fun e(module: String, throwable: Throwable, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).e(throwable, lazyMessage())
    }

    /** Log method entry (debug only) */
    inline fun enter(module: String, methodName: String) {
        Timber.tag(TAG_PREFIX + module).d("→ $methodName()")
    }

    /** Log method exit (debug only) */
    inline fun exit(module: String, methodName: String) {
        Timber.tag(TAG_PREFIX + module).d("← $methodName()")
    }

    /** Log performance timing */
    inline fun timing(module: String, operation: String, durationMs: Long) {
        Timber.tag(TAG_PREFIX + module + ":Perf").i("$operation took ${durationMs}ms")
    }

    private const val TAG_PREFIX = "VN-"
}
