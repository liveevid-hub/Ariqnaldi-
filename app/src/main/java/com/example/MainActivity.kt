package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppTab
import com.example.ui.components.CompactMetricPill
import com.example.ui.screens.ClipPlayerDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ProcessingScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.AutoClipViewModel
import com.example.ui.theme.AutoClipStudioTheme
import com.example.ui.theme.CoralAmber

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AutoClipStudioTheme {
                AutoClipStudioApp()
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navDestinations = listOf(
    NavDestination(AppTab.DASHBOARD, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavDestination(AppTab.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings),
    NavDestination(AppTab.PROCESS, Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    NavDestination(AppTab.RESULTS, Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoClipStudioApp(
    viewModel: AutoClipViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.historySummaries.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusBannerMessage) {
        val message = uiState.statusBannerMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.dismissBanner()
        }
    }

    // Handle Android Back button on secondary tabs
    BackHandler(enabled = uiState.activeTab != AppTab.DASHBOARD) {
        viewModel.selectTab(AppTab.DASHBOARD)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCut,
                                    contentDescription = "AutoClip Studio",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = "AutoClip Studio",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    },
                    actions = {
                        CompactMetricPill(
                            text = if (uiState.isCloudAiEnabled) "AI CLOUD" else "LOKAL",
                            color = if (uiState.isCloudAiEnabled) MaterialTheme.colorScheme.primary else CoralAmber,
                            containerColor = if (uiState.isCloudAiEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                CoralAmber.copy(alpha = 0.14f)
                            },
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            val showProcessDot = dest.tab == AppTab.PROCESS && uiState.pipelineState.isRunning
                            val resultsCount = if (dest.tab == AppTab.RESULTS) uiState.currentResults.size else 0

                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            when {
                                                showProcessDot -> Badge(containerColor = CoralAmber)
                                                resultsCount > 0 -> Badge(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                                ) {
                                                    Text("$resultsCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.tab.label,
                                        )
                                    }
                                },
                                label = { Text(dest.tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        navDestinations.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.tab.label,
                                    )
                                },
                                label = { Text(dest.tab.label) },
                            )
                        }
                    }
                }

                Crossfade(
                    targetState = uiState.activeTab,
                    label = "tab_crossfade",
                    modifier = Modifier.weight(1f),
                ) { tab ->
                    when (tab) {
                        AppTab.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            history = history,
                            onUrlChange = viewModel::onUrlChange,
                            onAnalyzeUrl = viewModel::analyzeUrl,
                            onPickLocalVideo = viewModel::analyzeLocalVideo,
                            onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                            onStartClipping = { viewModel.startClipping() },
                            onOpenHistory = viewModel::openHistoryProject,
                            onEditHistory = viewModel::editProjectAgain,
                            onDeleteHistory = viewModel::deleteHistoryProject,
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onUpdateConfig = viewModel::updateConfig,
                            onResetConfig = viewModel::resetConfigToDefault,
                            onShowJsonPreview = viewModel::showJsonConfigPreview,
                            onDismissJsonPreview = viewModel::dismissJsonConfigPreview,
                            onShareJsonConfig = viewModel::shareJsonConfig,
                            onStartClipping = { viewModel.startClipping() },
                            onGoDashboard = { viewModel.selectTab(AppTab.DASHBOARD) },
                        )

                        AppTab.PROCESS -> ProcessingScreen(
                            uiState = uiState,
                            onTogglePause = viewModel::togglePausePipeline,
                            onCancel = viewModel::cancelPipeline,
                            onResumeFromStage = { stage -> viewModel.startClipping(stage) },
                            onClearLogs = viewModel::clearLogs,
                            onGoDashboard = { viewModel.selectTab(AppTab.DASHBOARD) },
                        )

                        AppTab.RESULTS -> ResultsScreen(
                            uiState = uiState,
                            onPlayClip = viewModel::openClipPlayer,
                            onShareClip = viewModel::shareSingleClip,
                            onShareSrt = viewModel::shareClipSrt,
                            onExportZip = viewModel::exportAllAsZip,
                            onEditAgain = { viewModel.editProjectAgain(null) },
                            onGoDashboard = { viewModel.selectTab(AppTab.DASHBOARD) },
                        )
                    }
                }
            }
        }
    }

    uiState.selectedPlayerClip?.let { clip ->
        ClipPlayerDialog(
            clip = clip,
            config = uiState.config,
            onDismiss = viewModel::closeClipPlayer,
            onShareClip = { viewModel.shareSingleClip(clip) },
            onShareSrt = { viewModel.shareClipSrt(clip) },
        )
    }
}
