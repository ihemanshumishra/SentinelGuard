package com.sentinelguard.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sentinelguard.app.ui.screens.AppDetailSheet
import com.sentinelguard.app.ui.screens.DashboardScreen
import com.sentinelguard.app.ui.screens.PermissionsScreen
import com.sentinelguard.app.ui.screens.StorageSettingsScreen
import com.sentinelguard.app.ui.screens.ThreatsScreen
import com.sentinelguard.app.ui.theme.SgColors

private data class NavTab(
    val label: String,
    val icon: ImageVector
)

private val navTabs = listOf(
    NavTab("Dashboard", Icons.Default.Shield),
    NavTab("Threats", Icons.Default.BugReport),
    NavTab("Permissions", Icons.Default.LockOpen),
    NavTab("Storage", Icons.Default.FolderOpen)
)

@Composable
fun SentinelGuardApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Refresh All Files Access / Usage Access status when returning from System Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        containerColor = SgColors.Background,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SgColors.SurfaceElevated,
                    contentColor = SgColors.TextPrimary
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = SgColors.Surface) {
                navTabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SgColors.Cyan,
                            selectedTextColor = SgColors.Cyan,
                            indicatorColor = SgColors.Cyan.copy(alpha = 0.14f),
                            unselectedIconColor = SgColors.TextMuted,
                            unselectedTextColor = SgColors.TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    state = state,
                    onRunDeepScan = viewModel::runFullDeepScan,
                    onOpenThreats = { filter ->
                        viewModel.setThreatFilter(filter)
                        selectedTab = 1
                    },
                    onOpenPermissions = { selectedTab = 2 },
                    onOpenSettings = { selectedTab = 3 },
                    onSelectApp = { viewModel.selectApp(it.packageName) }
                )

                1 -> ThreatsScreen(
                    state = state,
                    onFilterChange = viewModel::setThreatFilter,
                    onSearchChange = viewModel::setSearchQuery,
                    onSelectApp = { viewModel.selectApp(it.packageName) }
                )

                2 -> PermissionsScreen(
                    state = state,
                    onModeChange = viewModel::setPermissionsViewMode,
                    onSelectApp = { viewModel.selectApp(it.packageName) }
                )

                3 -> StorageSettingsScreen(
                    state = state,
                    onRunStorageScan = viewModel::runStorageScan,
                    onDeleteFile = viewModel::deleteSuspiciousFile,
                    onSaveVtKey = viewModel::saveVirusTotalApiKey,
                    onToggleIncludeSystem = viewModel::setIncludeAllSystemApps
                )
            }
        }
    }

    val selectedApp = state.selectedApp
    if (selectedApp != null) {
        AppDetailSheet(
            app = selectedApp,
            hasVtApiKey = state.vtApiKey.isNotBlank(),
            isCheckingVt = selectedApp.packageName in state.vtCheckingPackages,
            onCheckVirusTotalApi = viewModel::checkVirusTotal,
            onDismiss = { viewModel.selectApp(null) }
        )
    }
}
