package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IdleFantasyColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = OnGold,
    primaryContainer = GoldContainer,
    onPrimaryContainer = PaleGold,
    secondary = EmeraldRune,
    onSecondary = OnEmerald,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldRune,
    tertiary = AstralTeal,
    onTertiary = OnEmerald,
    tertiaryContainer = AstralContainer,
    onTertiaryContainer = AstralTeal,
    error = CrimsonEmber,
    onError = OnGold,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonEmber,
    background = ObsidianBg,
    onBackground = ParchmentWhite,
    surface = ObsidianSurface,
    onSurface = ParchmentWhite,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MistGrey,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = SlateBorder
)

val IdleFantasyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IdleFantasyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = IdleFantasyColorScheme,
        typography = AppTypography,
        shapes = IdleFantasyShapes,
        content = content
    )
}
