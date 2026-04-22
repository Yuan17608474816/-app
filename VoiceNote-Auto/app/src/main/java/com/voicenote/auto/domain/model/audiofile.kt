package com.voicenote.auto.domain.model

/**
 * Recording file representation.
 */
data class AudioFile(
    val path: String,
    val name: String,
    val size: Long,
    val durationMs: Long,
    val format: AudioFormat,
    val addedAt: Long = System.currentTimeMillis(),
    val hash: String = ""
) {
    val sizeFormatted: String get() = size.formatFileSize()
    val durationFormatted: String get() = (durationMs / 1000).formatDuration()
}

enum class AudioFormat(val extension: String, val mimeType: String) {
    MP3("mp3", "audio/mpeg"),
    WAV("wav", "audio/wav"),
    M4A("m4a", "audio/mp4"),
    AAC("aac", "audio/aac"),
    OGG("ogg", "audio/ogg"),
    FLAC("flac", "audio/flac"),
    AMR("amr", "audio/amr"),
    UNKNOWN("", "application/octet-stream");

    companion object {
        fun fromExtension(ext: String): AudioFormat =
            entries.find { it.extension.equals(ext, ignoreCase = true) } ?: UNKNOWN

        val supportedExtensions: Set<String> = entries
            .filter { it != UNKNOWN }
            .map { it.extension }
            .toSet()
    }
}

private fun Long.formatFileSize(): String = when {
    this < 1024 -> "$this B"
    this < 1024 * 1024 -> "%.1f KB".format(this / 1024.0)
    this < 1024 * 1024 * 1024 -> "%.1f MB".format(this / (1024.0 * 1024.0))
    else -> "%.1f GB".format(this / (1024.0 * 1024.0 * 1024.0))
}

private fun Long.formatDuration(): String {
    val hours = this / 3600
    val minutes = (this % 3600) / 60
    val seconds = this % 60
    return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}
