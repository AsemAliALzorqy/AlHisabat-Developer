package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AlHisabatLightColorScheme = lightColorScheme(
    primary = DeepPetrol,
    onPrimary = Color.White,
    primaryContainer = PetrolTint,
    onPrimaryContainer = DeepPetrol,
    secondary = SecondaryTeal,
    onSecondary = Color.White,
    secondaryContainer = LahuGreenBg,
    onSecondaryContainer = SecondaryTeal,
    tertiary = StatusInfo,
    onTertiary = Color.White,
    tertiaryContainer = StatusInfoBg,
    onTertiaryContainer = StatusInfo,
    background = NeutralBackground,
    onBackground = PrimaryText,
    surface = NeutralSurface,
    onSurface = PrimaryText,
    surfaceVariant = PetrolTint,
    onSurfaceVariant = SecondaryText,
    surfaceContainerLowest = NeutralSurface,
    surfaceContainerLow = NeutralBackground,
    surfaceContainer = NeutralSurface,
    surfaceContainerHigh = PetrolTint,
    outline = BorderLight,
    outlineVariant = BorderLight,
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun AlHisabatTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AlHisabatLightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
