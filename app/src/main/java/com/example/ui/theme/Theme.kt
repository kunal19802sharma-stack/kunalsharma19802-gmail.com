package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CafeBlissColors = lightColorScheme(
    primary = SoftRosePrimary,
    onPrimary = Color.White,
    primaryContainer = BlushContainer,
    onPrimaryContainer = PlumInkText,
    secondary = RoseGoldAccent,
    onSecondary = Color.White,
    secondaryContainer = LightPinkCard,
    onSecondaryContainer = PlumInkText,
    tertiary = SageProfit,
    onTertiary = Color.White,
    background = BlushBackground,
    onBackground = PlumInkText,
    surface = SoftCreamSurface,
    onSurface = PlumInkText,
    surfaceVariant = LightPinkCard,
    onSurfaceVariant = MauveSecondaryText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = BlushBackground,
    surfaceContainer = SoftCreamSurface,
    surfaceContainerHigh = LightPinkCard,
    surfaceContainerHighest = PetalSurfaceHigh,
    outline = RoseOutline,
    outlineVariant = RoseOutlineSoft,
    error = RoseExpense,
    onError = Color.White
)

private val CafeBlissShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CafeBlissTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CafeBlissColors,
        typography = CafeTypography,
        shapes = CafeBlissShapes,
        content = content
    )
}
