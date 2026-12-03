package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.PurpleTertiary
import com.example.ui.theme.StatusHealthy
import java.util.Calendar
import java.util.Locale

@Composable
fun StockPulseSplashScreen(
  statusLabel: String = "INITIALIZING NEURAL LOGISTICS",
  modifier: Modifier = Modifier,
) {
  val infinite = rememberInfiniteTransition(label = "splash_orbit")
  val outerAngle by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
    label = "outer_angle",
  )
  val innerAngle by infinite.animateFloat(
    initialValue = 360f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
    label = "inner_angle",
  )
  val pulse by infinite.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.05f,
    animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "pulse",
  )
  var appeared by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { appeared = true }
  val entranceAlpha by animateFloatAsState(
    targetValue = if (appeared) 1f else 0f,
    animationSpec = tween(550),
    label = "splash_alpha",
  )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.radialGradient(
            colors = listOf(Color(0xFF112E26), ObsidianVoid),
            radius = 900f,
          )
        )
        .alpha(entranceAlpha)
        .testTag("stockpulse_splash_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp),
      modifier = Modifier.padding(horizontal = 32.dp),
    ) {
      Box(modifier = Modifier.size(192.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val stroke = 3.dp.toPx()
          val pad1 = 6.dp.toPx()
          drawArc(
            brush = Brush.sweepGradient(listOf(NeonCyan, CobaltPrimary, Color.Transparent, NeonCyan)),
            startAngle = outerAngle,
            sweepAngle = 220f,
            useCenter = false,
            topLeft = Offset(pad1, pad1),
            size = Size(size.width - pad1 * 2, size.height - pad1 * 2),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
          )
          val pad2 = 18.dp.toPx()
          drawArc(
            brush = Brush.sweepGradient(listOf(PurpleBright, Color.Transparent, CobaltBright, PurpleBright)),
            startAngle = innerAngle,
            sweepAngle = 175f,
            useCenter = false,
            topLeft = Offset(pad2, pad2),
            size = Size(size.width - pad2 * 2, size.height - pad2 * 2),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
          )
        }

        Image(
          painter = painterResource(id = R.drawable.img_futuristic_splash_core),
          contentDescription = "StockPulse AI Core Logo",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier
              .size(134.dp)
              .scale(pulse)
              .clip(CircleShape),
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "STOCKPULSE AI",
          style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 2.sp),
          fontWeight = FontWeight.ExtraBold,
          color = Color.White,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "MULTI-WAREHOUSE NEURAL COMMAND",
          style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
          color = NeonCyan,
          textAlign = TextAlign.Center,
        )
      }

      Surface(
        shape = RoundedCornerShape(999.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PulsingTelemetryDot(color = NeonCyan, size = 8.dp)
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
fun PulsingTelemetryDot(
  color: Color = StatusHealthy,
  size: Dp = 8.dp,
  modifier: Modifier = Modifier,
) {
  val infinite = rememberInfiniteTransition(label = "telemetry_dot")
  val scale by infinite.animateFloat(
    initialValue = 0.85f,
    targetValue = 1.35f,
    animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "dot_scale",
  )
  val glowAlpha by infinite.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.85f,
    animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "dot_alpha",
  )
  Box(modifier = modifier.size(size * 1.6f), contentAlignment = Alignment.Center) {
    Box(
      modifier =
        Modifier
          .size(size * 1.5f)
          .scale(scale)
          .clip(CircleShape)
          .background(color.copy(alpha = glowAlpha * 0.4f))
    )
    Box(
      modifier =
        Modifier
          .size(size)
          .clip(CircleShape)
          .background(color)
    )
  }
}

@Composable
fun WelcomeHeroBanner(
  userName: String,
  warehouseCount: Int,
  skuCount: Int,
  totalUnits: Int,
  onScanClick: () -> Unit,
  onOpenHubsClick: () -> Unit,
  onAutoOrderClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val greeting = remember {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    when {
      hour < 12 -> "Good morning"
      hour < 17 -> "Good afternoon"
      else -> "Good evening"
    }
  }
  val firstName = remember(userName) {
    userName.trim().substringBefore(" ").ifBlank { "Commander" }
  }

  val infinite = rememberInfiniteTransition(label = "hero_border")
  val borderShift by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing)),
    label = "border_shift",
  )
  val heroBorderBrush =
    Brush.linearGradient(
      colors =
        if (borderShift < 0.5f) listOf(NeonCyan.copy(alpha = 0.7f), CobaltPrimary.copy(alpha = 0.5f), PurpleTertiary.copy(alpha = 0.7f))
        else listOf(PurpleTertiary.copy(alpha = 0.7f), NeonCyan.copy(alpha = 0.7f), CobaltPrimary.copy(alpha = 0.5f))
    )

  var bannerVisible by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { bannerVisible = true }

  AnimatedVisibility(
    visible = bannerVisible,
    enter =
      fadeIn(tween(280)) +
        slideInVertically(
          animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
        ) { -it / 10 },
    modifier = modifier.fillMaxWidth(),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().testTag("welcome_hero_banner"),
      shape = RoundedCornerShape(22.dp),
      color = ObsidianSurface,
      border = BorderStroke(1.5.dp, heroBorderBrush),
    ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_futuristic_command_hero),
        contentDescription = "Futuristic logistics command warehouse",
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize().alpha(0.42f),
      )
      Box(
        modifier =
          Modifier
            .matchParentSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  ObsidianVoid.copy(alpha = 0.58f),
                  ObsidianVoid.copy(alpha = 0.88f),
                  ObsidianSurface.copy(alpha = 0.96f),
                )
              )
            )
      )

      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = NeonCyan.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              PulsingTelemetryDot(color = StatusHealthy, size = 7.dp)
              Text(
                text = "LIVE SYNC · $warehouseCount HUBS · $skuCount SKUS",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = NeonCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "$greeting, $firstName",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              if (skuCount == 0) {
                "Welcome to StockPulse AI. Add warehouses, scan barcodes, and orchestrate live stock."
              } else {
                "Commanding $totalUnits active units across $warehouseCount warehouse hub(s) in real time."
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onScanClick,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = NeonCyan,
                contentColor = ObsidianVoid,
              ),
            modifier = Modifier.weight(1f).testTag("hero_scan_button"),
          ) {
            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("Scan", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onOpenHubsClick,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            border = BorderStroke(1.dp, CobaltBright.copy(alpha = 0.6f)),
            modifier = Modifier.weight(1f).testTag("hero_hubs_button"),
          ) {
            Icon(Icons.Filled.Apartment, contentDescription = null, tint = CobaltBright, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("Hubs", maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White)
          }
          OutlinedButton(
            onClick = onAutoOrderClick,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            border = BorderStroke(1.dp, PurpleBright.copy(alpha = 0.6f)),
            modifier = Modifier.weight(1f).testTag("hero_auto_order_button"),
          ) {
            Icon(Icons.Filled.Bolt, contentDescription = null, tint = PurpleBright, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Auto-PO", maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White)
          }
        }
      }
    }
  }
  }
}

private data class HtmlGalleryItem(
  @DrawableRes val imageRes: Int,
  val title: String,
  val tag: String,
  val categoryFilter: String?,
)

@Composable
fun HtmlVisualShowcaseRow(
  onSelectCategory: (String?) -> Unit,
  onOpenHubs: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cards = remember {
    listOf(
      HtmlGalleryItem(R.drawable.img_html_warehouse_banner, "Facility Racks", "MULTI-HUB", null),
      HtmlGalleryItem(R.drawable.img_html_electronics, "Electronics Bay", "TECH", "Electronics"),
      HtmlGalleryItem(R.drawable.img_html_electronics_alt, "Smart Devices", "HARDWARE", "Electronics"),
      HtmlGalleryItem(R.drawable.img_html_stationery, "Stationery Zone", "SUPPLIES", "Stationery"),
    )
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Warehouse & Category Zones",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = "Visual Matrix",
        style = MaterialTheme.typography.labelSmall,
        color = NeonCyan,
      )
    }
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(cards, key = { it.title }) { card ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = ObsidianSurface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
          modifier =
            Modifier
              .width(146.dp)
              .height(104.dp)
              .clickable {
                if (card.categoryFilter == null) onOpenHubs()
                else onSelectCategory(card.categoryFilter)
              },
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            Image(
              painter = painterResource(id = card.imageRes),
              contentDescription = card.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.88f))
                    )
                  )
                  .padding(10.dp),
              contentAlignment = Alignment.BottomStart,
            ) {
              Column {
                Text(
                  text = card.tag,
                  style = MaterialTheme.typography.labelSmall,
                  color = NeonCyan,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                )
                Text(
                  text = card.title,
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

@DrawableRes
fun categoryThumbnailRes(category: String, sku: String): Int {
  val normCat = category.lowercase(Locale.US)
  val normSku = sku.lowercase(Locale.US)
  return when {
    normCat.contains("elec") || normCat.contains("tech") || normSku.startsWith("el") -> {
      if (sku.hashCode() % 2 == 0) R.drawable.img_html_electronics
      else R.drawable.img_html_electronics_alt
    }
    normCat.contains("stat") || normCat.contains("office") || normCat.contains("paper") || normSku.startsWith("st") ->
      R.drawable.img_html_stationery
    normCat.contains("ware") || normCat.contains("hard") || normCat.contains("tool") ->
      R.drawable.img_html_warehouse_banner
    else -> R.drawable.img_html_electronics_alt
  }
}

@Composable
fun EmptyStateShowcaseCard(
  title: String,
  body: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_catalog_art),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(14.dp)),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (actionLabel != null && onAction != null) {
        Button(
          onClick = onAction,
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(actionLabel, maxLines = 1)
        }
      }
    }
  }
}
