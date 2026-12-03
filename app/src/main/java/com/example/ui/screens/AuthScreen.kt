package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.StatusCritical

@Composable
fun AuthScreen(
  isLoading: Boolean,
  errorMessage: String?,
  onSignInClick: () -> Unit,
  onOpenTerms: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showFeatures by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { showFeatures = true }

  val infinite = rememberInfiniteTransition(label = "auth_logo_orbit")
  val orbitAngle by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
    label = "auth_orbit_angle",
  )

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF10241E), ObsidianVoid)
          )
        )
        .windowInsetsPadding(WindowInsets.safeDrawing),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier =
        Modifier
          .weight(1f)
          .fillMaxWidth()
          .widthIn(max = 460.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val pad = 3.dp.toPx()
          drawArc(
            brush = Brush.sweepGradient(listOf(NeonCyan, CobaltPrimary, PurpleBright, NeonCyan)),
            startAngle = orbitAngle,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(size.width - pad * 2, size.height - pad * 2),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
          )
        }
        Image(
          painter = painterResource(id = R.drawable.img_futuristic_splash_core),
          contentDescription = "StockPulse AI Futuristic Emblem",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(92.dp).clip(CircleShape),
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = stringResource(R.string.sign_in_title),
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.ExtraBold,
          color = Color.White,
          textAlign = TextAlign.Center,
        )
        Text(
          text = stringResource(R.string.sign_in_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }

      AnimatedVisibility(
        visible = showFeatures,
        enter = fadeIn() + slideInVertically { it / 6 },
      ) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = ObsidianSurface.copy(alpha = 0.92f),
          border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.28f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureRow(
              icon = Icons.Filled.Apartment,
              accent = NeonCyan,
              title = "Multi-Warehouse & Bin Command",
              subtitle = "Track facilities, rack bins, live stock distribution, and transfers.",
            )
            FeatureRow(
              icon = Icons.Filled.QrCodeScanner,
              accent = CobaltBright,
              title = "Live Camera Barcode & QR Scanner",
              subtitle = "Scan SKUs directly to adjust counts or register new products.",
            )
            FeatureRow(
              icon = Icons.Filled.AutoAwesome,
              accent = PurpleBright,
              title = "Optional Gemini AI (Your Own Tokens)",
              subtitle = "Add your own free AI Studio key or run full inventory & GST tools without AI.",
            )
            FeatureRow(
              icon = Icons.Filled.CloudDone,
              accent = Color(0xFF10B981),
              title = "Personal User ID & Cloud Sync",
              subtitle = "Clean workspace scoped to your account—no pre-loaded fake data.",
            )
          }
        }
      }
    }

    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .widthIn(max = 460.dp)
          .padding(horizontal = 24.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (!errorMessage.isNullOrBlank()) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = StatusCritical.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.45f)),
        ) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFFFB4C0),
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Button(
        onClick = onSignInClick,
        enabled = !isLoading,
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = NeonCyan,
            contentColor = ObsidianVoid,
            disabledContainerColor = NeonCyan.copy(alpha = 0.45f),
            disabledContentColor = ObsidianVoid,
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = ObsidianVoid,
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = "Connecting to Google...",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        } else {
          Text(
            text = stringResource(R.string.sign_in_google_button),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }

      TextButton(
        onClick = onOpenTerms,
        modifier = Modifier.align(Alignment.CenterHorizontally).testTag("auth_view_terms_button"),
      ) {
        Text(
          text = "View Vibe-Coded Terms, Privacy & MIT License",
          style = MaterialTheme.typography.labelMedium,
          color = NeonCyan,
        )
      }
    }
  }
}

@Composable
private fun FeatureRow(
  icon: ImageVector,
  accent: Color,
  title: String,
  subtitle: String,
) {
  Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = accent.copy(alpha = 0.14f),
      border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.padding(8.dp).size(20.dp),
      )
    }
    Column {
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
