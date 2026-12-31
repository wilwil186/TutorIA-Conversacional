package com.tutoria.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Claro = lightColorScheme(
    primary = Color(0xFF1F6F5C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEBE1),
    onPrimaryContainer = Color(0xFF06382C),
    secondaryContainer = Color(0xFFE3ECE8),
    onSecondaryContainer = Color(0xFF1C2B26),
    tertiaryContainer = Color(0xFFFFE9C7),
    onTertiaryContainer = Color(0xFF4A3000),
    background = Color(0xFFF8FAF9),
    surface = Color(0xFFF8FAF9),
    surfaceContainer = Color(0xFFEDF2F0)
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFF86D5BD),
    onPrimary = Color(0xFF00382B),
    primaryContainer = Color(0xFF145544),
    onPrimaryContainer = Color(0xFFCDEBE1),
    secondaryContainer = Color(0xFF2A3633),
    onSecondaryContainer = Color(0xFFDDE7E3),
    tertiaryContainer = Color(0xFF4F3A12),
    onTertiaryContainer = Color(0xFFFFE3B5),
    background = Color(0xFF101514),
    surface = Color(0xFF101514),
    surfaceContainer = Color(0xFF1B2220)
)

@Composable
fun TemaTutorIA(contenido: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro, content = contenido)
