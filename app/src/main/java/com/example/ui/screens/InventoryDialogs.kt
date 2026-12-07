package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.InventoryItem
import com.example.data.local.MovementType
import com.example.data.local.ReorderOrder
import com.example.data.local.SharedWorkspaceSummary
import com.example.data.local.StockMovement
import com.example.data.local.WarehouseLocation
import com.example.data.local.WorkspaceMembership
import com.example.data.local.WorkspaceRole
import com.example.ui.components.ClayDialogShape
import com.example.ui.components.ClayInputShape
import com.example.ui.components.ClayPillShape
import com.example.ui.components.GlassClayPillButton
import com.example.ui.components.GlassClaySecondaryButton
import com.example.ui.components.glassDialogContainerColor
import com.example.ui.components.glassOutlinedTextFieldColors
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusWarning
import com.example.util.IndiaFormat
import java.util.Locale

@Composable
fun AddEditItemDialog(
  existing: InventoryItem?,
  prefilledSku: String = "",
  warehouses: List<WarehouseLocation> = emptyList(),
  initialWarehouse: String = "",
  canDelete: Boolean = true,
  onOpenScanner: () -> Unit,
  onDismiss: () -> Unit,
  onSave: (InventoryItem, String) -> Unit,
  onDelete: ((InventoryItem) -> Unit)? = null,
) {
  var sku by remember(existing) { mutableStateOf(existing?.sku ?: prefilledSku) }
  var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
  var category by remember(existing) { mutableStateOf(existing?.category ?: "General") }
  var supplier by remember(existing) { mutableStateOf(existing?.supplier ?: "") }
  var selectedWarehouse by remember(existing, initialWarehouse, warehouses) {
    mutableStateOf(
      existing?.warehouseQuantities?.keys?.firstOrNull()
        ?: initialWarehouse.takeIf { it.isNotBlank() }
        ?: warehouses.firstOrNull()?.name
        ?: "Mumbai Hub"
    )
  }
  var binLocation by remember(existing) {
    mutableStateOf(
      existing?.let { it.binForWarehouse(selectedWarehouse).ifBlank { it.binLocation } } ?: ""
    )
  }
  var quantityText by remember(existing) { mutableStateOf(existing?.quantity?.toString() ?: "25") }
  var reorderPointText by remember(existing) {
    mutableStateOf(existing?.reorderPoint?.toString() ?: "10")
  }
  var reorderQtyText by remember(existing) {
    mutableStateOf(existing?.reorderQuantity?.toString() ?: "25")
  }
  var dailyRateText by remember(existing) {
    mutableStateOf(existing?.dailyUsageRate?.toString() ?: "2.0")
  }
  var leadTimeText by remember(existing) {
    mutableStateOf(existing?.leadTimeDays?.toString() ?: "3")
  }
  var unitCostText by remember(existing) {
    mutableStateOf(existing?.unitCost?.toString() ?: "250.00")
  }
  var sellingPriceText by remember(existing) {
    mutableStateOf(existing?.sellingPrice?.toString() ?: "399.00")
  }
  var hsnCode by remember(existing) {
    mutableStateOf(existing?.hsnCode ?: "")
  }
  var gstRatePercent by remember(existing) {
    mutableStateOf(existing?.gstRatePercent ?: 18)
  }
  var reserveText by remember(existing) {
    mutableStateOf(existing?.reserveQuantity?.toString() ?: "0")
  }
  var batchCode by remember(existing) { mutableStateOf(existing?.batchCode ?: "") }
  var expiryDaysText by remember(existing) {
    mutableStateOf(existing?.daysUntilExpiry()?.coerceAtLeast(0)?.toString() ?: "")
  }
  var autoReorder by remember(existing) {
    mutableStateOf(existing?.autoReorderEnabled ?: true)
  }

  LaunchedEffect(prefilledSku) {
    if (prefilledSku.isNotBlank()) {
      sku = prefilledSku
    }
  }

  val activeWarehouseObj =
    remember(warehouses, selectedWarehouse) {
      warehouses.firstOrNull { it.name.equals(selectedWarehouse.trim(), ignoreCase = true) }
    }
  val suggestedBins = remember(activeWarehouseObj) { activeWarehouseObj?.parsedBins().orEmpty() }

  val isFormValid = sku.isNotBlank() && name.isNotBlank() && supplier.isNotBlank()

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = ClayDialogShape,
    containerColor = glassDialogContainerColor(),
    title = {
      Text(
        text = if (existing == null) "Add Inventory SKU" else "Edit ${existing.sku}",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = sku,
            onValueChange = { sku = it },
            label = { Text("SKU / Barcode") },
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f).testTag("input_sku"),
          )
          FilledTonalIconButton(
            onClick = onOpenScanner,
            modifier = Modifier.testTag("scan_sku_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.QrCodeScanner,
              contentDescription = "Scan barcode or QR code",
            )
          }
        }
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Item Name") },
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("input_name"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text("Category") },
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = supplier,
            onValueChange = { supplier = it },
            label = { Text("Supplier") },
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f).testTag("input_supplier"),
          )
        }
        if (warehouses.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(warehouses, key = { it.id }) { wh ->
              FilterChip(
                selected = selectedWarehouse.equals(wh.name, ignoreCase = true),
                onClick = {
                  selectedWarehouse = wh.name
                  val knownBin = existing?.binForWarehouse(wh.name).orEmpty()
                  if (knownBin.isNotBlank()) binLocation = knownBin
                },
                shape = ClayPillShape,
                label = { Text(if (wh.code.isNotBlank()) "${wh.name} (${wh.code})" else wh.name) },
              )
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = selectedWarehouse,
            onValueChange = { selectedWarehouse = it },
            label = { Text("Warehouse") },
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1.2f).testTag("input_warehouse"),
          )
          OutlinedTextField(
            value = binLocation,
            onValueChange = { binLocation = it },
            label = { Text("Bin / Rack") },
            placeholder = { Text("A1") },
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(0.8f).testTag("input_bin"),
          )
        }
        if (suggestedBins.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(suggestedBins) { bin ->
              FilterChip(
                selected = binLocation.equals(bin, ignoreCase = true),
                onClick = { binLocation = bin },
                shape = ClayPillShape,
                label = { Text("Bin $bin") },
              )
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = quantityText,
            onValueChange = { quantityText = it.filter(Char::isDigit) },
            label = { Text("Stock Qty") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f).testTag("input_quantity"),
          )
          OutlinedTextField(
            value = reorderPointText,
            onValueChange = { reorderPointText = it.filter(Char::isDigit) },
            label = { Text("Reorder At") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = reorderQtyText,
            onValueChange = { reorderQtyText = it.filter(Char::isDigit) },
            label = { Text("Order Qty") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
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
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = unitCostText,
            onValueChange = { unitCostText = it },
            label = { Text("Unit Cost (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = sellingPriceText,
            onValueChange = { sellingPriceText = it },
            label = { Text("MRP / Price (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = hsnCode,
          onValueChange = { hsnCode = it },
          label = { Text("HSN Code (opt.)") },
          placeholder = { Text("e.g. 8471") },
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("input_hsn"),
        )
        Text(
          text = "GST Slab ($gstRatePercent%)",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(IndiaFormat.GST_SLABS) { slab ->
            FilterChip(
              selected = gstRatePercent == slab,
              onClick = { gstRatePercent = slab },
              shape = ClayPillShape,
              label = { Text("$slab%") },
              modifier = Modifier.testTag("gst_slab_$slab"),
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = dailyRateText,
            onValueChange = { dailyRateText = it },
            label = { Text("Daily Sales") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = reserveText,
            onValueChange = { reserveText = it.filter(Char::isDigit) },
            label = { Text("Reserve Qty") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = batchCode,
            onValueChange = { batchCode = it },
            label = { Text("Batch (opt.)") },
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = expiryDaysText,
            onValueChange = { expiryDaysText = it.filter(Char::isDigit) },
            label = { Text("Expires (days)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Automated Reordering", style = MaterialTheme.typography.titleSmall)
            Text(
              "Auto-create PO when stock reaches reorder point",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = autoReorder, onCheckedChange = { autoReorder = it })
        }
        if (existing != null && canDelete && onDelete != null) {
          TextButton(
            onClick = { onDelete(existing) },
            colors = ButtonDefaults.textButtonColors(contentColor = StatusCritical),
          ) {
            Text("Delete SKU")
          }
        }
      }
    },
    confirmButton = {
      GlassClayPillButton(
        onClick = {
          val cost = unitCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1.0
          val price = sellingPriceText.toDoubleOrNull()?.coerceAtLeast(cost) ?: (cost * 1.35)
          val expDays = expiryDaysText.toIntOrNull()
          val expiryMillis = expDays?.let { System.currentTimeMillis() + it * 86_400_000L }
          onSave(
            InventoryItem(
              docId = existing?.docId ?: "",
              sku = sku.trim().uppercase(Locale.US),
              name = name.trim(),
              category = category.trim().ifBlank { "General" },
              supplier = supplier.trim(),
              quantity = quantityText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
              reorderPoint = reorderPointText.toIntOrNull()?.coerceAtLeast(1) ?: 10,
              reorderQuantity = reorderQtyText.toIntOrNull()?.coerceAtLeast(1) ?: 25,
              dailyUsageRate = dailyRateText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 1.0,
              leadTimeDays = leadTimeText.toIntOrNull()?.coerceAtLeast(1) ?: 3,
              unitCost = cost,
              sellingPrice = price,
              reserveQuantity = reserveText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
              batchCode = batchCode.trim(),
              expiryDateMillis = expiryMillis,
              binLocation = binLocation.trim().uppercase(Locale.US),
              warehouseQuantities = existing?.warehouseQuantities ?: emptyMap(),
              warehouseBins = existing?.warehouseBins ?: emptyMap(),
              autoReorderEnabled = autoReorder,
              hsnCode = hsnCode.trim().uppercase(Locale.US),
              gstRatePercent = gstRatePercent,
            ),
            selectedWarehouse.trim(),
          )
        },
        enabled = isFormValid,
        modifier = Modifier.testTag("save_item_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun AdjustStockDialog(
  item: InventoryItem,
  canEditSku: Boolean = true,
  canManageReserve: Boolean = true,
  onDismiss: () -> Unit,
  onConfirmTransaction: (MovementType, Int, String, String) -> Unit,
  onReleaseReserve: () -> Unit,
  onHoldReserve: () -> Unit,
  onEditItem: () -> Unit,
  onManualReorder: () -> Unit,
) {
  var selectedType by remember { mutableStateOf(MovementType.SALE) }
  var amountText by remember { mutableStateOf("5") }
  var reason by remember { mutableStateOf("Retail / warehouse dispatch") }
  val warehouseKeys = remember(item) { item.warehouseQuantities.keys.toList() }
  var selectedWarehouse by remember(item) {
    mutableStateOf(warehouseKeys.firstOrNull().orEmpty())
  }

  val types = remember {
    listOf(
      MovementType.SALE,
      MovementType.RECEIVE,
      MovementType.RETURN,
      MovementType.DAMAGED,
      MovementType.LOST,
      MovementType.DISCREPANCY,
    )
  }

  val amount = amountText.toIntOrNull()?.coerceAtLeast(0) ?: 0
  val projected =
    when (selectedType) {
      MovementType.SALE,
      MovementType.DAMAGED,
      MovementType.LOST,
      MovementType.RESERVE -> item.quantity - amount
      MovementType.RECEIVE,
      MovementType.RETURN -> item.quantity + amount
      MovementType.DISCREPANCY -> amount
      MovementType.TRANSFER -> item.quantity
    }
  val isValid =
    (selectedType == MovementType.DISCREPANCY || amount > 0) && projected >= 0
  val willTriggerAuto = item.autoReorderEnabled && projected in 0..item.reorderPoint

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = ClayDialogShape,
    containerColor = glassDialogContainerColor(),
    title = {
      Column {
        Text(item.name, style = MaterialTheme.typography.titleLarge)
        val binText =
          item.binForWarehouse(selectedWarehouse).takeIf { it.isNotBlank() }?.let { " · Bin $it" } ?: ""
        Text(
          "${item.sku} · Floor: ${item.quantity} · Reserve: ${item.reserveQuantity}$binText",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (warehouseKeys.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(warehouseKeys) { wh ->
              val qty = item.warehouseQuantities[wh] ?: 0
              val bin = item.binForWarehouse(wh)
              val label = if (bin.isNotBlank()) "$wh ($bin): $qty" else "$wh: $qty"
              FilterChip(
                selected = selectedWarehouse == wh,
                onClick = { selectedWarehouse = wh },
                shape = ClayPillShape,
                label = { Text(label) },
              )
            }
          }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(types) { type ->
            FilterChip(
              selected = selectedType == type,
              onClick = {
                selectedType = type
                reason =
                  when (type) {
                    MovementType.SALE -> "Retail / warehouse dispatch"
                    MovementType.RECEIVE -> "Supplier delivery intake"
                    MovementType.RETURN -> "Customer return"
                    MovementType.DAMAGED -> "Damaged during handling"
                    MovementType.LOST -> "Missing during bin check"
                    MovementType.DISCREPANCY -> "Physical stocktake count"
                    MovementType.RESERVE -> "Safety reserve hold"
                    MovementType.TRANSFER -> "Inter-warehouse transfer"
                  }
                if (type == MovementType.DISCREPANCY) amountText = item.quantity.toString()
              },
              shape = ClayPillShape,
              label = { Text(type.label) },
              modifier = Modifier.testTag("tx_type_${type.name}"),
            )
          }
        }
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter(Char::isDigit) },
          label = {
            Text(
              if (selectedType == MovementType.DISCREPANCY) "Counted Physical Units"
              else "Units"
            )
          },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("adjust_units_input"),
        )
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it },
          label = { Text("Reason") },
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth(),
        )
        Text(
          text =
            when {
              projected < 0 -> "Blocked: exceeds available stock (${item.quantity})"
              willTriggerAuto -> "New Stock: $projected units (triggers auto-reorder)"
              else -> "New Stock: $projected units"
            },
          style = MaterialTheme.typography.labelLarge,
          color =
            when {
              projected < 0 || willTriggerAuto -> StatusCritical
              else -> MaterialTheme.colorScheme.primary
            },
        )
        if (canManageReserve && (item.reserveQuantity > 0 || item.quantity >= 10)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (item.reserveQuantity > 0) {
              GlassClaySecondaryButton(
                onClick = onReleaseReserve,
                modifier = Modifier.weight(1f).testTag("dialog_release_reserve"),
              ) {
                Text("Release ${item.reserveQuantity} Rsv")
              }
            }
            if (item.quantity >= 10) {
              GlassClaySecondaryButton(
                onClick = onHoldReserve,
                modifier = Modifier.weight(1f).testTag("dialog_hold_reserve"),
              ) {
                Text("Hold 10 Rsv")
              }
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (canEditSku) {
            GlassClaySecondaryButton(onClick = onEditItem, modifier = Modifier.weight(1f)) {
              Text("Edit SKU")
            }
          }
          GlassClaySecondaryButton(onClick = onManualReorder, modifier = Modifier.weight(1f)) {
            Text(if (canEditSku) "Order +${item.reorderQuantity}" else "Request PO +${item.reorderQuantity}")
          }
        }
      }
    },
    confirmButton = {
      GlassClayPillButton(
        onClick = { onConfirmTransaction(selectedType, amount, reason, selectedWarehouse) },
        enabled = isValid,
        modifier = Modifier.testTag("confirm_adjust_button"),
      ) {
        Text("Apply")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
fun StockMovementLogDialog(
  movements: List<StockMovement>,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = ClayDialogShape,
    containerColor = glassDialogContainerColor(),
    title = { Text("Real-Time Stock Movements") },
    text = {
      if (movements.isEmpty()) {
        Text(
          "No stock movements recorded yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(movements, key = { it.id }) { movement ->
            Column {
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
                    Surface(
                      shape = RoundedCornerShape(4.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                      Text(
                        text = movement.type,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                      )
                    }
                    Text(
                      text = "${movement.sku} · ${movement.itemName}",
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                    )
                  }
                  val whSuffix =
                    if (movement.warehouseName.isNotBlank()) " · ${movement.warehouseName}" else ""
                  Text(
                    text = "${movement.reason}$whSuffix · by ${movement.actor} · ${IndiaFormat.formatDateTime(movement.timestampMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                val sign = if (movement.delta >= 0) "+${movement.delta}" else "${movement.delta}"
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = sign,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (movement.delta >= 0) StatusHealthy else StatusCritical,
                  )
                  Text(
                    text = "Bal: ${movement.resultingQuantity}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Spacer(Modifier.height(6.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            }
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
  )
}

@Composable
fun UserProfileDialog(
  isDemoMode: Boolean = false,
  userId: String,
  userName: String,
  userEmail: String,
  workspaceTitle: String = "",
  activeRole: WorkspaceRole = WorkspaceRole.OWNER,
  sharedWorkspaceCount: Int = 0,
  hasGeminiKey: Boolean,
  maskedGeminiKey: String?,
  isDarkTheme: Boolean = true,
  onToggleTheme: () -> Unit = {},
  onOpenTeamAccess: () -> Unit = {},
  onSwitchToGoogleSignIn: () -> Unit = {},
  onOpenGitHubRepo: () -> Unit = {},
  onOpenGeminiKeySetup: () -> Unit,
  onOpenTerms: () -> Unit,
  onCopyUid: () -> Unit,
  onSignOut: () -> Unit,
  onRequestDeleteAccount: () -> Unit = {},
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = ClayDialogShape,
    containerColor = glassDialogContainerColor(),
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(if (isDemoMode) "Demo Mode Settings" else "Account & Settings")
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = userName.ifBlank { "Signed-in User" },
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        if (userEmail.isNotBlank()) {
          Text(
            text = userEmail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = if (isDemoMode) "Offline Demo Workspace & Role" else "Active Workspace & Role",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${workspaceTitle.ifBlank { "Personal Workspace" }} · ${activeRole.label}",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = if (isDemoMode) "Storage: Local Demo Cache (Zero Firebase writes)" else "UID: $userId",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (isDemoMode) {
          GlassClayPillButton(
            onClick = onSwitchToGoogleSignIn,
            modifier = Modifier.fillMaxWidth().testTag("profile_demo_google_signin"),
          ) {
            Text("Continue with Google (Live Sync)", maxLines = 1)
          }
        }
        GlassClayPillButton(
          onClick = onOpenTeamAccess,
          modifier = Modifier.fillMaxWidth().testTag("profile_team_access_button"),
        ) {
          Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          val wsBadge = if (!isDemoMode && sharedWorkspaceCount > 0) " ($sharedWorkspaceCount)" else ""
          Text(if (isDemoMode) "Demo Roles & Simulated Team" else "Team, Roles & Workspaces$wsBadge", maxLines = 1)
        }
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = if (isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Column {
                Text(
                  text = if (isDarkTheme) "Dark Mode" else "Light Mode",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Switch app theme anytime",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = isDarkTheme,
              onCheckedChange = { onToggleTheme() },
              modifier = Modifier.testTag("profile_theme_switch"),
            )
          }
        }
        if (!isDemoMode) {
          GlassClaySecondaryButton(
            onClick = onCopyUid,
            modifier = Modifier.fillMaxWidth().testTag("copy_uid_button"),
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Copy User ID")
          }
          GlassClaySecondaryButton(
            onClick = onOpenGeminiKeySetup,
            modifier = Modifier.fillMaxWidth().testTag("profile_gemini_key_button"),
          ) {
            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              if (hasGeminiKey) "Gemini Key: ${maskedGeminiKey.orEmpty()}"
              else "Setup Own Gemini API Key (Optional)"
            )
          }
        }
        GlassClaySecondaryButton(
          onClick = onOpenGitHubRepo,
          modifier = Modifier.fillMaxWidth().testTag("profile_github_button"),
        ) {
          Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Open-Source Repo • Teertha Koduri", maxLines = 1)
        }
        GlassClaySecondaryButton(
          onClick = onOpenTerms,
          modifier = Modifier.fillMaxWidth().testTag("profile_terms_button"),
        ) {
          Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Terms, Privacy & Open Source")
        }
        if (!isDemoMode) {
          TextButton(
            onClick = onRequestDeleteAccount,
            colors = ButtonDefaults.textButtonColors(contentColor = StatusCritical),
            modifier = Modifier.fillMaxWidth().testTag("profile_delete_account_button"),
          ) {
            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Delete Account & Cloud Data")
          }
        }
      }
    },
    confirmButton = {
      GlassClayPillButton(
        onClick = onSignOut,
        containerColor = StatusCritical,
        modifier = Modifier.testTag("profile_sign_out_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (isDemoMode) "Exit Demo Mode" else "Sign Out")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
fun DeleteAccountConfirmDialog(
  isDeleting: Boolean,
  onConfirmDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = { if (!isDeleting) onDismiss() },
    shape = ClayDialogShape,
    containerColor = glassDialogContainerColor(),
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = StatusCritical)
        Text("Delete Account & Data?")
      }
    },
    text = {
      Text(
        text =
          "This permanently deletes all your SKUs, warehouses, purchase orders, stock movements, and profile from Cloud Firestore, erases your saved local Gemini API key, and deletes your StockChest login account. This cannot be undone.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      GlassClayPillButton(
        onClick = onConfirmDelete,
        enabled = !isDeleting,
        containerColor = StatusCritical,
        modifier = Modifier.testTag("confirm_delete_account_button"),
      ) {
        Text(if (isDeleting) "Deleting..." else "Permanently Delete")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isDeleting) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun AddWarehouseDialog(
  onAdd: (name: String, code: String, binsCsv: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var code by remember { mutableStateOf("") }
  var binsCsv by remember { mutableStateOf("A1, A2, B1") }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = ClayDialogShape,
    containerColor = glassDialogContainerColor(),
    title = { Text("Add Warehouse & Bins") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Quick Indian Hub Presets",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(IndiaFormat.INDIAN_HUB_PRESETS, key = { it.code }) { preset ->
            FilterChip(
              selected = code.equals(preset.code, ignoreCase = true),
              onClick = {
                name = preset.name
                code = preset.code
                binsCsv = preset.binsCsv
              },
              shape = ClayPillShape,
              label = { Text(preset.shortLabel) },
            )
          }
        }
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Warehouse Name") },
          placeholder = { Text("Mumbai Bhiwandi Hub") },
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("dialog_wh_name"),
        )
        OutlinedTextField(
          value = code,
          onValueChange = { code = it },
          label = { Text("Short Code (opt.)") },
          placeholder = { Text("MUM-01") },
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("dialog_wh_code"),
        )
        OutlinedTextField(
          value = binsCsv,
          onValueChange = { binsCsv = it },
          label = { Text("Bin / Rack Zones (comma-separated)") },
          placeholder = { Text("A1, A2, B1, C1") },
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("dialog_wh_bins"),
        )
      }
    },
    confirmButton = {
      GlassClayPillButton(
        onClick = {
          onAdd(name.trim(), code.trim(), binsCsv.trim())
          onDismiss()
        },
        enabled = name.isNotBlank(),
        modifier = Modifier.testTag("confirm_add_warehouse"),
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun SendPoEmailDialog(
  order: ReorderOrder,
  onSend: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var recipientEmail by remember(order.id) {
    val slug = order.supplier.lowercase().replace(Regex("[^a-z0-9]"), "")
    mutableStateOf("orders@$slug.in")
  }
  val poCode = order.docId.take(6).uppercase(Locale.US).ifBlank { "NEW" }
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = ClayDialogShape,
    containerColor = glassDialogContainerColor(),
    title = { Text("Dispatch Purchase Order #$poCode") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "${order.orderQuantity} x ${order.itemName} (${order.sku}) · ${IndiaFormat.formatInr(order.estimatedCost)}",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          "Supplier: ${order.supplier}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (order.requiresEWayBill) {
          Surface(
            shape = ClayPillShape,
            color = StatusWarning.copy(alpha = 0.16f),
          ) {
            Text(
              text = "GST e-Way Bill Required (value >= ₹50,000)",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = StatusWarning,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        OutlinedTextField(
          value = recipientEmail,
          onValueChange = { recipientEmail = it },
          label = { Text("Supplier Email") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          singleLine = true,
          shape = ClayInputShape,
          colors = glassOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("po_email_input"),
        )
      }
    },
    confirmButton = {
      GlassClayPillButton(
        onClick = { onSend(recipientEmail.trim()) },
        enabled = recipientEmail.contains("@"),
        modifier = Modifier.testTag("confirm_send_po_email"),
      ) {
        Text("Open Email & Mark Sent")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun TeamAccessDialog(
  isDemoMode: Boolean = false,
  ownUid: String,
  activeWorkspaceId: String,
  organizationName: String,
  actualRole: WorkspaceRole,
  ownerPreviewRole: WorkspaceRole,
  effectiveRole: WorkspaceRole,
  teamMembers: List<WorkspaceMembership>,
  sharedWorkspaces: List<SharedWorkspaceSummary>,
  onSelectWorkspace: (String) -> Unit,
  onSetOwnerPreviewRole: (WorkspaceRole) -> Unit,
  onSaveOrganizationName: (String) -> Unit,
  onGrantMember: (email: String, displayName: String, role: WorkspaceRole) -> Unit,
  onRevokeMember: (emailLower: String) -> Unit,
  onRemoveMember: (emailLower: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var orgDraft by remember(organizationName) { mutableStateOf(organizationName) }
  var inviteEmail by remember { mutableStateOf("") }
  var inviteName by remember { mutableStateOf("") }
  var inviteRole by remember { mutableStateOf(WorkspaceRole.MANAGER) }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = ClayDialogShape,
    containerColor = glassDialogContainerColor(),
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(if (isDemoMode) "Demo Roles & Simulated Team" else "Institutional Roles & Team")
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (isDemoMode) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = StatusWarning.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "DEMO SIMULATION: Switch Owner/Manager/Employee or edit teammates below without sending real invitations or modifying Firebase.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
        // Active Role Matrix Info
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Active Mode: ${effectiveRole.label}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = effectiveRole.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (isDemoMode) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
              Text("Demo Role Switcher", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(
              text = "Switch roles anytime to test RBAC permissions across tabs (never grants real Firebase permissions):",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              WorkspaceRole.entries.forEach { mode ->
                FilterChip(
                  selected = effectiveRole == mode,
                  onClick = { onSetOwnerPreviewRole(mode) },
                  shape = ClayPillShape,
                  label = { Text(mode.label, maxLines = 1) },
                  modifier = Modifier.testTag("dialog_demo_role_${mode.name}"),
                )
              }
            }
          }
        }

        // Organization Workspace Switcher
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Business, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Switch Workspace", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          Surface(
            onClick = { onSelectWorkspace(ownUid) },
            shape = RoundedCornerShape(18.dp),
            color =
              if (activeWorkspaceId == ownUid) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border =
              if (activeWorkspaceId == ownUid) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
              else null,
            modifier = Modifier.fillMaxWidth().testTag("workspace_own_card"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (activeWorkspaceId == ownUid && organizationName.isNotBlank()) organizationName else "My Organization",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Full administrative workspace",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = "OWNER",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          val activeShared = sharedWorkspaces.filter { it.isActive && it.ownerUid != ownUid }
          if (activeShared.isEmpty()) {
            Text(
              text = "No external organizations shared with your Google email yet.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            activeShared.forEach { ws ->
              val selected = activeWorkspaceId == ws.ownerUid
              Surface(
                onClick = { onSelectWorkspace(ws.ownerUid) },
                shape = RoundedCornerShape(18.dp),
                color =
                  if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border =
                  if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier.fillMaxWidth().testTag("workspace_shared_${ws.ownerUid}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = ws.displayTitle,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "Owner: ${ws.ownerName.ifBlank { ws.ownerUid.take(8) }}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Text(
                    text = ws.role.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (ws.role == WorkspaceRole.MANAGER) StatusHealthy else StatusWarning,
                  )
                }
              }
            }
          }
        }

        // Owner-only Controls
        if (actualRole == WorkspaceRole.OWNER) {
          if (!isDemoMode) {
            HorizontalDivider()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text("Owner UI Mode Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              }
              Text(
                text = "Test how Manager and Employee views behave without logging out:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WorkspaceRole.entries.forEach { mode ->
                  FilterChip(
                    selected = ownerPreviewRole == mode,
                    onClick = { onSetOwnerPreviewRole(mode) },
                    shape = ClayPillShape,
                    label = { Text(mode.label, maxLines = 1) },
                    modifier = Modifier.testTag("preview_role_${mode.name}"),
                  )
                }
              }
            }
          }

          HorizontalDivider()
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Organization Name", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              OutlinedTextField(
                value = orgDraft,
                onValueChange = { orgDraft = it },
                label = { Text("Store / Institution") },
                singleLine = true,
                shape = ClayInputShape,
                colors = glassOutlinedTextFieldColors(),
                modifier = Modifier.weight(1f).testTag("org_name_input"),
              )
              GlassClayPillButton(
                onClick = { onSaveOrganizationName(orgDraft) },
                enabled = orgDraft.isNotBlank(),
                modifier = Modifier.testTag("save_org_name_button"),
              ) {
                Text("Save", maxLines = 1)
              }
            }
          }

          HorizontalDivider()
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
              Text("Grant Teammate Access", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
              value = inviteEmail,
              onValueChange = { inviteEmail = it },
              label = { Text("Teammate Google Email") },
              placeholder = { Text("manager@company.com") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("invite_email_input"),
            )
            OutlinedTextField(
              value = inviteName,
              onValueChange = { inviteName = it },
              label = { Text("Display Name (opt.)") },
              placeholder = { Text("Raj Sharma") },
              singleLine = true,
              shape = ClayInputShape,
              colors = glassOutlinedTextFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("invite_name_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              FilterChip(
                selected = inviteRole == WorkspaceRole.MANAGER,
                onClick = { inviteRole = WorkspaceRole.MANAGER },
                shape = ClayPillShape,
                label = { Text("Manager", maxLines = 1) },
                modifier = Modifier.testTag("invite_role_manager"),
              )
              FilterChip(
                selected = inviteRole == WorkspaceRole.EMPLOYEE,
                onClick = { inviteRole = WorkspaceRole.EMPLOYEE },
                shape = ClayPillShape,
                label = { Text("Employee", maxLines = 1) },
                modifier = Modifier.testTag("invite_role_employee"),
              )
              Spacer(Modifier.weight(1f))
              GlassClayPillButton(
                onClick = {
                  onGrantMember(inviteEmail, inviteName, inviteRole)
                  inviteEmail = ""
                  inviteName = ""
                },
                enabled = inviteEmail.contains("@") && inviteEmail.contains("."),
                modifier = Modifier.testTag("grant_member_button"),
              ) {
                Text("Grant", maxLines = 1)
              }
            }
          }
        }

        // Team Roster (visible to Owner & Manager)
        if (actualRole == WorkspaceRole.OWNER || actualRole == WorkspaceRole.MANAGER) {
          HorizontalDivider()
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Team Roster (${teamMembers.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            if (teamMembers.isEmpty()) {
              Text(
                text = "No Managers or Employees added yet. Grant access above using their Google sign-in email.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              teamMembers.forEach { member ->
                val statusColor = if (member.isActive) StatusHealthy else StatusCritical
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                  modifier = Modifier.fillMaxWidth().testTag("team_member_${member.email}"),
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = member.displayName.ifBlank { member.email },
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = member.email,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      Text(
                        text = if (member.isActive) member.role.label else "REVOKED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                      )
                    }
                    if (actualRole == WorkspaceRole.OWNER) {
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val altRole =
                          if (member.role == WorkspaceRole.MANAGER) WorkspaceRole.EMPLOYEE
                          else WorkspaceRole.MANAGER
                        GlassClaySecondaryButton(
                          onClick = { onGrantMember(member.email, member.displayName, altRole) },
                          modifier = Modifier.weight(1f),
                        ) {
                          Text(
                            if (member.isActive) "Make ${altRole.label}" else "Reactivate (${member.role.label})",
                            maxLines = 1,
                          )
                        }
                        if (member.isActive) {
                          TextButton(
                            onClick = { onRevokeMember(member.email) },
                            colors = ButtonDefaults.textButtonColors(contentColor = StatusCritical),
                          ) {
                            Text("Revoke", maxLines = 1)
                          }
                        } else {
                          TextButton(
                            onClick = { onRemoveMember(member.email) },
                            colors = ButtonDefaults.textButtonColors(contentColor = StatusCritical),
                          ) {
                            Text("Remove", maxLines = 1)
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
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Done") }
    },
  )
}

@Composable
fun DemoResetConfirmDialog(
  onConfirmReset: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = ClayDialogShape,
    containerColor = glassDialogContainerColor(),
    title = { Text("Reset Demo Data?") },
    text = {
      Text(
        text = "This restores all Indian sample SKUs, warehouses, purchase orders, batches, vehicles, and roles back to their original Demo starting state.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      GlassClayPillButton(
        onClick = onConfirmReset,
        modifier = Modifier.testTag("confirm_demo_reset_button"),
      ) {
        Text("Reset Demo")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun SimulatedPoEmailPreviewDialog(
  recipient: String,
  subject: String,
  body: String,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = ClayDialogShape,
    containerColor = glassDialogContainerColor(),
    title = { Text("Simulated Email Preview (Demo Mode)") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = StatusWarning.copy(alpha = 0.14f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "DEMO SIMULATION: No real email was sent. Purchase order marked Sent inside Demo Mode.",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = StatusWarning,
            modifier = Modifier.padding(10.dp),
          )
        }
        Text("To: $recipient", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text("Subject: $subject", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        HorizontalDivider()
        Text(
          text = body,
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    },
    confirmButton = {
      GlassClayPillButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("close_simulated_email_preview"),
      ) {
        Text("Done")
      }
    },
  )
}
