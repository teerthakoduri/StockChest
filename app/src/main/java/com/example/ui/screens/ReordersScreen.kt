package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ReorderOrder
import com.example.data.local.ReorderStatus
import com.example.ui.InventoryUiState
import com.example.ui.components.EmptyStateShowcaseCard
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusWarning
import com.example.util.IndiaFormat
import java.util.Locale

@Composable
fun ReordersSectionContent(
  uiState: InventoryUiState,
  onApproveOrder: (String) -> Unit,
  onApproveAllPending: () -> Unit,
  onMarkOrderSent: (String) -> Unit,
  onSendOrderEmail: (ReorderOrder) -> Unit,
  onReceiveOrder: (String) -> Unit,
  onCancelOrder: (String) -> Unit,
  onRunAutoSweep: () -> Unit,
) {
  val canApproveOps = uiState.effectiveRole.canApproveOrders
  val openPoBudget = remember(uiState.orders) {
    uiState.orders
      .filter {
        it.statusEnum == ReorderStatus.PENDING ||
          it.statusEnum == ReorderStatus.APPROVED ||
          it.statusEnum == ReorderStatus.SENT
      }
      .sumOf { it.estimatedCost }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Supplier Purchase Orders",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Open budget: ${IndiaFormat.formatInr(openPoBudget)}",
          style = MaterialTheme.typography.bodySmall,
          color = NeonCyan,
          maxLines = 1,
        )
      }
      if (canApproveOps) {
        FilledTonalButton(
          onClick = onRunAutoSweep,
          modifier = Modifier.testTag("reorders_sweep_button"),
        ) {
          Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Scan", maxLines = 1)
        }
      }
    }

    if (!canApproveOps) {
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("employee_po_notice"),
        shape = RoundedCornerShape(10.dp),
        color = StatusWarning.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.3f)),
      ) {
        Text(
          text = "Employee mode: You can request pending POs from Stock Catalog. Approving, sending, receiving, or cancelling POs requires Manager or Owner access.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    if (canApproveOps && uiState.pendingOrderCount > 0) {
      Button(
        onClick = onApproveAllPending,
        modifier = Modifier.fillMaxWidth().testTag("approve_all_orders_button"),
      ) {
        Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Approve All Pending (${uiState.pendingOrderCount})", maxLines = 1)
      }
    }

    if (uiState.orders.isEmpty()) {
      EmptyStateShowcaseCard(
        title = stringResource(R.string.empty_reorders_title),
        body = stringResource(R.string.empty_reorders_body),
        actionLabel = if (canApproveOps) "Run Low-Stock Scan" else null,
        onAction = if (canApproveOps) onRunAutoSweep else null,
      )
    } else {
      uiState.orders.forEach { order ->
        ReorderOrderCard(
          order = order,
          canApproveOps = canApproveOps,
          onApprove = { onApproveOrder(order.id) },
          onMarkSent = { onMarkOrderSent(order.id) },
          onSendEmail = { onSendOrderEmail(order) },
          onReceive = { onReceiveOrder(order.id) },
          onCancel = { onCancelOrder(order.id) },
        )
      }
    }
  }
}

@Composable
fun ReordersScreen(
  uiState: InventoryUiState,
  onApproveOrder: (String) -> Unit,
  onApproveAllPending: () -> Unit,
  onMarkOrderSent: (String) -> Unit,
  onSendOrderEmail: (ReorderOrder) -> Unit,
  onReceiveOrder: (String) -> Unit,
  onCancelOrder: (String) -> Unit,
  onRunAutoSweep: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 700.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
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
      }
    }
  }
}

@Composable
private fun ReorderOrderCard(
  order: ReorderOrder,
  canApproveOps: Boolean,
  onApprove: () -> Unit,
  onMarkSent: () -> Unit,
  onSendEmail: () -> Unit,
  onReceive: () -> Unit,
  onCancel: () -> Unit,
) {
  val poCode = order.docId.take(6).uppercase(Locale.US).ifBlank { "PO" }

  val statusColor =
    when (order.statusEnum) {
      ReorderStatus.PENDING -> StatusWarning
      ReorderStatus.APPROVED -> NeonCyan
      ReorderStatus.SENT -> PurpleBright
      ReorderStatus.RECEIVED -> StatusHealthy
      ReorderStatus.CANCELLED -> StatusCritical
    }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("order_card_${order.id}"),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = if (order.autoGenerated) "AUTO #$poCode" else "PO #$poCode",
              style = MaterialTheme.typography.labelSmall,
              color = NeonCyan,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
          Text(
            text = IndiaFormat.formatDateTime(order.createdAtMillis),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = statusColor.copy(alpha = 0.16f),
        ) {
          Text(
            text = order.statusEnum.name,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = statusColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(Modifier.height(8.dp))
      Text(
        text = "${order.itemName} (${order.sku})",
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${order.orderQuantity} u · ${order.supplier} · ${IndiaFormat.formatInr(order.estimatedCost)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (order.requiresEWayBill) {
        Spacer(Modifier.height(4.dp))
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = StatusWarning.copy(alpha = 0.15f),
        ) {
          Text(
            text = "e-Way Bill Req (>= ₹50,000)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = StatusWarning,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = order.rationale,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (canApproveOps) {
        when (order.statusEnum) {
          ReorderStatus.PENDING -> {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = onApprove,
                modifier = Modifier.weight(1f).testTag("approve_order_${order.id}"),
              ) {
                Text("Approve PO", maxLines = 1)
              }
              OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_order_${order.id}"),
              ) {
                Text("Cancel", maxLines = 1)
              }
            }
          }
          ReorderStatus.APPROVED -> {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilledTonalButton(
                onClick = onSendEmail,
                modifier = Modifier.weight(1f).testTag("email_order_${order.id}"),
              ) {
                Icon(Icons.Filled.MailOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Email PO", maxLines = 1)
              }
              OutlinedButton(
                onClick = onMarkSent,
                modifier = Modifier.weight(1f).testTag("send_order_${order.id}"),
              ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Mark Sent", maxLines = 1)
              }
            }
            Spacer(Modifier.height(6.dp))
            Button(
              onClick = onReceive,
              modifier = Modifier.fillMaxWidth().testTag("receive_order_${order.id}"),
            ) {
              Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Receive (+${order.orderQuantity})", maxLines = 1)
            }
          }
          ReorderStatus.SENT -> {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = onReceive,
                modifier = Modifier.weight(1f).testTag("receive_order_${order.id}"),
              ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Receive (+${order.orderQuantity})", maxLines = 1)
              }
              OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_order_${order.id}"),
              ) {
                Text("Cancel", maxLines = 1)
              }
            }
          }
          ReorderStatus.RECEIVED,
          ReorderStatus.CANCELLED -> Unit
        }
      }
    }
  }
}
