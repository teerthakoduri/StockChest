package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InventoryItem
import com.example.data.local.MovementType
import com.example.ui.InventoryUiState
import com.example.ui.StockFilter
import com.example.ui.StockSort
import com.example.ui.components.ClayInputShape
import com.example.ui.components.ClayPillShape
import com.example.ui.components.EmptyStateShowcaseCard
import com.example.ui.components.GlassClayPillButton
import com.example.ui.components.GlassClaySurface
import com.example.ui.components.InventoryItemCard
import com.example.ui.components.glassOutlinedTextFieldColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianVoid

@Composable
fun InventoryScreen(
  uiState: InventoryUiState,
  onSearchChange: (String) -> Unit,
  onSelectFilter: (StockFilter) -> Unit,
  onSelectCategory: (String?) -> Unit,
  onSelectWarehouseFilter: (String?) -> Unit,
  onOpenAddWarehouse: () -> Unit,
  onSelectSort: (StockSort) -> Unit,
  onOpenCameraScanner: () -> Unit,
  onQuickScanTransaction: (String, MovementType, Int, String) -> Unit,
  onQuickAdjust: (InventoryItem, Int, String) -> Unit,
  onSelectItem: (InventoryItem) -> Unit,
  onOpenMovementLog: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showQuickEntry by remember { mutableStateOf(false) }
  var scanSku by remember { mutableStateOf("") }
  var scanQtyText by remember { mutableStateOf("1") }
  var scanType by remember { mutableStateOf(MovementType.SALE) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 700.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Stock Catalog",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
            )
            Text(
              text = "${uiState.workspaceDisplayTitle} · ${uiState.effectiveRole.label} · ${uiState.items.size} SKUs · ${uiState.totalUnits} u",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalIconButton(
              onClick = onOpenCameraScanner,
              colors =
                IconButtonDefaults.filledTonalIconButtonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.testTag("camera_scan_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.QrCodeScanner,
                contentDescription = "Scan Barcode or QR Code",
              )
            }
            IconButton(
              onClick = { showQuickEntry = !showQuickEntry },
              modifier = Modifier.testTag("quick_scan_toggle_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.EditNote,
                contentDescription = "Quick SKU Entry",
              )
            }
            IconButton(
              onClick = onOpenMovementLog,
              modifier = Modifier.testTag("movement_log_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.History,
                contentDescription = stringResource(R.string.action_stock_log),
              )
            }
          }
        }
      }

      item {
        AnimatedVisibility(visible = showQuickEntry) {
          QuickScanEntryCard(
            skuInput = scanSku,
            qtyText = scanQtyText,
            selectedType = scanType,
            onSkuChange = { scanSku = it },
            onQtyChange = { scanQtyText = it.filter(Char::isDigit) },
            onSelectType = { scanType = it },
            onOpenCamera = onOpenCameraScanner,
            onSubmit = {
              val qty = scanQtyText.toIntOrNull() ?: 1
              onQuickScanTransaction(scanSku, scanType, qty, "Quick SKU entry")
              scanSku = ""
              scanQtyText = "1"
            },
          )
        }
      }

      item {
        OutlinedTextField(
          value = uiState.searchQuery,
          onValueChange = onSearchChange,
          placeholder = {
            Text(
              stringResource(R.string.search_inventory_hint),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchChange("") }) {
                Icon(Icons.Filled.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("search_inventory_input"),
        )
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(StockFilter.entries) { filter ->
            FilterChip(
              selected = uiState.activeFilter == filter,
              onClick = { onSelectFilter(filter) },
              shape = ClayPillShape,
              label = { Text(filter.label, maxLines = 1) },
              modifier = Modifier.testTag("filter_${filter.name}"),
            )
          }
        }
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          item {
            FilterChip(
              selected = uiState.selectedWarehouseFilter == null,
              onClick = { onSelectWarehouseFilter(null) },
              shape = ClayPillShape,
              label = { Text("All Hubs", maxLines = 1) },
            )
          }
          items(uiState.warehouses, key = { it.id }) { wh ->
            FilterChip(
              selected = uiState.selectedWarehouseFilter == wh.name,
              onClick = {
                onSelectWarehouseFilter(if (uiState.selectedWarehouseFilter == wh.name) null else wh.name)
              },
              shape = ClayPillShape,
              label = {
                Text(if (wh.code.isNotBlank()) "${wh.name} (${wh.code})" else wh.name, maxLines = 1)
              },
            )
          }
          if (uiState.effectiveRole.canManageWarehousesAndOps) {
            item {
              AssistChip(
                onClick = onOpenAddWarehouse,
                shape = ClayPillShape,
                label = { Text("Add Hub", maxLines = 1) },
                leadingIcon = {
                  Icon(Icons.Filled.Add, contentDescription = "Add warehouse", modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.testTag("stock_add_warehouse_chip"),
              )
            }
          }
        }
      }

      if (uiState.categories.isNotEmpty()) {
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = uiState.selectedCategory == null,
                onClick = { onSelectCategory(null) },
                shape = ClayPillShape,
                label = { Text("All Categories", maxLines = 1) },
              )
            }
            items(uiState.categories) { cat ->
              FilterChip(
                selected = uiState.selectedCategory == cat,
                onClick = { onSelectCategory(if (uiState.selectedCategory == cat) null else cat) },
                shape = ClayPillShape,
                label = { Text(cat, maxLines = 1) },
              )
            }
          }
        }
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          item {
            Text(
              text = "Sort:",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          items(StockSort.entries) { sort ->
            val selected = uiState.sortOption == sort
            FilterChip(
              selected = selected,
              onClick = { onSelectSort(sort) },
              shape = ClayPillShape,
              label = { Text(sort.label, maxLines = 1) },
              trailingIcon =
                if (selected && sort != StockSort.DEFAULT) {
                  {
                    Icon(
                      imageVector = if (uiState.sortAscending) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                      contentDescription = if (uiState.sortAscending) "Ascending" else "Descending",
                      modifier = Modifier.size(14.dp),
                    )
                  }
                } else null,
              modifier = Modifier.testTag("sort_${sort.name}"),
            )
          }
        }
      }

      if (uiState.filteredItems.isEmpty()) {
        item {
          EmptyStateShowcaseCard(
            title = stringResource(R.string.empty_inventory_title),
            body = stringResource(R.string.empty_inventory_body),
            actionLabel = "Scan Barcode / QR",
            onAction = onOpenCameraScanner,
            modifier = Modifier.padding(top = 6.dp),
          )
        }
      } else {
        items(uiState.filteredItems, key = { it.id }) { item ->
          InventoryItemCard(
            item = item,
            onQuickIncrement = { onQuickAdjust(item, 1, "Quick Intake (+1)") },
            onQuickDecrement = { onQuickAdjust(item, -1, "Quick Sale (-1)") },
            onCardClick = { onSelectItem(item) },
          )
        }
      }
    }
  }
}

@Composable
private fun QuickScanEntryCard(
  skuInput: String,
  qtyText: String,
  selectedType: MovementType,
  onSkuChange: (String) -> Unit,
  onQtyChange: (String) -> Unit,
  onSelectType: (MovementType) -> Unit,
  onOpenCamera: () -> Unit,
  onSubmit: () -> Unit,
) {
  val types = listOf(MovementType.SALE, MovementType.RECEIVE, MovementType.DAMAGED, MovementType.LOST)

  GlassClaySurface(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 22.dp,
    elevation = 8.dp,
    accentColor = NeonCyan,
    contentPadding = PaddingValues(14.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Quick Barcode / SKU Entry",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        FilledTonalIconButton(onClick = onOpenCamera) {
          Icon(Icons.Filled.QrCodeScanner, contentDescription = "Open Camera Scanner")
        }
      }
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(types) { t ->
          FilterChip(
            selected = selectedType == t,
            onClick = { onSelectType(t) },
            shape = ClayPillShape,
            label = { Text(t.label, maxLines = 1) },
          )
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = skuInput,
          onValueChange = onSkuChange,
          label = { Text("SKU or name") },
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.weight(1f).testTag("quick_scan_sku_input"),
        )
        OutlinedTextField(
          value = qtyText,
          onValueChange = onQtyChange,
          label = { Text("Qty") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.widthIn(min = 66.dp, max = 80.dp).testTag("quick_scan_qty_input"),
        )
        GlassClayPillButton(
          onClick = onSubmit,
          enabled = skuInput.isNotBlank() && (qtyText.toIntOrNull() ?: 0) > 0,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
          modifier = Modifier.testTag("quick_scan_submit_button"),
        ) {
          Text("Log", maxLines = 1)
        }
      }
    }
  }
}
