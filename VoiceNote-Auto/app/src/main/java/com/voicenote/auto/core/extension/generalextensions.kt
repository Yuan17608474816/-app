package com.voicenote.auto.core.extension

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * General-purpose extension functions.
 */

// ===== String =====

/** Compute MD5 hash of a string */
fun String.md5(): String {
    val digest = MessageDigest.getInstance("MD5")
    val bytes = digest.digest(this.toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}

/** Sanitize string for file/folder name (remove illegal characters) */
fun String.sanitizeFileName(): String {
    return replace(Regex("[/\\\\:*?\"<>|]"), "_")
        .trim()
        .takeIf { it.isNotEmpty() } ?: "unnamed"
}

/** Truncate string to max length with ellipsis */
fun String.truncate(maxLength: Int, ellipsis: String = "..."): String {
    return if (length <= maxLength) this
    else take(maxLength - ellipsis.length) + ellipsis
}

// ===== File =====

/** Format file size as human-readable string */
fun Long.formatFileSize(): String = when {
    this < 1024 -> "$this B"
    this < 1024 * 1024 -> "%.1f KB".format(this / 1024.0)
    this < 1024 * 1024 * 1024 -> "%.1f MB".format(this / (1024.0 * 1024.0))
    else -> "%.1f GB".format(this / (1024.0 * 1024.0 * 1024.0))
}

// ===== Date =====

/** Format date as ISO date string (YYYY-MM-DD) */
fun Date.toIsoDateString(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(this)
}

/** Format date as datetime string (YYYY-MM-DD_HH-mm-ss) */
fun Date.toIsoDateTimeString(): String {
    return SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(this)
}

/** Current timestamp in ISO date format */
fun currentIsoDate(): String = Date().toIsoDateString()

// ===== Duration =====

/** Format duration in seconds to MM:SS or HH:MM:SS */
fun Long.formatDuration(): String {
    val hours = this / 3600
    val minutes = (this % 3600) / 60
    val seconds = this % 60
    return if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
