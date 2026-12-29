package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AthillaColorScheme = lightColorScheme(
    primary = NightRoyal,
    onPrimary = Color.White,
    primaryContainer = CardTopIce,
    onPrimaryContainer = InkNavyDark,
    secondary = GoldRich,
    onSecondary = InkNavyDark,
    secondaryContainer = CardBottomWarm,
    onSecondaryContainer = InkNavyDark,
    tertiary = IconSkyBlue,
    onTertiary = Color.White,
    background = NightRoyal,
    onBackground = Color.White,
    surface = CardMidPearl,
    onSurface = InkNavyDark,
    surfaceVariant = CardTopIce,
    onSurfaceVariant = InkNavyMuted,
    outline = CardDividerBlue,
    error = SoftDanger,
    onError = Color.White
)

@Composable
fun AthillaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AthillaColorScheme,
        typography = AthillaTypography,
        content = content
    )
}
