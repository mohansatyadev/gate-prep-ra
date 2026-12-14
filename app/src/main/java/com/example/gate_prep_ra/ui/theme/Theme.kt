package com.example.gate_prep_ra.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val WhiteGreen = lightColorScheme(
    primary = Green700,
    onPrimary = Color.White,
    primaryContainer = Green100,
    onPrimaryContainer = Green900,
    inversePrimary = Green400,
    secondary = Green800,
    onSecondary = Color.White,
    secondaryContainer = Green50,
    onSecondaryContainer = Green900,
    tertiary = Amber700,
    onTertiary = Color.White,
    tertiaryContainer = Amber100,
    onTertiaryContainer = Amber900,
    error = Red600,
    onError = Color.White,
    errorContainer = Red100,
    onErrorContainer = Red900,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Mist2,
    onSurfaceVariant = InkMuted,
    surfaceTint = Color.White,
    outline = LineStrong,
    outlineVariant = Line,
    surfaceBright = Color.White,
    surfaceDim = Mist3,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Mist,
    surfaceContainer = Mist,
    surfaceContainerHigh = Mist2,
    surfaceContainerHighest = Mist3,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Always the white and green theme, whatever the phone's dark mode or wallpaper colours. */
@Composable
fun Gate_prep_raTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WhiteGreen,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}
