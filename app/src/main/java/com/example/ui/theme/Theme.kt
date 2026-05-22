package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val UcatLightColorScheme = lightColorScheme(
    primary = CyanNeon,
    onPrimary = Color.White,
    primaryContainer = CardMediumSlate,
    onPrimaryContainer = CyanDeep,
    secondary = EmeraldMint,
    onSecondary = Color.White,
    tertiary = AmberYellow,
    onTertiary = Color.White,
    background = DeepSlateBg,
    onBackground = PureWhite,
    surface = SurfaceSlate,
    onSurface = PureWhite,
    surfaceVariant = DarkAccentBg,
    onSurfaceVariant = TextMuted,
    error = CoralRed,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = UcatLightColorScheme,
        typography = Typography,
        content = content
    )
}

