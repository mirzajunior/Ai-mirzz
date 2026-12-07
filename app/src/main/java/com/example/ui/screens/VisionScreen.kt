package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.RectF
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.model.DetectedObjectInfo
import com.example.domain.model.DetectionSource
import com.example.domain.model.SceneLabelInfo
import com.example.ui.VisionUiState
import com.example.ui.components.CyberCard
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryChip
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMatrix
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg
import com.example.vision.VisionAnalyzerHelper
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisionScreen(
    state: VisionUiState,
    visionHelper: VisionAnalyzerHelper,
    onCameraDetections: (List<DetectedObjectInfo>, List<SceneLabelInfo>) -> Unit,
    onPickImageUri: (android.net.Uri) -> Unit,
    onClearPickedImage: () -> Unit,
    onToggleLiveScanning: () -> Unit,
    onToggleCameraFacing: () -> Unit,
    onToggleTorch: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onConfidenceFilterChange: (Float) -> Unit,
    onDetectAnyToggle: (Boolean) -> Unit,
    onAddWatchKeyword: (String) -> Unit,
    onRemoveWatchKeyword: (String) -> Unit,
    onRequestAiInsight: () -> Unit,
    onSpawnTo3D: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var newKeyword by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickImageUri(uri)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.vision_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.vision_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TelemetryChip(
                    label = "OBJECTS",
                    value = "${state.detectedObjects.size}",
                    accentColor = if (state.detectedObjects.isNotEmpty()) EmeraldMatrix else ElectricCyan
                )
            }
        }

        // Camera / Picked Image Viewport Card
        item {
            CyberCard(borderColor = ElectricCyan.copy(alpha = 0.45f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .background(ObsidianBg)
                ) {
                    if (state.pickedBitmap != null) {
                        StaticAnalyzedImageView(
                            bitmap = state.pickedBitmap,
                            detections = state.detectedObjects,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = onClearPickedImage,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .background(ObsidianBg.copy(alpha = 0.78f), CircleShape)
                                .testTag("clear_picked_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Return to camera",
                                tint = ElectricCyan
                            )
                        }
                    } else if (hasCameraPermission) {
                        LiveCameraVisionPreview(
                            visionHelper = visionHelper,
                            useFrontCamera = state.useFrontCamera,
                            torchEnabled = state.torchEnabled,
                            zoomRatio = state.zoomRatio,
                            isScanning = state.isLiveScanning,
                            detections = state.detectedObjects,
                            onDetections = onCameraDetections,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CameraPermissionPrompt(
                            onGrantCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Loading overlay for static analysis
                    if (state.isAnalyzingStatic) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ObsidianBg.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ElectricCyan)
                        }
                    }

                    // Bottom Floating Viewport Controls
                    if (hasCameraPermission || state.pickedBitmap != null) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.9f))
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (state.pickedBitmap == null && hasCameraPermission) {
                                    IconButton(
                                        onClick = onToggleLiveScanning,
                                        modifier = Modifier
                                            .background(ElectricCyan.copy(alpha = 0.16f), CircleShape)
                                            .testTag("toggle_scan_button")
                                    ) {
                                        Icon(
                                            imageVector = if (state.isLiveScanning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (state.isLiveScanning) "Pause scan" else "Resume scan",
                                            tint = ElectricCyan
                                        )
                                    }
                                    IconButton(
                                        onClick = onToggleCameraFacing,
                                        modifier = Modifier
                                            .background(Color.White.copy(alpha = 0.08f), CircleShape)
                                            .testTag("flip_camera_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Cameraswitch,
                                            contentDescription = "Switch camera",
                                            tint = Color.White
                                        )
                                    }
                                    IconButton(
                                        onClick = onToggleTorch,
                                        modifier = Modifier
                                            .background(Color.White.copy(alpha = 0.08f), CircleShape)
                                            .testTag("toggle_torch_button")
                                    ) {
                                        Icon(
                                            imageVector = if (state.torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                            contentDescription = "Toggle flash",
                                            tint = if (state.torchEnabled) EmeraldMatrix else Color.White
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonViolet.copy(alpha = 0.9f),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("pick_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.vision_pick_image))
                            }
                        }
                    }
                }
            }
        }

        // Last Voice Alert Banner
        item {
            AnimatedVisibility(visible = !state.lastAlertBanner.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldMatrix.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldMatrix.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Voice alert triggered",
                            tint = EmeraldMatrix,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = state.lastAlertBanner.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldMatrix,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Detected Objects & Send-to-3D Chips
        item {
            CyberCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    SectionHeader(
                        title = "Detected Objects (${state.detectedObjects.size})",
                        subtitle = "Tap any detected object to morph & animate it in 3D Studio"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.detectedObjects.isEmpty() && state.sceneLabels.isEmpty()) {
                        Text(
                            text = "Point camera at any object or pick an image to start real-time AI detection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.detectedObjects.forEach { det ->
                                val pct = (det.confidence * 100).roundToInt()
                                AssistChip(
                                    onClick = { onSpawnTo3D(det.label) },
                                    label = {
                                        Text("${det.label} • $pct%")
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.ViewInAr,
                                            contentDescription = "Send to 3D",
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = ElectricCyan.copy(alpha = 0.12f),
                                        labelColor = ElectricCyan
                                    )
                                )
                            }
                            state.sceneLabels.take(6).forEach { lbl ->
                                val pct = (lbl.confidence * 100).roundToInt()
                                AssistChip(
                                    onClick = { onSpawnTo3D(lbl.text) },
                                    label = { Text("${lbl.text} $pct%") }
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI Deep Scene Insight Card (routed via AiRepository with Firebase notice)
        item {
            CyberCard(borderColor = NeonViolet.copy(alpha = 0.45f)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "AI Deep Scene Insight",
                        subtitle = "Contextual breakdown & 3D rig recommendation",
                        trailing = {
                            Button(
                                onClick = onRequestAiInsight,
                                enabled = !state.isGeneratingInsight,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                                modifier = Modifier.testTag("ai_scene_insight_button")
                            ) {
                                if (state.isGeneratingInsight) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Analyze")
                                }
                            }
                        }
                    )
                    state.aiInsight?.let { insight ->
                        FirebaseNoticeBanner(message = insight.notice)
                        Text(
                            text = insight.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(
                            onClick = { onSpawnTo3D(insight.suggested3DGeometry.displayName) },
                            modifier = Modifier.testTag("apply_ai_3d_suggestion_button")
                        ) {
                            Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.vision_spawn_3d))
                        }
                    } ?: run {
                        FirebaseNoticeBanner(message = stringResource(R.string.vision_ai_notice))
                    }
                }
            }
        }

        // Real-time Tuning & Unlimited Target Watchlist
        item {
            CyberCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "Unlimited Detection Parameters",
                        subtitle = "Zero cap on watchlist keywords, zoom & confidence gating"
                    )

                    // Confidence slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Min Confidence Threshold", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${(state.confidenceFilter * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    Slider(
                        value = state.confidenceFilter,
                        onValueChange = onConfidenceFilterChange,
                        valueRange = 0.1f..0.95f
                    )

                    if (state.pickedBitmap == null && hasCameraPermission) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Camera Optical Zoom", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${String.format("%.1f", state.zoomRatio)}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }
                        Slider(
                            value = state.zoomRatio,
                            onValueChange = onZoomChange,
                            valueRange = 1.0f..5.0f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Detect Any Object (No Limit)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Turn off to filter alerts strictly to your custom watchlist",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.detectAnyObject,
                            onCheckedChange = onDetectAnyToggle,
                            modifier = Modifier.testTag("detect_any_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newKeyword,
                            onValueChange = { newKeyword = it },
                            label = { Text("Add target keyword (unlimited)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("watchlist_keyword_input")
                        )
                        Button(
                            onClick = {
                                onAddWatchKeyword(newKeyword)
                                newKeyword = ""
                            },
                            modifier = Modifier.testTag("add_watchlist_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add keyword")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.watchlist.forEach { kw ->
                            FilterChip(
                                selected = !state.detectAnyObject,
                                onClick = { onRemoveWatchKeyword(kw) },
                                label = { Text(kw) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $kw",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionPrompt(
    onGrantCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_banner_1796646765730),
            contentDescription = "AI Vision Studio preview art",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.42f
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg.copy(alpha = 0.55f))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Videocam,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.vision_permission_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.vision_permission_body),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onGrantCamera,
                    modifier = Modifier.testTag("grant_camera_button")
                ) {
                    Text(stringResource(R.string.vision_grant_camera))
                }
                OutlinedButton(
                    onClick = onPickPhoto,
                    modifier = Modifier.testTag("fallback_pick_photo_button")
                ) {
                    Text(stringResource(R.string.vision_pick_image))
                }
            }
        }
    }
}

@Composable
private fun LiveCameraVisionPreview(
    visionHelper: VisionAnalyzerHelper,
    useFrontCamera: Boolean,
    torchEnabled: Boolean,
    zoomRatio: Float,
    isScanning: Boolean,
    detections: List<DetectedObjectInfo>,
    onDetections: (List<DetectedObjectInfo>, List<SceneLabelInfo>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { ContextCompat.getMainExecutor(context) }
    val objectDetector = remember { visionHelper.createStreamObjectDetector() }
    val imageLabeler = remember { visionHelper.createStreamImageLabeler() }
    val cameraController = remember { LifecycleCameraController(context) }

    LaunchedEffect(useFrontCamera) {
        cameraController.cameraSelector = if (useFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }
    }

    LaunchedEffect(torchEnabled) {
        runCatching { cameraController.enableTorch(torchEnabled) }
    }

    LaunchedEffect(zoomRatio) {
        runCatching { cameraController.setZoomRatio(zoomRatio) }
    }

    DisposableEffect(lifecycleOwner, isScanning) {
        if (isScanning) {
            val analyzer = MlKitAnalyzer(
                listOf(objectDetector, imageLabeler),
                CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
                executor
            ) { result ->
                val rawObjs = result.getValue(objectDetector).orEmpty().mapIndexed { idx, obj ->
                    val top = obj.labels.maxByOrNull { it.confidence }
                    DetectedObjectInfo(
                        id = "cam_${obj.trackingId ?: idx}",
                        label = top?.text ?: "Unclassified Object",
                        confidence = top?.confidence ?: 0.70f,
                        boundingBox = RectF(obj.boundingBox),
                        trackingId = obj.trackingId,
                        category = top?.text ?: "Object",
                        source = DetectionSource.LIVE_CAMERA
                    )
                }
                val rawLabels = result.getValue(imageLabeler).orEmpty().map {
                    SceneLabelInfo(text = it.text, confidence = it.confidence)
                }
                onDetections(rawObjs, rawLabels)
            }
            cameraController.setImageAnalysisAnalyzer(executor, analyzer)
        } else {
            cameraController.clearImageAnalysisAnalyzer()
        }
        cameraController.bindToLifecycle(lifecycleOwner)
        onDispose {
            cameraController.clearImageAnalysisAnalyzer()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    controller = cameraController
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        DetectionOverlayCanvas(
            detections = detections,
            sourceWidth = null,
            sourceHeight = null,
            isScanning = isScanning,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun StaticAnalyzedImageView(
    bitmap: android.graphics.Bitmap,
    detections: List<DetectedObjectInfo>,
    modifier: Modifier = Modifier
) {
    var boxW by remember { mutableIntStateOf(1) }
    var boxH by remember { mutableIntStateOf(1) }

    Box(
        modifier = modifier.onSizeChanged {
            boxW = it.width.coerceAtLeast(1)
            boxH = it.height.coerceAtLeast(1)
        }
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Analyzed image",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        DetectionOverlayCanvas(
            detections = detections,
            sourceWidth = bitmap.width,
            sourceHeight = bitmap.height,
            isScanning = false,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun DetectionOverlayCanvas(
    detections: List<DetectedObjectInfo>,
    sourceWidth: Int?,
    sourceHeight: Int?,
    isScanning: Boolean,
    modifier: Modifier = Modifier
) {
    val textMeasurer: TextMeasurer = rememberTextMeasurer()
    val smoothedBoxes = remember { mutableMapOf<String, RectF>() }
    val infiniteTransition = rememberInfiniteTransition(label = "scanline")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanY"
    )

    Canvas(modifier = modifier.clip(RoundedCornerShape(16.dp))) {
        if (isScanning) {
            val scanY = size.height * scanProgress
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, ElectricCyan.copy(alpha = 0.75f), Color.Transparent)
                ),
                start = Offset(0f, scanY),
                end = Offset(size.width, scanY),
                strokeWidth = 2.5f
            )
        }

        val scale: Float
        val offsetX: Float
        val offsetY: Float
        if (sourceWidth != null && sourceHeight != null && sourceWidth > 0 && sourceHeight > 0) {
            scale = minOf(size.width / sourceWidth.toFloat(), size.height / sourceHeight.toFloat())
            offsetX = (size.width - sourceWidth * scale) / 2f
            offsetY = (size.height - sourceHeight * scale) / 2f
        } else {
            scale = 1f
            offsetX = 0f
            offsetY = 0f
        }

        val activeKeys = HashSet<String>()
        detections.forEachIndexed { idx, det ->
            val key = det.trackingId?.let { "track_$it" } ?: "lbl_${det.label}_$idx"
            activeKeys.add(key)
            val prev = smoothedBoxes[key]
            val target = det.boundingBox
            val smooth = if (prev == null || !isScanning) {
                RectF(target)
            } else {
                val alpha = 0.32f
                RectF(
                    prev.left + (target.left - prev.left) * alpha,
                    prev.top + (target.top - prev.top) * alpha,
                    prev.right + (target.right - prev.right) * alpha,
                    prev.bottom + (target.bottom - prev.bottom) * alpha
                )
            }
            smoothedBoxes[key] = smooth

            val left = smooth.left * scale + offsetX
            val top = smooth.top * scale + offsetY
            val right = smooth.right * scale + offsetX
            val bottom = smooth.bottom * scale + offsetY
            val w = (right - left).coerceAtLeast(24f)
            val h = (bottom - top).coerceAtLeast(24f)

            val boxColor = if (idx % 2 == 0) EmeraldMatrix else ElectricCyan
            drawRect(
                color = boxColor.copy(alpha = 0.10f),
                topLeft = Offset(left, top),
                size = Size(w, h)
            )
            drawRect(
                color = boxColor,
                topLeft = Offset(left, top),
                size = Size(w, h),
                style = Stroke(width = 3f)
            )

            val pct = (det.confidence * 100).roundToInt()
            val tagText = "${det.label} $pct%"
            val layoutResult = textMeasurer.measure(
                text = tagText,
                style = TextStyle(
                    color = ObsidianBg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFamily
                )
            )
            val padX = 10f
            val padY = 5f
            val pillW = layoutResult.size.width + padX * 2
            val pillH = layoutResult.size.height + padY * 2
            val pillY = (top - pillH).coerceAtLeast(4f)
            drawRect(
                color = boxColor,
                topLeft = Offset(left, pillY),
                size = Size(pillW, pillH)
            )
            drawText(
                textLayoutResult = layoutResult,
                topLeft = Offset(left + padX, pillY + padY)
            )
        }
        smoothedBoxes.keys.retainAll(activeKeys)
    }
}
