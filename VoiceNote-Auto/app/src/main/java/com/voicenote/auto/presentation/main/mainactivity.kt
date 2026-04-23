package com.voicenote.auto.presentation.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.voicenote.auto.presentation.navigation.VoiceNoteNavGraph
import com.voicenote.auto.presentation.theme.VoiceNoteTheme
import com.voicenote.auto.service.AudioProcessService
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val requiredPermissions = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.READ_MEDIA_AUDIO)
            add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.all { it.value }
        if (allGranted) {
            startProcessingService()
        } else {
            Toast.makeText(this, "部分功能需要权限才能正常使用", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoiceNoteTheme {
                VoiceNoteApp(
                    onRequestPermissions = { checkAndRequestPermissions() }
                )
            }
        }
    }

    private fun checkAndRequestPermissions() {
        val ungranted = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (ungranted.isEmpty()) {
            startProcessingService()
        } else {
            permissionLauncher.launch(ungranted.toTypedArray())
        }
    }

    private fun startProcessingService() {
        val intent = Intent(this, AudioProcessService::class.java).apply {
            action = AudioProcessService.ACTION_START
        }
        startForegroundService(intent)
    }
}

@Composable
fun VoiceNoteApp(
    onRequestPermissions: () -> Unit = {}
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        onRequestPermissions()
    }

    VoiceNoteNavGraph(
        onRequestPermissions = onRequestPermissions
    )
}
