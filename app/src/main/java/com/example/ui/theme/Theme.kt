package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GymDarkColorScheme = darkColorScheme(
    primary = VoltLime,
    onPrimary = VoltLimeDark,
    primaryContainer = VoltLimeMuted,
    onPrimaryContainer = VoltLime,
    secondary = SignalTeal,
    onSecondary = GymObsidian,
    secondaryContainer = SignalTealContainer,
    onSecondaryContainer = SignalTeal,
    tertiary = EmberOrange,
    onTertiary = GymObsidian,
    tertiaryContainer = EmberOrangeContainer,
    onTertiaryContainer = EmberOrange,
    background = GymObsidian,
    onBackground = GymChalkWhite,
    surface = GymSlateSurface,
    onSurface = GymChalkWhite,
    surfaceVariant = GymSlateElevated,
    onSurfaceVariant = GymMutedSteel,
    surfaceContainerLowest = GymObsidian,
    surfaceContainerLow = GymSlateSurface,
    surfaceContainer = GymSlateElevated,
    surfaceContainerHigh = GymSlateHighest,
    outline = GymOutline,
    outlineVariant = ColorTokens.SubtleOutline,
    error = DangerCoral,
    onError = GymObsidian,
    errorContainer = DangerCoralContainer,
    onErrorContainer = DangerCoral
)

private val ChalkLightColorScheme = lightColorScheme(
    primary = ForestVolt,
    onPrimary = ChalkSurface,
    primaryContainer = ForestVoltContainer,
    onPrimaryContainer = ForestVolt,
    secondary = EmberDay,
    onSecondary = ChalkSurface,
    secondaryContainer = EmberDayContainer,
    onSecondaryContainer = EmberDay,
    tertiary = EmberDay,
    onTertiary = ChalkSurface,
    tertiaryContainer = EmberDayContainer,
    onTertiaryContainer = EmberDay,
    background = ChalkBg,
    onBackground = ChalkInk,
    surface = ChalkSurface,
    onSurface = ChalkInk,
    surfaceVariant = ChalkElevated,
    onSurfaceVariant = ChalkMuted,
    surfaceContainerLow = ChalkSurface,
    surfaceContainer = ChalkElevated,
    outline = ChalkOutline,
    error = DangerCoral,
    onError = ChalkSurface
)

private object ColorTokens {
    val SubtleOutline = androidx.compose.ui.graphics.Color(0xFF272B34)
}

val QawamShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun QawamTheme(
    darkTheme: Boolean = true,
    isArabic: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GymDarkColorScheme else ChalkLightColorScheme
    val typography = buildAppTypography(isArabic = isArabic)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = QawamShapes,
        content = content
    )
}
