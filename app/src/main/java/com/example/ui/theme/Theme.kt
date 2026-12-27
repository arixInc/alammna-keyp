package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AlamnaColorScheme =
  darkColorScheme(
    primary = ChampagneGold,
    onPrimary = PureBlack,
    primaryContainer = ChampagneGoldContainer,
    onPrimaryContainer = ChampagneGold,
    secondary = ChampagneGoldDim,
    onSecondary = PureBlack,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = SuccessGreen,
    onTertiary = PureBlack,
    background = BackgroundMain,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderDivider,
    outlineVariant = BorderDivider,
    surfaceContainerLowest = PureBlack,
    surfaceContainerLow = BackgroundMain,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    error = ErrorRed,
    onError = PureBlack,
  )

private val AlamnaShapes =
  Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun AlamnaKeypTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = AlamnaColorScheme,
    typography = AppTypography,
    shapes = AlamnaShapes,
    content = content,
  )
}
