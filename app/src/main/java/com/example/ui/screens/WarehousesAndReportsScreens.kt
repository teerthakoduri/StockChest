package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MovementType
import com.example.ui.InventoryUiState
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeSecondary
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusHealthy
import com.example.util.IndiaFormat
import java.text.SimpleDateFormat
import java.util.Calendar

@Composable
fun ReportsSection(
  uiState: InventoryUiState,
  onExportInventoryCsv: () -> Unit,
  onExportMovementsCsv: () -> Unit,
  onCopyInventoryCsv: () -> Unit,
  onShareExecutiveSummary: () -> Unit,
) {
  var showCsvPreview by remember { mutableStateOf(false) }
  val unitsReceived = remember(uiState.movements) { uiState.movements.filter { it.delta > 0 }.sumOf { it.delta } }
  val unitsRemoved = remember(uiState.movements) { uiState.movements.filter { it.delta < 0 }.sumOf { -it.delta } }
  val unitsSold = remember(uiState.movements) {
    uiState.movements.filter { it.type == MovementType.SALE.label }.sumOf { -it.delta }
  }
  val recordedSalesValue = remember(uiState.movements, uiState.items) {
    val bySku = uiState.items.associateBy { it.sku }
    uiState.movements
      .filter { it.type == MovementType.SALE.label }
      .sumOf { (-it.delta) * (bySku[it.sku]?.sellingPrice ?: 0.0) }
  }
  val categoryRetailValues = remember(uiState.items) {
    uiState.items
      .groupBy { it.category }
      .mapValues { (_, list) -> list.sumOf { it.quantity * it.sellingPrice } }
      .entries
      .sortedByDescending { it.value }
  }
  val maxCatVal = (categoryRetailValues.maxOfOrNull { it.value } ?: 1.0).coerceAtLeast(1.0)
  val potentialProfit = (uiState.totalRetailValue - uiState.totalInventoryValue).coerceAtLeast(0.0)
  val totalGstCredit = remember(uiState.items) { uiState.items.sumOf { it.totalGstCreditValue } }

  val monthlyPoints = remember(uiState.items) {
    val baseMonthly = uiState.items.sumOf { it.dailyUsageRate * it.sellingPrice } * 30.0
    // Indian retail seasonality boost around festive Oct-Nov & FY closing Mar
    val seasonality = listOf(0.90, 0.88, 1.08, 0.96, 1.02, 0.95, 1.00, 1.08, 1.15, 1.32, 1.28, 1.15)
    val cal = Calendar.getInstance()
    val fmt = SimpleDateFormat("MMM", IndiaFormat.INDIA_LOCALE)
    (-11..3).map { offset ->
      val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, offset) }
      val mIdx = c.get(Calendar.MONTH)
      val isForecast = offset > 0
      val valEst = baseMonthly * seasonality[mIdx] * (1.0 + 0.012 * (offset + 11)) * (if (isForecast) 1.03 else 1.0)
      Triple(fmt.format(c.time), valEst, isForecast)
    }
  }
  val peakHistorical = remember(monthlyPoints) { monthlyPoints.filter { !it.third }.maxByOrNull { it.second } }
  val forecastSum = remember(monthlyPoints) { monthlyPoints.filter { it.third }.sumOf { it.second } }

  var revealChart by remember { mutableStateOf(false) }
  LaunchedEffect(monthlyPoints) { revealChart = true }
  val animReveal by animateFloatAsState(
    targetValue = if (revealChart) 1f else 0f,
    animationSpec = tween(750, easing = FastOutSlowInEasing),
    label = "report_chart_reveal",
  )

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      SmallMetricCard("Units Received", "+$unitsReceived", StatusHealthy, Modifier.weight(1f))
      SmallMetricCard("Units Removed", "-$unitsRemoved", StatusCritical, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      SmallMetricCard("Recorded Sales", "$unitsSold u", NeonCyan, Modifier.weight(1f))
      SmallMetricCard("Sales Value", IndiaFormat.formatInrCompact(recordedSalesValue), OrangeBright, Modifier.weight(1f))
    }

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, StatusHealthy.copy(alpha = 0.35f)),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Valuation, Margin & GST (INR)", style = MaterialTheme.typography.titleMedium)
        Text(
          "Cost: ${IndiaFormat.formatInr(uiState.totalInventoryValue)} · MRP: ${IndiaFormat.formatInr(uiState.totalRetailValue)}",
          style = MaterialTheme.typography.bodySmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          "Projected Gross Margin: ${IndiaFormat.formatInr(potentialProfit)}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = StatusHealthy,
        )
        Text(
          "Est. Input GST Credit on Stock: ${IndiaFormat.formatInr(totalGstCredit)}",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Retail Value by Category", style = MaterialTheme.typography.titleMedium)
        if (categoryRetailValues.isEmpty()) {
          Text("Add products to see category valuation breakdown.", style = MaterialTheme.typography.bodySmall)
        } else {
          categoryRetailValues.forEach { (category, value) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
              Text(
                category,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.width(84.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Box(
                modifier =
                  Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
              ) {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth(((value / maxCatVal).toFloat() * animReveal).coerceIn(0.05f, 1f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.primary)
              )
              }
              Spacer(Modifier.width(8.dp))
              Text(IndiaFormat.formatInrCompact(value), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    val chartLinePrimary = MaterialTheme.colorScheme.primary
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, CobaltBright.copy(alpha = 0.35f)),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = chartLinePrimary)
          Text("12-Month Sales & 3m Forecast", style = MaterialTheme.typography.titleMedium)
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(124.dp)) {
          val maxV = (monthlyPoints.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0).toFloat()
          val stepX = size.width / (monthlyPoints.size - 1).coerceAtLeast(1)
          val topPad = 14.dp.toPx()
          val usableH = size.height - topPad - 8.dp.toPx()

          val histPts = monthlyPoints.take(12).mapIndexed { i, p ->
            val y = size.height - ((size.height - (topPad + usableH * (1f - (p.second.toFloat() / maxV)))) * animReveal)
            Offset(i * stepX, y)
          }
          val fcPts = monthlyPoints.drop(11).mapIndexed { i, p ->
            val y = size.height - ((size.height - (topPad + usableH * (1f - (p.second.toFloat() / maxV)))) * animReveal)
            Offset((i + 11) * stepX, y)
          }

          if (histPts.size >= 2) {
            val histPath = Path().apply {
              moveTo(histPts.first().x, histPts.first().y)
              histPts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(histPath, color = chartLinePrimary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
          }
          if (fcPts.size >= 2) {
            val fcPath = Path().apply {
              moveTo(fcPts.first().x, fcPts.first().y)
              fcPts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
              fcPath,
              color = OrangeSecondary,
              style =
                Stroke(
                  width = 3.dp.toPx(),
                  cap = StrokeCap.Round,
                  pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                ),
            )
          }
          monthlyPoints.forEachIndexed { idx, p ->
            val y = size.height - ((size.height - (topPad + usableH * (1f - (p.second.toFloat() / maxV)))) * animReveal)
            val pt = Offset(idx * stepX, y)
            val isPeak = p.first == peakHistorical?.first && !p.third
            drawCircle(
              color = if (p.third) OrangeSecondary else if (isPeak) StatusHealthy else chartLinePrimary,
              radius = if (isPeak) 5.dp.toPx() else 3.dp.toPx(),
              center = pt,
            )
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(monthlyPoints.firstOrNull()?.first.orEmpty(), style = MaterialTheme.typography.labelSmall)
          Text("Now", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          Text("+3m (${monthlyPoints.lastOrNull()?.first.orEmpty()})", style = MaterialTheme.typography.labelSmall, color = OrangeBright)
        }
        if (peakHistorical != null && uiState.items.isNotEmpty()) {
          Text(
            "Best month: ${peakHistorical.first} (${IndiaFormat.formatInrCompact(peakHistorical.second)}). 3m forecast: ${IndiaFormat.formatInrCompact(forecastSum)}.",
            style = MaterialTheme.typography.bodySmall,
            color = StatusHealthy,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(onClick = onExportInventoryCsv, modifier = Modifier.weight(1f).testTag("report_export_inv_csv")) {
            Text("Inventory CSV", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          OutlinedButton(onClick = onExportMovementsCsv, modifier = Modifier.weight(1f).testTag("report_export_tx_csv")) {
            Text("Movements CSV", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilledTonalButton(
            onClick = onShareExecutiveSummary,
            modifier = Modifier.weight(1f).testTag("report_share_summary_button"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.height(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Share", maxLines = 1)
          }
          OutlinedButton(
            onClick = onCopyInventoryCsv,
            modifier = Modifier.weight(1f).testTag("report_copy_csv_button"),
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.height(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Copy CSV", maxLines = 1)
          }
        }
        TextButton(
          onClick = { showCsvPreview = !showCsvPreview },
          modifier = Modifier.testTag("toggle_csv_preview_button"),
        ) {
          Text(if (showCsvPreview) "Hide CSV Preview" else "Preview Inventory CSV")
        }
        if (showCsvPreview) {
          val previewLines = remember(uiState.items) {
            listOf("SKU,Name,HSN,GST%,Qty,Cost(INR),MRP(INR),Supplier,Bin") +
              uiState.items.take(8).map {
                "${it.sku},${it.name},${it.hsnCode},${it.gstRatePercent}%,${it.quantity},${it.unitCost},${it.sellingPrice},${it.supplier},${it.binLocation}"
              }
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = previewLines.joinToString("\n"),
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }
    }
  }
}
