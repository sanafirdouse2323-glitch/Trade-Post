package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.ScannerLaserAmber
import java.io.File

enum class CameraGuideMode(
    val label: String,
    val hint: String,
    val autoAnalyzeTag: Boolean
) {
    ITEM_PHOTO(
        label = "Item Frame",
        hint = "Center the item inside the guide box with bright, even light.",
        autoAnalyzeTag = false
    ),
    ISBN_OR_TAG(
        label = "ISBN / Spec Tag",
        hint = "Align a textbook ISBN barcode, receipt, or spec label to auto-fill details with AI.",
        autoAnalyzeTag = true
    )
}

fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidedCameraScannerSheet(
    remainingSlots: Int,
    onCapturedPhoto: (uri: Uri, autoAnalyzeTag: Boolean) -> Unit,
    onFallbackToPicker: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = rememberAppHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var permissionGranted by remember { mutableStateOf(hasCameraPermission(context)) }
    var permissionRequested by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf(CameraGuideMode.ITEM_PHOTO) }
    var flashEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRequested = true
        permissionGranted = granted
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("guided_camera_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.camera_sheet_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (remainingSlots > 0) {
                            "$remainingSlots photo slot(s) remaining · EXIF GPS stripped automatically"
                        } else {
                            "Gallery full (5/5). Remove a photo to add another."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_camera_sheet_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            // Capture mode selector
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CameraGuideMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = {
                            haptics.tick()
                            selectedMode = mode
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (mode == CameraGuideMode.ISBN_OR_TAG) {
                                    Icons.Filled.QrCodeScanner
                                } else {
                                    Icons.Filled.CameraAlt
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("camera_mode_${mode.name.lowercase()}")
                    )
                }
            }

            if (!permissionGranted) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("camera_permission_rationale")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Icon(
                            imageVector = if (selectedMode == CameraGuideMode.ISBN_OR_TAG) {
                                Icons.AutoMirrored.Filled.MenuBook
                            } else {
                                Icons.Filled.CameraAlt
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (permissionRequested) {
                                "Camera permission is off"
                            } else {
                                "Use camera for live framing & tag scans"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Frame items clearly or snap textbook ISBNs and spec labels to auto-fill drafts. You can also continue using the zero-permission Photo Picker.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Button(
                                onClick = {
                                    haptics.tick()
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                modifier = Modifier.testTag("camera_grant_permission_button")
                            ) {
                                Text("Enable Camera")
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.tick()
                                    onDismiss()
                                    onFallbackToPicker()
                                },
                                modifier = Modifier.testTag("camera_fallback_picker_button")
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Photo Picker")
                            }
                        }
                    }
                }
            } else {
                val imageCapture = remember {
                    ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                }
                val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
                var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

                imageCapture.flashMode = if (flashEnabled) {
                    ImageCapture.FLASH_MODE_ON
                } else {
                    ImageCapture.FLASH_MODE_OFF
                }

                DisposableEffect(lifecycleOwner, previewViewRef) {
                    val view = previewViewRef
                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    if (view != null) {
                        providerFuture.addListener(
                            {
                                runCatching {
                                    val cameraProvider = providerFuture.get()
                                    val selector = when {
                                        cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                                            CameraSelector.DEFAULT_BACK_CAMERA
                                        cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                                            CameraSelector.DEFAULT_FRONT_CAMERA
                                        else -> null
                                    }
                                    if (selector == null) {
                                        cameraError = "No camera found on this device. Use Gallery instead."
                                        return@runCatching
                                    }
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = view.surfaceProvider
                                    }
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        selector,
                                        preview,
                                        imageCapture
                                    )
                                }.onFailure { err ->
                                    cameraError = err.localizedMessage ?: "Camera preview unavailable on this device."
                                }
                            },
                            mainExecutor
                        )
                    }
                    onDispose {
                        isCapturing = false
                        runCatching {
                            if (providerFuture.isDone) {
                                providerFuture.get().unbindAll()
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black)
                        .testTag("camera_preview_container")
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                previewViewRef = this
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Live framing guide overlay
                    val frameColor = MaterialTheme.colorScheme.primaryContainer
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val isTagMode = selectedMode == CameraGuideMode.ISBN_OR_TAG
                        val rectW = if (isTagMode) size.width * 0.80f else size.width * 0.78f
                        val rectH = if (isTagMode) size.height * 0.34f else size.height * 0.68f
                        val left = (size.width - rectW) / 2f
                        val top = (size.height - rectH) / 2f

                        drawRoundRect(
                            color = frameColor.copy(alpha = 0.88f),
                            topLeft = Offset(left, top),
                            size = Size(rectW, rectH),
                            cornerRadius = CornerRadius(24f, 24f),
                            style = Stroke(width = 4f)
                        )

                        if (!isTagMode) {
                            // Subtle rule-of-thirds crosshair lines
                            val thirdW = rectW / 3f
                            val thirdH = rectH / 3f
                            for (i in 1..2) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.28f),
                                    start = Offset(left + thirdW * i, top),
                                    end = Offset(left + thirdW * i, top + rectH),
                                    strokeWidth = 1.5f
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = 0.28f),
                                    start = Offset(left, top + thirdH * i),
                                    end = Offset(left + rectW, top + thirdH * i),
                                    strokeWidth = 1.5f
                                )
                            }
                        } else {
                            // Laser scan centerline for ISBN / spec tag
                            drawLine(
                                color = ScannerLaserAmber,
                                start = Offset(left + 16f, top + rectH / 2f),
                                end = Offset(left + rectW - 16f, top + rectH / 2f),
                                strokeWidth = 3f
                            )
                        }
                    }

                    // Flash toggle pill
                    IconButton(
                        onClick = {
                            haptics.tick()
                            flashEnabled = !flashEnabled
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .testTag("camera_flash_toggle")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = if (flashEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = if (flashEnabled) "Turn flash off" else "Turn flash on",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Guidance hint banner
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = selectedMode.hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                cameraError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                            onFallbackToPicker()
                        },
                        modifier = Modifier.testTag("camera_switch_to_picker_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery")
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        border = BorderStroke(3.dp, MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isCapturing && remainingSlots > 0) {
                                haptics.confirm()
                                isCapturing = true
                                cameraError = null
                                val outputFile = File(
                                    context.cacheDir,
                                    "guided_capture_${System.currentTimeMillis()}.jpg"
                                )
                                val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
                                imageCapture.takePicture(
                                    outputOptions,
                                    mainExecutor,
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                                            isCapturing = false
                                            val savedUri = results.savedUri ?: Uri.fromFile(outputFile)
                                            onCapturedPhoto(savedUri, selectedMode.autoAnalyzeTag)
                                            onDismiss()
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            isCapturing = false
                                            runCatching { if (outputFile.exists()) outputFile.delete() }
                                            cameraError = exception.localizedMessage
                                                ?: "Failed to capture photo. Try again or use Gallery."
                                        }
                                    }
                                )
                            }
                            .testTag("camera_shutter_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "Capture photo",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(88.dp))
                }
            }
        }
    }
}
