package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.InventoryItem
import com.example.data.local.ReorderStatus
import com.example.data.local.StockHealth
import com.example.ui.InventoryUiState
import com.example.ui.components.GlassClayPillButton
import com.example.ui.components.GlassClaySurface
import com.example.ui.components.GradientKpiGrid
import com.example.ui.components.HtmlVisualShowcaseRow
import com.example.ui.components.LiveBulletinBar
import com.example.ui.components.StockHealthDonutCard
import com.example.ui.components.UserIdentityBanner
import com.example.ui.components.WarehouseHeroIllustration
import com.example.ui.components.WarehouseZoneGrid
import com.example.ui.components.WeeklySalesAreaCard
import com.example.ui.components.WelcomeHeroBanner
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusWarning
import com.example.util.IndiaFormat
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun OverviewScreen(
  uiState: InventoryUiState,
  onSelectItem: (InventoryItem) -> Unit,
  onReleaseReserve: (InventoryItem) -> Unit,
  onRunAutoSweep: () -> Unit,
  onOpenScanner: () -> Unit,
  onOpenHubs: () -> Unit,
  onOpenCategoryInStock: (String?) -> Unit,
  onOpenOpsSection: (OrdersOpsSection) -> Unit,
  onOpenProfile: () -> Unit,
  onSignOut: () -> Unit,
  onOpenTeamAccess: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val bulletinEntries =
    remember(
      uiState.wellStockedCount,
      uiState.items.size,
      uiState.pendingOrderCount,
      uiState.lowOrCriticalCount,
      uiState.expiringSoonCount,
      uiState.totalReserveUnits,
      uiState.warehouses.size,
      uiState.vehicles,
    ) {
      val cal = Calendar.getInstance()
      val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
      val todayVehicles = uiState.vehicles.filter { it.dayOffset == 0 }
      val nextVehicle = todayVehicles.firstOrNull { it.hour * 60 + it.minute >= nowMins }
      val arrivalNote =
        if (nextVehicle != null) {
          "Next arrival: ${nextVehicle.plate} (${nextVehicle.supplier}) at ${nextVehicle.formattedTime()} dock ${nextVehicle.dock}"
        } else {
          "${todayVehicles.size} vehicle(s) scheduled today"
        }
      listOf(
        "${uiState.wellStockedCount} of ${uiState.items.size} SKUs well stocked",
        "${uiState.warehouses.size} active warehouse(s)",
        arrivalNote,
        "${uiState.pendingOrderCount} PO(s) awaiting approval",
        "${uiState.lowOrCriticalCount} low or out-of-stock alerts",
        "${uiState.expiringSoonCount} batch(es) expiring within 10d",
        "${uiState.totalReserveUnits} safety reserve units held",
      )
    }

  val attentionItems =
    remember(uiState.items) {
      val now = System.currentTimeMillis()
      uiState.items
        .filter {
          it.health != StockHealth.HEALTHY ||
            (it.daysUntilExpiry(now) ?: Int.MAX_VALUE) <= 10
        }
        .take(6)
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 700.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        UserIdentityBanner(
          userId = uiState.userId,
          userName = uiState.userName,
          userEmail = uiState.userEmail,
          workspaceTitle = uiState.workspaceDisplayTitle,
          activeRole = uiState.effectiveRole,
          isPreviewRole = uiState.isPreviewingRole,
          onOpenProfile = onOpenProfile,
          onSignOut = onSignOut,
          onOpenTeamAccess = onOpenTeamAccess,
        )
      }

      item {
        WelcomeHeroBanner(
          userName = uiState.userName,
          warehouseCount = uiState.warehouses.size,
          skuCount = uiState.items.size,
          totalUnits = uiState.totalUnits,
          onScanClick = onOpenScanner,
          onOpenHubsClick = onOpenHubs,
          onAutoOrderClick = onRunAutoSweep,
          showAutoOrderButton = uiState.effectiveRole.canManageCatalog,
        )
      }

      item { LiveBulletinBar(items = bulletinEntries) }

      item {
        GradientKpiGrid(
          totalInventoryValue = uiState.totalInventoryValue,
          wellStockedCount = uiState.wellStockedCount,
          totalItemCount = uiState.items.size,
          lowOrCriticalCount = uiState.lowOrCriticalCount,
          openReorderCount = uiState.openReorderCount,
        )
      }

      // Multi-Warehouse Quick Telemetry Strip
      item {
        MultiWarehousePulseCard(
          uiState = uiState,
          onOpenHubs = onOpenHubs,
        )
      }

      // Visual gallery rendering every picture from the HTML catalog + facility photo
      item {
        HtmlVisualShowcaseRow(
          onSelectCategory = onOpenCategoryInStock,
          onOpenHubs = onOpenHubs,
        )
      }

      // Command Modules shortcut row
      item {
        CommandModulesRow(onOpenOpsSection = onOpenOpsSection)
      }

      item {
        WarehouseHeroIllustration(
          todayVehicleCount = uiState.vehicles.count { it.dayOffset == 0 },
          totalUnits = uiState.totalUnits,
        )
      }

      item { StockHealthDonutCard(items = uiState.items) }

      item { WeeklySalesAreaCard(items = uiState.items) }

      item { WhatIsGoingWellCard(uiState = uiState) }

      item { WarehouseZoneGrid(items = uiState.items, vehicles = uiState.vehicles) }

      if (attentionItems.isNotEmpty()) {
        item {
          Text(
            text = "Needs Attention",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
        items(attentionItems, key = { it.id }) { item ->
          val expDays = item.daysUntilExpiry()
          val isCritical = item.health == StockHealth.CRITICAL
          val borderAccent = if (isCritical) StatusCritical else StatusWarning
          GlassClaySurface(
            onClick = { onSelectItem(item) },
            cornerRadius = 22.dp,
            elevation = 8.dp,
            accentColor = borderAccent,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("attention_item_${item.sku}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = borderAccent,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${item.name} (${item.sku})",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val issue =
                  buildString {
                    append("${item.quantity} in stock (min ${item.reorderPoint})")
                    if (expDays != null && expDays <= 10) append(" · Exp ${expDays}d")
                    if (item.reserveQuantity > 0) append(" · Rsv ${item.reserveQuantity}")
                  }
                Text(
                  text = issue,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (uiState.effectiveRole.canManageCatalog && item.quantity <= 0 && item.reserveQuantity > 0) {
                GlassClayPillButton(
                  onClick = { onReleaseReserve(item) },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier = Modifier.testTag("release_reserve_${item.sku}"),
                ) {
                  Text("Release ${item.reserveQuantity}", maxLines = 1)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MultiWarehousePulseCard(
  uiState: InventoryUiState,
  onOpenHubs: () -> Unit,
) {
  val primary = MaterialTheme.colorScheme.primary
  GlassClaySurface(
    onClick = onOpenHubs,
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 24.dp,
    elevation = 10.dp,
    accentColor = primary,
    contentPadding = PaddingValues(14.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.Apartment, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
          Text("Multi-Warehouse Network", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        TextButton(onClick = onOpenHubs) {
          Text("Open Hubs", color = primary, maxLines = 1)
        }
      }
      if (uiState.warehouses.isEmpty()) {
        Text(
          text = "Set up multiple warehouse facilities & bin racks in the Hubs tab.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(uiState.warehouses, key = { "home_wh_${it.id}" }) { wh ->
            val units = uiState.items.sumOf { it.warehouseQuantities[wh.name] ?: 0 }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, primary.copy(alpha = 0.30f)),
            ) {
              Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                  text = if (wh.code.isNotBlank()) "${wh.name} (${wh.code})" else wh.name,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                )
                Text(
                  text = "$units u · ${wh.parsedBins().size} bins",
                  style = MaterialTheme.typography.labelSmall,
                  color = primary,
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

private data class ModuleShortcut(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val accent: Color,
  val section: OrdersOpsSection,
)

@Composable
private fun CommandModulesRow(
  onOpenOpsSection: (OrdersOpsSection) -> Unit,
) {
  val shortcuts = remember {
    listOf(
      ModuleShortcut("Inbound Docks", "14d flow & trucks", Icons.Filled.LocalShipping, NeonCyan, OrdersOpsSection.DOCKS),
      ModuleShortcut("Reserve Vault", "Safety & backups", Icons.Filled.Shield, PurpleBright, OrdersOpsSection.RESERVE),
      ModuleShortcut("12m Reports", "Margin & exports", Icons.Filled.Assessment, CobaltBright, OrdersOpsSection.REPORTS),
      ModuleShortcut("Stocktake", "Count & JSON sync", Icons.Filled.Backup, OrangeBright, OrdersOpsSection.TOOLS),
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = "Operations Command Modules",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(shortcuts, key = { it.title }) { shortcut ->
        GlassClaySurface(
          onClick = { onOpenOpsSection(shortcut.section) },
          cornerRadius = 22.dp,
          elevation = 8.dp,
          accentColor = shortcut.accent,
          contentPadding = PaddingValues(12.dp),
          modifier = Modifier.width(148.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(shortcut.icon, contentDescription = null, tint = shortcut.accent, modifier = Modifier.size(20.dp))
            Text(shortcut.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(shortcut.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun WhatIsGoingWellCard(uiState: InventoryUiState) {
  val wins =
    remember(uiState.items, uiState.orders) {
      if (uiState.items.isEmpty()) {
        listOf("Add or scan your first SKU in the Stock tab to populate live metrics.")
      } else {
        val list = mutableListOf<String>()
        val total = uiState.items.size.coerceAtLeast(1)
        val healthyPct = ((uiState.wellStockedCount * 100f) / total).roundToInt()
        list += "${uiState.wellStockedCount} of ${uiState.items.size} products ($healthyPct%) are well stocked above minimum."

        val topEarner = uiState.items.maxByOrNull { it.dailyUsageRate * it.sellingPrice }
        if (topEarner != null) {
          val dailyRev = topEarner.dailyUsageRate * topEarner.sellingPrice
          list += "Top earner: ${topEarner.name} (~${IndiaFormat.formatInr(dailyRev)}/day)."
        }

        val now = System.currentTimeMillis()
        val longShelfCount =
          uiState.items.count { item ->
            val d = item.daysUntilExpiry(now)
            d == null || d > 30
          }
        list += "$longShelfCount product(s) have safe shelf life (30+ days or non-perishable)."

        val activeOrDonePos =
          uiState.orders.count { it.statusEnum != ReorderStatus.CANCELLED }
        if (activeOrDonePos > 0) {
          list += "$activeOrDonePos supplier PO(s) active or completed in replenishment pipeline."
        }
        list
      }
    }

  GlassClaySurface(
    modifier = Modifier.fillMaxWidth().testTag("what_is_going_well_card"),
    cornerRadius = 24.dp,
    elevation = 10.dp,
    accentColor = StatusHealthy,
    contentPadding = PaddingValues(14.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusHealthy, modifier = Modifier.size(18.dp))
        Text("Operational Highlights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      wins.forEach { win ->
        Text(
          text = "• $win",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
