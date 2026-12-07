package com.example.data.demo

import com.example.data.ai.AiForecastRepository
import com.example.data.ai.AiForecastSummary
import com.example.data.ai.ForecastRisk
import com.example.data.ai.InventoryAnalyticsCalculator
import com.example.data.local.DeliveryVehicle
import com.example.data.local.InventoryItem
import com.example.data.local.ReorderOrder
import com.example.data.local.ReorderStatus
import com.example.data.local.StockHealth
import com.example.data.local.StockMovement
import com.example.data.local.WarehouseLocation
import com.example.data.repository.StockMath
import com.example.util.IndiaFormat
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Deterministic Built-in Math + Simulated Demo AI engine.
 * Requires zero API keys or internet calls while grounding every response in live editable demo state.
 */
class DemoAiForecastRepository : AiForecastRepository {

  override suspend fun verifyUserApiKey(rawKey: String): Result<String> =
    Result.success("Demo Mode simulates AI locally — no Gemini API key needed.")

  override suspend fun analyzeDemand(
    items: List<InventoryItem>,
    recentMovements: List<StockMovement>,
    vehicles: List<DeliveryVehicle>,
  ): AiForecastSummary {
    val mathSummary =
      InventoryAnalyticsCalculator.computeOfflineSummary(items, recentMovements, vehicles)
    if (items.isEmpty()) {
      return mathSummary.copy(
        headline = "[Simulated Demo AI] Add or restore sample SKUs to run forecast math.",
        isOfflineDeterministic = true,
      )
    }
    val criticalCount = mathSummary.forecasts.count { it.risk == ForecastRisk.CRITICAL }
    val expCount = mathSummary.expiryRisks.size
    val anomalyCount = mathSummary.anomalies.size
    val headline =
      buildString {
        append("[Simulated Demo AI / Built-in Math] ")
        if (criticalCount > 0) {
          append("$criticalCount critical SKU(s) need replenishment")
        } else {
          append("${mathSummary.wellStockedCount}/${mathSummary.totalItemCount} SKUs healthy")
        }
        if (expCount > 0) append(" · $expCount expiry alert(s)")
        if (anomalyCount > 0) append(" · $anomalyCount anomaly flag")
        append(" (0 API key required).")
      }

    val enrichedForecasts =
      mathSummary.forecasts.map { fc ->
        fc.copy(
          rationale = "[Demo Math + Simulated AI] ${fc.daysUntilStockout}d runway · suggest ROQ ${fc.recommendedOrderQty}u.",
        )
      }

    return mathSummary.copy(
      headline = headline,
      forecasts = enrichedForecasts,
      isOfflineDeterministic = true,
    )
  }

  override fun answerQuestionStream(
    question: String,
    items: List<InventoryItem>,
    orders: List<ReorderOrder>,
    movements: List<StockMovement>,
    warehouses: List<WarehouseLocation>,
    vehicles: List<DeliveryVehicle>,
  ): Flow<String> =
    flow {
      if (items.isEmpty()) {
        emit(
          "[Simulated Demo AI] The demo catalog is currently empty. Tap 'Reset Demo' in the top banner to restore Indian sample SKUs."
        )
        return@flow
      }

      val answer = buildSimulatedAnswer(question, items, orders, movements, warehouses, vehicles)
      val words = answer.split(" ")
      val builder = StringBuilder()
      val step = 6
      var idx = 0
      while (idx < words.size) {
        val end = minOf(words.size, idx + step)
        if (builder.isNotEmpty()) builder.append(" ")
        builder.append(words.subList(idx, end).joinToString(" "))
        emit(builder.toString())
        idx = end
        if (idx < words.size) delay(35L)
      }
    }

  internal fun buildSimulatedAnswer(
    question: String,
    items: List<InventoryItem>,
    orders: List<ReorderOrder>,
    movements: List<StockMovement>,
    warehouses: List<WarehouseLocation>,
    vehicles: List<DeliveryVehicle>,
  ): String {
    val q = question.lowercase(Locale.US)
    val now = System.currentTimeMillis()
    val expiryRisks = InventoryAnalyticsCalculator.computeExpiryRisks(items, movements, now)
    val flowGaps = InventoryAnalyticsCalculator.compute14DayFlow(items, vehicles)
    val anomalies = InventoryAnalyticsCalculator.detectAnomalies(movements)

    return when {
      q.contains("gap") || q.contains("14d") || q.contains("delivery") || q.contains("fleet") || q.contains("vehicle") || q.contains("flow") -> {
        val atRisk = flowGaps.filter { it.daysWithoutStock > 0 }.sortedByDescending { it.salesAtRisk }
        if (atRisk.isEmpty()) {
          "[Simulated Demo AI] Scheduled vehicles cover all ${items.size} SKUs across the 14-day window with zero stockout gaps."
        } else {
          val lines =
            atRisk.take(4).joinToString("\n") { gap ->
              "• ${gap.itemName} (${gap.sku}): ${gap.daysWithoutStock}d stockout gap (Risk: ${IndiaFormat.formatInr(gap.salesAtRisk)}, Next vehicle: ${gap.nextDeliveryLabel})"
            }
          "[Simulated Demo AI] 14-Day Stock Flow Gaps (vs ${vehicles.size} scheduled vehicles):\n$lines"
        }
      }

      q.contains("reorder") || q.contains("first") || q.contains("critical") || Regex("\\blow\\b").containsMatchIn(q) -> {
        val urgent =
          items.filter { it.health != StockHealth.HEALTHY }.sortedBy { it.daysOfCover }.take(4)
        if (urgent.isEmpty()) {
          "[Simulated Demo AI] All ${items.size} SKUs are healthy above their reorder points right now."
        } else {
          val lines =
            urgent.joinToString("\n") { item ->
              val sug = StockMath.computeSuggestedReorderQty(item)
              val est = IndiaFormat.formatInr(sug * item.unitCost)
              val reserveHint = if (item.reserveQuantity > 0) " (${item.reserveQuantity}u in reserve)" else ""
              "• ${item.name} (${item.sku}): ${item.quantity}u left (${item.daysOfCover}d cover)$reserveHint -> Order ${sug}u (~$est)"
            }
          "[Simulated Demo AI] Priority reorders based on current Demo stock:\n$lines"
        }
      }

      q.contains("hub") || q.contains("balance") || q.contains("warehouse") || q.contains("transfer") -> {
        val hubTotals =
          warehouses.joinToString("\n") { wh ->
            val units = items.sumOf { it.warehouseQuantities[wh.name] ?: 0 }
            val skus = items.count { (it.warehouseQuantities[wh.name] ?: 0) > 0 }
            "• ${wh.name} (${wh.code}): $units units across $skus SKUs"
          }
        val imbalanced =
          items
            .filter { it.warehouseQuantities.size >= 2 }
            .maxByOrNull {
              val vals = it.warehouseQuantities.values
              (vals.maxOrNull() ?: 0) - (vals.minOrNull() ?: 0)
            }
        val transferTip =
          if (imbalanced != null) {
            val highWh = imbalanced.warehouseQuantities.maxByOrNull { it.value }?.key.orEmpty()
            val lowWh = imbalanced.warehouseQuantities.minByOrNull { it.value }?.key.orEmpty()
            "\nTip: Transfer ${imbalanced.sku} from $highWh to $lowWh in the Hubs tab."
          } else {
            ""
          }
        "[Simulated Demo AI] Multi-hub distribution across ${warehouses.size} locations:\n$hubTotals$transferTip"
      }

      q.contains("expir") || q.contains("batch") || q.contains("waste") -> {
        if (expiryRisks.isEmpty()) {
          "[Simulated Demo AI] No perishable batches are projected to expire unsold within 30 days."
        } else {
          val lines =
            expiryRisks.take(4).joinToString("\n") { risk ->
              "• ${risk.itemName} (${risk.sku}): ~${risk.unsoldUnitsAtRisk}u at risk, exp in ${risk.daysUntilExpiry}d (${IndiaFormat.formatInr(risk.valueAtRisk)} cost)"
            }
          "[Simulated Demo AI] Expiry & Waste Risk (apply -20% Clearance in Hubs > Batches):\n$lines"
        }
      }

      q.contains("gst") || q.contains("eway") || q.contains("e-way") || Regex("\\bpos?\\b|\\border(s)?\\b").containsMatchIn(q) -> {
        val gstCredit = items.sumOf { it.totalGstCreditValue }
        val openPos =
          orders.filter {
            it.statusEnum == ReorderStatus.PENDING ||
              it.statusEnum == ReorderStatus.APPROVED ||
              it.statusEnum == ReorderStatus.SENT
          }
        val eWayCount = openPos.count { it.requiresEWayBill }
        "[Simulated Demo AI] GST Input Credit across floor stock: ${IndiaFormat.formatInr(gstCredit)}.\nOpen POs: ${openPos.size} total, $eWayCount requiring e-Way Bill (value >= ₹50,000)."
      }

      else -> {
        val totalVal = items.sumOf { it.totalValue }
        val totalRetail = items.sumOf { it.quantity * it.sellingPrice }
        val lowCount = items.count { it.health != StockHealth.HEALTHY }
        val anomalyNote =
          if (anomalies.isNotEmpty()) "\nAnomaly flag: ${anomalies.first().type} (${anomalies.first().delta}u) on ${anomalies.first().sku}."
          else ""
        "[Simulated Demo AI] Live Demo Workspace Summary:\n" +
          "• ${items.size} SKUs (${items.sumOf { it.quantity }} floor + ${items.sumOf { it.reserveQuantity }} reserve units) across ${warehouses.size} hubs.\n" +
          "• Stock Cost: ${IndiaFormat.formatInr(totalVal)} | Retail MRP: ${IndiaFormat.formatInr(totalRetail)}.\n" +
          "• Alerts: $lowCount low/out SKUs, ${expiryRisks.size} expiry risks, ${orders.count { it.statusEnum == ReorderStatus.PENDING }} pending PO(s).$anomalyNote"
      }
    }
  }
}
