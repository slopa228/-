package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PryatkiColorScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = TextDark,
    primaryContainer = IndigoCardLight,
    onPrimaryContainer = TextWhite,
    secondary = AmberGold,
    onSecondary = TextDark,
    secondaryContainer = IndigoCard,
    onSecondaryContainer = AmberGold,
    tertiary = CoralHot,
    onTertiary = TextWhite,
    background = IndigoDeep,
    onBackground = TextWhite,
    surface = IndigoSurface,
    onSurface = TextWhite,
    surfaceVariant = IndigoCard,
    onSurfaceVariant = TextMuted,
    outline = GlassBorder
)

val PryatkiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun PryatkiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PryatkiColorScheme,
        typography = AppTypography,
        shapes = PryatkiShapes,
        content = content
    )
}
