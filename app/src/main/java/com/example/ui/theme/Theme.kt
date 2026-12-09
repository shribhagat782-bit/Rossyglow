package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val RosyStudioColorScheme = darkColorScheme(
    primary = RosePrimary,
    onPrimary = StudioObsidian,
    primaryContainer = RosePrimaryDeep,
    onPrimaryContainer = SakuraBlush,
    secondary = RoseGoldAccent,
    onSecondary = StudioObsidian,
    secondaryContainer = StudioSurfaceElevated,
    onSecondaryContainer = IvoryText,
    tertiary = RosePrimaryLight,
    onTertiary = StudioObsidian,
    background = StudioObsidian,
    onBackground = IvoryText,
    surface = StudioSurface,
    onSurface = IvoryText,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = RoseMutedText,
    outline = StudioOutline,
)

private val RosyStudioShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun RosyGlowTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = RosyStudioColorScheme,
        typography = Typography,
        shapes = RosyStudioShapes,
        content = content,
    )
}
