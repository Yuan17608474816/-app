package com.voicenote.auto.core.logging

import timber.log.Timber

/**
 * Debug tree with rich formatting.
 * Tag format: [CLASS_NAME] — easier to filter in Logcat.
 */
class VoicenoteDebugTree : Timber.DebugTree() {

    override fun createStackElementTag(element: StackTraceElement): String {
        val tag = super.createStackElementTag(element) ?: return DEFAULT_TAG
        return "[$tag]"
    }

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        val threadName = Thread.currentThread().name
        val formattedMessage = "[$threadName] $message"
        super.log(priority, tag, formattedMessage, t)
    }

    companion object {
        private const val DEFAULT_TAG = "VoiceNote"
    }
}
