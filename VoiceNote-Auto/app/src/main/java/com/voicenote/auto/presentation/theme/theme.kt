package com.voicenote.auto.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val VoiceNotePrimary = Color(0xFF1A73E8)
private val VoiceNoteOnPrimary = Color.White
private val VoiceNotePrimaryContainer = Color(0xFFD3E3FD)
private val VoiceNoteOnPrimaryContainer = Color(0xFF041E49)
private val VoiceNoteSecondary = Color(0xFF5F6368)
private val VoiceNoteBackground = Color(0xFFF8F9FA)
private val VoiceNoteSurface = Color.White
private val VoiceNoteError = Color(0xFFD93025)

private val LightColorScheme = lightColorScheme(
    primary = VoiceNotePrimary,
    onPrimary = VoiceNoteOnPrimary,
    primaryContainer = VoiceNotePrimaryContainer,
    onPrimaryContainer = VoiceNoteOnPrimaryContainer,
    secondary = VoiceNoteSecondary,
    background = VoiceNoteBackground,
    surface = VoiceNoteSurface,
    error = VoiceNoteError
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFFC4C7C5),
    background = Color(0xFF1F1F1F),
    surface = Color(0xFF2D2D2D),
    error = Color(0xFFF28B82)
)

@Composable
fun VoiceNoteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
