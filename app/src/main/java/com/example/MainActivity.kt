package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.OmniStudioViewModel
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.Studio3DScreen
import com.example.ui.screens.VisionScreen
import com.example.ui.theme.OmniVisionTheme

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private const val ROUTE_VISION = "vision"
private const val ROUTE_STUDIO_3D = "studio_3d"
private const val ROUTE_AI_CHAT = "ai_chat"
private const val ROUTE_ALERTS = "alerts"
private const val ROUTE_LOGS = "logs"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OmniVisionTheme {
                OmniVisionApp()
            }
        }
    }
}

@Composable
fun OmniVisionApp(
    viewModel: OmniStudioViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_VISION

    val visionState by viewModel.visionState.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val aiChoreo by viewModel.aiChoreography.collectAsStateWithLifecycle()
    val isGeneratingChoreo by viewModel.isGeneratingChoreo.collectAsStateWithLifecycle()
    val alertSettings by viewModel.alertSettings.collectAsStateWithLifecycle()
    val alertRules by viewModel.alertRules.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val logs by viewModel.detectionLogs.collectAsStateWithLifecycle()
    val knowledge by viewModel.knowledgeEntries.collectAsStateWithLifecycle()

    val destinations = listOf(
        NavDestinationItem(
            route = ROUTE_VISION,
            labelRes = R.string.nav_vision,
            selectedIcon = Icons.Filled.CameraAlt,
            unselectedIcon = Icons.Outlined.CameraAlt,
            testTag = "nav_tab_vision"
        ),
        NavDestinationItem(
            route = ROUTE_STUDIO_3D,
            labelRes = R.string.nav_studio,
            selectedIcon = Icons.Filled.ViewInAr,
            unselectedIcon = Icons.Outlined.ViewInAr,
            testTag = "nav_tab_studio"
        ),
        NavDestinationItem(
            route = ROUTE_AI_CHAT,
            labelRes = R.string.nav_chat,
            selectedIcon = Icons.Filled.AutoAwesome,
            unselectedIcon = Icons.Outlined.AutoAwesome,
            testTag = "nav_tab_chat"
        ),
        NavDestinationItem(
            route = ROUTE_ALERTS,
            labelRes = R.string.nav_alerts,
            selectedIcon = Icons.Filled.RecordVoiceOver,
            unselectedIcon = Icons.Outlined.RecordVoiceOver,
            testTag = "nav_tab_alerts"
        ),
        NavDestinationItem(
            route = ROUTE_LOGS,
            labelRes = R.string.nav_logs,
            selectedIcon = Icons.Filled.Storage,
            unselectedIcon = Icons.Outlined.Storage,
            testTag = "nav_tab_logs"
        )
    )

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_VISION,
                    modifier = Modifier.weight(1f),
                    enterTransition = {
                        fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing)) { it / 16 }
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(180)) +
                            slideOutHorizontally(animationSpec = tween(180)) { -it / 16 }
                    }
                ) {
                    composable(ROUTE_VISION) {
                        VisionScreen(
                            state = visionState,
                            visionHelper = viewModel.visionHelper,
                            onCameraDetections = viewModel::onLiveCameraDetections,
                            onPickImageUri = viewModel::analyzePickedImage,
                            onClearPickedImage = viewModel::clearPickedImage,
                            onToggleLiveScanning = viewModel::toggleLiveScanning,
                            onToggleCameraFacing = viewModel::toggleCameraFacing,
                            onToggleTorch = viewModel::toggleTorch,
                            onZoomChange = viewModel::setZoomRatio,
                            onConfidenceFilterChange = viewModel::setConfidenceFilter,
                            onDetectAnyToggle = viewModel::setDetectAnyObject,
                            onAddWatchKeyword = viewModel::addWatchlistKeyword,
                            onRemoveWatchKeyword = viewModel::removeWatchlistKeyword,
                            onRequestAiInsight = viewModel::requestAiSceneInsight,
                            onSpawnTo3D = { label ->
                                viewModel.spawn3DFromDetectedObject(label)
                                navigateTo(ROUTE_STUDIO_3D)
                            }
                        )
                    }
                    composable(ROUTE_STUDIO_3D) {
                        Studio3DScreen(
                            state = studioState,
                            aiChoreography = aiChoreo,
                            isGeneratingChoreo = isGeneratingChoreo,
                            onSelectGeometry = viewModel::setGeometry,
                            onSelectMode = viewModel::setAnimationMode,
                            onTogglePlayback = viewModel::togglePlayback,
                            onSpeedChange = viewModel::setPlaybackSpeed,
                            onSmoothnessChange = viewModel::setMotionSmoothness,
                            onToggleWireframe = viewModel::toggleWireframe,
                            onToggleGrid = viewModel::toggleGrid,
                            onToggleAutoOrbit = viewModel::toggleAutoOrbit,
                            onAddParameter = viewModel::addUnlimitedParameter,
                            onUpdateParameter = viewModel::updateParameter,
                            onDuplicateParameter = viewModel::duplicateParameter,
                            onToggleParameter = viewModel::toggleParameterEnabled,
                            onRemoveParameter = viewModel::removeParameter,
                            onGenerateAiChoreography = viewModel::generateAiChoreography,
                            onSavePreset = viewModel::saveCurrentPreset,
                            onExportJson = viewModel::exportParametersJson
                        )
                    }
                    composable(ROUTE_AI_CHAT) {
                        AiChatScreen(
                            state = chatState,
                            knowledgeCount = knowledge.size,
                            onSelectPersona = viewModel::setChatPersona,
                            onToggleThinking = viewModel::toggleExtendedThinking,
                            onNewChat = viewModel::startNewChat,
                            onAttachPhoto = viewModel::attachChatPhoto,
                            onClearAttachment = viewModel::clearChatAttachment,
                            onSendMessage = viewModel::sendChatMessage,
                            onApplyArtifact = { artifact ->
                                viewModel.applyChatArtifactToStudio(artifact)
                                navigateTo(ROUTE_STUDIO_3D)
                            },
                            onExportJsonRig = viewModel::exportParametersJson
                        )
                    }
                    composable(ROUTE_ALERTS) {
                        AlertsScreen(
                            settings = alertSettings,
                            rules = alertRules,
                            onUpdateSettings = viewModel::updateAlertSettings,
                            onTestAudio = viewModel::testAudioAlert,
                            onSpeakPhrase = viewModel::speakCustomPhrase,
                            onAddRule = viewModel::addAlertRule,
                            onToggleRule = viewModel::toggleAlertRule,
                            onDeleteRule = viewModel::deleteAlertRule
                        )
                    }
                    composable(ROUTE_LOGS) {
                        LogsScreen(
                            logs = logs,
                            presets = presets,
                            knowledgeEntries = knowledge,
                            chatMessageCount = chatState.messages.size,
                            activeRuleCount = alertRules.count { it.enabled },
                            onAddKnowledge = viewModel::addKnowledgeEntry,
                            onDeleteKnowledge = viewModel::deleteKnowledgeEntry,
                            onLoadPreset = { preset ->
                                viewModel.loadPreset(preset)
                                navigateTo(ROUTE_STUDIO_3D)
                            },
                            onDeletePreset = viewModel::deletePreset,
                            onClearLogs = viewModel::clearLogs,
                            onDeleteLog = viewModel::deleteLog,
                            onSpawnTo3D = { label ->
                                viewModel.spawn3DFromDetectedObject(label)
                                navigateTo(ROUTE_STUDIO_3D)
                            }
                        )
                    }
                }
            }
        }
    }
}
