package com.railsakshi.app.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = SlateNavy,
    onPrimary = Color.White,
    primaryContainer = SlateNavyContainer,
    onPrimaryContainer = SlateNavyDark,
    secondary = SignalAmber,
    onSecondary = Color.White,
    secondaryContainer = SignalAmberContainer,
    onSecondaryContainer = SignalAmberDark,
    tertiary = InfoBlue,
    onTertiary = Color.White,
    tertiaryContainer = InfoBlueContainer,
    onTertiaryContainer = SlateNavyDark,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    outline = BorderHairline,
    error = RecordingRed,
    onError = Color.White,
    errorContainer = RecordingRedContainer,
    onErrorContainer = RecordingRed
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = SlateNavyDark,
    primaryContainer = SlateNavy,
    onPrimaryContainer = Color(0xFFE2E8F0),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF451A03),
    secondaryContainer = SignalAmberDark,
    onSecondaryContainer = SignalAmberContainer,
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

@Composable
fun RailSakshiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalRailSakshiColors provides semanticColors,
        LocalRailSakshiSpacing provides RailSakshiSpacing()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RailSakshiTypography,
            shapes = RailSakshiShapes,
            content = content
        )
    }
}

object RailSakshiTokens {
    val colors: RailSakshiSemanticColors
        @Composable get() = LocalRailSakshiColors.current

    val spacing: RailSakshiSpacing
        @Composable get() = LocalRailSakshiSpacing.current
}
