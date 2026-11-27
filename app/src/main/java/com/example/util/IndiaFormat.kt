package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class IndianHubPreset(
  val shortLabel: String,
  val name: String,
  val code: String,
  val binsCsv: String,
)

object IndiaFormat {
  val INDIA_LOCALE: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()

  const val EWAY_BILL_THRESHOLD_INR: Double = 50_000.0

  val GST_SLABS: List<Int> = listOf(0, 5, 12, 18, 28)

  val INDIAN_HUB_PRESETS: List<IndianHubPreset> =
    listOf(
      IndianHubPreset("Mumbai", "Mumbai Bhiwandi Hub", "MUM-01", "A1, A2, B1, DOCK-1"),
      IndianHubPreset("Delhi NCR", "Delhi NCR Kundli", "DEL-01", "A1, B1, C1, DOCK-1"),
      IndianHubPreset("Bengaluru", "Bengaluru Peenya", "BLR-01", "A1, A2, B1, COLD-1"),
      IndianHubPreset("Hyderabad", "Hyderabad Shamshabad", "HYD-01", "A1, B1, R2"),
      IndianHubPreset("Chennai", "Chennai Sriperumbudur", "CHN-01", "A1, B1, B2"),
    )

  val INDIAN_FLEET_TYPES: List<String> =
    listOf("Tata Ace", "Bolero Pickup", "Eicher Canter", "32ft Container")

  fun formatInr(amount: Double, decimals: Int = 2): String {
    val safeDecimals = decimals.coerceIn(0, 2)
    val sign = if (amount < 0.0) "-" else ""
    val raw = "%.${safeDecimals}f".format(Locale.US, kotlin.math.abs(amount))
    val dotIdx = raw.indexOf('.')
    val intDigits = if (dotIdx >= 0) raw.substring(0, dotIdx) else raw
    val fracPart = if (dotIdx >= 0) raw.substring(dotIdx) else ""
    val grouped =
      if (intDigits.length <= 3) {
        intDigits
      } else {
        val lastThree = intDigits.takeLast(3)
        val leading = intDigits.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
        "$leading,$lastThree"
      }
    return "${sign}₹$grouped$fracPart"
  }

  fun formatInrWhole(amount: Double): String = formatInr(amount, decimals = 0)

  fun formatInrCompact(amount: Double): String {
    val abs = kotlin.math.abs(amount)
    val sign = if (amount < 0.0) "-" else ""
    return when {
      abs >= 1_00_00_000.0 -> "${sign}₹${"%.2f".format(Locale.US, abs / 1_00_00_000.0)}Cr"
      abs >= 1_00_000.0 -> "${sign}₹${"%.2f".format(Locale.US, abs / 1_00_000.0)}L"
      else -> formatInrWhole(amount)
    }
  }

  fun formatDateTime(millis: Long): String =
    SimpleDateFormat("dd MMM, HH:mm", INDIA_LOCALE).format(Date(millis))

  fun formatDateShort(millis: Long): String =
    SimpleDateFormat("dd MMM yy", INDIA_LOCALE).format(Date(millis))

  fun formatDayMonth(millis: Long): String =
    SimpleDateFormat("EEE d MMM", INDIA_LOCALE).format(Date(millis))

  fun formatTimestampFull(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", INDIA_LOCALE).format(Date(millis))
}
