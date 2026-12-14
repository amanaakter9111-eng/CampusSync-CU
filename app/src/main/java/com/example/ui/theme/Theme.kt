package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CuDarkColorScheme = darkColorScheme(
    primary = CuEmeraldDarkPrimary,
    onPrimary = CuOnEmeraldDarkPrimary,
    primaryContainer = CuEmeraldDarkContainer,
    onPrimaryContainer = CuOnEmeraldDarkContainer,
    secondary = CuAmberDarkSecondary,
    onSecondary = CuOnAmberDarkSecondary,
    secondaryContainer = CuAmberDarkContainer,
    onSecondaryContainer = CuOnAmberDarkContainer,
    tertiary = CuShuttleDarkCrimson,
    onTertiary = CuOnShuttleDarkCrimson,
    tertiaryContainer = CuShuttleDarkContainer,
    onTertiaryContainer = CuOnShuttleDarkContainer,
    background = CuDarkBackground,
    onBackground = CuDarkOnBackground,
    surface = CuDarkSurface,
    onSurface = CuDarkOnSurface,
    surfaceVariant = CuDarkSurfaceVariant,
    onSurfaceVariant = CuDarkOnSurfaceVariant,
    surfaceContainerLow = CuDarkSurfaceContainerLow,
    surfaceContainer = CuDarkSurfaceContainer,
    surfaceContainerHigh = CuDarkSurfaceContainerHigh,
    outline = CuDarkOutline,
    outlineVariant = CuDarkOutlineVariant,
    error = CuErrorDark
)

private val CuLightColorScheme = lightColorScheme(
    primary = CuEmeraldPrimary,
    onPrimary = CuOnEmeraldPrimary,
    primaryContainer = CuEmeraldContainer,
    onPrimaryContainer = CuOnEmeraldContainer,
    secondary = CuAmberSecondary,
    onSecondary = CuOnAmberSecondary,
    secondaryContainer = CuAmberContainer,
    onSecondaryContainer = CuOnAmberContainer,
    tertiary = CuShuttleCrimson,
    onTertiary = CuOnShuttleCrimson,
    tertiaryContainer = CuShuttleContainer,
    onTertiaryContainer = CuOnShuttleContainer,
    background = CuLightBackground,
    onBackground = CuLightOnBackground,
    surface = CuLightSurface,
    onSurface = CuLightOnSurface,
    surfaceVariant = CuLightSurfaceVariant,
    onSurfaceVariant = CuLightOnSurfaceVariant,
    surfaceContainerLow = CuLightSurfaceContainerLow,
    surfaceContainer = CuLightSurfaceContainer,
    surfaceContainerHigh = CuLightSurfaceContainerHigh,
    outline = CuLightOutline,
    outlineVariant = CuLightOutlineVariant,
    error = CuErrorLight
)

val CuShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CuRoutineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CuDarkColorScheme else CuLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CuTypography,
        shapes = CuShapes,
        content = content
    )
}
