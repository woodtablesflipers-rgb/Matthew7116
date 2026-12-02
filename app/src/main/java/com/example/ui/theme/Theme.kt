package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = VoltLime,
    onPrimary = ObsidianBg,
    primaryContainer = Color(0xFF283500),
    onPrimaryContainer = VoltLime,
    secondary = ElectricCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0xFF00363F),
    onSecondaryContainer = ElectricCyan,
    tertiary = EnergyCoral,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4B181A),
    onTertiaryContainer = Color(0xFFFFB4B1),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = SlateBorder,
    outlineVariant = Color(0xFF1F2937),
    error = EnergyCoral,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = VoltDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDFB72),
    onPrimaryContainer = Color(0xFF141E00),
    secondary = CyanDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB4ECFA),
    onSecondaryContainer = Color(0xFF001F26),
    tertiary = Color(0xFFB3261E),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = Color(0xFFC5D0DE)
)

val StrideShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StrideCoachTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StrideTypography,
        shapes = StrideShapes,
        content = content
    )
}
