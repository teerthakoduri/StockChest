package com.example.data.ai

import android.util.Log
import com.example.data.local.DeliveryVehicle
import com.example.data.local.InventoryItem
import com.example.data.local.MovementType
import com.example.data.local.ReorderOrder
import com.example.data.local.StockHealth
import com.example.data.local.StockMovement
import com.example.data.local.WarehouseLocation
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

enum class ForecastRisk {
  CRITICAL,
  WARNING,
  HEALTHY,
}

data class DemandForecast(
  val itemId: String,
  val itemName: String,
  val sku: String,
  val currentQuantity: Int,
  val predicted7DayDemand: Int,
  val predicted30DayDemand: Int,
  val daysUntilStockout: Int,
  val recommendedReorderPoint: Int,
  val recommendedOrderQty: Int,
  val risk: ForecastRisk,
  val confidencePercent: Int,
  val rationale: String,
)

data class ExpiryRiskItem(
  val itemId: String,
  val itemName: String,
  val sku: String,
  val daysUntilExpiry: Int,
  val unsoldUnitsAtRisk: Int,
  val valueAtRisk: Double,
)

data class AbcCounts(
  val aCount: Int = 0,
  val bCount: Int = 0,
  val cCount: Int = 0,
)

data class StockAnomaly(
  val movementId: String,
  val itemName: String,
  val sku: String,
  val type: String,
  val delta: Int,
  val reason: String,
)

data class FlowGapProjection(
  val itemId: String,
  val itemName: String,
  val sku: String,
  val runsOutDayOffset: Int?,
  val daysWithoutStock: Int,
  val salesAtRisk: Double,
  val reserveCoverDays: Double,
  val nextDeliveryDayOffset: Int?,
  val nextDeliveryLabel: String,
)

data class AiForecastSummary(
  val headline: String,
  val wellStockedCount: Int,
  val totalItemCount: Int,
  val forecasts: List<DemandForecast>,
  val expiryRisks: List<ExpiryRiskItem>,
  val abcCounts: AbcCounts,
  val anomalies: List<StockAnomaly>,
  val projected7DaySeries: List<Int>,
  val flowProjections: List<FlowGapProjection> = emptyList(),
)

interface AiForecastRepository {
  suspend fun analyzeDemand(
    items: List<InventoryItem>,
    recentMovements: List<StockMovement>,
    vehicles: List<DeliveryVehicle> = emptyList(),
  ): AiForecastSummary

  fun answerQuestionStream(
    question: String,
    items: List<InventoryItem>,
    orders: List<ReorderOrder>,
    movements: List<StockMovement>,
    warehouses: List<WarehouseLocation> = emptyList(),
    vehicles: List<DeliveryVehicle> = emptyList(),
  ): Flow<String>
}

object InventoryAnalyticsCalculator {
  fun computeExpiryRisks(
    items: List<InventoryItem>,
    recentMovements: List<StockMovement>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<ExpiryRiskItem> {
    val outboundBySku =
      recentMovements
        .filter { it.delta < 0 }
        .groupBy { it.sku }
        .mapValues { (_, list) -> list.sumOf { -it.delta } }

    return items
      .mapNotNull { item ->
        val daysToExp = item.daysUntilExpiry(nowMillis) ?: return@mapNotNull null
        val boost = (outboundBySku[item.sku] ?: 0) * 0.12
        val effectiveDaily = (item.dailyUsageRate + boost).coerceAtLeast(0.5)
        val expectedSoldBeforeExpiry = effectiveDaily * max(daysToExp, 0)
        val unsold = ceil(item.quantity - expectedSoldBeforeExpiry).toInt()
        if (unsold > 0 && daysToExp <= 30) {
          ExpiryRiskItem(
            itemId = item.id,
            itemName = item.name,
            sku = item.sku,
            daysUntilExpiry = daysToExp,
            unsoldUnitsAtRisk = unsold,
            valueAtRisk = unsold * item.unitCost,
          )
        } else {
          null
        }
      }
      .sortedByDescending { it.valueAtRisk }
  }

  fun computeAbcCounts(items: List<InventoryItem>): AbcCounts {
    if (items.isEmpty()) return AbcCounts()
    val totalValue = items.sumOf { it.totalValue }.coerceAtLeast(0.01)
    var cumulativeValue = 0.0
    var aCount = 0
    var bCount = 0
    var cCount = 0
    items
      .sortedByDescending { it.totalValue }
      .forEach { item ->
        cumulativeValue += item.totalValue
        val ratio = cumulativeValue / totalValue
        when {
          ratio <= 0.70 || aCount == 0 -> aCount++
          ratio <= 0.90 -> bCount++
          else -> cCount++
        }
      }
    return AbcCounts(aCount, bCount, cCount)
  }

  fun detectAnomalies(recentMovements: List<StockMovement>): List<StockAnomaly> {
    val anomalyTypes =
      setOf(MovementType.DAMAGED.label, MovementType.LOST.label, MovementType.DISCREPANCY.label)
    return recentMovements
      .filter { it.type in anomalyTypes && abs(it.delta) >= 10 }
      .map {
        StockAnomaly(
          movementId = it.id,
          itemName = it.itemName,
          sku = it.sku,
          type = it.type,
          delta = it.delta,
          reason = it.reason,
        )
      }
  }

  fun compute14DayFlow(
    items: List<InventoryItem>,
    vehicles: List<DeliveryVehicle>,
  ): List<FlowGapProjection> {
    val cargoByDayAndSku = mutableMapOf<Pair<Int, String>, Int>()
    vehicles.forEach { vehicle ->
      vehicle.parsedCargo().forEach { (sku, qty) ->
        val key = vehicle.dayOffset to sku.uppercase(Locale.US)
        cargoByDayAndSku[key] = (cargoByDayAndSku[key] ?: 0) + qty
      }
    }

    return items.map { item ->
      var stock = item.quantity.toDouble()
      var runsOutDay: Int? = null
      var daysWithout = 0
      var nextDeliveryDay: Int? = null
      val skuKey = item.sku.uppercase(Locale.US)

      for (day in 0 until 14) {
        val arriving = cargoByDayAndSku[(day % 7) to skuKey] ?: 0
        if (arriving > 0) {
          stock += arriving
          if (nextDeliveryDay == null) nextDeliveryDay = day
        }
        stock -= item.dailyUsageRate
        if (stock <= 0.0) {
          daysWithout++
          if (runsOutDay == null) runsOutDay = day
          stock = 0.0
        }
      }

      val nextLabel =
        when (nextDeliveryDay) {
          null -> "None in 14d"
          0 -> "Today"
          1 -> "Tomorrow"
          else -> "In ${nextDeliveryDay}d"
        }
      val reserveDays =
        if (item.reserveQuantity <= 0 || item.dailyUsageRate <= 0.0) 0.0
        else item.reserveQuantity / item.dailyUsageRate

      FlowGapProjection(
        itemId = item.id,
        itemName = item.name,
        sku = item.sku,
        runsOutDayOffset = runsOutDay,
        daysWithoutStock = daysWithout,
        salesAtRisk = daysWithout * item.dailyUsageRate * item.sellingPrice,
        reserveCoverDays = reserveDays,
        nextDeliveryDayOffset = nextDeliveryDay,
        nextDeliveryLabel = nextLabel,
      )
    }
  }
}

private const val TAG = "GeminiAiForecastRepo"

@JsonClass(generateAdapter = true)
internal data class GeminiForecastItemPayload(
  val sku: String = "",
  val predicted7DayDemand: Int? = null,
  val predicted30DayDemand: Int? = null,
  val daysUntilStockout: Int? = null,
  val recommendedReorderPoint: Int? = null,
  val recommendedOrderQty: Int? = null,
  val risk: String? = null,
  val confidencePercent: Int? = null,
  val rationale: String? = null,
)

@JsonClass(generateAdapter = true)
internal data class GeminiForecastPayload(
  val headline: String? = null,
  val projected7DaySeries: List<Int>? = null,
  val forecasts: List<GeminiForecastItemPayload>? = null,
)

class GeminiAiForecastRepository : AiForecastRepository {

  private val forecastJsonAdapter by lazy {
    Moshi.Builder().build().adapter(GeminiForecastPayload::class.java)
  }

  private val forecastSchema =
    Schema.obj(
      properties =
        mapOf(
          "headline" to Schema.string("Concise 1-sentence executive summary of warehouse health and top priority"),
          "projected7DaySeries" to
            Schema.array(
              items = Schema.integer("Predicted total daily outbound units for each of the next 7 days"),
              description = "Exactly 7 integers representing total aggregate units demanded on Days 1..7",
            ),
          "forecasts" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "sku" to Schema.string("Exact SKU string from input"),
                      "predicted7DayDemand" to Schema.integer("Predicted units sold/used over next 7 days"),
                      "predicted30DayDemand" to Schema.integer("Predicted units sold/used over next 30 days"),
                      "daysUntilStockout" to Schema.integer("Estimated days until stock reaches 0"),
                      "recommendedReorderPoint" to Schema.integer("Suggested reorder threshold >= 1"),
                      "recommendedOrderQty" to Schema.integer("Suggested PO quantity >= 1"),
                      "risk" to Schema.enumeration(listOf("CRITICAL", "WARNING", "HEALTHY")),
                      "confidencePercent" to Schema.integer("Confidence score from 50 to 99"),
                      "rationale" to Schema.string("Specific 1-2 sentence explanation citing SKU metrics"),
                    )
                ),
              description = "Demand forecast entry for each SKU",
            ),
        )
    )

  private val structuredForecastModel by lazy {
    Firebase.ai(backend = GenerativeBackend.googleAI())
      .generativeModel(
        modelName = "gemini-3.8-flash",
        generationConfig =
          generationConfig {
            responseMimeType = "application/json"
            responseSchema = forecastSchema
          },
      )
  }

  private val chatModel by lazy {
    Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel("gemini-3.8-flash")
  }

  override suspend fun analyzeDemand(
    items: List<InventoryItem>,
    recentMovements: List<StockMovement>,
    vehicles: List<DeliveryVehicle>,
  ): AiForecastSummary {
    if (items.isEmpty()) {
      return AiForecastSummary(
        headline = "Add or scan your first SKU to generate live Gemini AI demand forecasts.",
        wellStockedCount = 0,
        totalItemCount = 0,
        forecasts = emptyList(),
        expiryRisks = emptyList(),
        abcCounts = AbcCounts(),
        anomalies = emptyList(),
        projected7DaySeries = List(7) { 0 },
        flowProjections = emptyList(),
      )
    }

    val expiryRisks = InventoryAnalyticsCalculator.computeExpiryRisks(items, recentMovements)
    val abcCounts = InventoryAnalyticsCalculator.computeAbcCounts(items)
    val anomalies = InventoryAnalyticsCalculator.detectAnomalies(recentMovements)
    val flowProjections = InventoryAnalyticsCalculator.compute14DayFlow(items, vehicles)

    val itemsSnapshot =
      items.joinToString("\n") { item ->
        val bins =
          item.warehouseQuantities.entries.joinToString(", ") { (wh, q) ->
            val bin = item.binForWarehouse(wh).ifBlank { "-" }
            "$wh($bin)=$q"
          }.ifBlank { "default(${item.binLocation.ifBlank { "-" }})=${item.quantity}" }
        "- SKU=${item.sku} | Name=${item.name} | Cat=${item.category} | HSN=${item.hsnCode.ifBlank { "-" }} | GST=${item.gstRatePercent}% | CostINR=₹${item.unitCost} | Qty=${item.quantity} | Min=${item.reorderPoint} | DefaultOrder=${item.reorderQuantity} | DailyRate=${item.dailyUsageRate} | LeadDays=${item.leadTimeDays} | Reserve=${item.reserveQuantity} | Bins=[$bins]"
      }
    val movementsSnapshot =
      recentMovements.take(30).joinToString("\n") { mov ->
        "- ${mov.sku} ${mov.type} delta=${mov.delta} bal=${mov.resultingQuantity} wh=${mov.warehouseName} reason=${mov.reason}"
      }.ifBlank { "None recorded yet." }

    val prompt =
      """
      You are the inventory demand forecasting engine for StockPulse AI operating in India.
      All currency values are in Indian Rupees (INR ₹); account for Indian regional supply lead times, seasonal cycles (monsoon, festive peak), GST/HSN stocking, and ₹50,000 GST e-Way Bill thresholds when suggesting reorders.
      Analyze these real warehouse SKUs and recent stock movements. Return one forecast entry for EVERY SKU listed below (matching the exact SKU string).

      SKUs:
      $itemsSnapshot

      Recent Stock Movements:
      $movementsSnapshot
      """.trimIndent()

    val jsonString =
      try {
        val response = withTimeout(60_000L) { structuredForecastModel.generateContent(prompt) }
        response.text ?: throw IllegalStateException("Gemini returned an empty forecast response.")
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Gemini forecast timed out", e)
        throw IllegalStateException("Gemini AI timed out after 60s. Tap Refresh AI to retry.", e)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Gemini forecast failed", e)
        throw IllegalStateException(
          e.localizedMessage ?: "Unable to connect to Gemini AI via Firebase.",
          e,
        )
      }

    return parseStructuredForecastJson(
      jsonString = jsonString,
      items = items,
      expiryRisks = expiryRisks,
      abcCounts = abcCounts,
      anomalies = anomalies,
      flowProjections = flowProjections,
    )
  }

  override fun answerQuestionStream(
    question: String,
    items: List<InventoryItem>,
    orders: List<ReorderOrder>,
    movements: List<StockMovement>,
    warehouses: List<WarehouseLocation>,
    vehicles: List<DeliveryVehicle>,
  ): Flow<String> = flow {
    if (items.isEmpty()) {
      emit("Your warehouse is currently empty. Add or scan your first product on the Stock tab, then ask me anything about your inventory.")
      return@flow
    }

    val inventoryContext =
      items.joinToString("\n") { item ->
        val exp = item.daysUntilExpiry()?.let { "expIn=${it}d" } ?: "noExp"
        val wh =
          item.warehouseQuantities.entries.joinToString("; ") { (w, q) ->
            "$w(${item.binForWarehouse(w).ifBlank { "-" }}):$q"
          }
        "- ${item.sku} | ${item.name} | HSN=${item.hsnCode.ifBlank { "-" }} GST=${item.gstRatePercent}% | qty=${item.quantity} | rsv=${item.reserveQuantity} | min=${item.reorderPoint} | rate=${item.dailyUsageRate}/d | lead=${item.leadTimeDays}d | cost=₹${item.unitCost} | mrp=₹${item.sellingPrice} | $exp | wh=[$wh]"
      }
    val ordersContext =
      orders.take(20).joinToString("\n") { o ->
        val eWay = if (o.requiresEWayBill) " | eWayBillReq" else ""
        "- PO ${o.sku} qty=${o.orderQuantity} supplier=${o.supplier} status=${o.status} est=₹${o.estimatedCost}$eWay"
      }.ifBlank { "No open or past purchase orders." }
    val warehousesContext =
      warehouses.joinToString("; ") { "${it.name} (bins: ${it.binsCsv.ifBlank { "unassigned" }})" }
        .ifBlank { "No dedicated warehouse locations added yet." }
    val vehiclesContext =
      vehicles.take(15).joinToString("\n") { v ->
        "- Day+${v.dayOffset} ${v.formattedTime()} ${v.plate} (${v.supplier}) Dock ${v.dock}: ${v.cargoSummary}"
      }.ifBlank { "No delivery vehicles scheduled." }
    val movementsContext =
      movements.take(15).joinToString("\n") { m ->
        "- ${m.sku} ${m.type} ${m.delta} -> bal ${m.resultingQuantity} (${m.reason})"
      }.ifBlank { "No stock movements logged." }

    val prompt =
      """
      You are StockPulse AI, an Indian warehouse & GST logistics operations assistant.
      Use INR (₹) with Indian comma formatting (Lakhs/Crores where helpful), reference GST/HSN or ₹50,000 e-Way Bill compliance when relevant, and answer concisely using ONLY the real data below. Cite exact SKU codes, quantities, bins, and dates.

      Warehouses: $warehousesContext
      Inventory SKUs:
      $inventoryContext

      Purchase Orders:
      $ordersContext

      Inbound Vehicles:
      $vehiclesContext

      Recent Movements:
      $movementsContext

      User Question: $question
      """.trimIndent()

    val accumulated = StringBuilder()
    try {
      withTimeout(60_000L) {
        chatModel.generateContentStream(prompt).collect { chunk ->
          val part = chunk.text.orEmpty()
          if (part.isNotEmpty()) {
            accumulated.append(part)
            emit(accumulated.toString())
          }
        }
      }
      if (accumulated.isBlank()) {
        throw IllegalStateException("Gemini AI returned an empty answer.")
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Gemini chat stream timed out", e)
      throw IllegalStateException("Gemini AI timed out after 60s. Please try again.", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Gemini chat stream failed", e)
      throw IllegalStateException(
        e.localizedMessage ?: "Failed to reach Gemini AI. Check connection and App Check.",
        e,
      )
    }
  }

  internal fun parseStructuredForecastJson(
    jsonString: String,
    items: List<InventoryItem>,
    expiryRisks: List<ExpiryRiskItem>,
    abcCounts: AbcCounts,
    anomalies: List<StockAnomaly>,
    flowProjections: List<FlowGapProjection>,
  ): AiForecastSummary {
    val root =
      forecastJsonAdapter.fromJson(jsonString.trim())
        ?: throw IllegalStateException("Unable to parse Gemini forecast JSON.")
    val headline = root.headline?.takeIf { it.isNotBlank() } ?: "Gemini AI demand forecast ready."
    val rawSeries = root.projected7DaySeries.orEmpty()
    val series =
      if (rawSeries.isNotEmpty()) {
        rawSeries.take(7).map { it.coerceAtLeast(0) }.let { list ->
          if (list.size < 7) list + List(7 - list.size) { list.lastOrNull() ?: 0 } else list
        }
      } else {
        val dailyTotal = items.sumOf { it.dailyUsageRate }.roundToInt().coerceAtLeast(1)
        List(7) { dailyTotal }
      }

    val bySku = items.associateBy { it.sku.uppercase(Locale.US) }
    val parsedMap = mutableMapOf<String, DemandForecast>()
    root.forecasts.orEmpty().forEach { entry ->
      val sku = entry.sku.trim().uppercase(Locale.US)
      val item = bySku[sku] ?: return@forEach
      val riskStr = (entry.risk ?: "HEALTHY").uppercase(Locale.US)
      val risk = ForecastRisk.entries.firstOrNull { it.name == riskStr } ?: ForecastRisk.HEALTHY
      parsedMap[item.id] =
        DemandForecast(
          itemId = item.id,
          itemName = item.name,
          sku = item.sku,
          currentQuantity = item.quantity,
          predicted7DayDemand = (entry.predicted7DayDemand ?: ceil(item.dailyUsageRate * 7).toInt()).coerceAtLeast(0),
          predicted30DayDemand = (entry.predicted30DayDemand ?: ceil(item.dailyUsageRate * 30).toInt()).coerceAtLeast(0),
          daysUntilStockout = (entry.daysUntilStockout ?: item.daysOfCover).coerceAtLeast(0),
          recommendedReorderPoint = (entry.recommendedReorderPoint ?: item.reorderPoint).coerceAtLeast(1),
          recommendedOrderQty = (entry.recommendedOrderQty ?: item.reorderQuantity).coerceAtLeast(1),
          risk = risk,
          confidencePercent = (entry.confidencePercent ?: 85).coerceIn(1, 99),
          rationale = entry.rationale?.takeIf { it.isNotBlank() } ?: "Gemini forecast generated for ${item.sku}.",
        )
    }

    // Ensure every real item appears even if Gemini omitted a trailing SKU
    val mergedForecasts =
      items.map { item ->
        parsedMap[item.id] ?: DemandForecast(
          itemId = item.id,
          itemName = item.name,
          sku = item.sku,
          currentQuantity = item.quantity,
          predicted7DayDemand = ceil(item.dailyUsageRate * 7).toInt(),
          predicted30DayDemand = ceil(item.dailyUsageRate * 30).toInt(),
          daysUntilStockout = item.daysOfCover,
          recommendedReorderPoint = item.reorderPoint,
          recommendedOrderQty = item.reorderQuantity,
          risk =
            when (item.health) {
              StockHealth.CRITICAL -> ForecastRisk.CRITICAL
              StockHealth.LOW -> ForecastRisk.WARNING
              StockHealth.HEALTHY -> ForecastRisk.HEALTHY
            },
          confidencePercent = 80,
          rationale = "Baseline runway ${item.daysOfCover}d at ${item.dailyUsageRate}/day usage.",
        )
      }.sortedBy { it.daysUntilStockout }

    return AiForecastSummary(
      headline = headline,
      wellStockedCount = items.count { it.health == StockHealth.HEALTHY },
      totalItemCount = items.size,
      forecasts = mergedForecasts,
      expiryRisks = expiryRisks,
      abcCounts = abcCounts,
      anomalies = anomalies,
      projected7DaySeries = series,
      flowProjections = flowProjections,
    )
  }
}
