package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    HOLO_DARK("Holo Dark")
}

@Immutable
data class PulsePhaseColors(
    val work: Color,
    val workContainer: Color,
    val rest: Color,
    val restContainer: Color,
    val prepare: Color,
    val prepareContainer: Color,
    val alarm: Color,
    val alarmContainer: Color,
    val trackBackground: Color,
    val isHoloDark: Boolean
)

val LocalPulsePhaseColors = staticCompositionLocalOf {
    PulsePhaseColors(
        work = HoloRedLight,
        workContainer = HoloRedContainer,
        rest = HoloGreenLight,
        restContainer = HoloGreenContainer,
        prepare = HoloOrangeLight,
        prepareContainer = HoloOrangeContainer,
        alarm = HoloBlueLight,
        alarmContainer = HoloBlueContainer,
        trackBackground = HoloDarkOutlineVariant,
        isHoloDark = true
    )
}

private val HoloDarkColorScheme = darkColorScheme(
    primary = HoloBlueLight,
    onPrimary = Color(0xFF001F2A),
    primaryContainer = HoloBlueContainer,
    onPrimaryContainer = HoloBlueOnContainer,
    secondary = HoloGreenLight,
    onSecondary = Color(0xFF172600),
    secondaryContainer = HoloGreenContainer,
    onSecondaryContainer = HoloGreenOnContainer,
    tertiary = HoloOrangeLight,
    onTertiary = Color(0xFF2E1A00),
    tertiaryContainer = HoloOrangeContainer,
    onTertiaryContainer = HoloOrangeOnContainer,
    background = HoloBlack,
    onBackground = HoloTextPrimary,
    surface = HoloDarkSurface,
    onSurface = HoloTextPrimary,
    surfaceVariant = HoloDarkSurfaceVariant,
    onSurfaceVariant = HoloTextSecondary,
    surfaceContainerLowest = HoloBlack,
    surfaceContainerLow = HoloDarkSurface,
    surfaceContainer = HoloDarkSurfaceContainer,
    surfaceContainerHigh = HoloDarkSurfaceContainerHigh,
    surfaceContainerHighest = HoloDarkSurfaceContainerHighest,
    outline = HoloDarkOutline,
    outlineVariant = HoloDarkOutlineVariant,
    error = HoloRedLight,
    onError = Color(0xFF2B0000),
    errorContainer = HoloRedContainer,
    onErrorContainer = HoloRedOnContainer
)

private val AthleticLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightWarning,
    onTertiary = Color.White,
    tertiaryContainer = LightWarningContainer,
    onTertiaryContainer = LightOnWarningContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

val PulseTimerShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PulseTimerTheme(
    themeMode: AppThemeMode = AppThemeMode.HOLO_DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.HOLO_DARK -> true
    }

    val colorScheme = if (useDarkTheme) HoloDarkColorScheme else AthleticLightColorScheme

    val phaseColors = if (useDarkTheme) {
        PulsePhaseColors(
            work = HoloRedLight,
            workContainer = HoloRedContainer,
            rest = HoloGreenLight,
            restContainer = HoloGreenContainer,
            prepare = HoloOrangeLight,
            prepareContainer = HoloOrangeContainer,
            alarm = HoloBlueLight,
            alarmContainer = HoloBlueContainer,
            trackBackground = HoloDarkOutlineVariant,
            isHoloDark = true
        )
    } else {
        PulsePhaseColors(
            work = LightError,
            workContainer = LightErrorContainer,
            rest = LightSecondary,
            restContainer = LightSecondaryContainer,
            prepare = LightWarning,
            prepareContainer = LightWarningContainer,
            alarm = LightPrimary,
            alarmContainer = LightPrimaryContainer,
            trackBackground = LightOutlineVariant,
            isHoloDark = false
        )
    }

    CompositionLocalProvider(LocalPulsePhaseColors provides phaseColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PulseTimerTypography,
            shapes = PulseTimerShapes,
            content = content
        )
    }
}
