package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.InventoryAnalyticsCalculator
import com.example.data.local.InventoryItem
import com.example.data.local.ReorderStatus
import com.example.ui.InventoryUiState
import com.example.ui.components.ClayInputShape
import com.example.ui.components.ClayPillShape
import com.example.ui.components.GlassClayPillButton
import com.example.ui.components.GlassClaySecondaryButton
import com.example.ui.components.GlassClaySurface
import com.example.ui.components.glassOutlinedTextFieldColors
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.OrangeSecondary
import com.example.ui.theme.PurpleTertiary
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusWarning
import com.example.util.IndiaFormat
import java.util.Calendar

private fun dayLabel(offset: Int): String =
  when (offset) {
    0 -> "Today"
    1 -> "Tomorrow"
    else -> IndiaFormat.formatDayMonth(System.currentTimeMillis() + offset * 86_400_000L)
  }

@Composable
fun LogisticsFlowSection(
  uiState: InventoryUiState,
  onAskAiCloseGaps: () -> Unit,
  onAddVehicle: (String, String, String, Int, Int, Int, String, String, String) -> Unit,
) {
  val vehicles = uiState.vehicles
  val perDay = remember(vehicles) { (0..6).map { d -> vehicles.count { it.dayOffset == d } } }
  val maxDay = (perDay.maxOrNull() ?: 1).coerceAtLeast(1)
  val busiestDayIndex = perDay.indexOf(perDay.maxOrNull() ?: 0).coerceAtLeast(0)
  val perHour = remember(vehicles) { (6..19).map { h -> vehicles.count { it.hour == h } } }
  val maxHour = (perHour.maxOrNull() ?: 1).coerceAtLeast(1)
  val peakHour = 6 + perHour.indexOf(perHour.maxOrNull() ?: 0).coerceAtLeast(0)
  val arrivingUnits =
    remember(vehicles) { vehicles.sumOf { v -> v.parsedCargo().sumOf { it.second } } }

  val nowMins = remember {
    val c = Calendar.getInstance()
    c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
  }
  val todayVehicles = remember(vehicles) { vehicles.filter { it.dayOffset == 0 } }
  val flowList = remember(uiState.items, uiState.vehicles) {
    InventoryAnalyticsCalculator.compute14DayFlow(uiState.items, uiState.vehicles)
  }
  val gapItems = remember(flowList) {
    flowList.filter { it.runsOutDayOffset != null }.sortedBy { it.runsOutDayOffset }
  }

  val canManageOps = uiState.effectiveRole.canManageWarehousesAndOps
  var showAddVehicle by remember(canManageOps) { mutableStateOf(false) }
  var plate by remember { mutableStateOf("") }
  var vehicleType by remember { mutableStateOf("Tata Ace") }
  var supplier by remember { mutableStateOf("") }
  var dayOffsetText by remember { mutableStateOf("0") }
  var hourText by remember { mutableStateOf("10") }
  var dock by remember { mutableStateOf("D1") }
  var cargoSummary by remember { mutableStateOf("") }
  var cargoPairs by remember { mutableStateOf("") }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      SmallMetricCard("Vehicles / Week", vehicles.size.toString(), CobaltPrimary, Modifier.weight(1f))
      SmallMetricCard("Units Arriving", arrivingUnits.toString(), StatusHealthy, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      SmallMetricCard("Busiest Day", dayLabel(busiestDayIndex), OrangeSecondary, Modifier.weight(1f))
      SmallMetricCard("Peak Hour", "${peakHour}:00", PurpleTertiary, Modifier.weight(1f))
    }

    // Schedule Inbound Vehicle card
    GlassClaySurface(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 24.dp,
      contentPadding = PaddingValues(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = CobaltPrimary)
            Text("Inbound Delivery Schedule", style = MaterialTheme.typography.titleMedium)
          }
          if (canManageOps) {
            GlassClaySecondaryButton(
              onClick = { showAddVehicle = !showAddVehicle },
              modifier = Modifier.testTag("toggle_add_vehicle_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (showAddVehicle) "Hide" else "Schedule")
            }
          }
        }

        if (canManageOps && showAddVehicle) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(IndiaFormat.INDIAN_FLEET_TYPES) { preset ->
              FilterChip(
                selected = vehicleType.equals(preset, ignoreCase = true),
                onClick = { vehicleType = preset },
                shape = ClayPillShape,
                label = { Text(preset, maxLines = 1) },
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = plate,
              onValueChange = { plate = it },
              label = { Text("Vehicle No.") },
              placeholder = { Text("MH 12 AB 4521") },
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = vehicleType,
              onValueChange = { vehicleType = it },
              label = { Text("Type") },
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = supplier,
              onValueChange = { supplier = it },
              label = { Text("Supplier") },
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.weight(1.2f),
            )
            OutlinedTextField(
              value = dock,
              onValueChange = { dock = it },
              label = { Text("Dock") },
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.weight(0.6f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = dayOffsetText,
              onValueChange = { dayOffsetText = it.filter(Char::isDigit) },
              label = { Text("Day Offset (0=Today)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = hourText,
              onValueChange = { hourText = it.filter(Char::isDigit) },
              label = { Text("Hour (0-23)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
          }
          OutlinedTextField(
            value = cargoSummary,
            onValueChange = { cargoSummary = it },
            label = { Text("Cargo Summary") },
            placeholder = { Text("Restock pallet") },
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = cargoPairs,
            onValueChange = { cargoPairs = it },
            label = { Text("SKU:Qty Pairs (opt.)") },
            placeholder = { Text("SKU-1:20;SKU-2:15") },
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth(),
          )
          GlassClayPillButton(
            onClick = {
              onAddVehicle(
                plate,
                vehicleType,
                supplier,
                dayOffsetText.toIntOrNull() ?: 0,
                hourText.toIntOrNull() ?: 9,
                0,
                dock,
                cargoSummary.ifBlank { "Supplier delivery" },
                cargoPairs,
              )
              plate = ""
              supplier = ""
              cargoSummary = ""
              cargoPairs = ""
              showAddVehicle = false
            },
            enabled = plate.isNotBlank() && supplier.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("submit_add_vehicle"),
          ) {
            Text("Save Vehicle Arrival")
          }
        }

        if (vehicles.isEmpty()) {
          Text(
            "No delivery vehicles scheduled yet. Tap Schedule above to log inbound trucks.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          vehicles.forEach { v ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("${dayLabel(v.dayOffset)}, ${v.formattedTime()}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                  Text("Dock ${v.dock}", style = MaterialTheme.typography.labelSmall, color = CobaltPrimary, fontWeight = FontWeight.Bold)
                }
                Text("${v.plate} (${v.vehicleType}) · ${v.supplier}", style = MaterialTheme.typography.bodySmall)
                if (v.cargoSummary.isNotBlank()) {
                  Text(v.cargoSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }
        }
      }
    }

    // Vehicles per day horizontal bar chart
    GlassClaySurface(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 24.dp,
      contentPadding = PaddingValues(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Vehicles per Day", style = MaterialTheme.typography.titleMedium)
        perDay.forEachIndexed { dayOffset, count ->
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
              text = dayLabel(dayOffset),
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.width(84.dp),
              maxLines = 1,
            )
            Box(
              modifier =
                Modifier
                  .weight(1f)
                  .height(12.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
              if (count > 0) {
                val frac = (count.toFloat() / maxDay).coerceIn(0.08f, 1f)
                Box(
                  modifier =
                    Modifier
                      .fillMaxWidth(frac)
                      .height(12.dp)
                      .clip(RoundedCornerShape(6.dp))
                      .background(if (dayOffset == 0) OrangeSecondary else CobaltPrimary)
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            Text(count.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    // Hourly arrivals chart (06:00 to 19:00)
    GlassClaySurface(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 24.dp,
      contentPadding = PaddingValues(16.dp),
    ) {
      Column {
        Text("Arrivals by Hour (06:00–19:00)", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
          val slotW = size.width / perHour.size
          val barW = slotW * 0.6f
          perHour.forEachIndexed { idx, count ->
            val ratio = count.toFloat() / maxHour
            val h = (size.height * ratio).coerceAtLeast(3.dp.toPx())
            drawRoundRect(
              color = if (count > 0) CyanAccent else Color.Gray.copy(alpha = 0.2f),
              topLeft = Offset(idx * slotW + (slotW - barW) / 2f, size.height - h),
              size = Size(barW, h),
              cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
          }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          listOf("06h", "09h", "12h", "15h", "19h").forEach {
            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }

    if (todayVehicles.isNotEmpty()) {
      GlassClaySurface(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Today's Arrivals", style = MaterialTheme.typography.titleMedium)
          todayVehicles.forEach { v ->
            val arrived = v.hour * 60 + v.minute <= nowMins
            val badgeColor = if (arrived) StatusHealthy else StatusWarning
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = badgeColor.copy(alpha = 0.10f),
              border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    "${v.formattedTime()} · ${v.plate} (${v.vehicleType})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    if (arrived) "Arrived" else "Due",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                  )
                }
                Text(
                  "From ${v.supplier} · Dock ${v.dock}: ${v.cargoSummary}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // 14-day flow forecast
    GlassClaySurface(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 24.dp,
      contentPadding = PaddingValues(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("14-Day Stockout vs. Delivery Flow", style = MaterialTheme.typography.titleMedium)
        val okCount = (flowList.size - gapItems.size).coerceAtLeast(0)
        Text(
          if (flowList.isEmpty()) "Add SKUs to evaluate 14-day coverage gaps."
          else "$okCount of ${flowList.size} SKUs stay in stock for 14 days at current sales + fleet schedule.",
          style = MaterialTheme.typography.bodySmall,
          color = StatusHealthy,
          fontWeight = FontWeight.SemiBold,
        )
        gapItems.take(8).forEach { gap ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = StatusWarning.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(gap.itemName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Out ${dayLabel(gap.runsOutDayOffset ?: 0)}", style = MaterialTheme.typography.labelSmall, color = StatusCritical, fontWeight = FontWeight.Bold)
              }
              val rsvText = if (gap.reserveCoverDays > 0.0) "${"%.1f".format(gap.reserveCoverDays)}d reserve" else "No reserve"
              Text(
                "${gap.daysWithoutStock}d gap · ${IndiaFormat.formatInr(gap.salesAtRisk)} sales at risk · $rsvText · Next delivery: ${gap.nextDeliveryLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        GlassClayPillButton(
          onClick = onAskAiCloseGaps,
          enabled = uiState.items.isNotEmpty(),
          modifier = Modifier.fillMaxWidth().testTag("ask_ai_close_gaps_button"),
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Ask Gemini AI How to Close Gaps")
        }
      }
    }
  }
}

@Composable
fun ReserveAndBackupSection(
  uiState: InventoryUiState,
  onReleaseReserve: (InventoryItem) -> Unit,
  onHoldReserve: (InventoryItem) -> Unit,
  onAddBackupSupplier: (String, String, Int, String) -> Unit,
  onSwitchSupplierToBackup: (String) -> Unit,
) {
  val reserveItems = remember(uiState.items) {
    uiState.items
      .filter { it.reserveQuantity > 0 || it.quantity <= it.reorderPoint }
      .sortedBy { it.quantity.toDouble() / it.reorderPoint.coerceAtLeast(1) }
  }
  val withReserve = remember(uiState.items) { uiState.items.filter { it.reserveQuantity > 0 } }
  val outWithReserve = remember(withReserve) { withReserve.count { it.quantity == 0 } }
  val reserveValue = remember(withReserve) { withReserve.sumOf { it.reserveQuantity * it.unitCost } }

  val canManageOps = uiState.effectiveRole.canManageWarehousesAndOps
  var mainSupplier by remember { mutableStateOf("") }
  var backupName by remember { mutableStateOf("") }
  var leadTimeText by remember { mutableStateOf("3") }
  var priceDelta by remember { mutableStateOf("+5%") }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      SmallMetricCard("Reserve Cost", IndiaFormat.formatInrCompact(reserveValue), PurpleTertiary, Modifier.weight(1f))
      SmallMetricCard("Reserve Units", uiState.totalReserveUnits.toString(), CobaltPrimary, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      SmallMetricCard("SKUs w/ Reserve", withReserve.size.toString(), StatusHealthy, Modifier.weight(1f))
      SmallMetricCard("Backup Suppliers", uiState.backupSuppliers.size.toString(), OrangeSecondary, Modifier.weight(1f))
    }

    GlassClaySurface(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 20.dp,
      elevation = 6.dp,
      accentColor = if (outWithReserve > 0) StatusCritical else StatusHealthy,
      contentPadding = PaddingValues(14.dp),
    ) {
      Text(
        text =
          if (outWithReserve > 0) "$outWithReserve product(s) are out of stock on the main floor and ready for reserve release."
          else "Safety reserve is intact across ${withReserve.size} SKUs.",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = if (outWithReserve > 0) StatusCritical else StatusHealthy,
      )
    }

    GlassClaySurface(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 24.dp,
      contentPadding = PaddingValues(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Filled.Shield, contentDescription = null, tint = PurpleTertiary)
          Text("Reserve Stock Vault", style = MaterialTheme.typography.titleMedium)
        }
        if (reserveItems.isEmpty()) {
          Text(
            "No SKUs have held safety reserves or low-stock warnings yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          reserveItems.forEach { item ->
            val coverDays =
              if (item.reserveQuantity > 0 && item.dailyUsageRate > 0) {
                "${"%.1f".format(item.reserveQuantity / item.dailyUsageRate)}d cover"
              } else "No reserve"
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("${item.name} (${item.sku})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                  Text("Rsv: ${item.reserveQuantity}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = PurpleTertiary)
                }
                Text("Main: ${item.quantity} · $coverDays", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (canManageOps) {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassClayPillButton(
                      onClick = { onReleaseReserve(item) },
                      enabled = item.reserveQuantity > 0,
                      modifier = Modifier.weight(1f),
                    ) {
                      Text("Release", maxLines = 1)
                    }
                    GlassClaySecondaryButton(
                      onClick = { onHoldReserve(item) },
                      enabled = item.quantity >= 10,
                      modifier = Modifier.weight(1f),
                    ) {
                      Text("Hold 10 Back", maxLines = 1)
                    }
                  }
                } else {
                  Text(
                    "Reserve vault changes require Manager or Owner role.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }

    GlassClaySurface(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 24.dp,
      contentPadding = PaddingValues(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = CobaltPrimary)
          Text("Backup Suppliers", style = MaterialTheme.typography.titleMedium)
        }
        if (canManageOps) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = mainSupplier,
              onValueChange = { mainSupplier = it },
              label = { Text("Main Supplier") },
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = backupName,
              onValueChange = { backupName = it },
              label = { Text("Backup Name") },
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = leadTimeText,
              onValueChange = { leadTimeText = it.filter(Char::isDigit) },
              label = { Text("Lead Days") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = priceDelta,
              onValueChange = { priceDelta = it },
              label = { Text("Cost Delta") },
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
            GlassClayPillButton(
              onClick = {
                onAddBackupSupplier(mainSupplier, backupName, leadTimeText.toIntOrNull() ?: 3, priceDelta)
                mainSupplier = ""
                backupName = ""
              },
              enabled = mainSupplier.isNotBlank() && backupName.isNotBlank(),
              modifier = Modifier.testTag("add_backup_supplier_button"),
            ) {
              Text("Add")
            }
          }
        } else {
          Text(
            "Adding or switching backup suppliers requires Manager or Owner role.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        uiState.backupSuppliers.forEach { bk ->
          val openCount =
            uiState.orders.count {
              it.supplier == bk.mainSupplier &&
                (it.statusEnum == ReorderStatus.PENDING || it.statusEnum == ReorderStatus.APPROVED)
            }
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${bk.mainSupplier} -> ${bk.backupName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  "Lead ${bk.leadTimeDays}d · Cost ${bk.priceDeltaLabel} · $openCount open order(s)",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (canManageOps) {
                GlassClaySecondaryButton(
                  onClick = { onSwitchSupplierToBackup(bk.mainSupplier) },
                  enabled = openCount > 0,
                  modifier = Modifier.testTag("switch_backup_${bk.mainSupplier}"),
                ) {
                  Text("Switch", maxLines = 1)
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
fun SmallMetricCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  GlassClaySurface(
    modifier = modifier,
    cornerRadius = 22.dp,
    elevation = 8.dp,
    accentColor = accent,
    contentPadding = PaddingValues(14.dp),
  ) {
    Column {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
      Spacer(Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.ExtraBold,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
