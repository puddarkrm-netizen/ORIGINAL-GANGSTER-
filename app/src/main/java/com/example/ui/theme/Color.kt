package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Orbit Light Editorial Palette — Warm Cream Canvas + Deep Charcoal Ink + Sunset Coral & Ocean Teal
val OrbitCoral = Color(0xFFFF4D6D)
val OrbitCoralDark = Color(0xFFD93654)
val OrbitCoralSoft = Color(0xFFFFE5EA)

val OrbitAmber = Color(0xFFFF9F1C)
val OrbitTeal = Color(0xFF00A8B5)
val OrbitTealSoft = Color(0xFFD9F5F7)
val OrbitIndigo = Color(0xFF1D1B38)
val OrbitIndigoSoft = Color(0xFFECEBFA)

// Light surfaces
val CreamCanvas = Color(0xFFFAF9F6)
val PureCard = Color(0xFFFFFFFF)
val SoftStone = Color(0xFFF2EFEA)
val WarmBorder = Color(0xFFE5E0D8)
val InkPrimary = Color(0xFF16161D)
val InkSecondary = Color(0xFF5D5D6B)
val InkMuted = Color(0xFF8C8C9A)

// Dark surfaces (Twilight Velvet)
val DarkCanvas = Color(0xFF0E0D1A)
val DarkCard = Color(0xFF181729)
val DarkSurfaceHigh = Color(0xFF232138)
val DarkBorder = Color(0xFF2E2C47)
val DarkInkPrimary = Color(0xFFF7F5F2)
val DarkInkSecondary = Color(0xFFB4B2C4)

// Online status green
val OnlineEmerald = Color(0xFF14C38E)

// Story & brand ring gradient
val OrbitRingBrush = Brush.linearGradient(
    colors = listOf(OrbitCoral, OrbitAmber, OrbitTeal)
)

// Curated editorial moment card gradients
fun gradientBrushForKey(key: String): Brush = when (key) {
    "coral_dusk" -> Brush.linearGradient(
        listOf(Color(0xFFFF4D6D), Color(0xFFFF8E53), Color(0xFF6B2D5C))
    )
    "ocean_breeze" -> Brush.linearGradient(
        listOf(Color(0xFF0077B6), Color(0xFF00B4D8), Color(0xFF90E0EF))
    )
    "kyoto_moss" -> Brush.linearGradient(
        listOf(Color(0xFF2D6A4F), Color(0xFF52B788), Color(0xFFB7E4C7))
    )
    "amber_gold" -> Brush.linearGradient(
        listOf(Color(0xFFE85D04), Color(0xFFFAA307), Color(0xFFFFD166))
    )
    "twilight_ink" -> Brush.linearGradient(
        listOf(Color(0xFF141226), Color(0xFF2E2A5E), Color(0xFF724CF9))
    )
    "amalfi_sky" -> Brush.linearGradient(
        listOf(Color(0xFF3A86FF), Color(0xFF8338EC), Color(0xFFFF006E))
    )
    else -> Brush.linearGradient(
        listOf(Color(0xFFFF4D6D), Color(0xFFFF8E53))
    )
}
