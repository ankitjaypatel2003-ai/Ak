package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JarvisColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = HudSurfaceHighlight,
    onPrimaryContainer = ArcCyanBright,
    secondary = PlasmaBlue,
    onSecondary = ObsidianVoid,
    secondaryContainer = HudSurfaceElevated,
    onSecondaryContainer = HoloIce,
    tertiary = ListeningEmerald,
    onTertiary = ObsidianVoid,
    tertiaryContainer = ColorTokens.TertiaryContainer,
    onTertiaryContainer = ListeningEmerald,
    background = ObsidianVoid,
    onBackground = HoloIce,
    surface = DeepHudNavy,
    onSurface = HoloIce,
    surfaceVariant = HudSurface,
    onSurfaceVariant = MutedSteel,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = DeepHudNavy,
    surfaceContainer = HudSurface,
    surfaceContainerHigh = HudSurfaceElevated,
    surfaceContainerHighest = HudSurfaceHighlight,
    outline = DimHudLine,
    outlineVariant = ColorTokens.SubtleHudBorder,
    error = AlertCoral,
    onError = ObsidianVoid,
    errorContainer = AlertContainer,
    onErrorContainer = ColorTokens.ErrorText
)

private object ColorTokens {
    val TertiaryContainer = androidx.compose.ui.graphics.Color(0xFF0A2E30)
    val SubtleHudBorder = androidx.compose.ui.graphics.Color(0xFF132A45)
    val ErrorText = androidx.compose.ui.graphics.Color(0xFFFFC1CE)
}

val JarvisShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = JarvisTypography,
        shapes = JarvisShapes,
        content = content
    )
}
