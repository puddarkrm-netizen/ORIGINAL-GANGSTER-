package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OrbitLightColorScheme = lightColorScheme(
    primary = OrbitCoral,
    onPrimary = Color.White,
    primaryContainer = OrbitCoralSoft,
    onPrimaryContainer = Color(0xFF4C0818),
    secondary = OrbitTeal,
    onSecondary = Color.White,
    secondaryContainer = OrbitTealSoft,
    onSecondaryContainer = Color(0xFF003B41),
    tertiary = OrbitIndigo,
    onTertiary = Color.White,
    tertiaryContainer = OrbitIndigoSoft,
    onTertiaryContainer = OrbitIndigo,
    background = CreamCanvas,
    onBackground = InkPrimary,
    surface = CreamCanvas,
    onSurface = InkPrimary,
    surfaceVariant = SoftStone,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureCard,
    surfaceContainerLow = Color(0xFFF7F5F1),
    surfaceContainer = SoftStone,
    surfaceContainerHigh = Color(0xFFECE8E1),
    outline = WarmBorder,
    outlineVariant = Color(0xFFEDE9E2),
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val OrbitDarkColorScheme = darkColorScheme(
    primary = OrbitCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF561525),
    onPrimaryContainer = Color(0xFFFFD8DF),
    secondary = Color(0xFF28C9D6),
    onSecondary = Color(0xFF002024),
    secondaryContainer = Color(0xFF0B3F46),
    onSecondaryContainer = Color(0xFFB3F3F7),
    tertiary = Color(0xFF9C96FF),
    onTertiary = Color(0xFF141226),
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkCanvas,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = Color(0xFF0A0914),
    surfaceContainerLow = DarkCard,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkBorder,
    outlineVariant = Color(0xFF24223A),
    error = Color(0xFFF87171),
    onError = Color(0xFF3A0A0A)
)

val OrbitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OrbitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) OrbitDarkColorScheme else OrbitLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = OrbitTypography,
        shapes = OrbitShapes,
        content = content
    )
}
