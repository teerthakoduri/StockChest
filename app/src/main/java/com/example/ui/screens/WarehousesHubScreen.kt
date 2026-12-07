package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InventoryItem
import com.example.data.local.ReorderStatus
import com.example.ui.InventoryUiState
import com.example.ui.components.ClayInputShape
import com.example.ui.components.ClayPillShape
import com.example.ui.components.GlassClayPillButton
import com.example.ui.components.GlassClaySecondaryButton
import com.example.ui.components.GlassClaySurface
import com.example.ui.components.PulsingTelemetryDot
import com.example.ui.components.UserIdentityBanner
import com.example.ui.components.glassOutlinedTextFieldColors
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeSecondary
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusWarning
import com.example.util.IndiaFormat
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun WarehousesHubScreen(
  uiState: InventoryUiState,
  onOpenProfile: () -> Unit,
  onSignOut: () -> Unit,
  onOpenStockForWarehouse: (String) -> Unit,
  onAddWarehouse: (String, String, String) -> Unit,
  onUpdateWarehouseBins: (String, String) -> Unit,
  onTransferStock: (String, String, String, String, Int) -> Unit,
  onAddBatch: (String, String, Int, Long?) -> Unit,
  onDraftSuggestedPo: (InventoryItem) -> Unit,
  onApplyClearance: (String) -> Unit,
  onOpenTeamAccess: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val canManageOps = uiState.effectiveRole.canManageWarehousesAndOps
  var showAddHubForm by remember(canManageOps) {
    mutableStateOf(uiState.warehouses.isEmpty() && canManageOps)
  }
  var showTransferForm by remember(canManageOps) { mutableStateOf(false) }
  var showBatchSection by remember { mutableStateOf(false) }
  var expandedWarehouseId by remember { mutableStateOf<String?>(null) }

  var newWarehouseName by remember { mutableStateOf("") }
  var newWarehouseCode by remember { mutableStateOf("") }
  var newWarehouseBins by remember { mutableStateOf("A1, A2, B1") }

  var editingBinsWarehouseId by remember { mutableStateOf<String?>(null) }
  var editingBinsCsv by remember { mutableStateOf("") }

  val firstItemId = uiState.items.firstOrNull()?.id ?: ""
  var selectedTransferItemId by remember(firstItemId) { mutableStateOf(firstItemId) }
  var fromWarehouse by remember(uiState.warehouses) {
    mutableStateOf(uiState.warehouses.firstOrNull()?.name ?: "")
  }
  var toWarehouse by remember(uiState.warehouses) {
    mutableStateOf(uiState.warehouses.getOrNull(1)?.name ?: "")
  }
  var toBin by remember { mutableStateOf("") }
  var transferQtyText by remember { mutableStateOf("2") }

  var batchItemId by remember(firstItemId) { mutableStateOf(firstItemId) }
  var batchCode by remember { mutableStateOf("") }
  var batchQtyText by remember { mutableStateOf("10") }
  var batchExpiryDaysText by remember { mutableStateOf("90") }

  val totalBins = remember(uiState.warehouses) { uiState.warehouses.sumOf { it.parsedBins().size } }
  val distributedUnits = remember(uiState.items) {
    uiState.items.sumOf { it.warehouseQuantities.values.sum() }
  }

  val destWarehouseBins =
    remember(uiState.warehouses, toWarehouse) {
      uiState.warehouses
        .firstOrNull { it.name.equals(toWarehouse, ignoreCase = true) }
        ?.parsedBins()
        .orEmpty()
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 700.dp).testTag("warehouses_hub_list"),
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

      // Glass-Clay Multi-Warehouse Hero Banner
      item {
        GlassClaySurface(
          modifier = Modifier.fillMaxWidth().testTag("multi_warehouse_hero"),
          cornerRadius = 26.dp,
          elevation = 12.dp,
        ) {
          Box(modifier = Modifier.fillMaxWidth().height(168.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_hubs_clean_banner),
              contentDescription = "Multi-warehouse loading bays and vans",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().alpha(0.78f),
            )
            Box(
              modifier =
                Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(ObsidianVoid.copy(alpha = 0.28f), ObsidianVoid.copy(alpha = 0.94f))
                    )
                  )
                  .padding(16.dp),
            ) {
              Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = Color(0xFF1E3A8A).copy(alpha = 0.72f),
                  border = BorderStroke(1.dp, Color(0xFF93C5FD).copy(alpha = 0.45f)),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    PulsingTelemetryDot(color = Color(0xFF93C5FD), size = 6.dp)
                    Text(
                      text = "WAREHOUSE HUBS",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = Color(0xFFDBEAFE),
                      maxLines = 1,
                    )
                  }
                }
                Text(
                  text = "Warehouses & Bin Hubs",
                  style = MaterialTheme.typography.headlineMedium,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${uiState.warehouses.size} hubs · $totalBins rack bins · $distributedUnits allocated units",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color(0xFFCBD5E1),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      // Network KPI Grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallMetricCard("Active Hubs", uiState.warehouses.size.toString(), NeonCyan, Modifier.weight(1f))
            SmallMetricCard("Rack Bins", totalBins.toString(), CobaltBright, Modifier.weight(1f))
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallMetricCard("Hub Units", distributedUnits.toString(), StatusHealthy, Modifier.weight(1f))
            SmallMetricCard("FIFO Batches", uiState.batches.size.toString(), PurpleBright, Modifier.weight(1f))
          }
        }
      }

      // Quick Action Row: + Hub & Transfer (Manager / Owner only)
      if (canManageOps) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            GlassClayPillButton(
              onClick = { showAddHubForm = !showAddHubForm },
              modifier = Modifier.weight(1f).testTag("toggle_add_hub_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (showAddHubForm) "Hide Hub Form" else "New Hub", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            GlassClaySecondaryButton(
              onClick = { showTransferForm = !showTransferForm },
              modifier = Modifier.weight(1f).testTag("toggle_transfer_form_button"),
            ) {
              Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (showTransferForm) "Hide Transfer" else "Transfer Stock", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }

      // Collapsible Add Warehouse Card
      item {
        AnimatedVisibility(visible = canManageOps && showAddHubForm) {
          GlassClaySurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            elevation = 10.dp,
            accentColor = MaterialTheme.colorScheme.primary,
            contentPadding = PaddingValues(14.dp),
          ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Apartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Register Warehouse Facility", style = MaterialTheme.typography.titleMedium)
              }
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(IndiaFormat.INDIAN_HUB_PRESETS, key = { it.code }) { preset ->
                  FilterChip(
                    selected = newWarehouseCode.equals(preset.code, ignoreCase = true),
                    onClick = {
                      newWarehouseName = preset.name
                      newWarehouseCode = preset.code
                      newWarehouseBins = preset.binsCsv
                    },
                    shape = ClayPillShape,
                    label = { Text(preset.shortLabel, maxLines = 1) },
                  )
                }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = newWarehouseName,
                  onValueChange = { newWarehouseName = it },
                  label = { Text("Hub name") },
                  placeholder = { Text("Mumbai Bhiwandi Hub") },
                  singleLine = true,
                  shape = ClayInputShape,
                  colors = glassOutlinedTextFieldColors(),
                  modifier = Modifier.weight(1.3f).testTag("new_warehouse_input"),
                )
                OutlinedTextField(
                  value = newWarehouseCode,
                  onValueChange = { newWarehouseCode = it },
                  label = { Text("Code") },
                  placeholder = { Text("MUM-01") },
                  singleLine = true,
                  shape = ClayInputShape,
                  colors = glassOutlinedTextFieldColors(),
                  modifier = Modifier.weight(0.7f).testTag("new_warehouse_code"),
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                  value = newWarehouseBins,
                  onValueChange = { newWarehouseBins = it },
                  label = { Text("Rack bins CSV") },
                  placeholder = { Text("A1, A2, B1") },
                  singleLine = true,
                  shape = ClayInputShape,
                  colors = glassOutlinedTextFieldColors(),
                  modifier = Modifier.weight(1f).testTag("new_warehouse_bins"),
                )
                GlassClayPillButton(
                  onClick = {
                    onAddWarehouse(newWarehouseName, newWarehouseCode, newWarehouseBins)
                    newWarehouseName = ""
                    newWarehouseCode = ""
                    showAddHubForm = false
                  },
                  enabled = newWarehouseName.isNotBlank(),
                  modifier = Modifier.testTag("add_warehouse_button"),
                ) {
                  Text("Create", maxLines = 1)
                }
              }
            }
          }
        }
      }

      // Collapsible Stock Transfer Card
      item {
        AnimatedVisibility(visible = canManageOps && showTransferForm) {
          GlassClaySurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            elevation = 10.dp,
            accentColor = CobaltBright,
            contentPadding = PaddingValues(14.dp),
          ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = CobaltBright)
                Text("Inter-Warehouse Transfer", style = MaterialTheme.typography.titleMedium)
              }
              if (uiState.items.isEmpty() || uiState.warehouses.size < 2) {
                Text(
                  text = "Add at least 2 warehouse hubs and 1 SKU to transfer stock between facilities.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(uiState.items.take(12), key = { it.id }) { item ->
                    FilterChip(
                      selected = selectedTransferItemId == item.id,
                      onClick = { selectedTransferItemId = item.id },
                      shape = ClayPillShape,
                      label = { Text(item.sku, maxLines = 1) },
                    )
                  }
                }
                Text("Source Hub:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(uiState.warehouses, key = { "from_${it.id}" }) { wh ->
                    FilterChip(
                      selected = fromWarehouse == wh.name,
                      onClick = { fromWarehouse = wh.name },
                      shape = ClayPillShape,
                      label = { Text(wh.name, maxLines = 1) },
                    )
                  }
                }
                Text("Destination Hub:", style = MaterialTheme.typography.labelSmall, color = PurpleBright)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(uiState.warehouses, key = { "to_${it.id}" }) { wh ->
                    FilterChip(
                      selected = toWarehouse == wh.name,
                      onClick = { toWarehouse = wh.name },
                      shape = ClayPillShape,
                      label = { Text(wh.name, maxLines = 1) },
                    )
                  }
                }
                if (destWarehouseBins.isNotEmpty()) {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(destWarehouseBins) { bin ->
                      FilterChip(
                        selected = toBin.equals(bin, ignoreCase = true),
                        onClick = { toBin = bin },
                        shape = ClayPillShape,
                        label = { Text("Bin $bin", maxLines = 1) },
                      )
                    }
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  OutlinedTextField(
                    value = toBin,
                    onValueChange = { toBin = it },
                    label = { Text("Target Bin") },
                    placeholder = { Text("B2") },
                    singleLine = true,
                    shape = ClayInputShape,
                    colors = glassOutlinedTextFieldColors(),
                    modifier = Modifier.weight(1f),
                  )
                  OutlinedTextField(
                    value = transferQtyText,
                    onValueChange = { transferQtyText = it.filter(Char::isDigit) },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = ClayInputShape,
                    colors = glassOutlinedTextFieldColors(),
                    modifier = Modifier.width(80.dp),
                  )
                  GlassClayPillButton(
                    onClick = {
                      val qty = transferQtyText.toIntOrNull() ?: 0
                      onTransferStock(selectedTransferItemId, fromWarehouse, toWarehouse, toBin, qty)
                    },
                    enabled = fromWarehouse.isNotBlank() && toWarehouse.isNotBlank() && fromWarehouse != toWarehouse,
                    modifier = Modifier.testTag("transfer_stock_button"),
                  ) {
                    Text("Move", maxLines = 1)
                  }
                }
              }
            }
          }
        }
      }

      // Facility Directory Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Warehouse Facilities",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Tap hub to inspect SKUs",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      if (uiState.warehouses.isEmpty()) {
        item {
          GlassClaySurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            elevation = 10.dp,
            contentPadding = PaddingValues(16.dp),
          ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Image(
                painter = painterResource(id = R.drawable.img_html_warehouse_banner),
                contentDescription = "Warehouse facility racks",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(16.dp)),
              )
              Text(
                text = "No warehouse hubs configured yet",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Create your regional hubs above (for example Mumbai MUM-01, Bengaluru BLR-01) to map bins and track transfers.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(uiState.warehouses, key = { it.id }) { wh ->
          val hubItems = remember(uiState.items, wh.name) {
            uiState.items.filter { (it.warehouseQuantities[wh.name] ?: 0) > 0 }
          }
          val unitCount = remember(hubItems, wh.name) {
            hubItems.sumOf { it.warehouseQuantities[wh.name] ?: 0 }
          }
          val totalUnitsDenom = distributedUnits.coerceAtLeast(1).toFloat()
          val share by animateFloatAsState(
            targetValue = (unitCount / totalUnitsDenom).coerceIn(0f, 1f),
            animationSpec = tween(650, easing = FastOutSlowInEasing),
            label = "hub_share_${wh.id}",
          )
          val bins = wh.parsedBins()
          val isExpanded = expandedWarehouseId == wh.id

          val primary = MaterialTheme.colorScheme.primary
          GlassClaySurface(
            onClick = { expandedWarehouseId = if (isExpanded) null else wh.id },
            cornerRadius = 24.dp,
            elevation = 10.dp,
            accentColor = if (isExpanded) primary else null,
            contentPadding = PaddingValues(14.dp),
            modifier =
              Modifier
                .fillMaxWidth()
                .animateContentSize()
                .testTag("warehouse_hub_card_${wh.name}"),
          ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = wh.name,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (wh.code.isNotBlank()) {
                      Surface(shape = RoundedCornerShape(6.dp), color = primary.copy(alpha = 0.14f)) {
                        Text(
                          text = wh.code,
                          style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                          color = primary,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                          maxLines = 1,
                        )
                      }
                    }
                  }
                  Text(
                    text = "${hubItems.size} SKU(s) · $unitCount units · ${bins.size} bin(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (canManageOps) {
                    TextButton(
                      onClick = {
                        if (editingBinsWarehouseId == wh.id) editingBinsWarehouseId = null
                        else {
                          editingBinsWarehouseId = wh.id
                          editingBinsCsv = wh.binsCsv
                        }
                      }
                    ) {
                      Text(if (editingBinsWarehouseId == wh.id) "Done" else "Bins", maxLines = 1)
                    }
                  }
                  Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse hub" else "Expand hub",
                    tint = primary,
                  )
                }
              }

              // Animated allocation share bar
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
              ) {
                Box(
                  modifier =
                    Modifier
                      .fillMaxWidth(share.coerceAtLeast(if (unitCount > 0) 0.04f else 0f))
                      .height(7.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .background(Brush.horizontalGradient(listOf(CobaltBright, primary)))
                )
              }

              if (bins.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(bins) { bin ->
                    Surface(
                      shape = RoundedCornerShape(7.dp),
                      color = primary.copy(alpha = 0.12f),
                    ) {
                      Text(
                        text = "Bin $bin",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                      )
                    }
                  }
                }
              }

              if (canManageOps && editingBinsWarehouseId == wh.id) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  OutlinedTextField(
                    value = editingBinsCsv,
                    onValueChange = { editingBinsCsv = it },
                    label = { Text("Bins CSV") },
                    singleLine = true,
                    shape = ClayInputShape,
                    colors = glassOutlinedTextFieldColors(),
                    modifier = Modifier.weight(1f),
                  )
                  GlassClayPillButton(
                    onClick = {
                      onUpdateWarehouseBins(wh.docId, editingBinsCsv)
                      editingBinsWarehouseId = null
                    }
                  ) {
                    Text("Save", maxLines = 1)
                  }
                }
              }

              if (isExpanded) {
                if (hubItems.isEmpty()) {
                  Text(
                    text = "No units allocated to ${wh.name} yet. Assign items from Stock or transfer units in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else {
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    hubItems.take(8).forEach { item ->
                      val qty = item.warehouseQuantities[wh.name] ?: 0
                      val bin = item.binForWarehouse(wh.name).ifBlank { "General" }
                      Row(
                        modifier =
                          Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = item.name,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = "${item.sku} · Bin $bin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                          )
                        }
                        Text(
                          text = "$qty u",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = primary,
                        )
                      }
                    }
                    GlassClaySecondaryButton(
                      onClick = { onOpenStockForWarehouse(wh.name) },
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Text("Filter Stock Catalog by ${wh.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Collapsible FIFO Batches & Lead-Time Reorders
      item {
        GlassClaySurface(
          onClick = { showBatchSection = !showBatchSection },
          cornerRadius = 22.dp,
          elevation = 8.dp,
          accentColor = PurpleBright,
          contentPadding = PaddingValues(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.Inventory, contentDescription = null, tint = PurpleBright)
              Column {
                Text("FIFO Batches & Expiry", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "${uiState.batches.size} lot(s) tracked",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Icon(
              imageVector = if (showBatchSection) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = null,
              tint = PurpleBright,
            )
          }
        }
      }

      item {
        AnimatedVisibility(visible = showBatchSection) {
          GlassClaySurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            elevation = 10.dp,
            contentPadding = PaddingValues(14.dp),
          ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                "Oldest lots are drawn first (FIFO) on sales.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (canManageOps && uiState.items.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(uiState.items.take(10), key = { "b_${it.id}" }) { item ->
                    FilterChip(
                      selected = batchItemId == item.id,
                      onClick = { batchItemId = item.id },
                      shape = ClayPillShape,
                      label = { Text(item.sku, maxLines = 1) },
                    )
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = batchCode,
                    onValueChange = { batchCode = it },
                    label = { Text("Batch code") },
                    placeholder = { Text("LOT-2026") },
                    singleLine = true,
                    shape = ClayInputShape,
                    colors = glassOutlinedTextFieldColors(),
                    modifier = Modifier.weight(1f),
                  )
                  OutlinedTextField(
                    value = batchQtyText,
                    onValueChange = { batchQtyText = it.filter(Char::isDigit) },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = ClayInputShape,
                    colors = glassOutlinedTextFieldColors(),
                    modifier = Modifier.width(80.dp),
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  OutlinedTextField(
                    value = batchExpiryDaysText,
                    onValueChange = { batchExpiryDaysText = it.filter(Char::isDigit) },
                    label = { Text("Expires in days") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = ClayInputShape,
                    colors = glassOutlinedTextFieldColors(),
                    modifier = Modifier.weight(1f),
                  )
                  GlassClayPillButton(
                    onClick = {
                      val qty = batchQtyText.toIntOrNull() ?: 0
                      val expDays = batchExpiryDaysText.toIntOrNull()
                      val expMillis = expDays?.let { System.currentTimeMillis() + it * 86_400_000L }
                      onAddBatch(batchItemId, batchCode, qty, expMillis)
                      batchCode = ""
                    },
                    enabled = batchCode.isNotBlank() && batchItemId.isNotBlank(),
                    modifier = Modifier.testTag("add_batch_button"),
                  ) {
                    Text("Add Lot", maxLines = 1)
                  }
                }
              }

              val itemsById = remember(uiState.items) { uiState.items.associateBy { it.id } }
              uiState.batches.take(12).forEach { batch ->
                val item = itemsById[batch.itemDocId]
                val days = batch.daysUntilExpiry()
                val alertColor =
                  when {
                    days != null && days <= 7 -> StatusCritical
                    days != null && days <= 30 -> StatusWarning
                    else -> StatusHealthy
                  }
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        "${item?.name ?: batch.itemName} · ${batch.code}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      val expLabel = batch.expiryDateMillis?.let { IndiaFormat.formatDateShort(it) } ?: "No expiry"
                      Text(
                        "${batch.quantity} u · Exp: $expLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                      )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Text(
                        text =
                          when {
                            days == null -> "No exp"
                            days < 0 -> "Expired"
                            else -> "${days}d"
                          },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = alertColor,
                      )
                      if (canManageOps && days != null && days <= 10 && item != null) {
                        FilledTonalButton(
                          onClick = { onApplyClearance(item.id) },
                          modifier = Modifier.testTag("clearance_batch_${batch.code}"),
                        ) {
                          Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.height(14.dp))
                          Spacer(Modifier.width(4.dp))
                          Text("-20%", style = MaterialTheme.typography.labelSmall)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Lead-Time Reorder Suggestions
      val openOrderItemIds = uiState.orders
        .filter {
          it.statusEnum == ReorderStatus.PENDING ||
            it.statusEnum == ReorderStatus.APPROVED ||
            it.statusEnum == ReorderStatus.SENT
        }
        .map { it.itemDocId }
        .toSet()
      val suggestions = uiState.items.mapNotNull { item ->
        val cover = max(1, item.leadTimeDays) + 7
        val suggested = max(0, ceil(item.dailyUsageRate * cover + item.reorderPoint - item.quantity).toInt())
        if (suggested > 0) item to suggested else null
      }.sortedByDescending { it.second }

      if (suggestions.isNotEmpty()) {
        item {
          GlassClaySurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            elevation = 10.dp,
            accentColor = OrangeBright,
            contentPadding = PaddingValues(14.dp),
          ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = OrangeSecondary)
                Text("Lead-Time Reorder Suggestions", style = MaterialTheme.typography.titleMedium)
              }
              suggestions.take(6).forEach { (item, qty) ->
                val hasOpenPo = item.id in openOrderItemIds
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        "${item.name} (${item.sku})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        "Stock ${item.quantity} · Lead ${item.leadTimeDays}d · +$qty u",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                      )
                    }
                    if (hasOpenPo) {
                      Text("PO Open", style = MaterialTheme.typography.labelSmall, color = StatusHealthy, fontWeight = FontWeight.Bold)
                    } else if (canManageOps) {
                      FilledTonalButton(
                        onClick = { onDraftSuggestedPo(item) },
                        modifier = Modifier.testTag("draft_suggested_po_${item.sku}"),
                      ) {
                        Text("Draft PO", maxLines = 1)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
