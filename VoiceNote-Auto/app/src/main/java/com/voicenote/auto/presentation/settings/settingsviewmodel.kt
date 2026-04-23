package com.voicenote.auto.presentation.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.domain.model.SttEngineType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

data class SettingsUiState(
    val sttEngine: SttEngineType = SttEngineType.AUTO,
    val llmApiKey: String = "",
    val llmBaseUrl: String = "",
    val llmModel: String = "",
    val xfyunAppId: String = "",
    val xfyunApiKey: String = "",
    val tongyiToken: String = "",
    val storageRootPath: String = "",
    val cloudBackupEnabled: Boolean = false,
    val wifiOnlyUpload: Boolean = true,
    val classifyThreshold: Float = 0.7f,
    val notifyOnComplete: Boolean = true,
    val notifyOnError: Boolean = true
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appConfig: AppConfig
) : ViewModel() {

    var uiState by mutableStateOf(SettingsUiState())
        private set

    init {
        loadSettings()
    }

    private fun loadSettings() {
        uiState = SettingsUiState(
            sttEngine = appConfig.sttEngine,
            llmApiKey = appConfig.llmApiKey,
            llmBaseUrl = appConfig.llmBaseUrl,
            llmModel = appConfig.llmModel,
            xfyunAppId = appConfig.xfyunAppId,
            xfyunApiKey = appConfig.xfyunApiKey,
            tongyiToken = appConfig.tongyiToken,
            storageRootPath = appConfig.storageRootPath,
            cloudBackupEnabled = appConfig.cloudBackupEnabled,
            wifiOnlyUpload = appConfig.wifiOnlyUpload,
            classifyThreshold = appConfig.classificationConfidenceThreshold,
            notifyOnComplete = appConfig.notifyOnComplete,
            notifyOnError = appConfig.notifyOnError
        )
    }

    fun setSttEngine(engine: SttEngineType) {
        appConfig.sttEngine = engine
        uiState = uiState.copy(sttEngine = engine)
    }

    fun setLlmApiKey(key: String) {
        appConfig.llmApiKey = key
        uiState = uiState.copy(llmApiKey = key)
    }

    fun setLlmBaseUrl(url: String) {
        appConfig.llmBaseUrl = url
        uiState = uiState.copy(llmBaseUrl = url)
    }

    fun setLlmModel(model: String) {
        appConfig.llmModel = model
        uiState = uiState.copy(llmModel = model)
    }

    fun setXfyunAppId(id: String) {
        appConfig.xfyunAppId = id
        uiState = uiState.copy(xfyunAppId = id)
    }

    fun setXfyunApiKey(key: String) {
        appConfig.xfyunApiKey = key
        uiState = uiState.copy(xfyunApiKey = key)
    }

    fun setTongyiToken(token: String) {
        appConfig.tongyiToken = token
        uiState = uiState.copy(tongyiToken = token)
    }

    fun setStorageRootPath(path: String) {
        appConfig.storageRootPath = path
        uiState = uiState.copy(storageRootPath = path)
    }

    fun setCloudBackupEnabled(enabled: Boolean) {
        appConfig.cloudBackupEnabled = enabled
        uiState = uiState.copy(cloudBackupEnabled = enabled)
    }

    fun setWifiOnlyUpload(wifiOnly: Boolean) {
        appConfig.wifiOnlyUpload = wifiOnly
        uiState = uiState.copy(wifiOnlyUpload = wifiOnly)
    }

    fun setClassifyThreshold(threshold: Float) {
        appConfig.classificationConfidenceThreshold = threshold
        uiState = uiState.copy(classifyThreshold = threshold)
    }

    fun setNotifyOnComplete(enabled: Boolean) {
        appConfig.notifyOnComplete = enabled
        uiState = uiState.copy(notifyOnComplete = enabled)
    }

    fun setNotifyOnError(enabled: Boolean) {
        appConfig.notifyOnError = enabled
        uiState = uiState.copy(notifyOnError = enabled)
    }
}
