package com.example.myapplication.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AnimeColorScheme = lightColorScheme(
    primary = AnimePink,
    secondary = AnimeBlue,
    background = BackgroundColor,
    surface = SurfaceColor
)

@Composable
fun AutoCropTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AnimeColorScheme,
        content = content
    )
}