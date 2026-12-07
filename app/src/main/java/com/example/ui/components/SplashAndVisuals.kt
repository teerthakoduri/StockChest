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
import androidx.compose.ui.draw.shadow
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
  statusLabel: String = "Loading inventory...",
  modifier: Modifier = Modifier,
) {
  var appeared by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { appeared = true }
  val entranceAlpha by animateFloatAsState(
    targetValue = if (appeared) 1f else 0f,
    animationSpec = tween(400),
    label = "splash_alpha",
  )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Color.Transparent)
        .alpha(entranceAlpha)
        .testTag("stockpulse_splash_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp),
      modifier = Modifier.padding(horizontal = 32.dp),
    ) {
      Surface(
        modifier =
          Modifier
            .size(156.dp)
            .shadow(
              elevation = 14.dp,
              shape = CircleShape,
              ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
              spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            ),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.35f),
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.72f)),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          Image(
            painter = painterResource(id = R.drawable.img_stockchest_logo),
            contentDescription = "StockChest Core Logo",
            contentScale = ContentScale.Crop,
            modifier =
              Modifier
                .size(134.dp)
                .clip(CircleShape),
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "StockChest",
          style = MaterialTheme.typography.displaySmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "Multi-Warehouse Inventory & GST",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center,
        )
      }

      GlassClaySurface(
        cornerRadius = 999.dp,
        elevation = 8.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PulsingTelemetryDot(color = MaterialTheme.colorScheme.primary, size = 8.dp)
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelMedium,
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
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(color)
  )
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
  showAutoOrderButton: Boolean = true,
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
    userName.trim().substringBefore(" ").ifBlank { "Owner" }
  }

  GlassClaySurface(
    modifier = modifier.fillMaxWidth().testTag("welcome_hero_banner"),
    cornerRadius = 26.dp,
    elevation = 12.dp,
    accentColor = MaterialTheme.colorScheme.primary,
    contentPadding = PaddingValues(18.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = ClayPillShape,
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PulsingTelemetryDot(color = StatusHealthy, size = 7.dp)
            Text(
              text = "Cloud Sync · $warehouseCount hubs · $skuCount SKUs",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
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
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            if (skuCount == 0) {
              "Welcome to StockChest. Add warehouses, scan barcodes, and track live stock."
            } else {
              "Tracking $totalUnits active units across $warehouseCount warehouse hub(s)."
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
        GlassClayPillButton(
          onClick = onScanClick,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
          modifier = Modifier.weight(1f).testTag("hero_scan_button"),
        ) {
          Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(5.dp))
          Text("Scan", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
        }
        GlassClaySecondaryButton(
          onClick = onOpenHubsClick,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
          modifier = Modifier.weight(1f).testTag("hero_hubs_button"),
        ) {
          Icon(Icons.Filled.Apartment, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(5.dp))
          Text("Hubs", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (showAutoOrderButton) {
          GlassClaySecondaryButton(
            onClick = onAutoOrderClick,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f).testTag("hero_auto_order_button"),
          ) {
            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Auto-PO", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        text = "Quick Filters",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(cards, key = { it.title }) { card ->
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.55f)),
          modifier =
            Modifier
              .width(150.dp)
              .height(106.dp)
              .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
              )
              .clip(RoundedCornerShape(22.dp))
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
                      listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.85f))
                    )
                  )
                  .padding(10.dp),
              contentAlignment = Alignment.BottomStart,
            ) {
              Column {
                Text(
                  text = card.tag,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF93C5FD),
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
  GlassClaySurface(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 26.dp,
    elevation = 10.dp,
    contentPadding = PaddingValues(18.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_catalog_clean),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(18.dp)),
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
        GlassClayPillButton(onClick = onAction) {
          Text(actionLabel, maxLines = 1)
        }
      }
    }
  }
}
