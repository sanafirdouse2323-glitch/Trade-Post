package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromStored(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

val LocalReducedMotion = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = WarmIvory,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = ForestSage,
    onSecondary = WarmIvory,
    secondaryContainer = ForestSageContainer,
    onSecondaryContainer = OnForestSageContainer,
    tertiary = AmberGold,
    onTertiary = WarmIvory,
    tertiaryContainer = AmberGoldContainer,
    onTertiaryContainer = OnAmberGoldContainer,
    background = AlabasterCream,
    onBackground = CharcoalInk,
    surface = WarmIvory,
    onSurface = CharcoalInk,
    surfaceVariant = SoftParchment,
    onSurfaceVariant = WarmSlate,
    surfaceContainerLowest = WarmIvory,
    surfaceContainerLow = AlabasterCream,
    surfaceContainer = SoftParchment,
    surfaceContainerHigh = WarmSand,
    outline = HairlineBorder,
    outlineVariant = WarmSand,
    error = ErrorCrimson,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaLight,
    onPrimary = OnTerracottaContainer,
    primaryContainer = TerracottaDarkContainer,
    onPrimaryContainer = TerracottaContainer,
    secondary = SageLight,
    onSecondary = OnForestSageContainer,
    secondaryContainer = SageDarkContainer,
    onSecondaryContainer = ForestSageContainer,
    tertiary = AmberLight,
    onTertiary = OnAmberGoldContainer,
    tertiaryContainer = AmberDarkContainer,
    onTertiaryContainer = AmberGoldContainer,
    background = EspressoSurface,
    onBackground = LinenInk,
    surface = EspressoCard,
    onSurface = LinenInk,
    surfaceVariant = EspressoElevated,
    onSurfaceVariant = StoneMutedLight,
    surfaceContainerLowest = EspressoSurface,
    surfaceContainerLow = EspressoCard,
    surfaceContainer = EspressoElevated,
    surfaceContainerHigh = ColorTokens.DarkElevatedHigh,
    outline = ColorTokens.DarkOutline,
    outlineVariant = EspressoElevated
)

private object ColorTokens {
    val DarkElevatedHigh = androidx.compose.ui.graphics.Color(0xFF38312C)
    val DarkOutline = androidx.compose.ui.graphics.Color(0xFF473E38)
}

val TradePostShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TradePostTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TradePostTypography,
            shapes = TradePostShapes,
            content = content
        )
    }
}
