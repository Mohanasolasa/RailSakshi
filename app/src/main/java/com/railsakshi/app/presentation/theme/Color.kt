package com.railsakshi.app.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Primary railway information palette (no purple or decorative gradients)
val SlateNavy = Color(0xFF1A365D)
val SlateNavyDark = Color(0xFF102442)
val SlateNavyLight = Color(0xFF2B4C7E)
val SlateNavyContainer = Color(0xFFE6EEF8)

// Secondary railway signal palette
val SignalAmber = Color(0xFFB45309)
val SignalAmberDark = Color(0xFF92400E)
val SignalAmberContainer = Color(0xFFFEF3C7)

// Light surfaces & ink
val PaperBackground = Color(0xFFF8FAFC)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceSubtle = Color(0xFFF1F5F9)
val BorderHairline = Color(0xFFCBD5E1)
val InkPrimary = Color(0xFF0F172A)
val InkSecondary = Color(0xFF475569)
val InkMuted = Color(0xFF64748B)

// Dark surfaces & ink
val DarkBackground = Color(0xFF0B1220)
val DarkSurface = Color(0xFF131D31)
val DarkSurfaceElevated = Color(0xFF1B2942)
val DarkBorder = Color(0xFF2D3F5F)
val DarkInkPrimary = Color(0xFFF1F5F9)
val DarkInkSecondary = Color(0xFFCBD5E1)

// Semantic status tokens
val VerifiedGreen = Color(0xFF15803D)
val VerifiedGreenContainer = Color(0xFFDCFCE7)
val RecordingRed = Color(0xFFB91C1C)
val RecordingRedContainer = Color(0xFFFEE2E2)
val WarningOrange = Color(0xFFC2410C)
val WarningOrangeContainer = Color(0xFFFFEDD5)
val InfoBlue = Color(0xFF1D4ED8)
val InfoBlueContainer = Color(0xFFDBEAFE)

@Immutable
data class RailSakshiSemanticColors(
    val verified: Color,
    val verifiedContainer: Color,
    val recording: Color,
    val recordingContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val border: Color,
    val surfaceSubtle: Color,
    val inkMuted: Color
)

val LightSemanticColors = RailSakshiSemanticColors(
    verified = VerifiedGreen,
    verifiedContainer = VerifiedGreenContainer,
    recording = RecordingRed,
    recordingContainer = RecordingRedContainer,
    warning = WarningOrange,
    warningContainer = WarningOrangeContainer,
    info = InfoBlue,
    infoContainer = InfoBlueContainer,
    border = BorderHairline,
    surfaceSubtle = SurfaceSubtle,
    inkMuted = InkMuted
)

val DarkSemanticColors = RailSakshiSemanticColors(
    verified = Color(0xFF4ADE80),
    verifiedContainer = Color(0xFF14532D),
    recording = Color(0xFFF87171),
    recordingContainer = Color(0xFF7F1D1D),
    warning = Color(0xFFFB923C),
    warningContainer = Color(0xFF7C2D12),
    info = Color(0xFF60A5FA),
    infoContainer = Color(0xFF1E3A8A),
    border = DarkBorder,
    surfaceSubtle = DarkSurfaceElevated,
    inkMuted = Color(0xFF94A3B8)
)

val LocalRailSakshiColors = staticCompositionLocalOf { LightSemanticColors }
