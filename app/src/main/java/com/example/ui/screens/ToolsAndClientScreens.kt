package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.InventoryItem
import com.example.ui.InventoryUiState
import com.example.ui.components.ClayInputShape
import com.example.ui.components.ClayPillShape
import com.example.ui.components.GlassClayPillButton
import com.example.ui.components.GlassClaySecondaryButton
import com.example.ui.components.GlassClaySurface
import com.example.ui.components.glassOutlinedTextFieldColors
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.StatusHealthy

@Composable
fun ToolsSection(
  uiState: InventoryUiState,
  onSaveStocktake: (InventoryItem, Int, String) -> Unit,
  onExportBackupJson: () -> Unit,
  onImportBackupJson: () -> Unit,
  onExportInventoryCsv: () -> Unit,
  onExportMovementsCsv: () -> Unit,
) {
  var stocktakeSku by remember(uiState.items) { mutableStateOf(uiState.items.firstOrNull()?.sku ?: "") }
  var stocktakeCount by remember { mutableStateOf("") }
  var stocktakeReason by remember { mutableStateOf("Shelf physical count") }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Physical Stocktake
    GlassClaySurface(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 24.dp,
      contentPadding = PaddingValues(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Filled.FactCheck, contentDescription = null, tint = CobaltPrimary)
          Text("Physical Stocktake / Count", style = MaterialTheme.typography.titleMedium)
        }
        Text(
          "Compare shelf count vs. recorded stock. Any discrepancy logs immediately under your user account.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(uiState.items.take(12), key = { "st_${it.id}" }) { item ->
            FilterChip(
              selected = stocktakeSku.equals(item.sku, ignoreCase = true),
              onClick = {
                stocktakeSku = item.sku
                stocktakeCount = item.quantity.toString()
              },
              shape = ClayPillShape,
              label = { Text("${item.sku} (${item.quantity})") },
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = stocktakeSku,
            onValueChange = { stocktakeSku = it },
            label = { Text("SKU") },
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = stocktakeCount,
            onValueChange = { stocktakeCount = it.filter(Char::isDigit) },
            label = { Text("Counted qty") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = stocktakeReason,
          onValueChange = { stocktakeReason = it },
          label = { Text("Bin / Reason") },
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth(),
        )
        val matchedItem = uiState.items.firstOrNull { it.sku.equals(stocktakeSku.trim(), ignoreCase = true) }
        GlassClayPillButton(
          onClick = {
            val count = stocktakeCount.toIntOrNull()
            if (matchedItem != null && count != null) {
              onSaveStocktake(matchedItem, count, stocktakeReason)
            }
          },
          enabled = matchedItem != null && stocktakeCount.toIntOrNull() != null,
          modifier = Modifier.fillMaxWidth().testTag("save_stocktake_button"),
        ) {
          Text("Save Physical Count")
        }
      }
    }

    // Backup, Restore & CSV Exports (zero-permission Android SAF)
    GlassClaySurface(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 24.dp,
      contentPadding = PaddingValues(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Filled.Backup, contentDescription = null, tint = StatusHealthy)
          Text("Backup, Restore & CSV Exports", style = MaterialTheme.typography.titleMedium)
        }
        Text(
          "Save a complete JSON snapshot of products, batches, warehouses, vehicles, and orders or export spreadsheets.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          GlassClayPillButton(onClick = onExportBackupJson, modifier = Modifier.weight(1f).testTag("backup_json_button")) {
            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Save JSON", maxLines = 1)
          }
          if (uiState.effectiveRole.canRestoreBackup) {
            GlassClaySecondaryButton(onClick = onImportBackupJson, modifier = Modifier.weight(1f).testTag("restore_json_button")) {
              Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Restore JSON", maxLines = 1)
            }
          }
        }
        if (!uiState.effectiveRole.canRestoreBackup) {
          Text(
            "Full workspace JSON restore is restricted to the Workspace Owner.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          GlassClaySecondaryButton(onClick = onExportInventoryCsv, modifier = Modifier.weight(1f)) {
            Text("Inventory CSV", maxLines = 1)
          }
          GlassClaySecondaryButton(onClick = onExportMovementsCsv, modifier = Modifier.weight(1f)) {
            Text("Movements CSV", maxLines = 1)
          }
        }
      }
    }
  }
}
