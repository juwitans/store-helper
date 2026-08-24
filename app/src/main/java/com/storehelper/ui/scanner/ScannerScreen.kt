package com.storehelper.ui.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.storehelper.R
import com.storehelper.StoreHelperApp
import com.storehelper.ui.components.ScreenTopBar
import java.util.concurrent.Executors

/**
 * Screen 5 — Barcode Scanner, two modes (ux.md Screen 5; tech spec §3).
 *
 * - CameraX [PreviewView] via AndroidView + [ImageAnalysis] feeding ML Kit's
 *   bundled, on-device [BarcodeScanning] client (fully offline).
 * - First confident detection: vibrate once + short beep, stop analysis,
 *   fire a single result (one physical scan = one event).
 * - "🔦 Lampu nyala/mati" toggles the torch; "⌨️ Ketik barcode saja" opens a
 *   numeric dialog whose value goes through the SAME pipeline as a camera scan.
 * - Camera permission is requested only when this screen opens, behind a
 *   plain-language rationale; denied/permanently-denied states keep the
 *   typed-barcode fallback prominent so the app never dead-ends.
 */
@Composable
fun ScannerScreen(
    mode: ScannerMode,
    onBack: () -> Unit,
    onFillResult: (barcode: String) -> Unit,
    onLookupFound: (productId: Long) -> Unit,
    onLookupNotFound: (barcode: String) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as StoreHelperApp
    val viewModel: ScannerViewModel = viewModel(
        key = "scanner_$mode",
        factory = ScannerViewModel.factory(app.productRepository, mode),
    )
    val torchOn by viewModel.torchOn.collectAsState()
    val event by viewModel.event.collectAsState()

    // ---- Camera permission state (requested only when the scanner opens) ----
    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var rationaleVisible by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    var permanentlyDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionGranted = true
            permissionDenied = false
            permanentlyDenied = false
        } else {
            permissionDenied = true
            permanentlyDenied = true // simple, never dead-ends (see below)
        }
    }

    // On first open: show our rationale, then the system dialog. Never at app start.
    LaunchedEffect(Unit) {
        if (!permissionGranted) rationaleVisible = true
    }

    // ---- One-shot scan result → give feedback and hand the result off ----
    LaunchedEffect(event) {
        when (val e = event) {
            is ScannerEvent.FillResult -> {
                scanFeedback(context)
                Toast.makeText(context, R.string.scanner_barcode_added, Toast.LENGTH_SHORT).show()
                viewModel.consumeEvent()
                onFillResult(e.barcode)
            }
            is ScannerEvent.LookupFound -> {
                scanFeedback(context)
                viewModel.consumeEvent()
                onLookupFound(e.productId)
            }
            is ScannerEvent.LookupNotFound -> {
                scanFeedback(context)
                viewModel.consumeEvent()
                onLookupNotFound(e.barcode)
            }
            null -> Unit
        }
    }

    var showTypeDialog by remember { mutableStateOf(false) }
    if (showTypeDialog) {
        TypeBarcodeDialog(
            onDismiss = { showTypeDialog = false },
            onConfirm = { typed ->
                showTypeDialog = false
                // Same pipeline as a camera scan (tech spec §3, step 5).
                viewModel.tryAccept(typed)
            },
        )
    }

    if (rationaleVisible && !permissionGranted) {
        AlertDialog(
            onDismissRequest = {
                rationaleVisible = false
                permissionDenied = true
            },
            title = null,
            text = {
                Text(
                    text = stringResource(R.string.scanner_permission_rationale),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = {
                            rationaleVisible = false
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.scanner_permission_allow),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            rationaleVisible = false
                            permissionDenied = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.scanner_permission_not_now),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            },
        )
    }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.scanner_title),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (permissionGranted) {
                // Camera view fills most of the screen, target frame on top.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    CameraPreview(
                        torchOn = torchOn,
                        onBarcode = viewModel::tryAccept,
                    )
                    TargetFrameOverlay(modifier = Modifier.fillMaxSize())
                    Text(
                        text = stringResource(R.string.scanner_instruction),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp),
                    )
                }
            } else {
                // Denied / not-yet-asked: explanation + prominent fallback.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.scanner_permission_rationale),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    if (permissionDenied) {
                        // Let the user change their mind without leaving the app…
                        Spacer(Modifier.heightIn(min = 16.dp))
                        Button(
                            onClick = {
                                if (permanentlyDenied) openAppSettings(context)
                                else permissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .heightIn(min = 56.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (permanentlyDenied) R.string.scanner_open_settings
                                    else R.string.scanner_permission_allow
                                ),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            // Torch toggle (only meaningful with a camera) — 56dp, icon + label.
            if (permissionGranted) {
                OutlinedButton(
                    onClick = viewModel::toggleTorch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) {
                    Text(
                        text = stringResource(R.string.scanner_torch),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Fallback — always available so the app never dead-ends.
            Button(
                onClick = { showTypeDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(R.string.scanner_type_instead),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** CameraX Preview + ML Kit ImageAnalysis. Stops analyzing after the first hit. */
@Composable
private fun CameraPreview(
    torchOn: Boolean,
    onBarcode: (String) -> Boolean,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        BarcodeScanning.getClient(
            com.google.mlkit.vision.barcode.BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                    Barcode.FORMAT_UPC_E,
                    Barcode.FORMAT_CODE_128,
                    Barcode.FORMAT_CODE_39,
                    Barcode.FORMAT_CODE_93,
                    Barcode.FORMAT_ITF,
                    Barcode.FORMAT_QR_CODE,
                )
                .build()
        )
    }
    var camera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize(),
    ) { view ->
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(view.surfaceProvider)
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { imageAnalysis ->
                    imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        analyzeFrame(scanner, imageProxy, onBarcode)
                    }
                }
            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis,
                )
            } catch (e: Exception) {
                Log.e("ScannerScreen", "Camera bind failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Torch toggle → cameraControl.enableTorch.
    LaunchedEffect(torchOn, camera) {
        camera?.cameraControl?.enableTorch(torchOn)
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
            scanner.close()
        }
    }
}

/** Streams one frame to ML Kit; on the first confident code, fires [onBarcode]. */
@OptIn(ExperimentalGetImage::class)
private fun analyzeFrame(
    scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    imageProxy: ImageProxy,
    onBarcode: (String) -> Boolean,
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    scanner.process(image)
        .addOnSuccessListener { barcodes ->
            val code = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
            if (code != null) onBarcode(code)
        }
        .addOnCompleteListener { imageProxy.close() }
}

/** Bright target frame: darkened surround with a clear rounded-rect window. */
@Composable
private fun TargetFrameOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val frameWidth = size.minDimension * 0.8f
        val frameHeight = frameWidth * 0.6f
        val left = (size.width - frameWidth) / 2f
        val top = (size.height - frameHeight) / 2f
        val corner = CornerRadius(24f, 24f)
        val path = Path().apply {
            addRoundRect(RoundRect(Rect(left, top, left + frameWidth, top + frameHeight), corner))
        }
        clipPath(path, clipOp = ClipOp.Difference) {
            drawRect(Color.Black.copy(alpha = 0.5f))
        }
        drawRoundRect(
            color = Color.White,
            topLeft = androidx.compose.ui.geometry.Offset(left, top),
            size = androidx.compose.ui.geometry.Size(frameWidth, frameHeight),
            cornerRadius = corner,
            style = Stroke(width = 6f),
        )
    }
}

/** "⌨️ Ketik barcode saja" — large numeric field; OK feeds the same pipeline. */
@Composable
private fun TypeBarcodeDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.form_barcode_label),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it.filter(Char::isDigit).take(32) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.titleLarge,
            )
        },
        confirmButton = {
            Button(
                onClick = { if (value.isNotBlank()) onConfirm(value) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(text = "OK", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(R.string.delete_cancel),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
    )
}

/** Single vibration + short beep on a successful scan (ux.md Screen 5). */
private fun scanFeedback(context: android.content.Context) {
    try {
        val vibrator = if (android.os.Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE)
                as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            vibrator?.vibrate(
                VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION") vibrator?.vibrate(150)
        }
    } catch (e: Exception) {
        Log.w("ScannerScreen", "Vibration failed", e)
    }
    try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 80)
            .startTone(ToneGenerator.TONE_PROP_ACK, 150)
    } catch (e: Exception) {
        Log.w("ScannerScreen", "Beep failed", e)
    }
}

/** Permanently denied → deep-link into this app's system settings page. */
private fun openAppSettings(context: android.content.Context) {
    context.startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
    )
}
