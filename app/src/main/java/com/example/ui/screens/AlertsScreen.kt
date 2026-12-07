package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AlertRuleEntity
import com.example.domain.model.AlertLanguage
import com.example.domain.model.AlertSettings
import com.example.domain.model.AlertSoundStyle
import com.example.ui.components.CyberCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryChip
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMatrix
import com.example.ui.theme.NeonViolet
import kotlin.math.roundToInt

@Composable
fun AlertsScreen(
    settings: AlertSettings,
    rules: List<AlertRuleEntity>,
    onUpdateSettings: ((AlertSettings) -> AlertSettings) -> Unit,
    onTestAudio: () -> Unit,
    onSpeakPhrase: (String) -> Unit,
    onAddRule: (String, String, Float, AlertSoundStyle) -> Unit,
    onToggleRule: (AlertRuleEntity) -> Unit,
    onDeleteRule: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var testPhrase by remember { mutableStateOf("Objek terdeteksi di depan kamera!") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.alerts_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Real-time TTS voice alerts, sonar chimes & unlimited rules",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TelemetryChip(
                    label = "RULES",
                    value = "${rules.count { it.enabled }} / ∞",
                    accentColor = if (settings.alertsEnabled) EmeraldMatrix else MaterialTheme.colorScheme.error
                )
            }
        }

        // Master Controls & Test Card
        item {
            CyberCard(borderColor = EmeraldMatrix.copy(alpha = 0.4f)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = EmeraldMatrix
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Real-Time Audio Notifications", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Speak & chime automatically when objects appear",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.alertsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(alertsEnabled = enabled) }
                            },
                            modifier = Modifier.testTag("master_alerts_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onTestAudio,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_audio_alert_button")
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.alerts_test_sound))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = testPhrase,
                            onValueChange = { testPhrase = it },
                            label = { Text("Custom Voice Test Phrase") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { onSpeakPhrase(testPhrase) },
                            modifier = Modifier.testTag("speak_custom_button")
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = "Speak phrase")
                        }
                    }
                }
            }
        }

        // Sound Style & Voice Tuning
        item {
            CyberCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(title = "Audio Profile & Voice Engine")

                    Text("Sound Notification Style", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AlertSoundStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.soundStyle == style,
                                onClick = { onUpdateSettings { it.copy(soundStyle = style) } },
                                label = { Text(style.displayName) }
                            )
                        }
                    }

                    Text("Voice Language", style = MaterialTheme.typography.labelMedium, color = NeonViolet)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlertLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onUpdateSettings { it.copy(language = lang) } },
                                label = { Text(lang.displayName) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Speech Speed", style = MaterialTheme.typography.bodySmall)
                        Text("${String.format("%.2f", settings.speechRate)}x", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }
                    Slider(
                        value = settings.speechRate,
                        onValueChange = { rate -> onUpdateSettings { it.copy(speechRate = rate) } },
                        valueRange = 0.6f..1.8f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Voice Pitch", style = MaterialTheme.typography.bodySmall)
                        Text("${String.format("%.2f", settings.speechPitch)}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }
                    Slider(
                        value = settings.speechPitch,
                        onValueChange = { pitch -> onUpdateSettings { it.copy(speechPitch = pitch) } },
                        valueRange = 0.6f..1.6f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Cooldown Between Same-Object Alerts", style = MaterialTheme.typography.bodySmall)
                        Text("${String.format("%.1f", settings.cooldownMs / 1000f)}s", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }
                    Slider(
                        value = settings.cooldownMs.toFloat(),
                        onValueChange = { ms -> onUpdateSettings { it.copy(cooldownMs = ms.toLong()) } },
                        valueRange = 500f..15000f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Min Confidence for Alert", style = MaterialTheme.typography.bodySmall)
                        Text("${(settings.minConfidence * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }
                    Slider(
                        value = settings.minConfidence,
                        onValueChange = { conf -> onUpdateSettings { it.copy(minConfidence = conf) } },
                        valueRange = 0.2f..0.95f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Announce All Detected Objects", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.speakAllObjects,
                            onCheckedChange = { all -> onUpdateSettings { it.copy(speakAllObjects = all) } }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Haptic Vibration Pulse", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.vibrateOnDetect,
                            onCheckedChange = { vib -> onUpdateSettings { it.copy(vibrateOnDetect = vib) } }
                        )
                    }
                }
            }
        }

        // Unlimited Custom Trigger Rules
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "Unlimited Custom Alert Rules (${rules.size})",
                    subtitle = "Map specific objects to custom spoken warnings & tones",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { showAddRuleDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                    modifier = Modifier.testTag("add_alert_rule_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rule")
                }
            }
        }

        if (rules.isEmpty()) {
            item {
                CyberCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No custom rules added yet.",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap '+ Rule' to create unlimited object-specific voice notifications (e.g. Person -> 'Ada orang terdeteksi!').",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(rules, key = { it.id }) { rule ->
                val styleLabel = runCatching { AlertSoundStyle.valueOf(rule.soundStyleName).displayName }
                    .getOrDefault(rule.soundStyleName)
                CyberCard(borderColor = if (rule.enabled) NeonViolet.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Target: \"${rule.targetKeyword}\" (>= ${(rule.minConfidence * 100).roundToInt()}%)",
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricCyan
                            )
                            if (rule.customSpeechPhrase.isNotBlank()) {
                                Text(
                                    text = "Say: \"${rule.customSpeechPhrase}\"",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                text = styleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete rule",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { onToggleRule(rule) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddRuleDialog) {
        AddAlertRuleDialog(
            onDismiss = { showAddRuleDialog = false },
            onConfirm = { keyword, phrase, minConf, style ->
                onAddRule(keyword, phrase, minConf, style)
                showAddRuleDialog = false
            }
        )
    }
}

@Composable
private fun AddAlertRuleDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Float, AlertSoundStyle) -> Unit
) {
    var keyword by remember { mutableStateOf("") }
    var phrase by remember { mutableStateOf("") }
    var minConf by remember { mutableFloatStateOf(0.50f) }
    var style by remember { mutableStateOf(AlertSoundStyle.VOICE_AND_CHIME) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Custom Alert Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    label = { Text("Object Keyword (e.g. Person, Bottle)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phrase,
                    onValueChange = { phrase = it },
                    label = { Text("Spoken Alert Message") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Min Confidence: ${(minConf * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = minConf,
                    onValueChange = { minConf = it },
                    valueRange = 0.2f..0.95f
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AlertSoundStyle.entries.forEach { s ->
                        FilterChip(
                            selected = style == s,
                            onClick = { style = s },
                            label = { Text(s.displayName) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(keyword, phrase, minConf, style) },
                enabled = keyword.isNotBlank()
            ) {
                Text("Add Rule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
