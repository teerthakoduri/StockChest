package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.ClayBorderDark
import com.example.ui.theme.ClayBorderLight
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.LocalIsDarkTheme
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@Composable
fun BarcodeScannerDialog(
  title: String = "Scan Barcode or QR Code",
  isDemoMode: Boolean = false,
  demoSampleSkus: List<Pair<String, String>> = emptyList(),
  onDismiss: () -> Unit,
  onCodeScanned: (String) -> Unit,
) {
  val context = LocalContext.current
  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var permissionRequested by remember { mutableStateOf(false) }
  var torchEnabled by remember { mutableStateOf(false) }
  var manualCode by remember { mutableStateOf("") }
  var cameraError by remember { mutableStateOf<String?>(null) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
      permissionRequested = true
    }

  LaunchedEffect(isDemoMode) {
    if (!isDemoMode && !hasPermission && !permissionRequested) {
      permissionRequested = true
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val isDark = LocalIsDarkTheme.current
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().padding(16.dp).shadow(18.dp, ClayDialogShape),
      shape = ClayDialogShape,
      color = glassDialogContainerColor(),
      border = BorderStroke(1.dp, if (isDark) ClayBorderDark else ClayBorderLight),
    ) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (hasPermission) {
              FilledTonalIconButton(
                onClick = { torchEnabled = !torchEnabled },
                modifier = Modifier.testTag("scanner_torch_button"),
              ) {
                Icon(
                  imageVector = if (torchEnabled) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                  contentDescription = if (torchEnabled) "Turn flashlight off" else "Turn flashlight on",
                )
              }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("scanner_close_button")) {
              Icon(Icons.Filled.Close, contentDescription = "Close scanner")
            }
          }
        }

        if (isDemoMode) {
          GlassClaySurface(
            modifier = Modifier.fillMaxWidth().testTag("demo_scanner_notice"),
            cornerRadius = 20.dp,
            elevation = 4.dp,
            accentColor = MaterialTheme.colorScheme.primary,
            contentPadding = PaddingValues(16.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CameraAlt,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp),
                )
                Text(
                  text = "Demo Mode Scanner Simulation",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              Text(
                text = "Live camera barcode scanning requires a signed-in or supported camera hardware session. Tap a sample Indian SKU below or type any code to test scan lookup.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (demoSampleSkus.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(demoSampleSkus, key = { it.first }) { (sku, label) ->
                    SuggestionChip(
                      onClick = { onCodeScanned(sku) },
                      shape = ClayPillShape,
                      label = { Text("$sku ($label)", maxLines = 1) },
                      modifier = Modifier.testTag("demo_sample_barcode_$sku"),
                    )
                  }
                }
              }
            }
          }
        } else if (hasPermission) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(290.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
          ) {
            CameraBarcodePreview(
              torchEnabled = torchEnabled,
              onBarcodeDetected = { code ->
                onCodeScanned(code)
              },
              onCameraError = { msg -> cameraError = msg },
            )
            // Viewfinder reticle
            Box(
              modifier =
                Modifier
                  .size(width = 220.dp, height = 140.dp)
                  .border(BorderStroke(2.5.dp, CyanAccent), RoundedCornerShape(14.dp))
            )
            Text(
              text = cameraError ?: "Align barcode or QR code inside frame",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              modifier =
                Modifier
                  .align(Alignment.BottomCenter)
                  .padding(12.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(Color.Black.copy(alpha = 0.65f))
                  .padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        } else {
          GlassClaySurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            elevation = 4.dp,
            contentPadding = PaddingValues(20.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
              )
              Text(
                text = stringResource(R.string.camera_permission_rationale),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              GlassClayPillButton(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.testTag("grant_camera_permission_button"),
              ) {
                Text("Grant Camera Permission")
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = manualCode,
            onValueChange = { manualCode = it },
            label = { Text("Or enter barcode / SKU") },
            singleLine = true,
            shape = ClayInputShape,
            colors = glassOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f).testTag("scanner_manual_input"),
          )
          GlassClayPillButton(
            onClick = { onCodeScanned(manualCode.trim().uppercase()) },
            enabled = manualCode.isNotBlank(),
            modifier = Modifier.testTag("scanner_manual_submit"),
          ) {
            Text("Use")
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) {
            Text("Cancel")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
  torchEnabled: Boolean,
  onBarcodeDetected: (String) -> Unit,
  onCameraError: (String) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
  val scanner = remember {
    val options =
      BarcodeScannerOptions.Builder()
        .setBarcodeFormats(
          Barcode.FORMAT_QR_CODE,
          Barcode.FORMAT_CODE_128,
          Barcode.FORMAT_CODE_39,
          Barcode.FORMAT_CODE_93,
          Barcode.FORMAT_EAN_13,
          Barcode.FORMAT_EAN_8,
          Barcode.FORMAT_UPC_A,
          Barcode.FORMAT_UPC_E,
          Barcode.FORMAT_DATA_MATRIX,
        )
        .build()
    BarcodeScanning.getClient(options)
  }

  val cameraController = remember(context) {
    LifecycleCameraController(context)
  }

  var detectedOnce by remember { mutableStateOf(false) }

  LaunchedEffect(torchEnabled) {
    runCatching { cameraController.enableTorch(torchEnabled) }
  }

  DisposableEffect(lifecycleOwner, cameraController) {
    runCatching {
      cameraController.setImageAnalysisAnalyzer(
        analysisExecutor,
        ImageAnalysis.Analyzer { imageProxy ->
          val mediaImage = imageProxy.image
          if (mediaImage != null && !detectedOnce) {
            val inputImage =
              InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner
              .process(inputImage)
              .addOnSuccessListener { barcodes ->
                val raw = barcodes.firstNotNullOfOrNull { it.rawValue?.trim() }
                if (!raw.isNullOrEmpty() && !detectedOnce) {
                  detectedOnce = true
                  onBarcodeDetected(raw.uppercase())
                }
              }
              .addOnCompleteListener {
                imageProxy.close()
              }
          } else {
            imageProxy.close()
          }
        },
      )
      cameraController.bindToLifecycle(lifecycleOwner)
    }.onFailure { err ->
      onCameraError(err.localizedMessage ?: "Camera unavailable on this device.")
    }

    onDispose {
      runCatching {
        cameraController.clearImageAnalysisAnalyzer()
        cameraController.unbind()
        scanner.close()
        analysisExecutor.shutdown()
      }
    }
  }

  AndroidView(
    factory = { ctx ->
      PreviewView(ctx).apply {
        scaleType = PreviewView.ScaleType.FILL_CENTER
        controller = cameraController
      }
    },
    modifier = Modifier.fillMaxSize(),
  )
}
