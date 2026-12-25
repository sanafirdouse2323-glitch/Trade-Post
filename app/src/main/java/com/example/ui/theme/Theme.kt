package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.model.CardDensity

data class AiAccentColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color
)

private val LightAiAccentColors = AiAccentColors(
    accent = AiIndigoLight,
    container = AiIndigoContainerLight,
    onContainer = OnAiIndigoContainerLight
)

private val DarkAiAccentColors = AiAccentColors(
    accent = AiIndigoDark,
    container = AiIndigoContainerDark,
    onContainer = OnAiIndigoContainerDark
)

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
val LocalHapticsEnabled = staticCompositionLocalOf { true }
val LocalCardDensity = staticCompositionLocalOf { CardDensity.COZY }
val LocalAiAccentColors = staticCompositionLocalOf { LightAiAccentColors }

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
    onError = WarmIvory,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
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
    surfaceContainerHigh = DarkElevatedHigh,
    outline = DarkOutline,
    outlineVariant = EspressoElevated,
    error = ErrorCrimsonDark,
    onError = OnErrorCrimsonDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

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
    dynamicColor: Boolean = false,
    hapticsEnabled: Boolean = true,
    cardDensity: CardDensity = CardDensity.COZY,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val aiAccent = if (darkTheme) DarkAiAccentColors else LightAiAccentColors

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalCardDensity provides cardDensity,
        LocalAiAccentColors provides aiAccent
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TradePostTypography,
            shapes = TradePostShapes,
            content = content
        )
    }
}
