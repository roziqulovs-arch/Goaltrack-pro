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

private val GoalTrackDarkColorScheme = darkColorScheme(
    primary = SoftLavender,
    onPrimary = DeepNavy,
    primaryContainer = RoyalPurple,
    onPrimaryContainer = PureWhite,
    secondary = VividPurple,
    onSecondary = PureWhite,
    secondaryContainer = NavyElevated,
    onSecondaryContainer = SoftLavender,
    tertiary = EmeraldSuccess,
    onTertiary = DeepNavy,
    background = DeepNavy,
    onBackground = DarkTextPrimary,
    surface = NavySurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = Color(0xFF0A0E24),
    surfaceContainerLow = Color(0xFF131938),
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavyElevated,
    surfaceContainerHighest = Color(0xFF28336A),
    outline = BorderDark,
    outlineVariant = Color(0xFF1E264D),
    error = RoseDanger,
    onError = PureWhite,
)

private val GoalTrackLightColorScheme = lightColorScheme(
    primary = RoyalPurple,
    onPrimary = PureWhite,
    primaryContainer = LavenderTint,
    onPrimaryContainer = DeepNavy,
    secondary = DeepNavy,
    onSecondary = PureWhite,
    secondaryContainer = LavenderMist,
    onSecondaryContainer = RoyalPurple,
    tertiary = EmeraldSuccess,
    onTertiary = PureWhite,
    background = SlateWhite,
    onBackground = NeutralTextPrimary,
    surface = PureWhite,
    onSurface = NeutralTextPrimary,
    surfaceVariant = Color(0xFFEEF1F8),
    onSurfaceVariant = NeutralTextSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF6F7FC),
    surfaceContainer = Color(0xFFF1F3FA),
    surfaceContainerHigh = Color(0xFFEAEDF6),
    surfaceContainerHighest = Color(0xFFE1E5F0),
    outline = BorderLight,
    outlineVariant = Color(0xFFEAEFF6),
    error = RoseDanger,
    onError = PureWhite,
)

val GoalTrackShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GoalTrackTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) GoalTrackDarkColorScheme else GoalTrackLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = GoalTrackShapes,
        content = content,
    )
}
