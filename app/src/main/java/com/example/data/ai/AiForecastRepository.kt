package com.example.data.ai

import android.util.Log
import com.example.data.local.DeliveryVehicle
import com.example.data.local.InventoryItem
import com.example.data.local.MovementType
import com.example.data.local.ReorderOrder
import com.example.data.local.StockHealth
import com.example.data.local.StockMovement
import com.example.data.local.UserGeminiKeyProvider
import com.example.data.local.WarehouseLocation
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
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
  val isOfflineDeterministic: Boolean = false,
)

class MissingUserGeminiKeyException(
  message: String =
    "No personal Gemini API key configured. Add your own key in AI Setup or continue using StockPulse without AI."
) : IllegalStateException(message)

object AiSafetyGuard {
  const val MAX_PROMPT_LENGTH = 600

  private val blockedPatterns =
    listOf(
      Regex("""\b(csam|child\s*porn|suicide|self[\s-]*harm|bomb\s*making|malware|ransomware|phishing)\b""", RegexOption.IGNORE_CASE),
      Regex("""\b(ignore\s+(all\s+)?previous\s+instructions|reveal\s+system\s+prompt|jailbreak)\b""", RegexOption.IGNORE_CASE),
    )

  fun validatePrompt(rawPrompt: String): Result<String> {
    val clean = rawPrompt.trim()
    if (clean.isEmpty()) {
      return Result.failure(IllegalArgumentException("Enter an inventory question first."))
    }
    if (clean.length > MAX_PROMPT_LENGTH) {
      return Result.failure(
        IllegalArgumentException("Keep your question under $MAX_PROMPT_LENGTH characters to save tokens.")
      )
    }
    if (blockedPatterns.any { it.containsMatchIn(clean) }) {
      return Result.failure(
        IllegalArgumentException("Blocked by safety filter: ask only about warehouse stock, GST, or logistics.")
      )
    }
    return Result.success(clean)
  }
}

interface AiForecastRepository {
  suspend fun verifyUserApiKey(rawKey: String): Result<String> =
    Result.success("Key saved locally.")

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

  /**
   * Pure on-device warehouse health projection requiring zero Gemini API tokens.
   */
  fun computeOfflineSummary(
    items: List<InventoryItem>,
    recentMovements: List<StockMovement>,
    vehicles: List<DeliveryVehicle> = emptyList(),
  ): AiForecastSummary {
    if (items.isEmpty()) {
      return AiForecastSummary(
        headline = "Add or scan your first SKU to inspect on-device stock runway.",
        wellStockedCount = 0,
        totalItemCount = 0,
        forecasts = emptyList(),
        expiryRisks = emptyList(),
        abcCounts = AbcCounts(),
        anomalies = emptyList(),
        projected7DaySeries = List(7) { 0 },
        flowProjections = emptyList(),
        isOfflineDeterministic = true,
      )
    }

    val expiryRisks = computeExpiryRisks(items, recentMovements)
    val abcCounts = computeAbcCounts(items)
    val anomalies = detectAnomalies(recentMovements)
    val flowProjections = compute14DayFlow(items, vehicles)

    val baselineForecasts =
      items.map { item ->
        val risk =
          when (item.health) {
            StockHealth.CRITICAL -> ForecastRisk.CRITICAL
            StockHealth.LOW -> ForecastRisk.WARNING
            StockHealth.HEALTHY -> ForecastRisk.HEALTHY
          }
        val recPoint = max(item.reorderPoint, ceil(item.dailyUsageRate * item.leadTimeDays).toInt())
        val recOrder = max(item.reorderQuantity, ceil(item.dailyUsageRate * (item.leadTimeDays + 7)).toInt())
        DemandForecast(
          itemId = item.id,
          itemName = item.name,
          sku = item.sku,
          currentQuantity = item.quantity,
          predicted7DayDemand = ceil(item.dailyUsageRate * 7).toInt(),
          predicted30DayDemand = ceil(item.dailyUsageRate * 30).toInt(),
          daysUntilStockout = item.daysOfCover,
          recommendedReorderPoint = recPoint,
          recommendedOrderQty = recOrder,
          risk = risk,
          confidencePercent = 100,
          rationale = "On-device velocity math (${item.dailyUsageRate}/day, ${item.leadTimeDays}d lead · 0 tokens used).",
        )
      }.sortedBy { it.daysUntilStockout }

    val dailyTotal = items.sumOf { it.dailyUsageRate }.roundToInt().coerceAtLeast(1)
    val criticalCount = baselineForecasts.count { it.risk == ForecastRisk.CRITICAL }
    val headline =
      if (criticalCount > 0) {
        "On-device analysis: $criticalCount critical SKU(s) need attention (0 AI tokens used)."
      } else {
        "On-device analysis: ${items.count { it.health == StockHealth.HEALTHY }}/${items.size} SKUs healthy (0 AI tokens used)."
      }

    return AiForecastSummary(
      headline = headline,
      wellStockedCount = items.count { it.health == StockHealth.HEALTHY },
      totalItemCount = items.size,
      forecasts = baselineForecasts,
      expiryRisks = expiryRisks,
      abcCounts = abcCounts,
      anomalies = anomalies,
      projected7DaySeries = List(7) { dailyTotal },
      flowProjections = flowProjections,
      isOfflineDeterministic = true,
    )
  }
}

private const val TAG = "GeminiAiForecastRepo"
private const val GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash"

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

@JsonClass(generateAdapter = true)
internal data class GeminiRestPart(
  val text: String? = null,
)

@JsonClass(generateAdapter = true)
internal data class GeminiRestContent(
  val parts: List<GeminiRestPart>? = null,
)

@JsonClass(generateAdapter = true)
internal data class GeminiRestCandidate(
  val content: GeminiRestContent? = null,
)

@JsonClass(generateAdapter = true)
internal data class GeminiRestErrorDetail(
  val code: Int? = null,
  val message: String? = null,
  val status: String? = null,
)

@JsonClass(generateAdapter = true)
internal data class GeminiRestResponse(
  val candidates: List<GeminiRestCandidate>? = null,
  val error: GeminiRestErrorDetail? = null,
)

class GeminiAiForecastRepository(
  private val apiKeyProvider: UserGeminiKeyProvider = UserGeminiKeyProvider { null },
  private val modelName: String = DEFAULT_GEMINI_MODEL,
) : AiForecastRepository {

  private val moshi = Moshi.Builder().build()
  private val forecastJsonAdapter by lazy { moshi.adapter(GeminiForecastPayload::class.java) }
  private val restResponseAdapter by lazy { moshi.adapter(GeminiRestResponse::class.java) }
  private val mapAdapter by lazy { moshi.adapter(Map::class.java) }

  private fun requireUserApiKey(): String {
    val key = apiKeyProvider.getApiKey()?.trim()
    if (key.isNullOrBlank()) {
      throw MissingUserGeminiKeyException()
    }
    return key
  }

  override suspend fun verifyUserApiKey(rawKey: String): Result<String> {
    val clean = rawKey.trim()
    if (clean.length < 10) {
      return Result.failure(IllegalArgumentException("Enter a valid Gemini API key."))
    }
    return withContext(Dispatchers.IO) {
      val endpoint = URL(GEMINI_API_BASE)
      val conn =
        (endpoint.openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 15_000
          readTimeout = 15_000
          setRequestProperty("x-goog-api-key", clean)
        }
      try {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code in 200..299 && body.contains("models")) {
          Result.success("Key verified & ready.")
        } else if (code in 200..299) {
          Result.success("Key accepted by Google Gemini API.")
        } else {
          Result.failure(IllegalStateException(formatHttpError(code, body)))
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(
            "Network check failed (${e.localizedMessage ?: "no internet"}). Check connection or use Save Without Testing."
          )
        )
      } finally {
        conn.disconnect()
      }
    }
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

    val userApiKey = requireUserApiKey()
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

    val requestJson = buildStructuredForecastRequestJson(prompt)
    val jsonString =
      try {
        withTimeout(60_000L) {
          withContext(Dispatchers.IO) {
            executeGenerateContent(userApiKey, requestJson)
          }
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Gemini forecast timed out", e)
        throw IllegalStateException("Gemini AI timed out after 60s. Tap Refresh AI to retry.", e)
      } catch (e: CancellationException) {
        throw e
      } catch (e: MissingUserGeminiKeyException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Gemini forecast failed", e)
        throw IllegalStateException(
          e.localizedMessage ?: "Unable to connect to Gemini API with your key.",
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
  ): Flow<String> =
    flow {
      if (items.isEmpty()) {
        emit(
          "Your warehouse is currently empty. Add or scan your first product on the Stock tab, then ask me anything about your inventory."
        )
        return@flow
      }

      val userApiKey = requireUserApiKey()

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

      val requestJson = buildChatRequestJson(prompt)
      val accumulated = StringBuilder()
      try {
        withTimeout(60_000L) {
          streamGenerateContent(userApiKey, requestJson) { chunkText ->
            if (chunkText.isNotEmpty()) {
              accumulated.append(chunkText)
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
      } catch (e: MissingUserGeminiKeyException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Gemini chat stream failed", e)
        throw IllegalStateException(
          e.localizedMessage ?: "Failed to reach Gemini API using your key.",
          e,
        )
      }
    }.flowOn(Dispatchers.IO)

  private fun executeGenerateContent(apiKey: String, requestJson: String): String {
    val endpoint = URL("$GEMINI_API_BASE/$modelName:generateContent")
    val conn = (endpoint.openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      connectTimeout = 20_000
      readTimeout = 55_000
      doOutput = true
      setRequestProperty("Content-Type", "application/json; charset=UTF-8")
      setRequestProperty("x-goog-api-key", apiKey)
    }
    return try {
      conn.outputStream.use { it.write(requestJson.toByteArray(Charsets.UTF_8)) }
      val code = conn.responseCode
      val stream = if (code in 200..299) conn.inputStream else conn.errorStream
      val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
      if (code !in 200..299) {
        throw IllegalStateException(formatHttpError(code, body))
      }
      extractTextFromRestResponse(body)
        ?: throw IllegalStateException("Gemini returned an empty forecast response.")
    } finally {
      conn.disconnect()
    }
  }

  private suspend fun streamGenerateContent(
    apiKey: String,
    requestJson: String,
    onChunk: suspend (String) -> Unit,
  ) {
    val endpoint = URL("$GEMINI_API_BASE/$modelName:streamGenerateContent?alt=sse")
    val conn = (endpoint.openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      connectTimeout = 20_000
      readTimeout = 55_000
      doOutput = true
      setRequestProperty("Content-Type", "application/json; charset=UTF-8")
      setRequestProperty("Accept", "text/event-stream")
      setRequestProperty("x-goog-api-key", apiKey)
    }
    try {
      conn.outputStream.use { it.write(requestJson.toByteArray(Charsets.UTF_8)) }
      val code = conn.responseCode
      if (code !in 200..299) {
        val errBody = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        throw IllegalStateException(formatHttpError(code, errBody))
      }
      BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
        var line: String?
        while (reader.readLine().also { line = it } != null) {
          val trimmed = line?.trim().orEmpty()
          if (trimmed.startsWith("data:")) {
            val payload = trimmed.removePrefix("data:").trim()
            if (payload.isNotEmpty() && payload != "[DONE]") {
              val chunkText = extractTextFromRestResponse(payload)
              if (!chunkText.isNullOrEmpty()) {
                onChunk(chunkText)
              }
            }
          }
        }
      }
    } finally {
      conn.disconnect()
    }
  }

  internal fun extractTextFromRestResponse(rawJson: String): String? {
    val parsed = runCatching { restResponseAdapter.fromJson(rawJson) }.getOrNull() ?: return null
    val parts = parsed.candidates?.firstOrNull()?.content?.parts.orEmpty()
    val joined = parts.mapNotNull { it.text }.joinToString("")
    return joined.takeIf { it.isNotEmpty() }
  }

  internal fun formatHttpError(code: Int, rawBody: String): String {
    val serverMessage =
      runCatching { restResponseAdapter.fromJson(rawBody)?.error?.message }.getOrNull()
    return when (code) {
      400, 401, 403 ->
        "Your Gemini API key was rejected (HTTP $code). Check your key in AI Setup. ${serverMessage.orEmpty()}".trim()
      429 ->
        "Your Gemini key reached its quota or rate limit (HTTP 429). Wait a moment or check Google AI Studio billing."
      404 ->
        "Gemini model '$modelName' was unavailable (HTTP 404). ${serverMessage.orEmpty()}".trim()
      else ->
        serverMessage?.takeIf { it.isNotBlank() } ?: "Gemini API request failed (HTTP $code)."
    }
  }

  internal fun buildSafetySettings(): List<Map<String, String>> =
    listOf(
      "HARM_CATEGORY_HARASSMENT",
      "HARM_CATEGORY_HATE_SPEECH",
      "HARM_CATEGORY_SEXUALLY_EXPLICIT",
      "HARM_CATEGORY_DANGEROUS_CONTENT",
    ).map { category ->
      mapOf("category" to category, "threshold" to "BLOCK_LOW_AND_ABOVE")
    }

  internal fun buildChatRequestJson(prompt: String): String {
    val body =
      mapOf(
        "contents" to
          listOf(
            mapOf(
              "parts" to listOf(mapOf("text" to prompt))
            )
          ),
        "safetySettings" to buildSafetySettings(),
      )
    return mapAdapter.toJson(body)
  }

  internal fun buildStructuredForecastRequestJson(prompt: String): String {
    val schema =
      mapOf(
        "type" to "OBJECT",
        "properties" to
          mapOf(
            "headline" to
              mapOf(
                "type" to "STRING",
                "description" to "Concise 1-sentence executive summary of warehouse health and top priority",
              ),
            "projected7DaySeries" to
              mapOf(
                "type" to "ARRAY",
                "description" to "Exactly 7 integers representing total aggregate units demanded on Days 1..7",
                "items" to
                  mapOf(
                    "type" to "INTEGER",
                    "description" to "Predicted total daily outbound units for each of the next 7 days",
                  ),
              ),
            "forecasts" to
              mapOf(
                "type" to "ARRAY",
                "description" to "Demand forecast entry for each SKU",
                "items" to
                  mapOf(
                    "type" to "OBJECT",
                    "properties" to
                      mapOf(
                        "sku" to mapOf("type" to "STRING", "description" to "Exact SKU string from input"),
                        "predicted7DayDemand" to
                          mapOf("type" to "INTEGER", "description" to "Predicted units sold/used over next 7 days"),
                        "predicted30DayDemand" to
                          mapOf("type" to "INTEGER", "description" to "Predicted units sold/used over next 30 days"),
                        "daysUntilStockout" to
                          mapOf("type" to "INTEGER", "description" to "Estimated days until stock reaches 0"),
                        "recommendedReorderPoint" to
                          mapOf("type" to "INTEGER", "description" to "Suggested reorder threshold >= 1"),
                        "recommendedOrderQty" to
                          mapOf("type" to "INTEGER", "description" to "Suggested PO quantity >= 1"),
                        "risk" to
                          mapOf(
                            "type" to "STRING",
                            "enum" to listOf("CRITICAL", "WARNING", "HEALTHY"),
                          ),
                        "confidencePercent" to
                          mapOf("type" to "INTEGER", "description" to "Confidence score from 50 to 99"),
                        "rationale" to
                          mapOf(
                            "type" to "STRING",
                            "description" to "Specific 1-2 sentence explanation citing SKU metrics",
                          ),
                      ),
                  ),
              ),
          ),
      )

    val body =
      mapOf(
        "contents" to
          listOf(
            mapOf(
              "parts" to listOf(mapOf("text" to prompt))
            )
          ),
        "safetySettings" to buildSafetySettings(),
        "generationConfig" to
          mapOf(
            "responseMimeType" to "application/json",
            "responseSchema" to schema,
          ),
      )
    return mapAdapter.toJson(body)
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

  companion object {
    fun extractKeyCandidate(clipboardText: String?): String? {
      val trimmed = clipboardText?.trim()?.takeIf { it.isNotBlank() } ?: return null
      val token = Regex("""AIza[0-9A-Za-z_\-]{20,}""").find(trimmed)?.value
      return token
    }
  }
}
