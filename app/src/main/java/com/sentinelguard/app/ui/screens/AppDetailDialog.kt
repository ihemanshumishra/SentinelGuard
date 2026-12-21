package com.sentinelguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sentinelguard.app.data.AppSecurityInfo
import com.sentinelguard.app.data.VirusTotalClient
import com.sentinelguard.app.scanner.ReportExporter
import com.sentinelguard.app.ui.components.AppIconImage
import com.sentinelguard.app.ui.components.RiskBadge
import com.sentinelguard.app.ui.components.StatusPill
import com.sentinelguard.app.ui.components.copyToClipboard
import com.sentinelguard.app.ui.components.formatTimestamp
import com.sentinelguard.app.ui.components.openAccessibilitySettings
import com.sentinelguard.app.ui.components.openAppInfoSettings
import com.sentinelguard.app.ui.components.openBrowserUrl
import com.sentinelguard.app.ui.components.openDeviceAdminSettings
import com.sentinelguard.app.ui.components.openNotificationListenerSettings
import com.sentinelguard.app.ui.components.openUninstallApp
import com.sentinelguard.app.ui.components.permissionStatusColor
import com.sentinelguard.app.ui.theme.SgColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDetailSheet(
    app: AppSecurityInfo,
    hasVtApiKey: Boolean,
    isCheckingVt: Boolean,
    onCheckVirusTotalApi: (AppSecurityInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SgColors.Surface,
        contentColor = SgColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppIconImage(app.packageName, size = 50.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SgColors.TextPrimary
                    )
                    Text(
                        text = app.packageName,
                        fontSize = 11.sp,
                        color = SgColors.TextSecondary,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    RiskBadge(app.riskLevel, app.riskScore)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = SgColors.TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1-Click Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { openAppInfoSettings(context, app.packageName) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SgColors.Cyan,
                        contentColor = Color(0xFF04131A)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("App Info", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                if (!app.isSystemApp || app.isUpdatedSystemApp) {
                    Button(
                        onClick = { openUninstallApp(context, app.packageName) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SgColors.Critical,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Uninstall", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Direct privileged settings shortcuts when active
            if (app.isDeviceAdminActive || app.isAccessibilityActive || app.isNotificationListenerActive) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (app.isDeviceAdminActive) {
                        OutlinedButton(
                            onClick = { openDeviceAdminSettings(context) },
                            border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.Critical),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, null, tint = SgColors.Critical, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Device Admin Settings", color = SgColors.Critical, fontSize = 12.sp)
                        }
                    }
                    if (app.isAccessibilityActive) {
                        OutlinedButton(
                            onClick = { openAccessibilitySettings(context) },
                            border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.Critical),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Accessibility, null, tint = SgColors.Critical, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Accessibility Settings", color = SgColors.Critical, fontSize = 12.sp)
                        }
                    }
                    if (app.isNotificationListenerActive) {
                        OutlinedButton(
                            onClick = { openNotificationListenerSettings(context) },
                            border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.High),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, null, tint = SgColors.High, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Notification Access", color = SgColors.High, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = SgColors.Border)
            Spacer(modifier = Modifier.height(12.dp))

            // Metadata
            SectionHeading("APP METADATA & PERSISTENCE")
            InfoLine("Category", app.category.displayName)
            InfoLine("Version", "${app.versionName} (${app.versionCode})")
            InfoLine("Installer", app.installerLabel)
            InfoLine("APK Size", ReportExporter.formatBytes(app.apkSizeBytes))
            InfoLine("Last Active", if (app.lastTimeUsedMs > 0L) formatTimestamp(app.lastTimeUsedMs) else "Grant Usage Access to view")
            InfoLine("Battery Optimization", if (app.isIgnoringBatteryOptimizations) "Whitelisted (Unrestricted)" else "Optimized (Restricted)")
            InfoLine("Launcher Icon", if (app.isHiddenIconless) "HIDDEN (No launcher icon)" else "Visible")
            InfoLine("Signing Cert", if (app.isDebugSigned) "DEBUG SIGNED — ${app.signerSubject}" else app.signerSubject)

            // Risk Reasons & Toxic Combos
            if (app.toxicCombos.isNotEmpty() || app.riskReasons.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeading("RISK INDICATORS")
                app.toxicCombos.forEach { combo ->
                    Text(
                        text = "• COMBO: $combo",
                        color = SgColors.Critical,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                app.riskReasons.forEach { reason ->
                    Text(
                        text = "• $reason",
                        color = SgColors.TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }

            // SHA-256 & VirusTotal
            Spacer(modifier = Modifier.height(14.dp))
            SectionHeading("INTEGRITY & VIRUSTOTAL")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SgColors.Background)
                    .border(1.dp, SgColors.Border, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text("SHA-256", color = SgColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = app.sha256Hash,
                    color = SgColors.Cyan,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { copyToClipboard(context, "SHA-256", app.sha256Hash) },
                        border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.Border),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(15.dp), tint = SgColors.TextPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy SHA-256", color = SgColors.TextPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            if (hasVtApiKey) {
                                onCheckVirusTotalApi(app)
                            } else {
                                openBrowserUrl(context, VirusTotalClient.browserUrl(app.sha256Hash))
                            }
                        },
                        enabled = !isCheckingVt && app.sha256Hash.length == 64,
                        border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.Cyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isCheckingVt) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = SgColors.Cyan,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Icon(Icons.Default.Security, null, modifier = Modifier.size(15.dp), tint = SgColors.Cyan)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasVtApiKey) "VT API Check" else "Check on VirusTotal",
                            color = SgColors.Cyan,
                            fontSize = 11.sp
                        )
                    }
                }
                if (hasVtApiKey && app.sha256Hash.length == 64) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { openBrowserUrl(context, VirusTotalClient.browserUrl(app.sha256Hash)) },
                        border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.Border),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.OpenInBrowser, null, modifier = Modifier.size(15.dp), tint = SgColors.TextSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Report in Browser (No API Quota)", color = SgColors.TextSecondary, fontSize = 12.sp)
                    }
                }

                app.virusTotalResult?.let { vt ->
                    Spacer(modifier = Modifier.height(10.dp))
                    if (vt.error != null) {
                        Text(
                            text = vt.error,
                            color = if (vt.rateLimited) SgColors.Medium else SgColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        val color = when {
                            vt.malicious > 0 -> SgColors.Critical
                            vt.suspicious > 0 -> SgColors.Medium
                            else -> SgColors.Safe
                        }
                        Text(
                            text = "VirusTotal Result: ${vt.malicious} malicious • ${vt.suspicious} suspicious • ${vt.harmless + vt.undetected} clean/undetected (${vt.totalEngines} engines)",
                            color = color,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Granted Permissions Audit
            Spacer(modifier = Modifier.height(16.dp))
            SectionHeading("GRANTED SENSITIVE PERMISSIONS (${app.grantedPermissions.size})")
            if (app.grantedPermissions.isEmpty()) {
                Text(
                    text = "No dangerous/special permissions granted.",
                    color = SgColors.Safe,
                    fontSize = 12.sp
                )
            } else {
                app.grantedPermissions.forEach { perm ->
                    val statusColor = permissionStatusColor(perm.status)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SgColors.Background)
                            .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = perm.shortLabel,
                                color = SgColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            StatusPill(perm.status.label, statusColor)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = perm.reason,
                            color = SgColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        color = SgColors.TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = SgColors.TextMuted, fontSize = 12.sp, modifier = Modifier.weight(0.38f))
        Text(
            text = value,
            color = SgColors.TextPrimary,
            fontSize = 12.sp,
            modifier = Modifier.weight(0.62f)
        )
    }
}
