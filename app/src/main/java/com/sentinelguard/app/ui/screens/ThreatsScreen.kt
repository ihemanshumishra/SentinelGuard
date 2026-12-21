package com.sentinelguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sentinelguard.app.data.AppSecurityInfo
import com.sentinelguard.app.data.RiskLevel
import com.sentinelguard.app.data.ThreatFilter
import com.sentinelguard.app.ui.MainUiState
import com.sentinelguard.app.ui.components.AppIconImage
import com.sentinelguard.app.ui.components.RiskBadge
import com.sentinelguard.app.ui.components.StatusPill
import com.sentinelguard.app.ui.theme.SgColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreatsScreen(
    state: MainUiState,
    onFilterChange: (ThreatFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectApp: (AppSecurityInfo) -> Unit
) {
    val filteredApps = remember(state.snapshot.apps, state.threatFilter, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        state.snapshot.apps.filter { app ->
            val matchesFilter = when (state.threatFilter) {
                ThreatFilter.ALL -> true
                ThreatFilter.HIGH_RISK -> app.riskLevel == RiskLevel.CRITICAL || app.riskLevel == RiskLevel.HIGH
                ThreatFilter.SIDELOADED -> app.isSideloaded
                ThreatFilter.HIDDEN -> app.isHiddenIconless
                ThreatFilter.ACTIVE_PRIVILEGED ->
                    app.isDeviceAdminActive || app.isAccessibilityActive || app.isNotificationListenerActive || app.hasActiveOverlay
            }
            val matchesQuery = q.isEmpty() ||
                app.appName.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q) ||
                app.category.displayName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SgColors.Background)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = "Threats & Risk Audit",
            color = SgColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (state.snapshot.hasScannedApps) {
                "${filteredApps.size} of ${state.snapshot.apps.size} apps shown (sorted by risk)"
            } else {
                "Run a Deep Scan from Dashboard first"
            },
            color = SgColors.TextSecondary,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search app name or package...", color = SgColors.TextMuted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SgColors.CyanDim) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = SgColors.TextSecondary)
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SgColors.Surface,
                unfocusedContainerColor = SgColors.Surface,
                focusedBorderColor = SgColors.Cyan,
                unfocusedBorderColor = SgColors.Border,
                focusedTextColor = SgColors.TextPrimary,
                unfocusedTextColor = SgColors.TextPrimary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThreatFilter.values().forEach { filter ->
                val selected = state.threatFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SgColors.Cyan.copy(alpha = 0.2f),
                        selectedLabelColor = SgColors.Cyan,
                        containerColor = SgColors.Surface,
                        labelColor = SgColors.TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = SgColors.Border,
                        selectedBorderColor = SgColors.Cyan
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (state.snapshot.hasScannedApps) {
                        "No apps match the selected filter."
                    } else {
                        "Tap 'Run Full Deep Scan' on the Dashboard."
                    },
                    color = SgColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    ThreatAppRow(app = app, onClick = { onSelectApp(app) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThreatAppRow(app: AppSecurityInfo, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (app.riskLevel == RiskLevel.CRITICAL) SgColors.Critical.copy(alpha = 0.55f) else SgColors.Border,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(app.packageName, size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        color = SgColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${app.category.displayName} • ${app.installerLabel}",
                        color = SgColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                RiskBadge(app.riskLevel, app.riskScore)
            }

            // Status tags
            val tags = buildList {
                if (app.isDeviceAdminActive) add("DEVICE ADMIN" to SgColors.Critical)
                if (app.isAccessibilityActive) add("ACCESSIBILITY" to SgColors.Critical)
                if (app.isNotificationListenerActive) add("NOTIF. LISTENER" to SgColors.High)
                if (app.hasActiveOverlay) add("OVERLAY" to SgColors.High)
                if (app.isSideloaded) add("SIDELOADED" to SgColors.High)
                if (app.isHiddenIconless) add("HIDDEN" to SgColors.High)
                if (app.isDebugSigned) add("DEBUG SIGNED" to SgColors.Critical)
                if (app.unnecessaryPermissions.isNotEmpty()) {
                    add("${app.unnecessaryPermissions.size} UNNECESSARY" to SgColors.Medium)
                }
                app.virusTotalResult?.let { vt ->
                    if (vt.error == null && vt.malicious > 0) {
                        add("VT: ${vt.malicious} MALICIOUS" to SgColors.Critical)
                    }
                }
            }

            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { (label, color) ->
                        StatusPill(text = label, color = color)
                    }
                }
            }

            if (app.toxicCombos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "⚠ ${app.toxicCombos.first()}",
                    color = SgColors.Critical,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
