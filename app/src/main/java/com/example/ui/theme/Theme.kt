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

private val LightColorScheme = lightColorScheme(
    primary = SaffronOrange,
    onPrimary = PureWhite,
    primaryContainer = SoftApricot,
    onPrimaryContainer = DeepFlameOrange,
    secondary = WarmAmber,
    onSecondary = RichEspresso,
    secondaryContainer = GoldenTurmeric,
    onSecondaryContainer = RichEspresso,
    tertiary = BasilGreen,
    onTertiary = PureWhite,
    tertiaryContainer = BasilGreenContainer,
    onTertiaryContainer = BasilGreen,
    background = WarmCream,
    onBackground = RichEspresso,
    surface = PureWhite,
    onSurface = RichEspresso,
    surfaceVariant = SoftSand,
    onSurfaceVariant = WarmCocoa,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder,
    error = CrimsonRed,
    onError = PureWhite,
    errorContainer = CrimsonRedContainer,
    onErrorContainer = CrimsonRed
)

private val DarkColorScheme = darkColorScheme(
    primary = SaffronOrange,
    onPrimary = PureWhite,
    primaryContainer = DeepFlameOrange,
    onPrimaryContainer = PureWhite,
    secondary = WarmAmber,
    onSecondary = RichEspresso,
    secondaryContainer = Color(0xFF4A3600),
    onSecondaryContainer = GoldenTurmeric,
    tertiary = Color(0xFF66BB6A),
    onTertiary = RichEspresso,
    background = DarkBackground,
    onBackground = LightCreamText,
    surface = DarkSurface,
    onSurface = LightCreamText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFD6C6B8),
    outline = Color(0xFF4A3B2E),
    error = Color(0xFFEF5350),
    onError = PureWhite
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyFoodKitchenTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
