package com.peewee.block.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.peewee.block.ui.MainViewModel
import com.peewee.block.ui.screens.AccessibilityCenterScreen
import com.peewee.block.ui.screens.AuditCenterScreen
import com.peewee.block.ui.screens.DashboardScreen
import com.peewee.block.ui.screens.DomainManagerScreen
import com.peewee.block.ui.screens.InitialSetupScreen
import com.peewee.block.ui.screens.IntegrityScreen
import com.peewee.block.ui.screens.PinSecurityScreen
import com.peewee.block.ui.screens.SecurityCenterScreen
import com.peewee.block.ui.screens.SettingsScreen
import com.peewee.block.ui.screens.SplashScreen
import com.peewee.block.ui.theme.AppTheme

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    BottomNavTab(Routes.DASHBOARD, "Guard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    BottomNavTab(Routes.SECURITY_CENTER, "Security", Icons.Rounded.Security, Icons.Outlined.Security),
    BottomNavTab(Routes.DOMAINS, "Domains", Icons.Rounded.Storage, Icons.Outlined.Storage),
    BottomNavTab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
fun PeeweeNavHost(
    viewModel: MainViewModel,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onExportDomainsJson: () -> Unit,
    onImportDomainsJson: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val filter by viewModel.domainFilter.collectAsStateWithLifecycle()
    val domains by viewModel.filteredDomains.collectAsStateWithLifecycle()
    val auditEvents by viewModel.auditEvents.collectAsStateWithLifecycle()
    val authHistory by viewModel.authHistory.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val tokens = AppTheme.tokens

    LaunchedEffect(state.feedbackMessage, state.errorMessage) {
        val msg = state.feedbackMessage ?: state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessages()
    }

    val showBottomBar = currentRoute in mainTabs.map { it.route }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                androidx.compose.foundation.layout.Column {
                    HorizontalDivider(color = tokens.border, thickness = 1.dp)
                    NavigationBar(
                        containerColor = tokens.surface,
                        tonalElevation = 0.dp,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(Routes.DASHBOARD) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = tokens.primary,
                                    selectedTextColor = tokens.primary,
                                    indicatorColor = tokens.primaryContainer,
                                    unselectedIconColor = tokens.textSecondary,
                                    unselectedTextColor = tokens.textSecondary
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        val next = if (state.settings.onboardingCompleted) Routes.DASHBOARD else Routes.SETUP
                        navController.navigate(next) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.SETUP) {
                InitialSetupScreen(
                    state = state,
                    onSyncDatabase = viewModel::syncDomainDatabase,
                    onOpenAccessibility = onOpenAccessibilitySettings,
                    onGrantAccessibilityConsent = { viewModel.setAccessibilityConsent(true) },
                    onRequestNotifications = onRequestNotificationPermission,
                    onCreatePin = { viewModel.createPin(it) },
                    onFinishSetup = {
                        viewModel.completeOnboarding()
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.SETUP) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    state = state,
                    modules = viewModel.buildModulesList(),
                    onArmProtection = viewModel::armProtection,
                    onNavigate = { route -> navController.navigate(route) }
                )
            }

            composable(Routes.SECURITY_CENTER) {
                SecurityCenterScreen(
                    modules = viewModel.buildModulesList(),
                    onNavigate = { route -> navController.navigate(route) }
                )
            }

            composable(Routes.DOMAINS) {
                DomainManagerScreen(
                    state = state,
                    filter = filter,
                    domains = domains,
                    onFilterChange = viewModel::updateDomainFilter,
                    onAddDomain = viewModel::addDomain,
                    onEditDomain = viewModel::editDomain,
                    onDeleteDomain = viewModel::deleteDomain,
                    onReportFalsePositive = viewModel::reportFalsePositive,
                    onCheckUrl = viewModel::checkUrl,
                    onSyncDatabase = viewModel::syncDomainDatabase,
                    onExportJson = onExportDomainsJson,
                    onImportJson = onImportDomainsJson
                )
            }

            composable(Routes.ACCESSIBILITY) {
                AccessibilityCenterScreen(
                    state = state,
                    onGrantConsentAndOpenSettings = {
                        viewModel.setAccessibilityConsent(true)
                        onOpenAccessibilitySettings()
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.PIN_SECURITY) {
                PinSecurityScreen(
                    state = state,
                    authHistory = authHistory,
                    onCreatePin = { viewModel.createPin(it) },
                    onVerifyOnly = viewModel::verifyPinOnly,
                    onChangePin = viewModel::changePin,
                    onArm = viewModel::armProtection,
                    onVerifyAndDisarm = viewModel::verifyPinAndDisarm,
                    onStartRecovery = viewModel::startRecovery,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.INTEGRITY) {
                IntegrityScreen(
                    state = state,
                    onRefresh = viewModel::refreshSystemState,
                    onRequestBatteryExemption = onOpenBatterySettings,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.AUDIT) {
                AuditCenterScreen(
                    events = auditEvents,
                    onClearLogs = viewModel::clearAuditLogs,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    state = state,
                    onToggleNotifications = viewModel::setNotificationsEnabled,
                    onToggleAutoUpdate = viewModel::setAutoUpdateEnabled,
                    onCreateBackup = viewModel::createLocalBackup,
                    onRestoreBackup = viewModel::restoreLocalBackup,
                    onReleaseDeviceOwner = viewModel::releaseDeviceOwner,
                    onOpenIntegrity = { navController.navigate(Routes.INTEGRITY) },
                    onOpenAudit = { navController.navigate(Routes.AUDIT) }
                )
            }
        }
    }
}
