package com.voicenote.auto.core.config

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.SttEngineType
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralized app configuration manager.
 *
 * Two storage layers:
 * - [appPrefs]: General settings (unencrypted)
 * - [securePrefs]: Sensitive data like API keys (encrypted)
 *
 * All reads/writes go through this class — no direct SharedPreferences access elsewhere.
 */
@Singleton
class AppConfig @Inject constructor(
    @ApplicationContext context: Context
) {
    private val appPrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val securePrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    // ===== STT Engine =====

    var sttEngine: SttEngineType
        get() = SttEngineType.fromString(
            appPrefs.getString(KEY_STT_ENGINE, SttEngineType.AUTO.value) ?: SttEngineType.AUTO.value
        )
        set(value) = appPrefs.edit().putString(KEY_STT_ENGINE, value.value).apply()

    var xfyunAppId: String
        get() = securePrefs.getString(KEY_XFYUN_APP_ID, "") ?: ""
        set(value) = securePrefs.edit().putString(KEY_XFYUN_APP_ID, value).apply()

    var xfyunApiKey: String
        get() = securePrefs.getString(KEY_XFYUN_API_KEY, "") ?: ""
        set(value) = securePrefs.edit().putString(KEY_XFYUN_API_KEY, value).apply()

    var tongyiToken: String
        get() = securePrefs.getString(KEY_TONGYI_TOKEN, "") ?: ""
        set(value) = securePrefs.edit().putString(KEY_TONGYI_TOKEN, value).apply()

    var llmApiKey: String
        get() = securePrefs.getString(KEY_LLM_API_KEY, "") ?: ""
        set(value) = securePrefs.edit().putString(KEY_LLM_API_KEY, value).apply()

    var llmBaseUrl: String
        get() = appPrefs.getString(KEY_LLM_BASE_URL, "https://open.bigmodel.cn/api/paas/v4/") ?: ""
        set(value) = appPrefs.edit().putString(KEY_LLM_BASE_URL, value).apply()

    var llmModel: String
        get() = appPrefs.getString(KEY_LLM_MODEL, "glm-4-flash") ?: ""
        set(value) = appPrefs.edit().putString(KEY_LLM_MODEL, value).apply()

    // ===== Storage =====

    var storageRootPath: String
        get() = appPrefs.getString(KEY_STORAGE_ROOT, "/storage/emulated/0/VoiceNote") ?: "/storage/emulated/0/VoiceNote"
        set(value) = appPrefs.edit().putString(KEY_STORAGE_ROOT, value).apply()

    var audioWatchDirs: Set<String>
        get() = appPrefs.getStringSet(KEY_WATCH_DIRS, DEFAULT_WATCH_DIRS) ?: DEFAULT_WATCH_DIRS
        set(value) = appPrefs.edit().putStringSet(KEY_WATCH_DIRS, value).apply()

    // ===== Cloud Backup =====

    var cloudBackupEnabled: Boolean
        get() = appPrefs.getBoolean(KEY_CLOUD_ENABLED, false)
        set(value) = appPrefs.edit().putBoolean(KEY_CLOUD_ENABLED, value).apply()

    var cloudProvider: String
        get() = appPrefs.getString(KEY_CLOUD_PROVIDER, "") ?: ""
        set(value) = appPrefs.edit().putString(KEY_CLOUD_PROVIDER, value).apply()

    var wifiOnlyUpload: Boolean
        get() = appPrefs.getBoolean(KEY_WIFI_ONLY, true)
        set(value) = appPrefs.edit().putBoolean(KEY_WIFI_ONLY, value).apply()

    // ===== Classification =====

    var classificationConfidenceThreshold: Float
        get() = appPrefs.getFloat(KEY_CLASSIFY_THRESHOLD, 0.7f)
        set(value) = appPrefs.edit().putFloat(KEY_CLASSIFY_THRESHOLD, value.coerceIn(0f, 1f)).apply()

    // ===== Notification =====

    var notifyOnComplete: Boolean
        get() = appPrefs.getBoolean(KEY_NOTIFY_COMPLETE, true)
        set(value) = appPrefs.edit().putBoolean(KEY_NOTIFY_COMPLETE, value).apply()

    var notifyOnError: Boolean
        get() = appPrefs.getBoolean(KEY_NOTIFY_ERROR, true)
        set(value) = appPrefs.edit().putBoolean(KEY_NOTIFY_ERROR, value).apply()

    // ===== Version Tracking (for migrations) =====

    var lastVersionCode: Int
        get() = appPrefs.getInt(KEY_LAST_VERSION_CODE, 0)
        set(value) = appPrefs.edit().putInt(KEY_LAST_VERSION_CODE, value).apply()

    /** Run version-specific migrations. Call in Application.onCreate() */
    fun runMigrations(currentVersionCode: Int) {
        val last = lastVersionCode
        if (last < currentVersionCode) {
            VLog.i("Config") { "Migrating config: v$last → v$currentVersionCode" }
            // Add migration logic here for future versions
            // Example: if (last < 2) { migrateV1toV2() }
            lastVersionCode = currentVersionCode
        }
    }

    companion object {
        private const val PREFS_NAME = "voicenote_prefs"
        private const val SECURE_PREFS_NAME = "voicenote_secure_prefs"

        // STT
        private const val KEY_STT_ENGINE = "stt_engine"
        private const val KEY_XFYUN_APP_ID = "xfyun_app_id"
        private const val KEY_XFYUN_API_KEY = "xfyun_api_key"
        private const val KEY_TONGYI_TOKEN = "tongyi_token"
        private const val KEY_LLM_API_KEY = "llm_api_key"
        private const val KEY_LLM_BASE_URL = "llm_base_url"
        private const val KEY_LLM_MODEL = "llm_model"

        // Storage
        private const val KEY_STORAGE_ROOT = "storage_root"
        private const val KEY_WATCH_DIRS = "watch_dirs"
        private val DEFAULT_WATCH_DIRS = setOf(
            "/storage/emulated/0/Music",
            "/storage/emulated/0/Recordings",
            "/storage/emulated/0/Bluetooth"
        )

        // Cloud
        private const val KEY_CLOUD_ENABLED = "cloud_enabled"
        private const val KEY_CLOUD_PROVIDER = "cloud_provider"
        private const val KEY_WIFI_ONLY = "wifi_only"

        // Classification
        private const val KEY_CLASSIFY_THRESHOLD = "classify_threshold"

        // Notification
        private const val KEY_NOTIFY_COMPLETE = "notify_complete"
        private const val KEY_NOTIFY_ERROR = "notify_error"

        // Version
        private const val KEY_LAST_VERSION_CODE = "last_version_code"
    }
}
