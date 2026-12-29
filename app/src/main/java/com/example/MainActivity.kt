package com.example

import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.InstanceProfileEntity
import com.example.data.local.LaunchPairEntity
import com.example.ui.components.InstanceEditorSheet
import com.example.ui.components.PairEditorSheet
import com.example.ui.screens.DeckScreen
import com.example.ui.screens.LogAndSettingsScreen
import com.example.ui.screens.PairsScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.theme.TwinDeckTheme
import com.example.viewmodel.TwinDeckViewModel

private enum class TwinDeckTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    DECK(R.string.nav_deck, Icons.Rounded.Layers, Icons.Outlined.Layers, "nav_deck"),
    PAIRS(R.string.nav_pairs, Icons.Rounded.Splitscreen, Icons.Outlined.Splitscreen, "nav_pairs"),
    PROFILES(R.string.nav_profiles, Icons.Rounded.Devices, Icons.Outlined.Devices, "nav_profiles"),
    LOG(R.string.nav_log, Icons.Rounded.History, Icons.Outlined.History, "nav_log"),
}

class MainActivity : ComponentActivity() {

    private var multiWindowActive by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        multiWindowActive = isInMultiWindowMode

        setContent {
            val vm: TwinDeckViewModel = viewModel()
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val afkTimer by vm.afkTimer.collectAsStateWithLifecycle()

            LaunchedEffect(afkTimer.keepScreenOn) {
                if (afkTimer.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            TwinDeckTheme(themeMode = themeMode) {
                TwinDeckApp(
                    viewModel = vm,
                    isInMultiWindowMode = multiWindowActive,
                )
            }
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        multiWindowActive = isInMultiWindowMode
    }
}

@Composable
private fun TwinDeckApp(
    viewModel: TwinDeckViewModel,
    isInMultiWindowMode: Boolean,
) {
    val instances by viewModel.instances.collectAsStateWithLifecycle()
    val pairs by viewModel.pairs.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val deviceScan by viewModel.deviceScan.collectAsStateWithLifecycle()
    val memory by viewModel.memory.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val defaultPairDelay by viewModel.defaultPairDelay.collectAsStateWithLifecycle()
    val afkTimer by viewModel.afkTimer.collectAsStateWithLifecycle()
    val pairProgress by viewModel.pairLaunchProgress.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(TwinDeckTab.DECK) }
    var editingInstance by remember { mutableStateOf<InstanceProfileEntity?>(null) }
    var showInstanceEditor by remember { mutableStateOf(false) }
    var editingPair by remember { mutableStateOf<LaunchPairEntity?>(null) }
    var showPairEditor by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Automatically refresh device profile scan whenever user returns to TwinDeck
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDeviceScan()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back button returns to Deck tab from secondary tabs
    BackHandler(enabled = currentTab != TwinDeckTab.DECK) {
        currentTab = TwinDeckTab.DECK
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        TwinDeckTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                when (currentTab) {
                    TwinDeckTab.DECK -> {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editingInstance = null
                                showInstanceEditor = true
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_add_instance),
                                )
                            },
                            text = { Text("New Slot") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_new_instance"),
                        )
                    }

                    TwinDeckTab.PAIRS -> {
                        if (instances.size >= 2) {
                            ExtendedFloatingActionButton(
                                onClick = {
                                    editingPair = null
                                    showPairEditor = true
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.cd_add_pair),
                                    )
                                },
                                text = { Text("New Pair") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_new_pair"),
                            )
                        }
                    }

                    else -> Unit
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        TwinDeckTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val contentModifier = Modifier.widthIn(max = 720.dp)
                    when (currentTab) {
                        TwinDeckTab.DECK -> DeckScreen(
                            instances = instances,
                            deviceScan = deviceScan,
                            memory = memory,
                            isInMultiWindowMode = isInMultiWindowMode,
                            onCreateInstance = {
                                editingInstance = null
                                showInstanceEditor = true
                            },
                            onCreateStarterProfiles = viewModel::createStarterProfiles,
                            onEditInstance = {
                                editingInstance = it
                                showInstanceEditor = true
                            },
                            onDuplicateInstance = viewModel::duplicateInstance,
                            onTogglePin = viewModel::togglePin,
                            onDeleteInstance = viewModel::deleteInstance,
                            onLaunchInstance = viewModel::launchInstance,
                            onOpenCompanionWeb = viewModel::openCompanionWeb,
                            onOpenPlayStore = viewModel::openPlayStore,
                            onRefreshScan = viewModel::refreshDeviceScan,
                            modifier = contentModifier,
                        )

                        TwinDeckTab.PAIRS -> PairsScreen(
                            instances = instances,
                            pairs = pairs,
                            afkTimer = afkTimer,
                            pairProgress = pairProgress,
                            onCreatePair = {
                                editingPair = null
                                showPairEditor = true
                            },
                            onEditPair = {
                                editingPair = it
                                showPairEditor = true
                            },
                            onDeletePair = viewModel::deletePair,
                            onLaunchPair = viewModel::launchPair,
                            onCancelPairLaunch = viewModel::cancelPairLaunch,
                            onSetAfkDuration = viewModel::setAfkDuration,
                            onToggleAfkTimer = viewModel::toggleAfkTimer,
                            onResetAfkTimer = viewModel::resetAfkTimer,
                            onSetKeepScreenOn = viewModel::setKeepScreenOn,
                            modifier = contentModifier,
                        )

                        TwinDeckTab.PROFILES -> ProfilesScreen(
                            deviceScan = deviceScan,
                            isInMultiWindowMode = isInMultiWindowMode,
                            onRefreshScan = viewModel::refreshDeviceScan,
                            onOpenSettings = viewModel::openSystemSettings,
                            onOpenPlayStore = viewModel::openPlayStore,
                            onOpenCompanionWeb = viewModel::openCompanionWeb,
                            modifier = contentModifier,
                        )

                        TwinDeckTab.LOG -> LogAndSettingsScreen(
                            logs = logs,
                            themeMode = themeMode,
                            defaultPairDelay = defaultPairDelay,
                            keepScreenOn = afkTimer.keepScreenOn,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetDefaultPairDelay = viewModel::setDefaultPairDelay,
                            onSetKeepScreenOn = viewModel::setKeepScreenOn,
                            onClearLogs = viewModel::clearLogs,
                            onClearAllData = viewModel::clearAllData,
                            modifier = contentModifier,
                        )
                    }
                }
            }
        }

        if (showInstanceEditor) {
            InstanceEditorSheet(
                existing = editingInstance,
                detectedProfiles = deviceScan.profiles,
                onDismiss = { showInstanceEditor = false },
                onSave = viewModel::saveInstance,
            )
        }

        if (showPairEditor && instances.size >= 2) {
            PairEditorSheet(
                existing = editingPair,
                instances = instances,
                defaultDelaySeconds = defaultPairDelay,
                onDismiss = { showPairEditor = false },
                onSave = viewModel::savePair,
            )
        }
    }
}
