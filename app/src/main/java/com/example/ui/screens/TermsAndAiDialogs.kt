package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.ai.GeminiAiForecastRepository
import com.example.data.local.TermsLegalCopy
import com.example.ui.ApiKeyVerificationState
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PurpleBright
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusHealthy

@Composable
fun TermsConsentScreen(
  onAccept: () -> Unit,
  onDecline: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var acceptedDisclaimer by remember { mutableStateOf(false) }
  var acceptedDataAndTokens by remember { mutableStateOf(false) }
  val canContinue = acceptedDisclaimer && acceptedDataAndTokens

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier =
        Modifier
          .weight(1f)
          .fillMaxWidth()
          .widthIn(max = 520.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_futuristic_splash_core),
          contentDescription = "StockChest Emblem",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(52.dp).clip(CircleShape),
        )
        Column {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Gavel,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "OPEN-SOURCE TERMS & CONSENT",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Text(
            text = "Before You Continue",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }

      TermsLegalCopy.sections.forEach { (title, body) ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = body,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ConsentCheckboxRow(
            checked = acceptedDisclaimer,
            onToggle = { acceptedDisclaimer = !acceptedDisclaimer },
            label =
              "I agree this is a vibe-coded open-source app with zero creator liability if it fails or breaks, and I will not take legal action.",
            testTag = "consent_checkbox_terms",
          )
          ConsentCheckboxRow(
            checked = acceptedDataAndTokens,
            onToggle = { acceptedDataAndTokens = !acceptedDataAndTokens },
            label =
              "I consent to Google Sign-In & Cloud Firestore storage, optional runtime Camera access for scanning, and using my own Gemini tokens if I enable AI.",
            testTag = "consent_checkbox_permissions",
          )
        }
      }
    }

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp)
          .padding(horizontal = 20.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onDecline,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(0.9f).height(52.dp).testTag("decline_terms_button"),
      ) {
        Text("Decline", maxLines = 1)
      }
      Button(
        onClick = onAccept,
        enabled = canContinue,
        shape = RoundedCornerShape(12.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
          ),
        modifier = Modifier.weight(1.4f).height(52.dp).testTag("accept_terms_button"),
      ) {
        Text("Accept & Continue", fontWeight = FontWeight.ExtraBold, maxLines = 1)
      }
    }
  }
}

@Composable
private fun ConsentCheckboxRow(
  checked: Boolean,
  onToggle: () -> Unit,
  label: String,
  testTag: String,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onToggle)
        .padding(4.dp)
        .testTag(testTag),
    verticalAlignment = Alignment.Top,
  ) {
    Checkbox(
      checked = checked,
      onCheckedChange = { onToggle() },
      colors = CheckboxDefaults.colors(
        checkedColor = MaterialTheme.colorScheme.primary,
        checkmarkColor = MaterialTheme.colorScheme.onPrimary,
      ),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(top = 10.dp, end = 6.dp),
    )
  }
}

@Composable
fun TermsViewerDialog(
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.Shield, contentDescription = null, tint = NeonCyan)
        Text("Terms, Privacy & Open Source")
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TermsLegalCopy.sections.forEach { (title, body) ->
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = body,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
fun GeminiKeySetupDialog(
  hasExistingKey: Boolean,
  maskedExistingKey: String?,
  verificationState: ApiKeyVerificationState,
  onVerifyAndSaveKey: (String) -> Unit,
  onSaveKeyWithoutTest: (String) -> Unit,
  onClearKey: () -> Unit,
  onSkipAi: () -> Unit,
  onResetVerification: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var keyInput by remember { mutableStateOf("") }
  var showPlaintext by remember { mutableStateOf(false) }
  var linkError by remember { mutableStateOf<String?>(null) }
  var detectedClipboardKey by remember { mutableStateOf<String?>(null) }
  var pasteFeedback by remember { mutableStateOf<String?>(null) }

  fun readClipboardText(): String? {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = cm.primaryClip ?: return null
    if (clip.itemCount <= 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
  }

  fun refreshClipboardDetection() {
    detectedClipboardKey = GeminiAiForecastRepository.extractKeyCandidate(readClipboardText())
  }

  LaunchedEffect(Unit) {
    onResetVerification()
    refreshClipboardDetection()
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        refreshClipboardDetection()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val isChecking = verificationState is ApiKeyVerificationState.Checking

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .windowInsetsPadding(WindowInsets.safeDrawing),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Header Bar
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .widthIn(max = 540.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Filled.Key,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = "Get Your Gemini Key",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          TextButton(
            onClick = {
              onSkipAi()
              onDismiss()
            },
            modifier = Modifier.testTag("skip_gemini_key_button"),
          ) {
            Text("Skip AI", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
          }
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close setup guide",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Column(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .widthIn(max = 540.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        ) {
          Text(
            text = "USES YOUR OWN TOKENS · DEVICE-ONLY",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }

        if (hasExistingKey && !maskedExistingKey.isNullOrBlank()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = StatusHealthy.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, StatusHealthy.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Active key: $maskedExistingKey",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = StatusHealthy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              TextButton(
                onClick = {
                  onClearKey()
                  onDismiss()
                },
                colors = ButtonDefaults.textButtonColors(contentColor = StatusCritical),
                modifier = Modifier.testTag("remove_gemini_key_button"),
              ) {
                Text("Remove")
              }
            }
          }
        }

        // Step 1
        GuideStepCard(
          stepNumber = 1,
          title = "Open Google AI Studio",
          subtitle = "Tap below to open aistudio.google.com/apikey in your browser.",
        ) {
          OutlinedButton(
            onClick = {
              try {
                context.startActivity(
                  Intent(Intent.ACTION_VIEW, Uri.parse(TermsLegalCopy.GEMINI_AI_STUDIO_URL))
                )
                linkError = null
              } catch (_: ActivityNotFoundException) {
                linkError = "Open ${TermsLegalCopy.GEMINI_AI_STUDIO_URL} in your browser."
              }
            },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().testTag("open_ai_studio_key_link"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.OpenInNew,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Open AI Studio", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
          }
          if (!linkError.isNullOrBlank()) {
            Text(
              text = linkError!!,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }

        // Step 2
        GuideStepCard(
          stepNumber = 2,
          title = "Sign In & Copy Key",
          subtitle =
            "Sign in with your Google account, tap 'Create API key' (select 'Create API key in new project' if asked), then tap Copy.",
        )

        // Step 3
        GuideStepCard(
          stepNumber = 3,
          title = "Paste Your Key",
          subtitle = "Return here and tap Paste from Clipboard — no manual typing required.",
        ) {
          if (!detectedClipboardKey.isNullOrBlank() && keyInput != detectedClipboardKey) {
            Surface(
              onClick = {
                keyInput = detectedClipboardKey!!
                pasteFeedback = "Gemini key pasted from clipboard."
                onResetVerification()
              },
              shape = RoundedCornerShape(10.dp),
              color = NeonCyan.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth().testTag("detected_clipboard_key_banner"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentPaste,
                  contentDescription = null,
                  tint = NeonCyan,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Gemini key detected in clipboard — Tap to Paste",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = NeonCyan,
                )
              }
            }
          }

          OutlinedTextField(
            value = keyInput,
            onValueChange = {
              keyInput = it
              pasteFeedback = null
              onResetVerification()
            },
            label = { Text("Gemini API Key") },
            placeholder = { Text("AIza...") },
            singleLine = true,
            visualTransformation =
              if (showPlaintext) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showPlaintext = !showPlaintext }) {
                Icon(
                  imageVector =
                    if (showPlaintext) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = if (showPlaintext) "Hide API key" else "Show API key",
                )
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("gemini_key_input"),
          )

          FilledTonalButton(
            onClick = {
              val clip = readClipboardText()?.trim().orEmpty()
              val extracted = GeminiAiForecastRepository.extractKeyCandidate(clip)
              if (!extracted.isNullOrBlank()) {
                keyInput = extracted
                pasteFeedback = "Pasted Gemini key from clipboard."
                onResetVerification()
              } else if (clip.isNotBlank()) {
                keyInput = clip
                pasteFeedback = "Pasted clipboard text."
                onResetVerification()
              } else {
                pasteFeedback = "Clipboard is empty — copy your key in Google AI Studio first."
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("paste_clipboard_key_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.ContentPaste,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Paste from Clipboard")
          }

          if (!pasteFeedback.isNullOrBlank()) {
            Text(
              text = pasteFeedback!!,
              style = MaterialTheme.typography.labelSmall,
              color = NeonCyan,
            )
          }
        }

        // Step 4
        GuideStepCard(
          stepNumber = 4,
          title = "Verify & Activate",
          subtitle = "Runs a free model-list check using your key before saving encrypted on-device.",
        ) {
          when (verificationState) {
            ApiKeyVerificationState.Idle -> Unit
            ApiKeyVerificationState.Checking -> {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = NeonCyan)
                Text(
                  text = "Checking key with Google Gemini API...",
                  style = MaterialTheme.typography.labelMedium,
                  color = NeonCyan,
                )
              }
            }
            is ApiKeyVerificationState.Verified -> {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = StatusHealthy.copy(alpha = 0.14f),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusHealthy, modifier = Modifier.size(18.dp))
                  Text(
                    text = verificationState.message,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = StatusHealthy,
                  )
                }
              }
            }
            is ApiKeyVerificationState.Failed -> {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = StatusCritical.copy(alpha = 0.14f),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = verificationState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                  )
                  TextButton(
                    onClick = {
                      onSaveKeyWithoutTest(keyInput.trim())
                      onDismiss()
                    },
                    enabled = keyInput.trim().length >= 10,
                  ) {
                    Text("Save Locally Without Testing", color = MaterialTheme.colorScheme.primary)
                  }
                }
              }
            }
          }

          Button(
            onClick = { onVerifyAndSaveKey(keyInput.trim()) },
            enabled = keyInput.trim().length >= 10 && !isChecking,
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
              ),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_gemini_key_button"),
          ) {
            Text(
              text =
                if (verificationState is ApiKeyVerificationState.Verified) "Verified & Saved"
                else "Test & Save Key Locally",
              fontWeight = FontWeight.ExtraBold,
            )
          }

          Text(
            text = "Encrypted on this device only. Skip anytime for On-Device Math (0 tokens).",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun GuideStepCard(
  stepNumber: Int,
  title: String,
  subtitle: String,
  content: @Composable (() -> Unit)? = null,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = stepNumber.toString(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (content != null) {
        content()
      }
    }
  }
}
