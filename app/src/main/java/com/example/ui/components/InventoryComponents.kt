package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DeliveryVehicle
import com.example.data.local.InventoryItem
import com.example.data.local.StockHealth
import com.example.data.local.WorkspaceRole
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalToggleDarkTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeSecondary
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.PurpleTertiary
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusWarning
import com.example.util.IndiaFormat
import kotlin.math.roundToInt

@Composable
fun UserIdentityBanner(
  userId: String,
  userName: String,
  userEmail: String,
  workspaceTitle: String = "",
  activeRole: WorkspaceRole = WorkspaceRole.OWNER,
  isPreviewRole: Boolean = false,
  onOpenProfile: () -> Unit,
  onSignOut: () -> Unit,
  onOpenTeamAccess: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val isDarkTheme = LocalIsDarkTheme.current
  val onToggleTheme = LocalToggleDarkTheme.current
  val primary = MaterialTheme.colorScheme.primary
  val roleColor =
    when (activeRole) {
      WorkspaceRole.OWNER -> primary
      WorkspaceRole.MANAGER -> StatusHealthy
      WorkspaceRole.EMPLOYEE -> StatusWarning
    }
  val roleTagText =
    if (isPreviewRole) "${activeRole.label.uppercase()} PREVIEW"
    else activeRole.label.uppercase()
  val shortUid = remember(userId) {
    if (userId.length > 10) "${userId.take(6)}...${userId.takeLast(4)}" else userId
  }

  Surface(
    onClick = onOpenProfile,
    modifier = modifier.fillMaxWidth().testTag("user_identity_banner"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, primary.copy(alpha = 0.28f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(contentAlignment = Alignment.BottomEnd) {
        Icon(
          imageVector = Icons.Filled.AccountCircle,
          contentDescription = "Account Profile",
          tint = primary,
          modifier = Modifier.size(32.dp),
        )
        PulsingTelemetryDot(color = StatusHealthy, size = 7.dp)
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = workspaceTitle.ifBlank { userName.ifBlank { "Signed-in User" } },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = roleColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, roleColor.copy(alpha = 0.4f)),
          ) {
            Text(
              text = roleTagText,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = roleColor,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
              maxLines = 1,
            )
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = primary.copy(alpha = 0.12f),
          ) {
            Text(
              text = "UID: $shortUid",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
              fontWeight = FontWeight.SemiBold,
              color = primary,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              maxLines = 1,
            )
          }
          if (userEmail.isNotBlank()) {
            Text(
              text = userEmail,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      if (onOpenTeamAccess != null) {
        IconButton(
          onClick = onOpenTeamAccess,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("banner_team_access_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Groups,
            contentDescription = "Team, Roles & Workspace",
            tint = primary,
          )
        }
      }
      if (onToggleTheme != null) {
        IconButton(
          onClick = onToggleTheme,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("banner_theme_toggle_button"),
        ) {
          Icon(
            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
            contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
            tint = primary,
          )
        }
      }
      IconButton(
        onClick = onSignOut,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("banner_sign_out_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Logout,
          contentDescription = "Sign out",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun DemoModeBanner(
  activeRole: WorkspaceRole,
  onSelectRole: (WorkspaceRole) -> Unit,
  onResetDemo: () -> Unit,
  onSignInGoogle: () -> Unit,
  onExitDemo: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent = StatusWarning
  Surface(
    modifier = modifier.fillMaxWidth().testTag("demo_mode_banner"),
    color = accent.copy(alpha = 0.13f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Filled.Science,
            contentDescription = "Demo Mode",
            tint = accent,
            modifier = Modifier.size(16.dp),
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = accent,
          ) {
            Text(
              text = "DEMO MODE",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = Color.Black,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              maxLines = 1,
            )
          }
          Text(
            text = "Offline Sample Data",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
          TextButton(
            onClick = onResetDemo,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("demo_reset_button"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(3.dp))
            Text("Reset", style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
          TextButton(
            onClick = onSignInGoogle,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("demo_google_signin_cta"),
          ) {
            Text("Google Sign-In", style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
          TextButton(
            onClick = onExitDemo,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("demo_exit_button"),
          ) {
            Text(
              "Exit",
              style = MaterialTheme.typography.labelSmall,
              color = StatusCritical,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Demo Role:",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        WorkspaceRole.entries.forEach { role ->
          FilterChip(
            selected = activeRole == role,
            onClick = { onSelectRole(role) },
            label = { Text(role.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
            modifier = Modifier.testTag("demo_role_chip_${role.name}"),
          )
        }
      }
    }
  }
}

@Composable
fun GradientKpiGrid(
  totalInventoryValue: Double,
  wellStockedCount: Int,
  totalItemCount: Int,
  lowOrCriticalCount: Int,
  openReorderCount: Int,
  modifier: Modifier = Modifier,
) {
  val animValue by animateFloatAsState(
    targetValue = totalInventoryValue.toFloat(),
    animationSpec = tween(750, easing = FastOutSlowInEasing),
    label = "kpi_val",
  )
  val animLow by animateIntAsState(
    targetValue = lowOrCriticalCount,
    animationSpec = tween(650, easing = FastOutSlowInEasing),
    label = "kpi_low",
  )
  val animHealthy by animateIntAsState(
    targetValue = wellStockedCount,
    animationSpec = tween(650, easing = FastOutSlowInEasing),
    label = "kpi_healthy",
  )
  val animOpen by animateIntAsState(
    targetValue = openReorderCount,
    animationSpec = tween(650, easing = FastOutSlowInEasing),
    label = "kpi_open",
  )

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      GradientKpiCard(
        label = "Stock Value",
        value = IndiaFormat.formatInrCompact(animValue.toDouble()),
        subtitle = "$totalItemCount active SKUs",
        gradient = emptyList(),
        accent = MaterialTheme.colorScheme.primary,
        modifier = Modifier.weight(1f),
      )
      GradientKpiCard(
        label = "Low / Out Alerts",
        value = animLow.toString(),
        subtitle = "Need reorder check",
        gradient = emptyList(),
        accent = StatusWarning,
        modifier = Modifier.weight(1f),
      )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      GradientKpiCard(
        label = "Well Stocked",
        value = "$animHealthy / $totalItemCount",
        subtitle = "Above reorder level",
        gradient = emptyList(),
        accent = StatusHealthy,
        modifier = Modifier.weight(1f),
      )
      GradientKpiCard(
        label = "Open Orders",
        value = animOpen.toString(),
        subtitle = "Pending / Sent POs",
        gradient = emptyList(),
        accent = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun GradientKpiCard(
  label: String,
  value: String,
  subtitle: String,
  @Suppress("UNUSED_PARAMETER") gradient: List<Color>,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun LiveBulletinBar(
  items: List<String>,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) return
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Row(
        modifier =
          Modifier
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Text(
          text = "Updates",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      }
      Row(
        modifier =
          Modifier
            .weight(1f)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEachIndexed { idx, entry ->
          val dotColor =
            when (idx % 3) {
              0 -> MaterialTheme.colorScheme.primary
              1 -> StatusHealthy
              else -> StatusWarning
            }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
            Spacer(Modifier.width(7.dp))
            Text(
              text = entry,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
fun StockHealthDonutCard(
  items: List<InventoryItem>,
  modifier: Modifier = Modifier,
) {
  val total = items.size
  val healthy = items.count { it.health == StockHealth.HEALTHY }
  val out = items.count { it.quantity == 0 }
  val low = (items.size - healthy - out).coerceAtLeast(0)
  val healthyPct = if (total == 0) 0 else ((healthy * 100f) / total).roundToInt()

  var animateStart by remember { mutableStateOf(false) }
  LaunchedEffect(total, healthy, low, out) { animateStart = true }
  val sweepProgress by animateFloatAsState(
    targetValue = if (animateStart) 1f else 0f,
    animationSpec = tween(850, easing = FastOutSlowInEasing),
    label = "donut_sweep",
  )

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = "Stock Health Distribution",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        Box(modifier = Modifier.size(124.dp), contentAlignment = Alignment.Center) {
          val trackBg = MaterialTheme.colorScheme.surfaceVariant
          Canvas(modifier = Modifier.size(116.dp)) {
            val strokeWidth = 17.dp.toPx()
            drawArc(
              color = trackBg,
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              style = Stroke(width = strokeWidth),
            )
            if (total > 0) {
              var startAngle = -90f
              val slices =
                listOf(
                  healthy to StatusHealthy,
                  low to OrangeSecondary,
                  out to StatusCritical,
                )
              slices.forEach { (count, color) ->
                if (count > 0) {
                  val sweep = (count.toFloat() / total) * 360f * sweepProgress
                  drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                  )
                  startAngle += sweep
                }
              }
            }
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = if (total == 0) "--" else "$healthyPct%",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = if (total == 0) "no SKUs" else "healthy",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LegendRow("Well stocked", healthy, StatusHealthy)
          LegendRow("Low stock", low, OrangeSecondary)
          LegendRow("Out of stock", out, StatusCritical)
        }
      }
    }
  }
}

@Composable
private fun LegendRow(label: String, count: Int, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
    Spacer(Modifier.width(8.dp))
    Text(
      text = "$label: ",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = count.toString(),
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun WarehouseZoneGrid(
  items: List<InventoryItem>,
  vehicles: List<DeliveryVehicle> = emptyList(),
  modifier: Modifier = Modifier,
) {
  val grouped = remember(items) { items.groupBy { it.category }.entries.toList() }
  val todayVehicles = remember(vehicles) { vehicles.filter { it.dayOffset == 0 } }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
  ) {
    Column {
      Box(modifier = Modifier.fillMaxWidth().height(92.dp)) {
        Image(
          painter = painterResource(id = R.drawable.img_html_warehouse_banner),
          contentDescription = "Warehouse racks and floor",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().alpha(0.55f),
        )
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(listOf(ObsidianVoid.copy(alpha = 0.35f), ObsidianVoid.copy(alpha = 0.90f)))
              )
              .padding(horizontal = 16.dp, vertical = 12.dp),
          contentAlignment = Alignment.BottomStart,
        ) {
          Column {
            Text(
              text = "Warehouse Floor & Docks",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
            Text(
              text = "Green >= 80% healthy · Amber 60-79% · Red < 60%",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF93C5FD),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (grouped.isEmpty()) {
          Text(
            text = "Add SKUs across categories to light up floor health heatmaps.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            grouped.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                pair.forEach { (category, list) ->
                  val healthyCount = list.count { it.health == StockHealth.HEALTHY }
                  val pct = ((healthyCount * 100f) / list.size.coerceAtLeast(1)).roundToInt()
                  val accent =
                    when {
                      pct >= 80 -> StatusHealthy
                      pct >= 60 -> StatusWarning
                      else -> StatusCritical
                    }
                  Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
                  ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                      Text(
                        text = category,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Spacer(Modifier.height(4.dp))
                      Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = "$pct%",
                          style = MaterialTheme.typography.titleLarge,
                          fontWeight = FontWeight.ExtraBold,
                          color = accent,
                        )
                        Text(
                          text = "${list.size} SKUs",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.padding(bottom = 3.dp),
                        )
                      }
                    }
                  }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
              }
            }
          }
        }

        Text(
          text = "Loading Docks Today",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("D1", "D2", "D3", "D4").forEach { dockName ->
            val dockVehicles = todayVehicles.filter { it.dock == dockName }
            val busy = dockVehicles.isNotEmpty()
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(10.dp),
              color =
                if (busy) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant,
              border =
                if (busy) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)) else null,
            ) {
              Column(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = dockName,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (busy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
                Text(
                  text = if (busy) dockVehicles.first().formattedTime() else "Free",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun InventoryItemCard(
  item: InventoryItem,
  onQuickIncrement: () -> Unit,
  onQuickDecrement: () -> Unit,
  onCardClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val statusColor =
    when (item.health) {
      StockHealth.CRITICAL -> StatusCritical
      StockHealth.LOW -> StatusWarning
      StockHealth.HEALTHY -> StatusHealthy
    }
  val statusLabel =
    when {
      item.quantity == 0 -> "Out"
      item.health == StockHealth.CRITICAL -> "Critical"
      item.health == StockHealth.LOW -> "Low"
      else -> "Healthy"
    }
  val daysToExpiry = item.daysUntilExpiry()
  val thumbRes = remember(item.category, item.sku) { categoryThumbnailRes(item.category, item.sku) }

  Card(
    onClick = onCardClick,
    modifier = modifier.fillMaxWidth().animateContentSize().testTag("inventory_card_${item.sku}"),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.28f)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Image(
          painter = painterResource(id = thumbRes),
          contentDescription = "${item.category} visual thumbnail",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier
              .size(52.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = item.sku,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            Text(
              text = item.category,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (item.autoReorderEnabled) {
              Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = "Auto-reorder enabled",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
            }
            if (daysToExpiry != null && daysToExpiry <= 14) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = StatusWarning.copy(alpha = 0.16f),
              ) {
                Text(
                  text = if (daysToExpiry <= 0) "Exp" else "${daysToExpiry}d",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = StatusWarning,
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                  maxLines = 1,
                )
              }
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val reserveLabel = if (item.reserveQuantity > 0) " · Rsv ${item.reserveQuantity}" else ""
          val batchLabel = if (item.batchCode.isNotBlank()) " · Lot ${item.batchCode}" else ""
          val hsnLabel = if (item.hsnCode.isNotBlank()) " · HSN ${item.hsnCode}" else ""
          Text(
            text = "${item.supplier} · ${item.daysOfCover}d cover$hsnLabel$reserveLabel$batchLabel",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = statusColor.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
        ) {
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = statusColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }

      if (item.warehouseQuantities.isNotEmpty() || item.binLocation.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (item.warehouseQuantities.isEmpty()) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            ) {
              Text(
                text = "Bin ${item.binLocation}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                maxLines = 1,
              )
            }
          } else {
            item.warehouseQuantities.entries.forEach { (wh, qty) ->
              val bin = item.binForWarehouse(wh)
              val label =
                if (bin.isNotBlank()) "$wh · $bin: $qty"
                else "$wh: $qty"
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      val maxScale = maxOf(item.reorderPoint * 2, item.quantity, 10).toFloat()
      val targetFill = (item.quantity / maxScale).coerceIn(0f, 1f)
      val fillFraction by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "stock_fill",
      )
      val thresholdFraction = (item.reorderPoint / maxScale).coerceIn(0.05f, 0.95f)
      val trackColor = MaterialTheme.colorScheme.surfaceVariant
      val markerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)

      Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
        drawRoundRect(
          color = trackColor,
          size = Size(size.width, size.height),
          cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
        )
        if (fillFraction > 0f) {
          drawRoundRect(
            brush = Brush.horizontalGradient(listOf(statusColor.copy(alpha = 0.8f), statusColor)),
            size = Size(size.width * fillFraction, size.height),
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
          )
        }
        val markerX = size.width * thresholdFraction
        drawLine(
          color = markerColor,
          start = Offset(markerX, 0f),
          end = Offset(markerX, size.height),
          strokeWidth = 2.dp.toPx(),
        )
      }

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${item.quantity} units",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
          Text(
            text = "Min ${item.reorderPoint} · Cost ${IndiaFormat.formatInr(item.unitCost)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "MRP ${IndiaFormat.formatInr(item.sellingPrice)} · GST ${item.gstRatePercent}% · ${item.marginPercent}% margin",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilledTonalIconButton(
            onClick = onQuickDecrement,
            enabled = item.quantity > 0,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("dec_${item.sku}"),
            colors =
              IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
              ),
          ) {
            Icon(
              imageVector = Icons.Filled.Remove,
              contentDescription = "Decrease stock for ${item.name}",
            )
          }
          FilledTonalIconButton(
            onClick = onQuickIncrement,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("inc_${item.sku}"),
            colors =
              IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                contentColor = MaterialTheme.colorScheme.primary,
              ),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = "Increase stock for ${item.name}",
            )
          }
        }
      }
    }
  }
}

@Composable
fun DemandTrajectoryChart(
  series: List<Int>,
  modifier: Modifier = Modifier,
) {
  if (series.isEmpty()) return
  val primary = MaterialTheme.colorScheme.primary
  val secondary = OrangeBright
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  val labels = listOf("D1", "D2", "D3", "D4", "D5", "D6", "D7")

  var reveal by remember { mutableStateOf(false) }
  LaunchedEffect(series) { reveal = true }
  val progress by animateFloatAsState(
    targetValue = if (reveal) 1f else 0f,
    animationSpec = tween(750, easing = FastOutSlowInEasing),
    label = "demand_reveal",
  )

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, primary.copy(alpha = 0.28f)),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = "7-Day Aggregate Demand",
            style = MaterialTheme.typography.titleSmall,
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = primary.copy(alpha = 0.16f),
        ) {
          Text(
            text = "Gemini AI",
            style = MaterialTheme.typography.labelSmall,
            color = primary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
      Spacer(Modifier.height(14.dp))
      Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
        val maxVal = (series.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
        val barAreaWidth = size.width / series.size
        val barWidth = barAreaWidth * 0.48f
        val topPad = 12.dp.toPx()
        val usableHeight = size.height - topPad

        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ratio ->
          val y = topPad + usableHeight * (1f - ratio)
          drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
          )
        }

        val linePath = Path()
        series.forEachIndexed { index, value ->
          val barHeight = (value / maxVal) * usableHeight * progress
          val left = index * barAreaWidth + (barAreaWidth - barWidth) / 2f
          val top = size.height - barHeight
          drawRoundRect(
            brush = Brush.verticalGradient(listOf(primary.copy(alpha = 0.85f), primary.copy(alpha = 0.18f))),
            topLeft = Offset(left, top),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
          )
          val center = Offset(index * barAreaWidth + barAreaWidth / 2f, top)
          if (index == 0) linePath.moveTo(center.x, center.y)
          else linePath.lineTo(center.x, center.y)
        }

        drawPath(
          path = linePath,
          color = secondary,
          style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )

        series.forEachIndexed { index, value ->
          val barHeight = (value / maxVal) * usableHeight * progress
          val center = Offset(index * barAreaWidth + barAreaWidth / 2f, size.height - barHeight)
          drawCircle(color = secondary, radius = 4.dp.toPx(), center = center)
        }
      }
      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
      ) {
        series.forEachIndexed { idx, value ->
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = value.toString(),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = labels.getOrElse(idx) { "D${idx + 1}" },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun WarehouseHeroIllustration(
  todayVehicleCount: Int,
  totalUnits: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
  ) {
    Column {
      Canvas(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(98.dp)
            .background(
              Brush.linearGradient(
                listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF1E3A8A))
              )
            )
      ) {
        val w = size.width
        val h = size.height
        val groundY = h * 0.80f

        drawRect(
          color = Color(0xFF0F172A),
          topLeft = Offset(0f, groundY),
          size = Size(w, h - groundY),
        )
        var dashX = 16.dp.toPx()
        while (dashX < w - 16.dp.toPx()) {
          drawLine(
            color = Color(0xFF93C5FD).copy(alpha = 0.7f),
            start = Offset(dashX, groundY + (h - groundY) * 0.5f),
            end = Offset(dashX + 18.dp.toPx(), groundY + (h - groundY) * 0.5f),
            strokeWidth = 2.dp.toPx(),
          )
          dashX += 34.dp.toPx()
        }

        val bLeft = w * 0.06f
        val bWidth = w * 0.52f
        val bTop = h * 0.22f
        drawRoundRect(
          color = Color(0xFF1E293B),
          topLeft = Offset(bLeft, bTop),
          size = Size(bWidth, groundY - bTop),
          cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
        drawRect(
          color = Color(0xFF3B82F6),
          topLeft = Offset(bLeft - 4.dp.toPx(), bTop - 4.dp.toPx()),
          size = Size(bWidth + 8.dp.toPx(), 5.dp.toPx()),
        )
        val bayW = bWidth * 0.23f
        val bayH = (groundY - bTop) * 0.58f
        listOf(0, 1, 2).forEach { idx ->
          val bx = bLeft + bWidth * (0.08f + idx * 0.30f)
          val by = groundY - bayH
          drawRoundRect(
            color = if (idx < todayVehicleCount) Color(0xFF3B82F6).copy(alpha = 0.45f) else Color(0xFF334155),
            topLeft = Offset(bx, by),
            size = Size(bayW, bayH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
          )
          if (idx == 0) {
            drawRect(
              color = Color(0xFF0D9488),
              topLeft = Offset(bx + 4.dp.toPx(), groundY - 14.dp.toPx()),
              size = Size(12.dp.toPx(), 12.dp.toPx()),
            )
            drawRect(
              color = Color(0xFFFBBF24),
              topLeft = Offset(bx + 18.dp.toPx(), groundY - 10.dp.toPx()),
              size = Size(10.dp.toPx(), 10.dp.toPx()),
            )
          }
        }

        val truckX = w * 0.65f
        val cargoW = w * 0.19f
        val cargoH = h * 0.32f
        val cargoTop = groundY - cargoH - 8.dp.toPx()
        drawRoundRect(
          color = Color(0xFFF1F5F9),
          topLeft = Offset(truckX, cargoTop),
          size = Size(cargoW, cargoH),
          cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
        drawRect(
          color = Color(0xFF2563EB),
          topLeft = Offset(truckX, cargoTop + cargoH * 0.55f),
          size = Size(cargoW, 5.dp.toPx()),
        )
        val cabW = w * 0.085f
        val cabH = cargoH * 0.72f
        val cabX = truckX + cargoW + 2.dp.toPx()
        val cabTop = groundY - cabH - 8.dp.toPx()
        drawRoundRect(
          color = Color(0xFF2563EB),
          topLeft = Offset(cabX, cabTop),
          size = Size(cabW, cabH),
          cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        )
        drawRoundRect(
          color = Color(0xFFBFDBFE),
          topLeft = Offset(cabX + cabW * 0.35f, cabTop + 4.dp.toPx()),
          size = Size(cabW * 0.52f, cabH * 0.38f),
          cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )
        val wheelR = 6.dp.toPx()
        listOf(truckX + cargoW * 0.25f, truckX + cargoW * 0.8f, cabX + cabW * 0.55f).forEach { wx ->
          drawCircle(color = Color(0xFF090D0C), radius = wheelR, center = Offset(wx, groundY - 4.dp.toPx()))
          drawCircle(color = Color(0xFF8FB5A8), radius = wheelR * 0.45f, center = Offset(wx, groundY - 4.dp.toPx()))
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Live Floor · $totalUnits shelf units",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "$todayVehicleCount arrival(s) today",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun WeeklySalesAreaCard(
  items: List<InventoryItem>,
  modifier: Modifier = Modifier,
) {
  val chartPrimary = MaterialTheme.colorScheme.primary
  val multipliers = remember { listOf(0.82, 0.90, 0.95, 1.05, 1.20, 1.35, 1.10) }
  val dayLabels = remember { listOf("D-6", "D-5", "D-4", "D-3", "D-2", "Peak", "Today") }
  val dailyBase = remember(items) { items.sumOf { it.dailyUsageRate * it.sellingPrice } }
  val points = remember(dailyBase) { multipliers.map { dailyBase * it } }
  val weeklyTotal = remember(points) { points.sum() }

  var reveal by remember { mutableStateOf(false) }
  LaunchedEffect(items.size) { reveal = true }
  val progress by animateFloatAsState(
    targetValue = if (reveal) 1f else 0f,
    animationSpec = tween(750, easing = FastOutSlowInEasing),
    label = "sales_reveal",
  )

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("7-Day Sales Curve", style = MaterialTheme.typography.titleMedium)
          Text(
            text = "Weekly run-rate ${IndiaFormat.formatInrCompact(weeklyTotal)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.width(8.dp))
        Text(
          text = "${IndiaFormat.formatInrCompact(dailyBase)}/day",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = chartPrimary,
          maxLines = 1,
        )
      }
      Spacer(Modifier.height(12.dp))
      Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
        val maxVal = (points.maxOrNull() ?: 1.0).coerceAtLeast(1.0).toFloat()
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)
        val topPad = 10.dp.toPx()
        val usableH = size.height - topPad - 6.dp.toPx()
        val coords = points.mapIndexed { idx, v ->
          val animY = size.height - ((size.height - (topPad + usableH * (1f - (v.toFloat() / maxVal)))) * progress)
          Offset(idx * stepX, animY)
        }
        if (coords.size >= 2) {
          val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            coords.drop(1).forEach { lineTo(it.x, it.y) }
          }
          val areaPath = Path().apply {
            moveTo(coords.first().x, size.height)
            coords.forEach { lineTo(it.x, it.y) }
            lineTo(coords.last().x, size.height)
            close()
          }
          drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(listOf(chartPrimary.copy(alpha = 0.28f), Color.Transparent)),
          )
          drawPath(
            path = linePath,
            color = chartPrimary,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
          )
        }
        coords.forEachIndexed { idx, pt ->
          drawCircle(
            color = if (idx == 5) OrangeBright else chartPrimary,
            radius = if (idx == 5) 5.dp.toPx() else 3.5.dp.toPx(),
            center = pt,
          )
        }
      }
      Spacer(Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        dayLabels.forEachIndexed { idx, label ->
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (idx == 5) OrangeBright else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (idx >= 5) FontWeight.Bold else FontWeight.Normal,
          )
        }
      }
    }
  }
}
