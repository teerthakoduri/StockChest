package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.AiForecastSummary
import com.example.data.ai.DemandForecast
import com.example.data.ai.ForecastRisk
import com.example.data.local.AiForecastMode
import com.example.ui.ForecastUiState
import com.example.ui.InventoryUiState
import com.example.ui.components.DemandTrajectoryChart
import com.example.ui.components.PulsingTelemetryDot
import com.example.ui.components.UserIdentityBanner
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusWarning

@Composable
fun ForecastScreen(
  uiState: InventoryUiState,
  onSetAiMode: (AiForecastMode) -> Unit = {},
  onRunForecast: () -> Unit,
  onRunOfflineAnalytics: () -> Unit,
  onOpenGeminiKeySetup: () -> Unit,
  onApplyForecast: (DemandForecast) -> Unit,
  onRunAutoReorderSweep: () -> Unit,
  onApproveAllPending: () -> Unit,
  onAskAi: (String) -> Unit,
  onReportAiMessage: (Int) -> Unit = {},
  onOpenProfile: () -> Unit,
  onSignOut: () -> Unit,
  onOpenTeamAccess: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var questionInput by remember { mutableStateOf("") }
  val quickPrompts = remember {
    listOf(
      "What should I reorder first?",
      "Which hubs need balancing?",
      "How to close 14d flow gaps?",
      "What is expiring soon?",
      "Summarize warehouse stock",
    )
  }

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
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = ObsidianVoid,
          border = BorderStroke(1.dp, PurpleBright.copy(alpha = 0.45f)),
        ) {
          Box(modifier = Modifier.fillMaxWidth().height(148.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_forecast_clean_banner),
              contentDescription = "Warehouse shelves and inventory stock banner",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().alpha(0.75f),
            )
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(listOf(ObsidianVoid.copy(alpha = 0.28f), ObsidianVoid.copy(alpha = 0.94f)))
                  )
                  .padding(16.dp),
              contentAlignment = Alignment.BottomStart,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  PulsingTelemetryDot(color = Color(0xFF93C5FD), size = 7.dp)
                  Text(
                    text = "STOCK FORECASTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF93C5FD),
                    fontWeight = FontWeight.Bold,
                  )
                }
                Text(
                  text = "Forecast & Assistant",
                  style = MaterialTheme.typography.headlineSmall,
                  color = Color.White,
                )
                val readyText =
                  "${uiState.wellStockedCount}/${uiState.items.size} SKUs healthy · ${uiState.pendingOrderCount} PO(s) pending"
                Text(
                  text = readyText,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color(0xFFCBD5E1),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      // 3-Choice Forecast Engine Selector
      item {
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("ai_mode_selector_card"),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Choose Forecast Mode",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(AiForecastMode.entries, key = { it.storageKey }) { mode ->
                FilterChip(
                  selected = uiState.aiForecastMode == mode,
                  onClick = { onSetAiMode(mode) },
                  label = { Text(mode.label, maxLines = 1) },
                  modifier = Modifier.testTag("ai_mode_${mode.storageKey}"),
                )
              }
            }
            Text(
              text =
                when {
                  uiState.isDemoMode && uiState.aiForecastMode == AiForecastMode.BUILTIN_MATH ->
                    "Built-in Math: instant 0-token runway, ABC split, expiry & reorder calculation."
                  uiState.isDemoMode ->
                    "Demo Mode AI Simulation: runs Built-in Math & simulated Q&A locally with zero Gemini API key."
                  uiState.aiForecastMode == AiForecastMode.BUILTIN_MATH ->
                    "Built-in Math: instant 0-token runway, ABC split, expiry & reorder calculation without internet or API keys."
                  uiState.aiForecastMode == AiForecastMode.GEMINI_BYOK ->
                    "Own Gemini Key: connects to Google Gemini using your personal key stored locally on this phone."
                  else ->
                    "Both (Flexible): run Built-in Math anytime at 0 tokens, or connect your Gemini key for live AI chat & forecasts."
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (uiState.isDemoMode && uiState.aiForecastMode != AiForecastMode.BUILTIN_MATH) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("demo_ai_notice_card"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, StatusHealthy.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = StatusHealthy,
                modifier = Modifier.size(20.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Simulated Demo AI Active (No Key Needed)",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Forecasts & chat answers are generated deterministically from your editable Demo inventory.",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      } else if (!uiState.isDemoMode && uiState.aiForecastMode != AiForecastMode.BUILTIN_MATH) {
        // BYOK Token Ownership Card
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border =
              BorderStroke(
                1.dp,
                if (uiState.hasUserGeminiKey) StatusHealthy.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
              ),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Key,
                contentDescription = null,
                tint = if (uiState.hasUserGeminiKey) StatusHealthy else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    if (uiState.hasUserGeminiKey) {
                      "Your Gemini Key Active (${uiState.maskedGeminiKey.orEmpty()})"
                    } else {
                      "AI Optional · Bring Your Own Gemini Key"
                    },
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    if (uiState.hasUserGeminiKey) {
                      "Chat box & forecasts use your own Gemini tokens (device-only)."
                    } else {
                      "Add a free AI Studio key or switch to Built-in Math anytime."
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              OutlinedButton(
                onClick = onOpenGeminiKeySetup,
                modifier = Modifier.testTag("manage_gemini_key_button"),
              ) {
                Text(if (uiState.hasUserGeminiKey) "Manage" else "Add Key", maxLines = 1)
              }
            }
          }
        }
      }

      // Action controls adapted to selected AI mode
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (uiState.aiForecastMode == AiForecastMode.BUILTIN_MATH) {
            Button(
              onClick = onRunOfflineAnalytics,
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.fillMaxWidth().testTag("offline_analytics_button"),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Run Built-in Math Forecast (0 Tokens)", fontWeight = FontWeight.Bold, maxLines = 1)
            }
          } else {
            Button(
              onClick = {
                if (uiState.isDemoMode || uiState.hasUserGeminiKey) onRunForecast()
                else onOpenGeminiKeySetup()
              },
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.fillMaxWidth().testTag("run_forecast_button"),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text =
                  when {
                    uiState.isDemoMode -> "Run Simulated Demo AI + Math Forecast"
                    uiState.hasUserGeminiKey -> "Run Live Gemini Forecast"
                    else -> "Add Key for Live Gemini Forecast"
                  },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          if (uiState.aiForecastMode != AiForecastMode.BUILTIN_MATH || uiState.effectiveRole.canManageCatalog) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (uiState.aiForecastMode != AiForecastMode.BUILTIN_MATH) {
                FilledTonalButton(
                  onClick = onRunOfflineAnalytics,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f).testTag("offline_analytics_button"),
                ) {
                  Text("Built-in Math", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              if (uiState.effectiveRole.canManageCatalog) {
                FilledTonalButton(
                  onClick = onRunAutoReorderSweep,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f).testTag("auto_reorder_sweep_button"),
                ) {
                  Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Auto-Order", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (uiState.pendingOrderCount > 0) {
                  FilledTonalButton(
                    onClick = onApproveAllPending,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("ai_approve_all_button"),
                  ) {
                    Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Approve (${uiState.pendingOrderCount})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }
        }
      }

      if (uiState.aiForecastMode != AiForecastMode.BUILTIN_MATH) {
        item {
          AskAiCard(
            uiState = uiState,
            questionInput = questionInput,
            quickPrompts = quickPrompts,
            onQuestionChange = { questionInput = it },
            onOpenGeminiKeySetup = onOpenGeminiKeySetup,
            onReportAiMessage = onReportAiMessage,
            onSubmit = { q ->
              if (!uiState.isDemoMode && !uiState.hasUserGeminiKey) {
                onOpenGeminiKeySetup()
              } else {
                onAskAi(q)
                if (q == questionInput) questionInput = ""
              }
            },
          )
        }
      }

      when (val state = uiState.forecastState) {
        ForecastUiState.Idle -> {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "Demand & Runway Analytics",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    when {
                      uiState.items.isEmpty() ->
                        "Add or scan your first SKU on the Stock tab to analyze inventory."
                      uiState.isDemoMode ->
                        "Tap 'Run Simulated Demo AI + Math Forecast' above or ask the Demo assistant — no Gemini API key needed."
                      uiState.hasUserGeminiKey ->
                        "Tap Run Live Gemini Forecast above (uses your own tokens) or run On-Device Math (0 tokens)."
                      else ->
                        "No Gemini key required: tap On-Device Math above for instant ABC split, expiry & 14-day flow gaps, or add your own Gemini key."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
        ForecastUiState.NeedsApiKey -> {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Your Own Gemini API Key Required for Cloud AI",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text =
                    "StockChest never burns developer tokens. Add your own free Google AI Studio key (stored locally on this phone), or run Built-in Math below with zero tokens.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = onOpenGeminiKeySetup,
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Add Gemini Key", maxLines = 1)
                  }
                  OutlinedButton(
                    onClick = onRunOfflineAnalytics,
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Use Built-in Math", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }
        }
        ForecastUiState.Loading -> {
          item {
            Box(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
          }
        }
        is ForecastUiState.Error -> {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.medium,
              color = StatusCritical.copy(alpha = 0.12f),
              border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.4f)),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = state.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.error,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(onClick = onRunForecast) {
                    Text("Retry Gemini AI")
                  }
                  OutlinedButton(onClick = onOpenGeminiKeySetup) {
                    Text("Update Key")
                  }
                }
              }
            }
          }
        }
        is ForecastUiState.Ready -> {
          val summary = state.summary
          item {
            Text(
              text = summary.headline,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          if (summary.forecasts.isNotEmpty()) {
            item { DemandTrajectoryChart(series = summary.projected7DaySeries) }
            item { IntelligenceInsightsRow(summary = summary) }
            items(summary.forecasts, key = { it.itemId }) { forecast ->
              ForecastItemCard(
                forecast = forecast,
                canApplyForecast = uiState.effectiveRole.canManageCatalog,
                onApply = { onApplyForecast(forecast) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AskAiCard(
  uiState: InventoryUiState,
  questionInput: String,
  quickPrompts: List<String>,
  onQuestionChange: (String) -> Unit,
  onOpenGeminiKeySetup: () -> Unit,
  onReportAiMessage: (Int) -> Unit,
  onSubmit: (String) -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = if (uiState.isDemoMode) "Ask Simulated Demo AI Assistant" else "Ask Gemini AI Assistant",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text =
            if (uiState.isDemoMode) {
              "Simulated Q&A grounded in your live Demo stock, hubs, and vehicles (0 API key required)."
            } else {
              "Chat box uses your own Gemini API tokens stored on this device."
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (!uiState.isDemoMode && !uiState.hasUserGeminiKey) {
        OutlinedButton(
          onClick = onOpenGeminiKeySetup,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Connect Your Gemini Key to Enable Chat", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
      val startOffset = (uiState.chatMessages.size - 4).coerceAtLeast(0)
      uiState.chatMessages.drop(startOffset).forEachIndexed { localIdx, msg ->
        val actualIndex = startOffset + localIdx
        val isUser = msg.sender == "You"
        Surface(
          shape = RoundedCornerShape(12.dp),
          color =
            if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            else MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Text(
              text = "${msg.sender}: ${msg.text}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f).padding(vertical = 2.dp),
            )
            if (!isUser && msg.text != "Thinking...") {
              IconButton(
                onClick = { onReportAiMessage(actualIndex) },
                modifier = Modifier.size(32.dp).testTag("report_ai_message_$actualIndex"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Flag,
                  contentDescription = "Flag or remove AI response",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(15.dp),
                )
              }
            }
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = questionInput,
          onValueChange = onQuestionChange,
          placeholder = { Text("Ask about reorders, hubs, expiry...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("ask_ai_input"),
        )
        Button(
          onClick = { onSubmit(questionInput) },
          enabled = questionInput.isNotBlank() && !uiState.isAiAnswering,
          modifier = Modifier.testTag("ask_ai_submit"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = "Ask AI",
            modifier = Modifier.size(18.dp),
          )
        }
      }
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(quickPrompts) { prompt ->
          SuggestionChip(
            onClick = { onSubmit(prompt) },
            label = { Text(prompt, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
          )
        }
      }
    }
  }
}

@Composable
private fun IntelligenceInsightsRow(summary: AiForecastSummary) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            Icons.Filled.Schedule,
            contentDescription = null,
            tint = StatusWarning,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Expiry & Waste Risk", style = MaterialTheme.typography.titleSmall)
        }
        if (summary.expiryRisks.isEmpty()) {
          Text(
            "No perishable batches projected to expire unsold in 30 days.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          summary.expiryRisks.take(4).forEach { risk ->
            Text(
              text =
                "${risk.itemName}: ~${risk.unsoldUnitsAtRisk}u at risk (exp ${risk.daysUntilExpiry}d)",
              style = MaterialTheme.typography.bodySmall,
              color = StatusWarning,
            )
          }
        }
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Surface(
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text("ABC Value Split", style = MaterialTheme.typography.titleSmall, maxLines = 1)
          Spacer(Modifier.height(4.dp))
          Text(
            text = "${summary.abcCounts.aCount} / ${summary.abcCounts.bCount} / ${summary.abcCounts.cCount}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "A=70% · B=20% · C=10%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }
      Surface(
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Filled.WarningAmber,
              contentDescription = null,
              tint = if (summary.anomalies.isEmpty()) StatusHealthy else StatusCritical,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Anomalies", style = MaterialTheme.typography.titleSmall, maxLines = 1)
          }
          Spacer(Modifier.height(4.dp))
          if (summary.anomalies.isEmpty()) {
            Text(
              "No large loss flags (10+ u).",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            val first = summary.anomalies.first()
            Text(
              text = "${first.type} (${first.delta}u) · ${first.itemName}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = StatusCritical,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ForecastItemCard(
  forecast: DemandForecast,
  canApplyForecast: Boolean,
  onApply: () -> Unit,
) {
  val riskColor =
    when (forecast.risk) {
      ForecastRisk.CRITICAL -> StatusCritical
      ForecastRisk.WARNING -> StatusWarning
      ForecastRisk.HEALTHY -> StatusHealthy
    }
  val riskLabel =
    when (forecast.risk) {
      ForecastRisk.CRITICAL -> "Stockout Risk"
      ForecastRisk.WARNING -> "Reorder Soon"
      ForecastRisk.HEALTHY -> "Covered"
    }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("forecast_card_${forecast.sku}"),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, riskColor.copy(alpha = 0.35f)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${forecast.sku} · Forecast (${forecast.confidencePercent}%)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
          )
          Text(
            text = forecast.itemName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = riskColor.copy(alpha = 0.16f),
        ) {
          Text(
            text = riskLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = riskColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            maxLines = 1,
          )
        }
      }

      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        MetricColumn("7d", "${forecast.predicted7DayDemand}u")
        MetricColumn("30d", "${forecast.predicted30DayDemand}u")
        MetricColumn("Runway", "${forecast.daysUntilStockout}d")
        MetricColumn("Rec PO", "${forecast.recommendedOrderQty}u")
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = forecast.rationale,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (canApplyForecast) {
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = onApply,
          modifier = Modifier.fillMaxWidth().testTag("apply_forecast_${forecast.sku}"),
        ) {
          Text(
            "Set Reorder @ ${forecast.recommendedReorderPoint} & Queue PO",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun MetricColumn(label: String, value: String) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
