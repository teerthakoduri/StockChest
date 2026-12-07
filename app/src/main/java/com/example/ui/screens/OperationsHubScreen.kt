package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.InventoryItem
import com.example.data.local.ReorderOrder
import com.example.ui.InventoryUiState
import com.example.ui.components.ClayPillShape
import com.example.ui.components.UserIdentityBanner

enum class OrdersOpsSection(val label: String) {
  PURCHASE_ORDERS("Purchase Orders"),
  DOCKS("Inbound & 14d Flow"),
  RESERVE("Reserve & Backup"),
  REPORTS("Reports & 12m"),
  TOOLS("Stocktake & JSON"),
}

@Composable
fun OperationsHubScreen(
  uiState: InventoryUiState,
  selectedSection: OrdersOpsSection,
  onSelectSection: (OrdersOpsSection) -> Unit,
  onOpenProfile: () -> Unit,
  onSignOut: () -> Unit,
  onApproveOrder: (String) -> Unit,
  onApproveAllPending: () -> Unit,
  onMarkOrderSent: (String) -> Unit,
  onSendOrderEmail: (ReorderOrder) -> Unit,
  onReceiveOrder: (String) -> Unit,
  onCancelOrder: (String) -> Unit,
  onRunAutoSweep: () -> Unit,
  onAskAiCloseGaps: () -> Unit,
  onAddVehicle: (String, String, String, Int, Int, Int, String, String, String) -> Unit,
  onReleaseReserve: (InventoryItem) -> Unit,
  onHoldReserve: (InventoryItem) -> Unit,
  onAddBackupSupplier: (String, String, Int, String) -> Unit,
  onSwitchSupplierToBackup: (String) -> Unit,
  onSaveStocktake: (InventoryItem, Int, String) -> Unit,
  onExportBackupJson: () -> Unit,
  onImportBackupJson: () -> Unit,
  onExportInventoryCsv: () -> Unit,
  onExportMovementsCsv: () -> Unit,
  onCopyInventoryCsv: () -> Unit,
  onShareExecutiveSummary: () -> Unit,
  onOpenTeamAccess: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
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
        Text(
          text = "Orders & Supply Ops",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      item {
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(OrdersOpsSection.entries) { section ->
            FilterChip(
              selected = selectedSection == section,
              onClick = { onSelectSection(section) },
              shape = ClayPillShape,
              label = { Text(section.label, maxLines = 1) },
              modifier = Modifier.testTag("ops_section_${section.name}"),
            )
          }
        }
      }

      item {
        AnimatedContent(targetState = selectedSection, label = "ops_section_anim") { section ->
          when (section) {
            OrdersOpsSection.PURCHASE_ORDERS ->
              ReordersSectionContent(
                uiState = uiState,
                onApproveOrder = onApproveOrder,
                onApproveAllPending = onApproveAllPending,
                onMarkOrderSent = onMarkOrderSent,
                onSendOrderEmail = onSendOrderEmail,
                onReceiveOrder = onReceiveOrder,
                onCancelOrder = onCancelOrder,
                onRunAutoSweep = onRunAutoSweep,
              )
            OrdersOpsSection.DOCKS ->
              LogisticsFlowSection(
                uiState = uiState,
                onAskAiCloseGaps = onAskAiCloseGaps,
                onAddVehicle = onAddVehicle,
              )
            OrdersOpsSection.RESERVE ->
              ReserveAndBackupSection(
                uiState = uiState,
                onReleaseReserve = onReleaseReserve,
                onHoldReserve = onHoldReserve,
                onAddBackupSupplier = onAddBackupSupplier,
                onSwitchSupplierToBackup = onSwitchSupplierToBackup,
              )
            OrdersOpsSection.REPORTS ->
              ReportsSection(
                uiState = uiState,
                onExportInventoryCsv = onExportInventoryCsv,
                onExportMovementsCsv = onExportMovementsCsv,
                onCopyInventoryCsv = onCopyInventoryCsv,
                onShareExecutiveSummary = onShareExecutiveSummary,
              )
            OrdersOpsSection.TOOLS ->
              ToolsSection(
                uiState = uiState,
                onSaveStocktake = onSaveStocktake,
                onExportBackupJson = onExportBackupJson,
                onImportBackupJson = onImportBackupJson,
                onExportInventoryCsv = onExportInventoryCsv,
                onExportMovementsCsv = onExportMovementsCsv,
              )
          }
        }
      }
    }
  }
}
