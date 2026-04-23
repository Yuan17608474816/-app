package com.voicenote.auto.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.voicenote.auto.domain.model.SttEngineType

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.let { state -> remember { state } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "⚙️ 设置",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        SttEngineSection(
            selectedEngine = uiState.sttEngine,
            onEngineSelected = { viewModel.setSttEngine(it) },
            xfyunAppId = uiState.xfyunAppId,
            onXfyunAppIdChanged = { viewModel.setXfyunAppId(it) },
            xfyunApiKey = uiState.xfyunApiKey,
            onXfyunApiKeyChanged = { viewModel.setXfyunApiKey(it) },
            tongyiToken = uiState.tongyiToken,
            onTongyiTokenChanged = { viewModel.setTongyiToken(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        LlmSection(
            apiKey = uiState.llmApiKey,
            onApiKeyChanged = { viewModel.setLlmApiKey(it) },
            baseUrl = uiState.llmBaseUrl,
            onBaseUrlChanged = { viewModel.setLlmBaseUrl(it) },
            model = uiState.llmModel,
            onModelChanged = { viewModel.setLlmModel(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        StorageSection(
            storageRootPath = uiState.storageRootPath,
            onStorageRootPathChanged = { viewModel.setStorageRootPath(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        CloudSection(
            cloudBackupEnabled = uiState.cloudBackupEnabled,
            onCloudBackupChanged = { viewModel.setCloudBackupEnabled(it) },
            wifiOnlyUpload = uiState.wifiOnlyUpload,
            onWifiOnlyChanged = { viewModel.setWifiOnlyUpload(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        NotificationSection(
            notifyOnComplete = uiState.notifyOnComplete,
            onNotifyOnCompleteChanged = { viewModel.setNotifyOnComplete(it) },
            notifyOnError = uiState.notifyOnError,
            onNotifyOnErrorChanged = { viewModel.setNotifyOnError(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        ClassificationSection(
            threshold = uiState.classifyThreshold,
            onThresholdChanged = { viewModel.setClassifyThreshold(it) }
        )

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SttEngineSection(
    selectedEngine: SttEngineType,
    onEngineSelected: (SttEngineType) -> Unit,
    xfyunAppId: String,
    onXfyunAppIdChanged: (String) -> Unit,
    xfyunApiKey: String,
    onXfyunApiKeyChanged: (String) -> Unit,
    tongyiToken: String,
    onTongyiTokenChanged: (String) -> Unit
) {
    SettingsCard(title = "🎤 语音转写引擎") {
        SttEngineType.entries.forEach { engine ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = selectedEngine == engine,
                    onCheckedChange = { if (it) onEngineSelected(engine) }
                )
                Text(
                    text = engine.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        if (selectedEngine == SttEngineType.XFYUN || selectedEngine == SttEngineType.AUTO) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = xfyunAppId,
                onValueChange = onXfyunAppIdChanged,
                label = { Text(text = "讯飞 App ID") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = xfyunApiKey,
                onValueChange = onXfyunApiKeyChanged,
                label = { Text(text = "讯飞 API Key") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
        }

        if (selectedEngine == SttEngineType.TONGYI || selectedEngine == SttEngineType.AUTO) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = tongyiToken,
                onValueChange = onTongyiTokenChanged,
                label = { Text(text = "通义听悟 Token") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
        }
    }
}

@Composable
private fun LlmSection(
    apiKey: String,
    onApiKeyChanged: (String) -> Unit,
    baseUrl: String,
    onBaseUrlChanged: (String) -> Unit,
    model: String,
    onModelChanged: (String) -> Unit
) {
    SettingsCard(title = "🤖 AI 分类 (LLM)") {
        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChanged,
            label = { Text(text = "API Key") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = baseUrl,
            onValueChange = onBaseUrlChanged,
            label = { Text(text = "Base URL") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = model,
            onValueChange = onModelChanged,
            label = { Text(text = "模型名称") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
    }
}

@Composable
private fun StorageSection(
    storageRootPath: String,
    onStorageRootPathChanged: (String) -> Unit
) {
    SettingsCard(title = "📁 存储") {
        OutlinedTextField(
            value = storageRootPath,
            onValueChange = onStorageRootPathChanged,
            label = { Text(text = "输出根目录") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
    }
}

@Composable
private fun CloudSection(
    cloudBackupEnabled: Boolean,
    onCloudBackupChanged: (Boolean) -> Unit,
    wifiOnlyUpload: Boolean,
    onWifiOnlyChanged: (Boolean) -> Unit
) {
    SettingsCard(title = "☁️ 云盘备份") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Switch(
                checked = cloudBackupEnabled,
                onCheckedChange = onCloudBackupChanged
            )
            Text(
                text = "启用云盘备份",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        if (cloudBackupEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = wifiOnlyUpload,
                    onCheckedChange = onWifiOnlyChanged
                )
                Text(
                    text = "仅 WiFi 上传",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun NotificationSection(
    notifyOnComplete: Boolean,
    onNotifyOnCompleteChanged: (Boolean) -> Unit,
    notifyOnError: Boolean,
    onNotifyOnErrorChanged: (Boolean) -> Unit
) {
    SettingsCard(title = "🔔 通知") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Switch(checked = notifyOnComplete, onCheckedChange = onNotifyOnCompleteChanged)
            Text(text = "处理完成通知", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Switch(checked = notifyOnError, onCheckedChange = onNotifyOnErrorChanged)
            Text(text = "处理失败通知", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun ClassificationSection(
    threshold: Float,
    onThresholdChanged: (Float) -> Unit
) {
    SettingsCard(title = "🏷️ 分类") {
        Text(
            text = "分类置信度阈值：${(threshold * 100).toInt()}%",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "低于此阈值的分类结果将提示用户手动确认",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        androidx.compose.material3.Slider(
            value = threshold,
            onValueChange = onThresholdChanged,
            valueRange = 0.3f..1.0f,
            steps = 7
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun Row(
    modifier: Modifier = Modifier,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier,
        verticalAlignment = verticalAlignment
    ) {
        content()
    }
}
