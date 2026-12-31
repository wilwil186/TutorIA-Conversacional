package com.tutoria.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Azul = Color(0xFF007AFF)
private val Tinta = Color(0xFF333333)

private val Claro = lightColorScheme(
    primary = Azul,
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFF4F4F5),
    onSecondaryContainer = Tinta,
    background = Color.White,
    onBackground = Tinta,
    surface = Color.White,
    onSurface = Tinta,
    onSurfaceVariant = Color(0xFF71717A),
    outline = Color(0xFFD4D4D8),
    outlineVariant = Color(0xFFE4E4E7),
    tertiary = Color(0xFF2E7D32),
    error = Color(0xFFDC2626)
)

private val Oscuro = darkColorScheme(
    primary = Azul,
    onPrimary = Color.White,
    secondaryContainer = Color(0xFF27272A),
    onSecondaryContainer = Color(0xFFE4E4E7),
    background = Color(0xFF111113),
    onBackground = Color(0xFFE4E4E7),
    surface = Color(0xFF111113),
    onSurface = Color(0xFFE4E4E7),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF3F3F46),
    outlineVariant = Color(0xFF3F3F46),
    tertiary = Color(0xFF81C784),
    error = Color(0xFFDC2626)
)

@Composable
fun TemaTutorIA(contenido: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro, content = contenido)
