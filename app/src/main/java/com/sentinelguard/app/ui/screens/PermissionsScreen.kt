package com.sentinelguard.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sentinelguard.app.data.AppSecurityInfo
import com.sentinelguard.app.data.PermissionStatus
import com.sentinelguard.app.data.PermissionsViewMode
import com.sentinelguard.app.data.ResourceGroup
import com.sentinelguard.app.data.ResourceSummary
import com.sentinelguard.app.ui.MainUiState
import com.sentinelguard.app.ui.components.AppIconImage
import com.sentinelguard.app.ui.components.StatusPill
import com.sentinelguard.app.ui.components.formatTimestamp
import com.sentinelguard.app.ui.components.permissionStatusColor
import com.sentinelguard.app.ui.theme.SgColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    state: MainUiState,
    onModeChange: (PermissionsViewMode) -> Unit,
    onSelectApp: (AppSecurityInfo) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SgColors.Background)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = "Smart Permission Auditor",
            color = SgColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Is this permission actually needed for the app's category?",
            color = SgColors.TextSecondary,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = state.permissionsViewMode == PermissionsViewMode.BY_APP,
                onClick = { onModeChange(PermissionsViewMode.BY_APP) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = SgColors.Cyan.copy(alpha = 0.2f),
                    activeContentColor = SgColors.Cyan,
                    inactiveContainerColor = SgColors.Surface,
                    inactiveContentColor = SgColors.TextSecondary
                )
            ) {
                Text("By App (Unnecessary First)", fontSize = 11.sp, maxLines = 1)
            }
            SegmentedButton(
                selected = state.permissionsViewMode == PermissionsViewMode.BY_RESOURCE,
                onClick = { onModeChange(PermissionsViewMode.BY_RESOURCE) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = SgColors.Cyan.copy(alpha = 0.2f),
                    activeContentColor = SgColors.Cyan,
                    inactiveContainerColor = SgColors.Surface,
                    inactiveContentColor = SgColors.TextSecondary
                )
            ) {
                Text("By Resource (Mic/Cam/SMS)", fontSize = 11.sp, maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!state.snapshot.hasScannedApps) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Run a Full Deep Scan from Dashboard first.",
                    color = SgColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
            return@Column
        }

        when (state.permissionsViewMode) {
            PermissionsViewMode.BY_APP -> {
                val appsSorted = remember(state.snapshot.apps) {
                    state.snapshot.apps
                        .filter { it.grantedPermissions.isNotEmpty() }
                        .sortedWith(
                            compareByDescending<AppSecurityInfo> { it.unnecessaryPermissions.size }
                                .thenByDescending { it.questionablePermissions.size }
                                .thenByDescending { it.riskScore }
                        )
                }
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(appsSorted, key = { it.packageName }) { app ->
                        AppPermissionCard(app = app, onClick = { onSelectApp(app) })
                    }
                }
            }

            PermissionsViewMode.BY_RESOURCE -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.snapshot.resourceSummaries, key = { it.group.name }) { summary ->
                        ResourceSummaryCard(summary = summary, onSelectApp = onSelectApp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppPermissionCard(app: AppSecurityInfo, onClick: () -> Unit) {
    val unnec = app.unnecessaryPermissions.size
    val quest = app.questionablePermissions.size
    val borderColor = when {
        unnec > 0 -> SgColors.Critical.copy(alpha = 0.5f)
        quest > 0 -> SgColors.Medium.copy(alpha = 0.35f)
        else -> SgColors.Border
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(app.packageName, size = 40.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        color = SgColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${app.category.displayName} • ${app.grantedPermissions.size} sensitive permission(s)",
                        color = SgColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                if (unnec > 0) {
                    StatusPill("$unnec SUSPICIOUS", SgColors.Critical)
                } else if (quest > 0) {
                    StatusPill("$quest VERIFY", SgColors.Medium)
                } else {
                    StatusPill("OK", SgColors.Safe)
                }
            }

            if (app.unnecessaryPermissions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                app.unnecessaryPermissions.take(2).forEach { p ->
                    Text(
                        text = "• ${p.shortLabel}: ${p.reason}",
                        color = SgColors.Critical,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResourceSummaryCard(
    summary: ResourceSummary,
    onSelectApp: (AppSecurityInfo) -> Unit
) {
    var expanded by remember { mutableStateOf(summary.unnecessaryCount > 0) }
    val accent = when {
        summary.unnecessaryCount > 0 -> SgColors.Critical
        summary.questionableCount > 0 -> SgColors.Medium
        else -> SgColors.Safe
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SgColors.Border, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
            ) {
                Icon(
                    imageVector = resourceIcon(summary.group),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.group.displayName,
                        color = SgColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${summary.totalApps} app(s) have access — ${summary.unnecessaryCount} flagged Unnecessary",
                        color = if (summary.unnecessaryCount > 0) SgColors.Critical else SgColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = SgColors.TextSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = SgColors.Border)
                    Spacer(modifier = Modifier.height(6.dp))
                    summary.apps.forEach { app ->
                        val permForGroup = app.grantedPermissions.firstOrNull { it.resourceGroup == summary.group }
                        val status = permForGroup?.status ?: PermissionStatus.QUESTIONABLE
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectApp(app) }
                                .padding(vertical = 7.dp)
                        ) {
                            AppIconImage(app.packageName, size = 32.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appName,
                                    color = SgColors.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val detail = buildString {
                                    append(app.category.displayName)
                                    if (app.lastTimeUsedMs > 0L) append(" • Used ${formatTimestamp(app.lastTimeUsedMs)}")
                                }
                                Text(
                                    text = detail,
                                    color = SgColors.TextMuted,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (app.isIgnoringBatteryOptimizations) {
                                Icon(
                                    imageVector = Icons.Default.BatteryAlert,
                                    contentDescription = "Ignoring battery optimization",
                                    tint = SgColors.Medium,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .padding(end = 4.dp)
                                )
                            }
                            StatusPill(
                                text = when (status) {
                                    PermissionStatus.UNNECESSARY -> "UNNECESSARY"
                                    PermissionStatus.QUESTIONABLE -> "VERIFY"
                                    PermissionStatus.NECESSARY -> "OK"
                                },
                                color = permissionStatusColor(status)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resourceIcon(group: ResourceGroup): ImageVector = when (group) {
    ResourceGroup.CAMERA -> Icons.Default.CameraAlt
    ResourceGroup.MICROPHONE -> Icons.Default.Mic
    ResourceGroup.LOCATION_FG, ResourceGroup.LOCATION_BG -> Icons.Default.LocationOn
    ResourceGroup.SMS -> Icons.Default.Sms
    ResourceGroup.CALL_LOG -> Icons.Default.Phone
    ResourceGroup.CONTACTS -> Icons.Default.Contacts
    ResourceGroup.ALL_FILES -> Icons.Default.FolderOpen
    ResourceGroup.OVERLAY -> Icons.Default.Layers
    ResourceGroup.INSTALL_UNKNOWN -> Icons.Default.InstallMobile
    ResourceGroup.ACCESSIBILITY -> Icons.Default.Accessibility
    ResourceGroup.DEVICE_ADMIN -> Icons.Default.AdminPanelSettings
    ResourceGroup.NOTIFICATION_LISTENER -> Icons.Default.NotificationsActive
}
