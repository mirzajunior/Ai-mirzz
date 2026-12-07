package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DetectionLogEntity
import com.example.data.local.KnowledgeEntryEntity
import com.example.data.local.PresetEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryChip
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMatrix
import com.example.ui.theme.NeonViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LogsScreen(
    logs: List<DetectionLogEntity>,
    presets: List<PresetEntity>,
    knowledgeEntries: List<KnowledgeEntryEntity>,
    chatMessageCount: Int,
    activeRuleCount: Int,
    onAddKnowledge: (String, String, String) -> Unit,
    onDeleteKnowledge: (Long) -> Unit,
    onLoadPreset: (PresetEntity) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onClearLogs: () -> Unit,
    onDeleteLog: (Long) -> Unit,
    onSpawnTo3D: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddKnowledgeDialog by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("HH:mm:ss • dd MMM", Locale.getDefault()) }

    val filteredLogs = remember(logs, searchQuery) {
        if (searchQuery.isBlank()) logs
        else logs.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    val alertCount = remember(logs) { logs.count { it.triggeredAlert } }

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
                        text = "Mirza Hub Database",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Room SQLite: Chats, Knowledge Base, 3D Rigs & Logs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Default.Storage,
                    contentDescription = "Database active",
                    tint = EmeraldMatrix
                )
            }
        }

        // Database Analytics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryChip(
                    label = "CHATS",
                    value = "$chatMessageCount",
                    accentColor = NeonViolet,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "NOTES",
                    value = "${knowledgeEntries.size}",
                    accentColor = EmeraldMatrix,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "3D RIGS",
                    value = "${presets.size}",
                    accentColor = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "SCANS",
                    value = "${logs.size}",
                    accentColor = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Knowledge Base Section (read by Mirza Hub AI!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "Mirza Hub Knowledge DB (${knowledgeEntries.size})",
                    subtitle = "Catatan di sini dibaca otomatis oleh Mirza Hub saat chat",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { showAddKnowledgeDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMatrix, contentColor = MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier.testTag("add_knowledge_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Note")
                }
            }
        }

        if (knowledgeEntries.isEmpty()) {
            item {
                CyberCard(borderColor = EmeraldMatrix.copy(alpha = 0.35f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Database Knowledge masih kosong", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Tap '+ Note' untuk menyimpan data khusus agar Mirza Hub AI bisa merujuknya saat Anda bertanya.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(knowledgeEntries, key = { "know_${it.id}" }) { entry ->
                CyberCard(borderColor = EmeraldMatrix.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.title} • ${entry.category}",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldMatrix
                            )
                            Text(
                                text = entry.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { onDeleteKnowledge(entry.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete knowledge",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Saved Unlimited 3D Presets
        item {
            SectionHeader(
                title = "Saved 3D Animation Presets (${presets.size})",
                subtitle = "Load any saved 3-mode geometry & unlimited parameter rig ($activeRuleCount rules, $alertCount voice alerts)"
            )
        }

        if (presets.isEmpty()) {
            item {
                CyberCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text("Belum ada preset 3D tersimpan.", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Atur parameter tanpa batas di 3D Studio lalu tekan 'Save' untuk menyimpan ke database.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(presets, key = { "preset_${it.id}" }) { preset ->
                CyberCard(borderColor = NeonViolet.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.name, style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                            Text(
                                "${preset.geometryName} • ${preset.modeName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { onLoadPreset(preset) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("load_preset_${preset.id}")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Load")
                            }
                            IconButton(onClick = { onDeletePreset(preset.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete preset",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // Detection History Header & Search
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "Detection History (${filteredLogs.size})",
                    subtitle = "Tap any item to spawn its 3D model rig",
                    modifier = Modifier.weight(1f)
                )
                if (logs.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearLogs,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("clear_logs_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.logs_clear))
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Filter detection logs") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_logs_input")
            )
        }

        if (filteredLogs.isEmpty()) {
            item {
                CyberCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Belum ada log deteksi.", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Pindai objek di tab Vision atau analisis foto untuk menyimpan log ke database.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredLogs, key = { "log_${it.id}" }) { log ->
                CyberCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = log.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (log.triggeredAlert) EmeraldMatrix else ElectricCyan
                                )
                                if (log.triggeredAlert) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = "Voice alert triggered",
                                        tint = EmeraldMatrix,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${(log.confidence * 100).roundToInt()}% • ${log.source} • ${dateFormat.format(Date(log.timestamp))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { onSpawnTo3D(log.label) }) {
                                Icon(
                                    imageVector = Icons.Default.ViewInAr,
                                    contentDescription = "Open in 3D Studio",
                                    tint = ElectricCyan
                                )
                            }
                            IconButton(onClick = { onDeleteLog(log.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete log",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddKnowledgeDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Project") }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddKnowledgeDialog = false },
            title = { Text("Tambah Catatan Database Mirza Hub") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul / Kata Kunci") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Kategori") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Isi Data / Pengetahuan") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddKnowledge(title, content, category)
                        showAddKnowledgeDialog = false
                    },
                    enabled = title.isNotBlank() && content.isNotBlank()
                ) {
                    Text("Simpan ke DB")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddKnowledgeDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
