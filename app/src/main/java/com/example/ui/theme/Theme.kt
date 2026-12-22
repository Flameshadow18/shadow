package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.remote.findActivity

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun warmScreenBackgroundBrush(isDark: Boolean = LocalIsDarkTheme.current): Brush =
  if (isDark) {
    Brush.verticalGradient(
      colors = listOf(
        DarkGradientTop,
        DarkGradientMiddle,
        DarkGradientBottom
      )
    )
  } else {
    Brush.verticalGradient(
      colors = listOf(
        PureWhiteSurface,
        PureWhiteSurface
      )
    )
  }

@Composable
fun warmHeaderBackgroundBrush(isDark: Boolean = LocalIsDarkTheme.current): Brush =
  if (isDark) {
    Brush.verticalGradient(
      colors = listOf(
        DarkSurfaceVariant.copy(alpha = 0.7f),
        DarkSurface
      )
    )
  } else {
    Brush.verticalGradient(
      colors = listOf(
        PureWhiteSurface,
        PureWhiteSurface
      )
    )
  }

@Composable
fun dyslexiaSyllableColors(isDark: Boolean = LocalIsDarkTheme.current): Pair<Color, Color> =
  if (isDark) DyslexiaSyllableBlueDark to DyslexiaSyllableRedDark
  else DyslexiaSyllableBlue to DyslexiaSyllableRed

private val DarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = Color(0xFF481906),
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = DarkOnPrimaryContainer,
  secondary = Color(0xFFF5B841),
  onSecondary = Color(0xFF452403),
  secondaryContainer = Color(0xFF4E3107),
  onSecondaryContainer = Color(0xFFFEF0D1),
  tertiary = Color(0xFF6FCF97),
  onTertiary = Color(0xFF062E19),
  tertiaryContainer = Color(0xFF16422D),
  onTertiaryContainer = Color(0xFFDDF2E4),
  background = DarkBackground,
  onBackground = DarkTextPrimary,
  surface = DarkSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkTextSecondary,
  surfaceContainerLowest = Color(0xFF18120E),
  surfaceContainerLow = DarkSurface,
  surfaceContainer = Color(0xFF2B211B),
  surfaceContainerHigh = DarkSurfaceVariant,
  surfaceContainerHighest = Color(0xFF42332B),
  outline = Color(0xFF6E5748),
  outlineVariant = Color(0xFF45362C),
  error = Color(0xFFF28B82),
  errorContainer = Color(0xFF7F1D1D),
  onErrorContainer = Color(0xFFFEE2E2)
)

private val LightColorScheme = lightColorScheme(
  primary = SapphirePrimary,
  onPrimary = Color.White,
  primaryContainer = SoftBlueBadgeBg,
  onPrimaryContainer = SoftBlueBadgeText,
  secondary = AmberSecondary,
  onSecondary = Color.White,
  secondaryContainer = AmberContainer,
  onSecondaryContainer = AmberOnContainer,
  tertiary = ForestGreenTertiary,
  onTertiary = Color.White,
  tertiaryContainer = ForestGreenContainer,
  onTertiaryContainer = ForestGreenOnContainer,
  background = CreamBackground,
  onBackground = InkTextPrimary,
  surface = PureWhiteSurface,
  onSurface = InkTextPrimary,
  surfaceVariant = WarmStoneContainer,
  onSurfaceVariant = InkTextSecondary,
  surfaceContainerLowest = PureWhiteSurface,
  surfaceContainerLow = Color(0xFFFAFAFC),
  surfaceContainer = Color(0xFFF5F6F8),
  surfaceContainerHigh = WarmStoneContainer,
  surfaceContainerHighest = Color(0xFFE8EAEE),
  outline = Color(0xFF8C919A),
  outlineVariant = Color(0xFFDADDE2),
  error = MissedRed,
  errorContainer = MissedRedContainer,
  onErrorContainer = Color(0xFF5C100A)
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val view = LocalView.current
  if (!view.isInEditMode) {
    var lastAppliedDarkTheme by remember(view) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(darkTheme, view) {
      if (lastAppliedDarkTheme == null) {
        lastAppliedDarkTheme = darkTheme
        return@LaunchedEffect
      }
      if (lastAppliedDarkTheme != darkTheme) {
        lastAppliedDarkTheme = darkTheme
        val window = view.context.findActivity()?.window
        if (window != null) {
          val controller = WindowCompat.getInsetsController(window, view)
          val wantLightBars = !darkTheme
          if (controller.isAppearanceLightStatusBars != wantLightBars) {
            controller.isAppearanceLightStatusBars = wantLightBars
          }
          if (controller.isAppearanceLightNavigationBars != wantLightBars) {
            controller.isAppearanceLightNavigationBars = wantLightBars
          }
        }
      }
    }
  }

  CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      content = content
    )
  }
}

