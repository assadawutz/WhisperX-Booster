package com.example

import android.os.Bundle
import android.view.Choreographer
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AiStrategyRepository
import com.example.data.CloudSyncRepository
import com.example.data.Gt50AgentRepository
import com.example.model.GtAccentTheme
import com.example.model.GtShapeStyle
import com.example.system.SystemOverlayBridge
import com.example.system.configureAppCheck
import com.example.ui.CloudAndAiViewModel
import com.example.ui.GtBoosterViewModel
import com.example.ui.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutWithCredentialClear
import com.example.ui.screens.BoosterScreen
import com.example.ui.screens.MatchLabScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.TriggerStudioScreen
import com.example.ui.theme.LocalGtColors
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

const val ROUTE_BOOSTER = "booster"
const val ROUTE_TRIGGERS = "triggers"
const val ROUTE_PROFILES = "profiles"
const val ROUTE_LAB = "match_lab"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val APP_TABS = listOf(
    NavTab(
        route = ROUTE_BOOSTER,
        labelRes = R.string.nav_booster,
        selectedIcon = Icons.Filled.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
        testTag = "nav_tab_booster"
    ),
    NavTab(
        route = ROUTE_TRIGGERS,
        labelRes = R.string.nav_triggers,
        selectedIcon = Icons.Filled.Gamepad,
        unselectedIcon = Icons.Outlined.Gamepad,
        testTag = "nav_tab_triggers"
    ),
    NavTab(
        route = ROUTE_PROFILES,
        labelRes = R.string.nav_profiles,
        selectedIcon = Icons.Filled.SportsEsports,
        unselectedIcon = Icons.Outlined.SportsEsports,
        testTag = "nav_tab_profiles"
    ),
    NavTab(
        route = ROUTE_LAB,
        labelRes = R.string.nav_lab,
        selectedIcon = Icons.Filled.Verified,
        unselectedIcon = Icons.Outlined.Verified,
        testTag = "nav_tab_lab"
    )
)

class MainActivity : ComponentActivity() {

    private val viewModel: GtBoosterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val accentTheme = (state as? UiState.Ready)?.activeProfile?.booster?.accentTheme
                ?: GtAccentTheme.CYBER_NITRO
            val shapeStyle = (state as? UiState.Ready)?.activeProfile?.booster?.shapeStyle
                ?: GtShapeStyle.CYBER_ROUNDED

            MyApplicationTheme(accentTheme = accentTheme, shapeStyle = shapeStyle) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

                DisposableEffect(Unit) {
                    val auth = Firebase.auth
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUser = firebaseAuth.currentUser
                    }
                    auth.addAuthStateListener(listener)
                    onDispose { auth.removeAuthStateListener(listener) }
                }

                val activeUser = currentUser
                if (activeUser == null) {
                    AuthScreen(
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                    )
                } else {
                    val uid = activeUser.uid
                    key(uid) {
                        val cloudAiViewModel: CloudAndAiViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    CloudAndAiViewModel(
                                        cloudRepo = CloudSyncRepository(applicationContext),
                                        aiRepo = AiStrategyRepository(),
                                        agentRepo = Gt50AgentRepository(),
                                        currentUserId = uid
                                    )
                                }
                            }
                        )
                        val lifecycleOwner = LocalLifecycleOwner.current
                        var resumeEpoch by remember { mutableIntStateOf(0) }

                        DisposableEffect(lifecycleOwner) {
                            val observer = LifecycleEventObserver { _, event ->
                                if (event == Lifecycle.Event.ON_RESUME) {
                                    viewModel.refreshTelemetry()
                                    resumeEpoch++
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                        }

                        DisposableEffect(Unit) {
                            val choreographer = Choreographer.getInstance()
                            var frameCount = 0
                            var windowStartNs = 0L
                            val callback = object : Choreographer.FrameCallback {
                                override fun doFrame(frameTimeNanos: Long) {
                                    if (windowStartNs == 0L) {
                                        windowStartNs = frameTimeNanos
                                    }
                                    frameCount++
                                    val elapsedNs = frameTimeNanos - windowStartNs
                                    if (elapsedNs >= 1_000_000_000L) {
                                        val fps = ((frameCount * 1_000_000_000.0) / elapsedNs).toInt()
                                        viewModel.updateMeasuredFps(fps)
                                        frameCount = 0
                                        windowStartNs = frameTimeNanos
                                    }
                                    choreographer.postFrameCallback(this)
                                }
                            }
                            choreographer.postFrameCallback(callback)
                            onDispose { choreographer.removeFrameCallback(callback) }
                        }

                        val userLabel = activeUser.email?.takeIf { it.isNotBlank() }
                            ?: activeUser.displayName?.takeIf { it.isNotBlank() }
                            ?: "Commander (${uid.take(6)})"

                        Gt50BoosterApp(
                            state = state,
                            viewModel = viewModel,
                            cloudAiViewModel = cloudAiViewModel,
                            userLabel = userLabel,
                            resumeEpoch = resumeEpoch,
                            onSignOut = {
                                viewModel.stopFloatingOverlay()
                                signOutWithCredentialClear(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = { currentUser = null }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            if (viewModel.handleHardwareVolumeKey(isVolumeUp = true)) return true
        } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (viewModel.handleHardwareVolumeKey(isVolumeUp = false)) return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Gt50BoosterApp(
    state: UiState,
    viewModel: GtBoosterViewModel,
    cloudAiViewModel: CloudAndAiViewModel,
    userLabel: String,
    resumeEpoch: Int,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val gtColors = LocalGtColors.current

    val gyroState by viewModel.gyroState.collectAsStateWithLifecycle()
    val hudCalibrationState by cloudAiViewModel.hudCalibrationState.collectAsStateWithLifecycle()
    val counterStrategyState by cloudAiViewModel.counterStrategyState.collectAsStateWithLifecycle()
    val cloudProfilesState by cloudAiViewModel.cloudProfilesState.collectAsStateWithLifecycle()
    val matchSessionsState by cloudAiViewModel.matchSessionsState.collectAsStateWithLifecycle()
    val cloudActionMessage by cloudAiViewModel.cloudActionMessage.collectAsStateWithLifecycle()
    val agentMessages by cloudAiViewModel.agentMessages.collectAsStateWithLifecycle()
    val agentBusy by cloudAiViewModel.agentBusy.collectAsStateWithLifecycle()
    val agentError by cloudAiViewModel.agentError.collectAsStateWithLifecycle()

    val overlayRunning by SystemOverlayBridge.overlayRunning.collectAsStateWithLifecycle()
    val accessibilityConnected by SystemOverlayBridge.accessibilityConnected.collectAsStateWithLifecycle()
    val externalDispatchEnabled by SystemOverlayBridge.externalTriggerDispatchEnabled.collectAsStateWithLifecycle()
    val sessionStartMs = remember { mutableLongStateOf(System.currentTimeMillis()) }

    val canDrawOverlays = remember(resumeEpoch, overlayRunning) {
        SystemOverlayBridge.canDrawOverlays(context)
    }
    val accessibilityEnabled = remember(resumeEpoch, accessibilityConnected) {
        SystemOverlayBridge.isAccessibilityServiceEnabled(context)
    }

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
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "GT 50 PRO",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val ignTag = if (state is UiState.Ready) {
                                state.activeProfile.booster.commanderIgn.uppercase()
                            } else {
                                "ROV EDITION"
                            }
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = gtColors.rightTriggerContainer
                            ) {
                                Text(
                                    text = ignTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = gtColors.rightTriggerAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        if (state is UiState.Ready) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Text(
                                    text = "${state.telemetry.liveFps}/${state.activeProfile.booster.performanceMode.fpsCap} FPS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gtColors.telemetrySuccess,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        APP_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        APP_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state) {
                        UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        is UiState.Ready -> {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_BOOSTER
                            ) {
                                composable(ROUTE_BOOSTER) {
                                    BoosterScreen(
                                        state = state,
                                        onSelectPerformanceMode = viewModel::selectPerformanceMode,
                                        onToggleFrameStabilization = viewModel::toggleFrameStabilization,
                                        onToggleThermalManagement = viewModel::toggleThermalManagement,
                                        onSetThermalCeiling = viewModel::setThermalCeiling,
                                        onToggleBackgroundSuspension = viewModel::toggleBackgroundSuspension,
                                        onToggleAutoClearRam = viewModel::toggleAutoClearRam,
                                        onSelectSuspensionLevel = viewModel::selectSuspensionLevel,
                                        onToggleNetworkPriority = viewModel::toggleNetworkPriority,
                                        onSelectNetworkMode = viewModel::selectNetworkMode,
                                        onSelectServerRegion = viewModel::selectServerRegion,
                                        onToggleDnsOptimizer = viewModel::toggleDnsOptimizer,
                                        onToggleDnd = viewModel::toggleDnd,
                                        onSelectDndLevel = viewModel::selectDndLevel,
                                        onOpenDndSettings = viewModel::openDndSettings,
                                        onToggleBypassCharging = viewModel::toggleBypassCharging,
                                        onToggleMistouchGuard = viewModel::toggleMistouchGuard,
                                        onToggleSpatialAudio = viewModel::toggleSpatialAudio,
                                        onToggleVolumeKeyTest = viewModel::toggleVolumeKeyTest,
                                        onToggleBrightnessLock = viewModel::toggleBrightnessLock,
                                        onToggleLiquidCooling = viewModel::toggleLiquidCooling,
                                        onToggleEyeCareGaming = viewModel::toggleEyeCareGaming,
                                        onToggleImageStabilization = viewModel::toggleImageStabilization,
                                        onToggleGraphicOptimization = viewModel::toggleGraphicOptimization,
                                        onRestoreDefaults = viewModel::restoreDefaultBoosterSettings,
                                        onSelectVoicePreset = viewModel::selectVoicePreset,
                                        onRunBoostSweep = viewModel::runEsportsBoostSweep,
                                        onRefreshTelemetry = viewModel::refreshTelemetry,
                                        onSelectStrategy = viewModel::activateProfile,
                                        onCreateQuickStrategy = { name ->
                                            viewModel.createNewProfile(
                                                name = name,
                                                heroName = "Custom Hero",
                                                role = com.example.model.RovHeroRole.MAGE
                                            )
                                        },
                                        onToggleSwipeToSwitch = viewModel::toggleSwipeToSwitchStrategy,
                                        onCycleStrategy = viewModel::cycleNextStrategy,
                                        onClearStatusMessage = viewModel::clearStatusMessage,
                                        onOpenTriggerStudio = { navigateTo(ROUTE_TRIGGERS) },
                                        agentMessages = agentMessages,
                                        agentBusy = agentBusy,
                                        agentError = agentError,
                                        onSendAgentPrompt = { prompt ->
                                            cloudAiViewModel.sendAgentCommand(prompt) { name, args ->
                                                viewModel.executeAgentSkill(name, args)
                                            }
                                        },
                                        onClearAgentChat = cloudAiViewModel::clearAgentChat
                                    )
                                }
                                composable(ROUTE_TRIGGERS) {
                                    TriggerStudioScreen(
                                        state = state,
                                        gyroState = gyroState,
                                        hudCalibrationState = hudCalibrationState,
                                        onSelectSide = viewModel::selectTriggerSide,
                                        onToggleEnabled = viewModel::toggleTriggerEnabled,
                                        onSnapToButton = viewModel::snapTriggerToButton,
                                        onUpdateCoordinates = viewModel::updateTriggerCoordinates,
                                        onUpdateZoneRadius = viewModel::updateTriggerZoneRadius,
                                        onUpdateActionMode = viewModel::updateTriggerActionMode,
                                        onUpdateSensitivity = viewModel::updateTriggerSensitivity,
                                        onUpdateResponseTime = viewModel::updateTriggerResponseTime,
                                        onUpdateRapidCps = viewModel::updateTriggerRapidCps,
                                        onUpdateHaptic = viewModel::updateTriggerHaptic,
                                        onUpdateHapticWaveform = viewModel::updateTriggerHapticWaveform,
                                        onUpdateCurve = viewModel::updateTriggerCurve,
                                        onUpdateDeadzone = viewModel::updateTriggerDeadzone,
                                        onSelectComboFollowUp = viewModel::updateComboFollowUp,
                                        onUpdateComboDelay = viewModel::updateComboDelay,
                                        onUpdateGyroAssist = viewModel::updateGyroAimAssist,
                                        onApplyQuickBuySwap = viewModel::applyQuickBuySwapPreset,
                                        onUpdateOverlayOpacity = viewModel::updateOverlayOpacity,
                                        onToggleOverlayGridSnap = viewModel::toggleOverlayGridSnap,
                                        onUpdateHeavyCoordinates = viewModel::updateHeavyCoordinates,
                                        onSnapHeavyToButton = viewModel::snapHeavyTriggerToButton,
                                        onUpdatePressType = viewModel::updateTriggerPressType,
                                        onUpdateMappingOperation = viewModel::updateMappingOperation,
                                        onUpdateRecoilAssist = viewModel::updateRecoilAssistStrength,
                                        onToggleFloatingAdjustment = viewModel::toggleFloatingAdjustment,
                                        onUpdateMacroSteps = viewModel::updateMacroSteps,
                                        onUpdateSlideOffset = viewModel::updateSlideOffset,
                                        onStartGyro = viewModel::startGyroTracking,
                                        onStopGyro = viewModel::stopGyroTracking,
                                        onRecenterGyro = viewModel::recenterGyro,
                                        onCalibrateHudBitmap = cloudAiViewModel::calibrateHudScreenshot,
                                        onApplyHudCalibration = viewModel::applyHudCalibration,
                                        onCycleStrategy = viewModel::cycleNextStrategy,
                                        onTestFireStage = viewModel::testFireTrigger,
                                        onTestFire = { side -> viewModel.testFireTrigger(side, false) }
                                    )
                                }
                                composable(ROUTE_PROFILES) {
                                    ProfilesScreen(
                                        state = state,
                                        cloudProfilesState = cloudProfilesState,
                                        cloudActionMessage = cloudActionMessage,
                                        counterStrategyState = counterStrategyState,
                                        onActivateProfile = viewModel::activateProfile,
                                        onCreateProfile = viewModel::createNewProfile,
                                        onDuplicateProfile = viewModel::duplicateProfile,
                                        onExportProfile = viewModel::exportProfileToClipboard,
                                        onExportJsonText = viewModel::exportProfileJsonText,
                                        onImportProfile = viewModel::importProfileFromCode,
                                        onDeleteProfile = viewModel::deleteProfile,
                                        onSyncActiveToCloud = { profile ->
                                            cloudAiViewModel.syncProfile(
                                                profile = profile,
                                                payloadJson = viewModel.exportProfileJsonText(profile)
                                            )
                                        },
                                        onDeleteCloudProfile = cloudAiViewModel::deleteCloudProfile,
                                        onClearCloudMessage = cloudAiViewModel::clearCloudMessage,
                                        onGenerateCounterStrategy = cloudAiViewModel::generateCounterStrategy,
                                        onApplyCounterStrategy = viewModel::applyCounterStrategy,
                                        onOpenTriggerStudio = { navigateTo(ROUTE_TRIGGERS) }
                                    )
                                }
                                composable(ROUTE_LAB) {
                                    MatchLabScreen(
                                        state = state,
                                        userLabel = userLabel,
                                        matchSessionsState = matchSessionsState,
                                        overlayRunning = overlayRunning,
                                        accessibilityEnabled = accessibilityEnabled,
                                        canDrawOverlays = canDrawOverlays,
                                        externalDispatchEnabled = externalDispatchEnabled,
                                        onSelectAccentTheme = viewModel::selectAccentTheme,
                                        onSelectShapeStyle = viewModel::selectShapeStyle,
                                        onUpdateOverlayOpacity = viewModel::updateOverlayOpacity,
                                        onToggleOverlayGridSnap = viewModel::toggleOverlayGridSnap,
                                        onToggleSwipeToSwitch = viewModel::toggleSwipeToSwitchStrategy,
                                        onSelectVoicePreset = viewModel::selectVoicePreset,
                                        onUpdateCommanderIgn = viewModel::updateCommanderIgn,
                                        onToggleThaiMode = viewModel::toggleThaiMode,
                                        onBuildLoadoutsBundleJson = viewModel::exportAllLoadoutsJson,
                                        onRefreshTelemetry = viewModel::refreshTelemetry,
                                        onRunBoostSweep = { viewModel.runEsportsBoostSweep(false) },
                                        onFireTrigger = { side -> viewModel.testFireTrigger(side, false) },
                                        onRecordMatchSession = {
                                            val durationSec = ((System.currentTimeMillis() - sessionStartMs.longValue) / 1000L)
                                                .toInt()
                                                .coerceAtLeast(10)
                                            sessionStartMs.longValue = System.currentTimeMillis()
                                            cloudAiViewModel.recordMatchSession(
                                                profileName = state.activeProfile.name,
                                                heroName = state.activeProfile.heroName,
                                                avgFps = state.telemetry.liveFps,
                                                peakCpuTempC = state.telemetry.cpuTempC.toDouble(),
                                                peakGpuTempC = state.telemetry.gpuTempC.toDouble(),
                                                avgPingMs = state.telemetry.measuredPingMs,
                                                triggerPressCount = state.telemetry.sessionTriggerPresses,
                                                durationSec = durationSec,
                                                readinessScore = state.telemetry.readinessScore
                                            )
                                        },
                                        onStartOverlay = { viewModel.startFloatingOverlay() },
                                        onStopOverlay = viewModel::stopFloatingOverlay,
                                        onOpenOverlaySettings = { SystemOverlayBridge.openOverlayPermissionSettings(context) },
                                        onOpenAccessibilitySettings = { SystemOverlayBridge.openAccessibilitySettings(context) },
                                        onToggleExternalDispatch = viewModel::setExternalTriggerDispatch,
                                        onSignOut = onSignOut
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
