package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.AiChoreographyResult
import com.example.domain.model.AnimationMode
import com.example.domain.model.AnimationParameter
import com.example.domain.model.ModelGeometry
import com.example.domain.model.ParameterTarget
import com.example.domain.model.Studio3DState
import com.example.domain.model.WaveDriver
import com.example.engine3d.Studio3DViewport
import com.example.ui.components.CyberCard
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryChip
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMatrix
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Studio3DScreen(
    state: Studio3DState,
    aiChoreography: AiChoreographyResult?,
    isGeneratingChoreo: Boolean,
    onSelectGeometry: (ModelGeometry) -> Unit,
    onSelectMode: (AnimationMode) -> Unit,
    onTogglePlayback: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSmoothnessChange: (Float) -> Unit,
    onToggleWireframe: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleAutoOrbit: () -> Unit,
    onAddParameter: (String, ParameterTarget, WaveDriver, Float, Float, Float, Float, Float) -> Unit,
    onUpdateParameter: (AnimationParameter) -> Unit,
    onDuplicateParameter: (String) -> Unit,
    onToggleParameter: (String) -> Unit,
    onRemoveParameter: (String) -> Unit,
    onGenerateAiChoreography: (String, Boolean) -> Unit,
    onSavePreset: (String) -> Unit,
    onExportJson: () -> String,
    modifier: Modifier = Modifier
) {
    var showAddParamDialog by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var choreoPrompt by remember { mutableStateOf("Quantum orbital cyber pulse") }
    var copiedNotice by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.studio_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Drag to orbit • Pinch to zoom • Double-tap reset",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TelemetryChip(
                    label = "PARAMS",
                    value = "${state.parameters.count { it.enabled }} / ∞",
                    accentColor = ElectricCyan
                )
            }
        }

        // OpenGL 3D Viewport
        item {
            CyberCard(borderColor = ElectricCyan.copy(alpha = 0.5f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                ) {
                    Studio3DViewport(
                        state = state,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top Left Vision Link Telemetry
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianBg.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${state.mode.badge} • ${state.geometry.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (state.lastDetectedLabel != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ObsidianBg.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, EmeraldMatrix.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Vision: ${state.lastDetectedLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldMatrix,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Bottom Viewport Controls
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.88f))
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = onTogglePlayback,
                                modifier = Modifier
                                    .background(ElectricCyan.copy(alpha = 0.18f), CircleShape)
                                    .testTag("studio_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play or pause 3D animation",
                                    tint = ElectricCyan
                                )
                            }
                            IconButton(
                                onClick = onToggleWireframe,
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                                    .testTag("studio_wireframe_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = "Toggle wireframe",
                                    tint = if (state.wireframeOverlay) ElectricCyan else Color.White
                                )
                            }
                            IconButton(
                                onClick = onToggleGrid,
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                                    .testTag("studio_grid_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridOn,
                                    contentDescription = "Toggle floor grid",
                                    tint = if (state.showGrid) ElectricCyan else Color.White
                                )
                            }
                            IconButton(
                                onClick = onToggleAutoOrbit,
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                                    .testTag("studio_orbit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Toggle auto orbit",
                                    tint = if (state.autoOrbitCamera) EmeraldMatrix else Color.White
                                )
                            }
                        }

                        Text(
                            text = "${String.format("%.1f", state.playbackSpeed)}x FPS",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                }
            }
        }

        // Three-Mode Animation Switcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Three-Mode Animation Engine",
                    subtitle = "Switch kinematic, physics wave, or vision-reactive orbital modes"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimationMode.entries.forEach { mode ->
                        val selected = state.mode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectMode(mode) }
                                .testTag("mode_${mode.badge.lowercase()}_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) ElectricCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ElectricCyan else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = mode.badge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ElectricCyan else NeonViolet
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = mode.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7 Procedural 3D Geometries + Speed
        item {
            CyberCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(title = "3D Model Geometry & Playback")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModelGeometry.entries.forEach { geom ->
                            FilterChip(
                                selected = state.geometry == geom,
                                onClick = { onSelectGeometry(geom) },
                                label = { Text(geom.displayName) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Master Playback Speed", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${String.format("%.2f", state.playbackSpeed)}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    Slider(
                        value = state.playbackSpeed,
                        onValueChange = onSpeedChange,
                        valueRange = 0.1f..4.0f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Smooth Move Damping", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${(state.motionSmoothness * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldMatrix
                        )
                    }
                    Slider(
                        value = state.motionSmoothness,
                        onValueChange = onSmoothnessChange,
                        valueRange = 0.0f..0.95f
                    )
                }
            }
        }

        // AI Choreography Generator (PlaceholderAiRepository + Firebase notice)
        item {
            CyberCard(borderColor = NeonViolet.copy(alpha = 0.45f)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = stringResource(R.string.studio_ai_choreo),
                        subtitle = "Generate multi-parameter 3D animation rigs from text"
                    )
                    OutlinedTextField(
                        value = choreoPrompt,
                        onValueChange = { choreoPrompt = it },
                        label = { Text("Describe 3D motion (e.g. DNA Helix Vortex, Mech Drone)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_choreo_prompt_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onGenerateAiChoreography(choreoPrompt, false) },
                            enabled = !isGeneratingChoreo,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("generate_choreo_button")
                        ) {
                            if (isGeneratingChoreo) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate Rig")
                            }
                        }
                        OutlinedButton(
                            onClick = { onGenerateAiChoreography(choreoPrompt, true) },
                            enabled = !isGeneratingChoreo,
                            modifier = Modifier.testTag("append_choreo_button")
                        ) {
                            Text("Append Params")
                        }
                    }
                    aiChoreography?.let { result ->
                        FirebaseNoticeBanner(message = result.notice)
                        Text(
                            text = "${result.title}: ${result.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } ?: run {
                        FirebaseNoticeBanner(message = stringResource(R.string.studio_ai_notice))
                    }
                }
            }
        }

        // Unlimited Parameters Toolbar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAddParamDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_unlimited_param_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.studio_add_param))
                }
                OutlinedButton(
                    onClick = { showSavePresetDialog = true },
                    modifier = Modifier.testTag("save_preset_button")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save")
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(onExportJson()))
                        copiedNotice = true
                    },
                    modifier = Modifier.testTag("copy_rig_json_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy parameter rig JSON",
                        tint = ElectricCyan
                    )
                }
            }
            if (copiedNotice) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Copied unlimited parameter JSON rig (${state.parameters.size} nodes) to clipboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldMatrix
                )
            }
        }

        // Unlimited Parameter Stack Items
        items(state.parameters, key = { it.id }) { param ->
            ParameterNodeCard(
                param = param,
                onUpdate = onUpdateParameter,
                onDuplicate = { onDuplicateParameter(param.id) },
                onToggle = { onToggleParameter(param.id) },
                onRemove = { onRemoveParameter(param.id) }
            )
        }
    }

    if (showAddParamDialog) {
        AddUnlimitedParameterDialog(
            onDismiss = { showAddParamDialog = false },
            onConfirm = { name, target, driver, base, min, max, freq, amp ->
                onAddParameter(name, target, driver, base, min, max, freq, amp)
                showAddParamDialog = false
            }
        )
    }

    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf("${state.geometry.displayName} ${state.mode.badge}") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text(stringResource(R.string.studio_save_preset)) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSavePreset(presetName)
                    showSavePresetDialog = false
                }) {
                    Text("Save Preset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ParameterNodeCard(
    param: AnimationParameter,
    onUpdate: (AnimationParameter) -> Unit,
    onDuplicate: () -> Unit,
    onToggle: () -> Unit,
    onRemove: () -> Unit
) {
    CyberCard(
        borderColor = if (param.enabled) ElectricCyan.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = param.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${param.target.displayName} • ${param.driver.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDuplicate) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Duplicate parameter",
                            modifier = Modifier.size(18.dp),
                            tint = NeonViolet
                        )
                    }
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete parameter",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    Switch(checked = param.enabled, onCheckedChange = { onToggle() })
                }
            }

            // Base Value
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Base Value", style = MaterialTheme.typography.bodySmall)
                Text(
                    "${String.format("%.2f", param.baseValue)} ${param.target.unit}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }
            Slider(
                value = param.baseValue.coerceIn(param.minValue, param.maxValue),
                onValueChange = { onUpdate(param.copy(baseValue = it)) },
                valueRange = param.minValue..param.maxValue
            )

            // Wave Driver Selector Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WaveDriver.entries.forEach { driver ->
                    FilterChip(
                        selected = param.driver == driver,
                        onClick = { onUpdate(param.copy(driver = driver)) },
                        label = { Text(driver.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (param.driver != WaveDriver.CONSTANT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Freq: ${String.format("%.2f", param.frequencyHz)} Hz",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Slider(
                            value = param.frequencyHz.coerceIn(0.05f, 8.0f),
                            onValueChange = { onUpdate(param.copy(frequencyHz = it)) },
                            valueRange = 0.05f..8.0f
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val ampMax = ((param.maxValue - param.minValue) / 2f).coerceAtLeast(0.5f)
                        Text(
                            "Amp: ${String.format("%.2f", param.amplitude)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Slider(
                            value = param.amplitude.coerceIn(0f, ampMax),
                            onValueChange = { onUpdate(param.copy(amplitude = it)) },
                            valueRange = 0f..ampMax
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddUnlimitedParameterDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, ParameterTarget, WaveDriver, Float, Float, Float, Float, Float) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedTarget by remember { mutableStateOf(ParameterTarget.ROTATE_Z) }
    var selectedDriver by remember { mutableStateOf(WaveDriver.SINE) }
    var baseVal by remember { mutableFloatStateOf(selectedTarget.defaultBase) }
    var freqVal by remember { mutableFloatStateOf(1.2f) }
    var ampVal by remember { mutableFloatStateOf((selectedTarget.defaultMax - selectedTarget.defaultMin) * 0.2f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Unlimited Parameter") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Parameter Label (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Target Property", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ParameterTarget.entries.forEach { t ->
                        FilterChip(
                            selected = selectedTarget == t,
                            onClick = {
                                selectedTarget = t
                                baseVal = t.defaultBase
                                ampVal = (t.defaultMax - t.defaultMin) * 0.18f
                            },
                            label = { Text(t.displayName) }
                        )
                    }
                }
                Text("Waveform Driver", style = MaterialTheme.typography.labelMedium, color = NeonViolet)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WaveDriver.entries.forEach { d ->
                        FilterChip(
                            selected = selectedDriver == d,
                            onClick = { selectedDriver = d },
                            label = { Text(d.label) }
                        )
                    }
                }
                Text("Initial Base: ${String.format("%.2f", baseVal)}", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = baseVal.coerceIn(selectedTarget.defaultMin, selectedTarget.defaultMax),
                    onValueChange = { baseVal = it },
                    valueRange = selectedTarget.defaultMin..selectedTarget.defaultMax
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(
                    name,
                    selectedTarget,
                    selectedDriver,
                    baseVal,
                    selectedTarget.defaultMin,
                    selectedTarget.defaultMax,
                    freqVal,
                    ampVal
                )
            }) {
                Text("Add Parameter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
