package com.sentinelguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sentinelguard.app.data.SuspiciousFile
import com.sentinelguard.app.scanner.ReportExporter
import com.sentinelguard.app.ui.MainUiState
import com.sentinelguard.app.ui.components.StatusPill
import com.sentinelguard.app.ui.components.copyToClipboard
import com.sentinelguard.app.ui.components.openAllFilesAccessSettings
import com.sentinelguard.app.ui.components.openUsageAccessSettings
import com.sentinelguard.app.ui.theme.SgColors

@Composable
fun StorageSettingsScreen(
    state: MainUiState,
    onRunStorageScan: () -> Unit,
    onDeleteFile: (SuspiciousFile) -> Unit,
    onSaveVtKey: (String) -> Unit,
    onToggleIncludeSystem: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var apiKeyDraft by remember(state.vtApiKey) { mutableStateOf(state.vtApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var fileToDelete by remember { mutableStateOf<SuspiciousFile?>(null) }

    val activeFiles = state.snapshot.suspiciousFiles.filter { !it.isDeleted }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SgColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = "Storage & Settings",
            color = SgColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Permissions, dropper file scanner, VirusTotal & report export",
            color = SgColors.TextSecondary,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 1. System Permissions Checklist
        SectionLabel("SYSTEM PERMISSIONS CHECKLIST")
        Card(
            colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SgColors.Border, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PermissionChecklistRow(
                    title = "All Files Access",
                    subtitle = "Required to scan Downloads & storage for leftover APKs, droppers & encrypted files",
                    granted = state.systemAccess.hasAllFilesAccess,
                    onAction = { openAllFilesAccessSettings(context) }
                )
                PermissionChecklistRow(
                    title = "Usage Access",
                    subtitle = "Shows when risky apps were last active in background/foreground",
                    granted = state.systemAccess.hasUsageAccess,
                    onAction = { openUsageAccessSettings(context) }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 2. Storage & Dropper File Scanner
        SectionLabel("STORAGE & DROPPER FILE SCANNER")
        Card(
            colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SgColors.Border, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Scans /Downloads, Documents & external storage (depth 4) for leftover .apk/.xapk/.dex/.so/.sh, hidden dotfiles, and ransomware extensions (.locked/.enc/.crypt/.encrypted).",
                    color = SgColors.TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (state.systemAccess.hasAllFilesAccess) {
                            onRunStorageScan()
                        } else {
                            openAllFilesAccessSettings(context)
                        }
                    },
                    enabled = !state.storageScanProgress.isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SgColors.Cyan,
                        contentColor = Color(0xFF04131A)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            !state.systemAccess.hasAllFilesAccess -> "Grant All Files Access to Scan"
                            state.storageScanProgress.isScanning -> "Scanning Storage..."
                            else -> "Scan Storage for Droppers"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                if (state.storageScanProgress.isScanning) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        color = SgColors.Cyan,
                        trackColor = SgColors.SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = state.storageScanProgress.currentStep,
                        color = SgColors.Cyan,
                        fontSize = 11.sp
                    )
                }

                if (state.snapshot.hasScannedStorage) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${activeFiles.size} suspicious file(s) found",
                        color = if (activeFiles.isNotEmpty()) SgColors.High else SgColors.Safe,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    activeFiles.forEach { file ->
                        SuspiciousFileCard(
                            file = file,
                            onCopyHash = { copyToClipboard(context, "SHA-256", file.sha256Hash) },
                            onDelete = { fileToDelete = file }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 3. VirusTotal API v3 Setup
        SectionLabel("VIRUSTOTAL API V3 (OPTIONAL)")
        Card(
            colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SgColors.Border, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Stored locally via EncryptedSharedPreferences. Free-tier rate limit (4 requests/min) is enforced automatically. Even without a key, you can open any app's SHA-256 directly on VirusTotal in your browser.",
                    color = SgColors.TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    label = { Text("VirusTotal API Key") },
                    leadingIcon = { Icon(Icons.Default.Key, null, tint = SgColors.CyanDim) },
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = SgColors.TextSecondary
                            )
                        }
                    },
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SgColors.Cyan,
                        unfocusedBorderColor = SgColors.Border,
                        focusedTextColor = SgColors.TextPrimary,
                        unfocusedTextColor = SgColors.TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveVtKey(apiKeyDraft) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SgColors.Cyan,
                            contentColor = Color(0xFF04131A)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Key", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            apiKeyDraft = ""
                            onSaveVtKey("")
                        },
                        border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.Border),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear", color = SgColors.TextSecondary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 4. Scan Scope Toggle
        SectionLabel("SCAN SCOPE")
        Card(
            colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SgColors.Border, RoundedCornerShape(16.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Include all system apps",
                        color = SgColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Off by default (scans user apps + updated system apps). Re-run scan after changing.",
                        color = SgColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = state.includeAllSystemApps,
                    onCheckedChange = onToggleIncludeSystem,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF04131A),
                        checkedTrackColor = SgColors.Cyan
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 5. Export Full Security Report
        SectionLabel("EXPORT REPORT")
        Card(
            colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SgColors.Border, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Generate a complete readable text summary or structured JSON audit report and share it via Android Share Sheet.",
                    color = SgColors.TextSecondary,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { ReportExporter.shareTextReport(context, state.snapshot) },
                        enabled = state.snapshot.hasScannedApps || state.snapshot.hasScannedStorage,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SgColors.Safe,
                            contentColor = Color(0xFF04190E)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Text Report", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { ReportExporter.shareJsonReport(context, state.snapshot) },
                        enabled = state.snapshot.hasScannedApps || state.snapshot.hasScannedStorage,
                        border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.Cyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp), tint = SgColors.Cyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("JSON Report", color = SgColors.Cyan, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // Delete confirmation dialog
    val pending = fileToDelete
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            containerColor = SgColors.Surface,
            title = { Text("Delete suspicious file?", color = SgColors.TextPrimary) },
            text = {
                Text(
                    text = "${pending.name}\n\n${pending.path}\n\nSize: ${ReportExporter.formatBytes(pending.sizeBytes)}",
                    color = SgColors.TextSecondary,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFile(pending)
                        fileToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SgColors.Critical)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text("Cancel", color = SgColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = SgColors.TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun PermissionChecklistRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = if (granted) SgColors.Safe else SgColors.Medium,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = SgColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = SgColors.TextSecondary, fontSize = 11.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            StatusPill("GRANTED", SgColors.Safe)
        } else {
            OutlinedButton(
                onClick = onAction,
                border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.Cyan),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Enable", color = SgColors.Cyan, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SuspiciousFileCard(
    file: SuspiciousFile,
    onCopyHash: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeColor = when (file.category) {
        "Encrypted / Ransomware", "Hidden Executable" -> SgColors.Critical
        "Executable / Script" -> SgColors.High
        else -> SgColors.Medium
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SgColors.Background)
            .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = file.name,
                color = SgColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(file.category, badgeColor)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${ReportExporter.formatBytes(file.sizeBytes)} • ${file.path}",
            color = SgColors.TextMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = file.reason, color = SgColors.TextSecondary, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "SHA-256: ${file.sha256Hash.take(28)}...",
            color = SgColors.CyanDim,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCopyHash,
                border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.Border),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(14.dp), tint = SgColors.TextPrimary)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy Hash", color = SgColors.TextPrimary, fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = onDelete,
                border = androidx.compose.foundation.BorderStroke(1.dp, SgColors.Critical),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Delete, null, modifier = Modifier.size(14.dp), tint = SgColors.Critical)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Delete", color = SgColors.Critical, fontSize = 11.sp)
            }
        }
    }
}
