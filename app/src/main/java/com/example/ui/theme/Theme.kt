package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CineBoxDarkColorScheme = darkColorScheme(
    primary = CinemaCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A0D13),
    onPrimaryContainer = Color(0xFFFFD9DC),
    secondary = CinemaGold,
    onSecondary = Color(0xFF241A00),
    secondaryContainer = Color(0xFF3A2E0D),
    onSecondaryContainer = Color(0xFFFFE59E),
    tertiary = CinemaTeal,
    onTertiary = Color(0xFF002438),
    background = CinemaObsidian,
    onBackground = PearlWhite,
    surface = CinemaSlate,
    onSurface = PearlWhite,
    surfaceVariant = CinemaSurfaceHigh,
    onSurfaceVariant = MistGray,
    surfaceContainerLow = CinemaSlate,
    surfaceContainer = CinemaSurfaceHigh,
    surfaceContainerHigh = CinemaSurfaceBright,
    outline = OutlineSubtle,
    outlineVariant = Color(0xFF20273B),
    error = ErrorCoral,
    onError = Color(0xFF2A0004),
)

private val CineBoxShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CineBoxTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CineBoxDarkColorScheme,
        typography = Typography,
        shapes = CineBoxShapes,
        content = content,
    )
}
