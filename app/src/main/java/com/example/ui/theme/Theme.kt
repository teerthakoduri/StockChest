package com.example.ui.theme

import android.os.Build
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalToggleDarkTheme = staticCompositionLocalOf<(() -> Unit)?> { null }

private val DarkColorScheme =
  darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = OrangeBright,
    onSecondary = ObsidianVoid,
    secondaryContainer = OrangeContainerDark,
    onSecondaryContainer = OrangeContainerLight,
    tertiary = PurpleBright,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = Color(0xFFF2F7F5),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF8FCFA),
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = Color(0xFFB2C7BF),
    outline = ObsidianOutline,
    error = StatusCritical,
    errorContainer = Color(0xFF4C0519),
    onErrorContainer = Color(0xFFFFE4E6),
  )

private val LightColorScheme =
  lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFFEA580C),
    onSecondary = Color.White,
    secondaryContainer = OrangeContainerLight,
    onSecondaryContainer = Color(0xFF7C2D12),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = BgLight,
    onBackground = InkDark,
    surface = SurfaceLight,
    onSurface = InkDark,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = MutedLight,
    outline = Color(0xFFC0D8CF),
    error = StatusCritical,
    errorContainer = Color(0xFFFFE1E8),
    onErrorContainer = Color(0xFF881337),
  )

val AppShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
  )

@Composable
fun StockPulseTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false,
  onToggleDarkTheme: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  CompositionLocalProvider(
    LocalIsDarkTheme provides darkTheme,
    LocalToggleDarkTheme provides onToggleDarkTheme,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = AppShapes,
      content = content,
    )
  }
}
