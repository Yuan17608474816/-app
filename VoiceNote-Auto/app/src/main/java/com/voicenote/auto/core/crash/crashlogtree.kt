package com.voicenote.auto.core.crash

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Crash log persistence tree.
 *
 * Writes ERROR level logs (with stack traces) to local files.
 * Logs are stored in app-private storage, auto-rotated (keep last 10).
 * Users can submit these logs for bug reports.
 *
 * File location: /data/data/com.voicenote.auto/files/crash_logs/
 */
class CrashLogTree(private val context: Context) : Timber.Tree() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)

    override fun isLoggable(tag: String?, priority: Int): Boolean {
        return priority >= android.util.Log.ERROR
    }

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        scope.launch {
            writeCrashLog(priority, tag, message, t)
        }
    }

    private fun writeCrashLog(priority: Int, tag: String?, message: String, t: Throwable?) {
        val crashDir = File(context.filesDir, CRASH_DIR).also { it.mkdirs() }
        val timestamp = dateFormat.format(Date())
        val logFile = File(crashDir, "crash_${timestamp}.log")

        FileWriter(logFile, true).use { writer ->
            PrintWriter(writer).use { pw ->
                pw.println("========== CRASH LOG ==========")
                pw.println("Time: ${Date()}")
                pw.println("Priority: ${logLevelString(priority)}")
                pw.println("Tag: $tag")
                pw.println("Message: $message")
                if (t != null) {
                    pw.println("Exception:")
                    t.printStackTrace(pw)
                }
                pw.println("================================")
                pw.println()
            }
        }

        // Rotate: keep last MAX_LOG_FILES
        rotateLogs(crashDir)
    }

    private fun rotateLogs(crashDir: File) {
        val logs = crashDir.listFiles()
            ?.filter { it.name.startsWith("crash_") && it.name.endsWith(".log") }
            ?.sortedByDescending { it.name }
            ?: return

        if (logs.size > MAX_LOG_FILES) {
            logs.drop(MAX_LOG_FILES).forEach { oldFile ->
                if (!oldFile.delete()) {
                    Timber.w("Failed to delete old crash log: ${oldFile.name}")
                }
            }
        }
    }

    private fun logLevelString(priority: Int): String = when (priority) {
        android.util.Log.ERROR -> "ERROR"
        android.util.Log.ASSERT -> "ASSERT"
        else -> "UNKNOWN($priority)"
    }

    companion object {
        private const val CRASH_DIR = "crash_logs"
        private const val MAX_LOG_FILES = 10

        /** Get all crash log files for bug report submission */
        fun getCrashLogs(context: Context): List<File> {
            val crashDir = File(context.filesDir, CRASH_DIR)
            if (!crashDir.exists()) return emptyList()
            return crashDir.listFiles()
                ?.filter { it.name.startsWith("crash_") && it.name.endsWith(".log") }
                ?.sortedByDescending { it.name }
                ?: emptyList()
        }

        /** Clear all crash logs */
        fun clearCrashLogs(context: Context) {
            val crashDir = File(context.filesDir, CRASH_DIR)
            crashDir.listFiles()?.forEach { it.delete() }
        }
    }
}
