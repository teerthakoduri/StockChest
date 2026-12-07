package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassDarkEnd
import com.example.ui.theme.GlassDarkMid
import com.example.ui.theme.GlassDarkStart
import com.example.ui.theme.GlassLightEnd
import com.example.ui.theme.GlassLightMid
import com.example.ui.theme.GlassLightStart
import com.example.ui.theme.LocalIsDarkTheme

val ClayDialogShape = RoundedCornerShape(28.dp)
val ClayCardShape = RoundedCornerShape(24.dp)
val ClayInputShape = RoundedCornerShape(18.dp)
val ClayPillShape = RoundedCornerShape(999.dp)

@Composable
fun GlassClayBackdrop(
  modifier: Modifier = Modifier,
  isDarkTheme: Boolean = LocalIsDarkTheme.current,
) {
  val gradientColors =
    if (isDarkTheme) listOf(GlassDarkStart, GlassDarkMid, GlassDarkEnd)
    else listOf(GlassLightStart, GlassLightMid, GlassLightEnd)

  Box(
    modifier = modifier.fillMaxSize().background(Brush.linearGradient(colors = gradientColors))
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      if (isDarkTheme) {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0x5238BDF8), Color(0x1E2DD4BF), Color.Transparent),
              center = Offset(w * 0.14f, h * 0.10f),
              radius = w * 0.72f,
            ),
          center = Offset(w * 0.14f, h * 0.10f),
          radius = w * 0.72f,
        )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0x478B5CF6), Color(0x1860A5FA), Color.Transparent),
              center = Offset(w * 0.90f, h * 0.28f),
              radius = w * 0.68f,
            ),
          center = Offset(w * 0.90f, h * 0.28f),
          radius = w * 0.68f,
        )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0x3D2DD4BF), Color(0x1438BDF8), Color.Transparent),
              center = Offset(w * 0.42f, h * 0.88f),
              radius = w * 0.78f,
            ),
          center = Offset(w * 0.42f, h * 0.88f),
          radius = w * 0.78f,
        )
      } else {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0x8C93C5FD), Color(0x30BFDBFE), Color.Transparent),
              center = Offset(w * 0.10f, h * 0.08f),
              radius = w * 0.76f,
            ),
          center = Offset(w * 0.10f, h * 0.08f),
          radius = w * 0.76f,
        )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0x8CFED7AA), Color(0x38FDE68A), Color.Transparent),
              center = Offset(w * 0.92f, h * 0.22f),
              radius = w * 0.72f,
            ),
          center = Offset(w * 0.92f, h * 0.22f),
          radius = w * 0.72f,
        )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0x80A7F3D0), Color(0x2EA5F3FC), Color.Transparent),
              center = Offset(w * 0.46f, h * 0.88f),
              radius = w * 0.80f,
            ),
          center = Offset(w * 0.46f, h * 0.88f),
          radius = w * 0.80f,
        )
      }
    }
  }
}

@Composable
fun GlassClaySurface(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  elevation: Dp = 10.dp,
  accentColor: Color? = null,
  onClick: (() -> Unit)? = null,
  contentPadding: PaddingValues = PaddingValues(0.dp),
  content: @Composable BoxScope.() -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val shape: Shape = RoundedCornerShape(cornerRadius)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (onClick != null && isPressed) 0.97f else 1f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
      label = "clay_card_scale",
    )

  val baseFill =
    when {
      accentColor != null && isDark -> accentColor.copy(alpha = 0.20f)
      accentColor != null -> Color.White.copy(alpha = 0.46f)
      isDark -> Color(0xFF1E294A).copy(alpha = 0.54f)
      else -> Color.White.copy(alpha = 0.46f)
    }

  val borderBrush =
    Brush.linearGradient(
      colors =
        if (isDark) {
          listOf(
            Color.White.copy(alpha = 0.30f),
            accentColor?.copy(alpha = 0.32f) ?: Color.White.copy(alpha = 0.14f),
          )
        } else {
          listOf(
            Color.White.copy(alpha = 0.86f),
            accentColor?.copy(alpha = 0.36f) ?: Color.White.copy(alpha = 0.42f),
          )
        }
    )

  val outerShadowColor =
    if (isDark) Color(0xFF020617).copy(alpha = 0.55f)
    else Color(0xFF2563EB).copy(alpha = 0.15f)

  val innerHighlight =
    if (isDark) Color.White.copy(alpha = 0.18f)
    else Color.White.copy(alpha = 0.80f)
  val innerDepth =
    if (isDark) Color(0xFF020617).copy(alpha = 0.42f)
    else Color(0xFF94A3B8).copy(alpha = 0.22f)

  val surfaceModifier =
    modifier
      .scale(scale)
      .shadow(
        elevation = if (onClick != null && isPressed) 4.dp else elevation,
        shape = shape,
        ambientColor = outerShadowColor,
        spotColor = outerShadowColor,
      )
      .clip(shape)
      .then(
        if (onClick != null) {
          Modifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            onClick = onClick,
          )
        } else {
          Modifier
        }
      )

  Surface(
    modifier = surfaceModifier,
    shape = shape,
    color = baseFill,
    border = BorderStroke(1.dp, borderBrush),
  ) {
    Box(
      modifier =
        Modifier
          .drawWithContent {
            drawContent()
            val strokePx = 2.5.dp.toPx()
            val inset = strokePx * 0.5f
            val r = (cornerRadius.toPx() - inset).coerceAtLeast(0f)
            drawRoundRect(
              brush =
                Brush.linearGradient(
                  colors = listOf(innerHighlight, Color.Transparent, innerDepth),
                  start = Offset.Zero,
                  end = Offset(size.width, size.height),
                ),
              topLeft = Offset(inset, inset),
              size = Size(size.width - strokePx, size.height - strokePx),
              cornerRadius = CornerRadius(r, r),
              style = Stroke(width = strokePx),
            )
          }
          .padding(contentPadding),
      content = content,
    )
  }
}

@Composable
fun GlassClayPillButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  containerColor: Color = MaterialTheme.colorScheme.primary,
  contentColor: Color = Color.White,
  contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.95f else 1f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
      label = "clay_btn_scale",
    )

  Button(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interactionSource,
    shape = ClayPillShape,
    contentPadding = contentPadding,
    colors =
      ButtonDefaults.buttonColors(
        containerColor = containerColor,
        contentColor = contentColor,
      ),
    elevation =
      ButtonDefaults.buttonElevation(
        defaultElevation = 6.dp,
        pressedElevation = 2.dp,
      ),
    modifier = modifier.scale(scale),
    content = content,
  )
}

@Composable
fun GlassClaySecondaryButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.95f else 1f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
      label = "clay_sec_btn_scale",
    )

  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interactionSource,
    shape = ClayPillShape,
    contentPadding = contentPadding,
    colors =
      ButtonDefaults.outlinedButtonColors(
        containerColor = if (isDark) Color(0x5523325E) else Color(0x88FFFFFF),
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    border = BorderStroke(1.dp, if (isDark) Color(0x45FFFFFF) else Color(0xB3FFFFFF)),
    modifier = modifier.scale(scale),
    content = content,
  )
}

@Composable
fun glassOutlinedTextFieldColors(): TextFieldColors {
  val isDark = LocalIsDarkTheme.current
  val wellColor = if (isDark) Color(0x880F172C) else Color(0x99F1F6FF)
  val borderIdle = if (isDark) Color(0x3DFFFFFF) else Color(0xBFFFFFFF)
  return OutlinedTextFieldDefaults.colors(
    focusedContainerColor = wellColor,
    unfocusedContainerColor = wellColor,
    disabledContainerColor = wellColor.copy(alpha = 0.5f),
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = borderIdle,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
fun glassDialogContainerColor(): Color {
  val isDark = LocalIsDarkTheme.current
  return if (isDark) Color(0xEE182242) else Color(0xF0F4F8FF)
}
