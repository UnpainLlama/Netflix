package com.unpainllama.netflix.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val StreamingDarkColors = darkColorScheme(
    primary = NetflixRed,
    onPrimary = TextPrimary,
    background = AppBlack,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    secondary = TextSecondary
)

@Composable
fun StreamingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StreamingDarkColors,
        content = content
    )
}
