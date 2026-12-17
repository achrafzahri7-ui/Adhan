package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = Color.White,
  primaryContainer = EmeraldContainer,
  onPrimaryContainer = OnEmeraldContainer,
  secondary = GoldSecondary,
  onSecondary = Color.White,
  secondaryContainer = GoldContainer,
  onSecondaryContainer = OnGoldContainer,
  tertiary = SageTertiary,
  onTertiary = Color.White,
  tertiaryContainer = SageContainer,
  onTertiaryContainer = OnSageContainer,
  background = IvoryBackground,
  onBackground = OnIvoryText,
  surface = IvorySurface,
  onSurface = OnIvoryText,
  surfaceVariant = IvorySurfaceVariant,
  onSurfaceVariant = OnIvoryMuted,
  surfaceContainerLowest = CardWhite,
  surfaceContainerLow = Color(0xFFF6F2E8),
  surfaceContainer = Color(0xFFF0EADF),
  surfaceContainerHigh = Color(0xFFE9E2D4),
  outline = OutlineWarm,
)

private val DarkColors = darkColorScheme(
  primary = EmeraldDarkPrimary,
  onPrimary = OnEmeraldDark,
  primaryContainer = EmeraldDarkContainer,
  onPrimaryContainer = OnEmeraldDarkContainer,
  secondary = GoldDarkSecondary,
  onSecondary = OnGoldDark,
  secondaryContainer = GoldDarkContainer,
  onSecondaryContainer = OnGoldDarkContainer,
  tertiary = Color(0xFF8BD8B9),
  onTertiary = Color(0xFF043827),
  background = NightBackground,
  onBackground = OnNightText,
  surface = NightSurface,
  onSurface = OnNightText,
  surfaceVariant = NightSurfaceVariant,
  onSurfaceVariant = OnNightMuted,
  surfaceContainerLowest = Color(0xFF0B1814),
  surfaceContainerLow = Color(0xFF11231D),
  surfaceContainer = Color(0xFF152A23),
  surfaceContainerHigh = Color(0xFF1B342C),
  outline = OutlineNight,
)

val PrayerShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PrayerTimesTheme(
  themeMode: String = "system",
  content: @Composable () -> Unit,
) {
  val darkTheme = when (themeMode) {
    "dark" -> true
    "light" -> false
    else -> isSystemInDarkTheme()
  }

  val colorScheme = if (darkTheme) DarkColors else LightColors

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = PrayerTypography,
      shapes = PrayerShapes,
      content = content,
    )
  }
}
