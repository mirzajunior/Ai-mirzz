package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.ChatArtifact
import com.example.data.repository.ChatMessage
import com.example.data.repository.ChatPersona
import com.example.ui.ChatUiState
import com.example.ui.components.CyberCard
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMatrix
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.util.AppExporter
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiChatScreen(
    state: ChatUiState,
    knowledgeCount: Int,
    onSelectPersona: (ChatPersona) -> Unit,
    onToggleThinking: () -> Unit,
    onNewChat: () -> Unit,
    onAttachPhoto: (Uri) -> Unit,
    onClearAttachment: () -> Unit,
    onSendMessage: (String) -> Unit,
    onApplyArtifact: (ChatArtifact) -> Unit,
    onExportJsonRig: () -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var showDownloadDialog by remember { mutableStateOf(false) }
    var downloadStatusMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachPhoto(uri)
    }

    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = AppExporter.copyInstalledApkToUri(context, uri)
                downloadStatusMessage = res.fold(
                    onSuccess = { bytes ->
                        val mb = String.format("%.2f", bytes / (1024.0 * 1024.0))
                        "APK berhasil disimpan ($mb MB)."
                    },
                    onFailure = { err -> "Gagal menyimpan APK: ${err.localizedMessage}" }
                )
            }
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJsonRig()
                val res = AppExporter.writeTextToUri(context, uri, json)
                downloadStatusMessage = res.fold(
                    onSuccess = { "Konfigurasi parameter 3D (.json) berhasil disimpan." },
                    onFailure = { err -> "Gagal ekspor JSON: ${err.localizedMessage}" }
                )
            }
        }
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header Mirza Hub AI + Download APK
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(NeonViolet.copy(alpha = 0.22f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = NeonViolet,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Mirza Hub AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.selectedPersona.title} • DB: $knowledgeCount notes",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                downloadStatusMessage = null
                                showDownloadDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldMatrix,
                                contentColor = ObsidianBg
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("download_app_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Download app",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.download_app_apk),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        IconButton(
                            onClick = onNewChat,
                            modifier = Modifier.testTag("new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddComment,
                                contentDescription = "Clear chat history",
                                tint = ElectricCyan
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.extendedThinking,
                        onClick = onToggleThinking,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Thinking") },
                        modifier = Modifier.testTag("toggle_thinking_chip")
                    )
                    ChatPersona.entries.forEach { persona ->
                        FilterChip(
                            selected = state.selectedPersona == persona,
                            onClick = { onSelectPersona(persona) },
                            label = { Text(persona.title) }
                        )
                    }
                }
            }
        }

        // Persistent Chat Thread
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FirebaseNoticeBanner(message = stringResource(R.string.chat_ai_notice))
            }

            if (state.messages.isEmpty()) {
                item {
                    MirzaHubWelcomeEmptyState(
                        onPromptClick = { prompt -> onSendMessage(prompt) }
                    )
                }
            } else {
                items(state.messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        onApplyArtifact = onApplyArtifact
                    )
                }
            }
        }

        // Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.isAnalyzingAttachment) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Menganalisis gambar via ML Kit...",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan
                        )
                    }
                }

                if (state.attachedPhotoLabels.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.attachedPhotoLabels.forEach { lbl ->
                            InputChip(
                                selected = true,
                                onClick = onClearAttachment,
                                label = { Text(lbl) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove attachment",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .background(ObsidianSurfaceHigh, CircleShape)
                            .testTag("chat_attach_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = "Attach photo for ML Kit analysis",
                            tint = ElectricCyan
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Tanya Mirza Hub atau minta rig 3D smooth...") },
                        maxLines = 4,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_prompt_input")
                    )

                    IconButton(
                        onClick = {
                            val toSend = inputText
                            inputText = ""
                            onSendMessage(toSend)
                        },
                        enabled = inputText.isNotBlank() && !state.isStreaming,
                        modifier = Modifier
                            .background(
                                if (inputText.isNotBlank() && !state.isStreaming) NeonViolet else ObsidianSurfaceHigh,
                                CircleShape
                            )
                            .testTag("chat_send_button")
                    ) {
                        if (state.isStreaming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDownloadDialog) {
        DownloadAppDialog(
            statusMessage = downloadStatusMessage,
            onDismiss = { showDownloadDialog = false },
            onQuickSaveToDownloads = {
                scope.launch {
                    val res = AppExporter.saveApkToMediaStoreDownloads(context)
                    downloadStatusMessage = res.fold(
                        onSuccess = { path ->
                            "Tersimpan di $path. (Catatan: jika dijalankan di emulator browser, file tersimpan di emulator. Untuk mengunduh ke HP fisik, gunakan menu Export APK di AI Studio)."
                        },
                        onFailure = { err -> err.localizedMessage ?: "Gagal menyimpan." }
                    )
                }
            },
            onSaveApkPicker = {
                saveApkLauncher.launch("MirzaHub_OmniVision3D.apk")
            },
            onShareApk = {
                scope.launch {
                    val intentRes = AppExporter.createShareApkIntent(context)
                    intentRes.fold(
                        onSuccess = { shareIntent ->
                            context.startActivity(
                                android.content.Intent.createChooser(shareIntent, "Bagikan APK Mirza Hub")
                            )
                        },
                        onFailure = { err ->
                            downloadStatusMessage = "Gagal menyiapkan share APK: ${err.localizedMessage}"
                        }
                    )
                }
            },
            onSaveJson = {
                saveJsonLauncher.launch("mirzahub_3d_rig.json")
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MirzaHubWelcomeEmptyState(
    onPromptClick: (String) -> Unit
) {
    val starters = listOf(
        "Buatkan rig animasi 3D DNA Helix dengan smooth move",
        "Kenapa tidak bisa download APK langsung ke HP saya?",
        "Buat animasi 3D Mech Drone mode AI-Reactive Orbit",
        "Cara atur notifikasi suara real-time saat objek ditemukan"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = NeonViolet,
            modifier = Modifier.size(38.dp)
        )
        Text(
            text = "Mirza Hub AI Siap Membantu",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Semua chat & catatan otomatis tersimpan di Database Room lokal. Tanya seputar animasi 3D smooth, deteksi objek, atau lampirkan foto.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            starters.forEach { prompt ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.3f)),
                    modifier = Modifier.clickable { onPromptClick(prompt) }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    onApplyArtifact: (ChatArtifact) -> Unit
) {
    var thinkingExpanded by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    if (message.isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                color = NeonViolet.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(0.86f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (message.attachedLabels.isNotEmpty()) {
                        Text(
                            text = "Photo ML Kit: ${message.attachedLabels.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    } else {
        CyberCard(borderColor = ElectricCyan.copy(alpha = 0.30f)) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = NeonViolet,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Mirza Hub",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = "Saved in database",
                            modifier = Modifier.size(13.dp),
                            tint = EmeraldMatrix
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        if (!message.isStreaming && message.text.isNotBlank()) {
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(message.text)) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy response",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (!message.thinkingTrace.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianSurfaceHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { thinkingExpanded = !thinkingExpanded }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Psychology,
                                        contentDescription = null,
                                        tint = NeonViolet,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Mirza Hub Thinking",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NeonViolet
                                    )
                                }
                                Icon(
                                    imageVector = if (thinkingExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle thinking",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            AnimatedVisibility(visible = thinkingExpanded) {
                                Text(
                                    text = message.thinkingTrace,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (message.text.isBlank() && message.isStreaming) "Mirza Hub sedang berpikir..." else message.text,
                    style = MaterialTheme.typography.bodyLarge
                )

                message.artifact?.let { artifact ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, EmeraldMatrix.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Code,
                                    contentDescription = null,
                                    tint = EmeraldMatrix,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artifact.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EmeraldMatrix
                                    )
                                    Text(
                                        text = artifact.typeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = artifact.previewCode,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = ElectricCyan
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApplyArtifact(artifact) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldMatrix,
                                        contentColor = ObsidianBg
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("apply_chat_artifact_button")
                                ) {
                                    Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Apply to 3D Studio")
                                }
                                OutlinedButton(
                                    onClick = { clipboard.setText(AnnotatedString(artifact.previewCode)) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Copy")
                                }
                            }
                        }
                    }
                }

                if (!message.notice.isNullOrBlank() && !message.isStreaming) {
                    Text(
                        text = message.notice,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadAppDialog(
    statusMessage: String?,
    onDismiss: () -> Unit,
    onQuickSaveToDownloads: () -> Unit,
    onSaveApkPicker: () -> Unit,
    onShareApk: () -> Unit,
    onSaveJson: () -> Unit
) {
    val context = LocalContext.current
    val (version, sizeBytes) = remember { AppExporter.getAppPackageInfoSummary(context) }
    val sizeMb = String.format("%.2f", sizeBytes / (1024.0 * 1024.0))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Download, contentDescription = null, tint = EmeraldMatrix)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download & Export APK")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "OmniVision 3D v$version • Paket APK ($sizeMb MB)",
                    style = MaterialTheme.typography.titleSmall,
                    color = ElectricCyan
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AmberPulse.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberPulse.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Info HP vs Emulator: Pratinjau ini berjalan di Emulator Cloud browser. Untuk download APK langsung ke HP Anda, buka menu Settings / Export APK di bilah atas AI Studio. Jika sudah terpasang di HP, tombol di bawah akan langsung menyimpan APK ke HP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberPulse,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Button(
                        onClick = onQuickSaveToDownloads,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldMatrix,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_save_downloads_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simpan ke Folder Downloads")
                    }
                }
                OutlinedButton(
                    onClick = onSaveApkPicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_save_apk_button")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih Lokasi Simpan APK")
                }
                OutlinedButton(
                    onClick = onShareApk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_share_apk_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bagikan File APK")
                }
                OutlinedButton(
                    onClick = onSaveJson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_save_json_button")
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Rig 3D (.json)")
                }
                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ElectricCyan.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
