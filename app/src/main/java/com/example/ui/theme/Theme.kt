package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val DarkColorScheme =
  darkColorScheme(
    primary = AiraDarkPrimary,
    onPrimary = AiraDarkOnPrimary,
    primaryContainer = AiraDarkPrimaryContainer,
    onPrimaryContainer = AiraDarkOnPrimaryContainer,
    secondary = AiraDarkSecondary,
    onSecondary = AiraDarkOnSecondary,
    secondaryContainer = AiraDarkSecondaryContainer,
    onSecondaryContainer = AiraDarkOnSecondaryContainer,
    tertiary = AiraDarkTertiary,
    onTertiary = AiraDarkOnTertiary,
    background = AiraDarkBackground,
    onBackground = AiraDarkOnBackground,
    surface = AiraDarkSurface,
    onSurface = AiraDarkOnSurface,
    surfaceVariant = AiraDarkSurfaceVariant,
    onSurfaceVariant = AiraDarkOnSurfaceVariant,
    outline = AiraDarkOutline,
    outlineVariant = AiraDarkOutlineVariant,
    error = AiraDarkError,
    onError = AiraDarkOnError,
    errorContainer = AiraDarkErrorContainer,
    onErrorContainer = AiraDarkOnErrorContainer,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = AiraLightPrimary,
    onPrimary = AiraLightOnPrimary,
    primaryContainer = AiraLightPrimaryContainer,
    onPrimaryContainer = AiraLightOnPrimaryContainer,
    secondary = AiraLightSecondary,
    onSecondary = AiraLightOnSecondary,
    secondaryContainer = AiraLightSecondaryContainer,
    onSecondaryContainer = AiraLightOnSecondaryContainer,
    tertiary = AiraLightTertiary,
    onTertiary = AiraLightOnTertiary,
    background = AiraLightBackground,
    onBackground = AiraLightOnBackground,
    surface = AiraLightSurface,
    onSurface = AiraLightOnSurface,
    surfaceVariant = AiraLightSurfaceVariant,
    onSurfaceVariant = AiraLightOnSurfaceVariant,
    outline = AiraLightOutline,
    outlineVariant = AiraLightOutlineVariant,
    error = AiraLightError,
    onError = AiraLightOnError,
    errorContainer = AiraLightErrorContainer,
    onErrorContainer = AiraLightOnErrorContainer,
  )

val AiraShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
  )

@Immutable
data class AiraExtendedColors(
  val isDark: Boolean,
  val glassSurface: Color,
  val glassBorder: Color,
  val userBubbleBrush: Brush,
  val assistantBubbleSurface: Color,
  val backdropBrush: Brush,
  val accentBrush: Brush,
  val glowBrush: Brush,
  val success: Color,
  val warning: Color,
)

val LocalAiraColors =
  staticCompositionLocalOf {
    AiraExtendedColors(
      isDark = true,
      glassSurface = AiraDarkSurface.copy(alpha = 0.78f),
      glassBorder = AiraDarkOutline.copy(alpha = 0.65f),
      userBubbleBrush = AiraBrushes.PrimaryAccent,
      assistantBubbleSurface = AiraDarkSurfaceVariant,
      backdropBrush = AiraBrushes.DarkHeroBackdrop,
      accentBrush = AiraBrushes.PrimaryAccent,
      glowBrush = AiraBrushes.CyanPurpleGlow,
      success = EmeraldSuccess,
      warning = AmberWarning,
    )
  }

@Composable
fun AiraAiTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  content: @Composable () -> Unit,
) {
  val useDark =
    when (themeMode) {
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

  val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
  val extendedColors =
    if (useDark) {
      AiraExtendedColors(
        isDark = true,
        glassSurface = AiraDarkSurface.copy(alpha = 0.84f),
        glassBorder = AiraDarkOutline.copy(alpha = 0.7f),
        userBubbleBrush = AiraBrushes.PrimaryAccent,
        assistantBubbleSurface = AiraDarkSurfaceVariant,
        backdropBrush = AiraBrushes.DarkHeroBackdrop,
        accentBrush = AiraBrushes.PrimaryAccent,
        glowBrush = AiraBrushes.CyanPurpleGlow,
        success = EmeraldSuccess,
        warning = AmberWarning,
      )
    } else {
      AiraExtendedColors(
        isDark = false,
        glassSurface = AiraLightSurface.copy(alpha = 0.92f),
        glassBorder = AiraLightOutline.copy(alpha = 0.8f),
        userBubbleBrush = AiraBrushes.PrimaryAccent,
        assistantBubbleSurface = AiraLightSurfaceElevated,
        backdropBrush = AiraBrushes.LightHeroBackdrop,
        accentBrush = AiraBrushes.PrimaryAccent,
        glowBrush = AiraBrushes.CyanPurpleGlow,
        success = EmeraldSuccess,
        warning = AmberWarning,
      )
    }

  CompositionLocalProvider(LocalAiraColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AiraTypography,
      shapes = AiraShapes,
      content = content,
    )
  }
}
