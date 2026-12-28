package com.rafi.pblocker

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.rafi.pblocker.ui.components.FloatingPillNavBar
import com.rafi.pblocker.ui.components.TactileNavItem
import com.rafi.pblocker.ui.components.TactileTopBar
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.navigation.AppTab
import com.rafi.pblocker.ui.screens.DashboardScreen
import com.rafi.pblocker.ui.screens.LogsScreen
import com.rafi.pblocker.ui.screens.OnboardingScreen
import com.rafi.pblocker.ui.screens.RulesScreen
import com.rafi.pblocker.ui.screens.SettingsSheet
import com.rafi.pblocker.ui.screens.SetupWizardScreen
import com.rafi.pblocker.ui.state.MainViewModel
import com.rafi.pblocker.ui.theme.PblockerTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MainViewModel

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onVpnPermissionResult(result.resultCode == RESULT_OK)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = PBlockerApp.instance.container
        viewModel = MainViewModel(container)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
            var showSettingsSheet by remember { mutableStateOf(false) }
            val snackbarHostState = remember { SnackbarHostState() }

            // Intercept Android Back / Edge-Swipe Gesture on non-Dashboard tabs
            BackHandler(enabled = showSettingsSheet || currentTab != AppTab.DASHBOARD) {
                if (showSettingsSheet) {
                    showSettingsSheet = false
                } else {
                    currentTab = AppTab.DASHBOARD
                }
            }

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !uiState.darkTheme
                controller.isAppearanceLightNavigationBars = !uiState.darkTheme
            }

            LaunchedEffect(uiState.userMessage) {
                val msg = uiState.userMessage
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.consumeMessage()
                }
            }

            PblockerTheme(darkTheme = uiState.darkTheme) {
                val p = LocalTactilePalette.current
                val status = uiState.status

                val navItems = remember(uiState.activeLayerCount) {
                    AppTab.entries.map { tab ->
                        TactileNavItem(
                            id = tab,
                            label = tab.label,
                            icon = tab.icon,
                            showOrangeDot = (tab == AppTab.SETUP && uiState.activeLayerCount < 4)
                        )
                    }
                }

                if (!uiState.onboardingCompleted) {
                    Box(modifier = Modifier.fillMaxSize().background(p.canvas)) {
                        OnboardingScreen(
                            uiState = uiState,
                            onStartVpn = { launchVpnShield() },
                            onEnableDeviceAdmin = {
                                runCatching {
                                    startActivity(container.devicePolicyController.createEnableAdminIntent())
                                }
                            },
                            onOpenAccessibilitySettings = {
                                openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            },
                            onOpenBatterySettings = { openBatteryUnrestrictedSettings() },
                            onSelectDelayHours = { viewModel.setUnlockDelayHours(it) },
                            onFinish = { viewModel.completeOnboarding() }
                        )
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 24.dp, start = 16.dp, end = 16.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                shape = RoundedCornerShape(16.dp),
                                containerColor = p.charcoal,
                                contentColor = p.onCharcoal
                            )
                        }
                    }
                } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(p.canvas)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        TactileTopBar(
                            tamperCount = status.tamperCount,
                            activeLayers = uiState.activeLayerCount,
                            vpnRunning = status.vpnRunning,
                            onTamperTap = { currentTab = AppTab.LOGS },
                            onLayersTap = { currentTab = AppTab.SETUP },
                            onProfileTap = { showSettingsSheet = true }
                        )

                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                (slideInHorizontally(tween(170)) { it / 6 * dir } + fadeIn(tween(150)))
                                    .togetherWith(slideOutHorizontally(tween(170)) { -it / 6 * dir } + fadeOut(tween(130)))
                            },
                            label = "tabTransition",
                            modifier = Modifier.weight(1f)
                        ) { tab ->
                            when (tab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    uiState = uiState,
                                    onStartVpn = { launchVpnShield() },
                                    onStopVpn = { viewModel.stopVpnIfAllowed() },
                                    onSelectMode = { viewModel.setMode(it) },
                                    onSelectDelayHours = { viewModel.setUnlockDelayHours(it) },
                                    onCancelUnlock = { viewModel.cancelPendingUnlock() },
                                    onCompleteUnlock = { viewModel.completeUnlockIfReady() },
                                    onOpenSetup = { currentTab = AppTab.SETUP },
                                    onOpenLogs = { currentTab = AppTab.LOGS }
                                )

                                AppTab.SETUP -> SetupWizardScreen(
                                    uiState = uiState,
                                    onStartVpn = { launchVpnShield() },
                                    onOpenVpnSettings = { openSystemSettings(Settings.ACTION_VPN_SETTINGS) },
                                    onEnableDeviceAdmin = {
                                        runCatching {
                                            startActivity(container.devicePolicyController.createEnableAdminIntent())
                                        }
                                    },
                                    onOpenAccessibilitySettings = {
                                        openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    },
                                    onOpenBatterySettings = { openBatteryUnrestrictedSettings() },
                                    onRequestNotifications = { requestNotificationsIfNeeded() }
                                )

                                AppTab.RULES -> RulesScreen(
                                    uiState = uiState,
                                    onToggleSafeSearch = { viewModel.setSafeSearchEnabled(it) },
                                    onToggleDohDot = { viewModel.setBlockDohDot(it) },
                                    onToggleSocialStrict = { viewModel.setBlockSocialNsfwStrict(it) },
                                    onToggleShortsReels = { viewModel.setBlockShortsReels(it) },
                                    onUpdateBlocklist = { viewModel.updateBlocklist() },
                                    onAddBlockedDomain = { viewModel.addBlockedDomain(it) },
                                    onRemoveBlockedDomain = { viewModel.removeBlockedDomain(it) },
                                    onAddAllowedDomain = { viewModel.addAllowedDomain(it) },
                                    onRemoveAllowedDomain = { viewModel.removeAllowedDomain(it) },
                                    onAddBlockedPackage = { viewModel.addExtraBlockedPackage(it) },
                                    onRemoveBlockedPackage = { viewModel.removeExtraBlockedPackage(it) }
                                )

                                AppTab.LOGS -> LogsScreen(
                                    uiState = uiState,
                                    onClearLogs = { viewModel.clearLogs() }
                                )
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(16.dp),
                            containerColor = p.charcoal,
                            contentColor = p.onCharcoal
                        )
                    }

                    FloatingPillNavBar(
                        items = navItems,
                        selectedId = currentTab,
                        onSelect = { currentTab = it },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    if (showSettingsSheet) {
                        SettingsSheet(
                            uiState = uiState,
                            darkTheme = uiState.darkTheme,
                            onToggleTheme = { viewModel.toggleTheme() },
                            onSelectMode = { viewModel.setMode(it) },
                            onUpdateBlocklist = { viewModel.updateBlocklist() },
                            onSyncNtp = { viewModel.syncNtpTime() },
                            onSaveTelegram = { token, chatId ->
                                viewModel.saveTelegramConfig(token, chatId)
                            },
                            onTestTelegram = { viewModel.sendTestTelegramAlert() },
                            onReplayOnboarding = { viewModel.reopenOnboarding() },
                            onDismiss = { showSettingsSheet = false }
                        )
                    }
                }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized) {
            viewModel.setForegroundActive(true)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) {
            viewModel.refreshSystemState()
        }
    }

    override fun onStop() {
        if (::viewModel.isInitialized) {
            viewModel.setForegroundActive(false)
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (::viewModel.isInitialized) {
            viewModel.dispose()
        }
        super.onDestroy()
    }

    private fun launchVpnShield() {
        requestNotificationsIfNeeded()
        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            viewModel.onVpnPermissionResult(true)
        }
    }

    private fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openSystemSettings(action: String) {
        runCatching {
            startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    private fun openBatteryUnrestrictedSettings() {
        val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching {
            startActivity(directIntent)
        }.onFailure {
            openSystemSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }
    }
}
