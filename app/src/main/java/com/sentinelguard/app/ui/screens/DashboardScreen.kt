package com.sentinelguard.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.sentinelguard.app.ui.components.formatTimestamp
import com.sentinelguard.app.ui.components.scoreColor
import com.sentinelguard.app.ui.theme.SgColors

@Composable
fun DashboardScreen(
    state: MainUiState,
    onRunDeepScan: () -> Unit,
    onOpenThreats: (ThreatFilter) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectApp: (AppSecurityInfo) -> Unit
) {
    val snapshot = state.snapshot
    val progress = state.appScanProgress
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SgColors.Background)
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = SgColors.Cyan,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SentinelGuard",
                    color = SgColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (snapshot.hasScannedApps) {
                        "Last scan: ${formatTimestamp(snapshot.scanTimestampMs)}"
                    } else {
                        "Device security audit ready"
                    },
                    color = SgColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Security Score Gauge Card
        Card(
            colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SgColors.Border, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SecurityScoreGauge(
                    score = snapshot.overallScore,
                    hasScanned = snapshot.hasScannedApps
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = when {
                        !snapshot.hasScannedApps -> "Run your first scan to evaluate real device risk"
                        snapshot.overallScore >= 80 -> "Good posture — review flagged items if any"
                        snapshot.overallScore >= 60 -> "Moderate exposure — unnecessary privileges found"
                        snapshot.overallScore >= 40 -> "High risk — review sideloaded & privileged apps"
                        else -> "Critical threats detected — act immediately"
                    },
                    color = SgColors.TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onRunDeepScan,
                    enabled = !progress.isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SgColors.Cyan,
                        contentColor = Color(0xFF03131A),
                        disabledContainerColor = SgColors.CyanDim.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.Radar, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (progress.isScanning) "Scanning Device..." else "Run Full Deep Scan",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (progress.isScanning) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress.progress },
                        color = SgColors.Cyan,
                        trackColor = SgColors.SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = progress.currentStep,
                        color = SgColors.Cyan,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // System Permissions Banner if either missing
        if (!state.systemAccess.hasAllFilesAccess || !state.systemAccess.hasUsageAccess) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = SgColors.Medium.copy(alpha = 0.12f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SgColors.Medium.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenSettings)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = SgColors.Medium)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable full audit permissions",
                            color = SgColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        val missing = buildList {
                            if (!state.systemAccess.hasAllFilesAccess) add("All Files Access")
                            if (!state.systemAccess.hasUsageAccess) add("Usage Access")
                        }.joinToString(" & ")
                        Text(
                            text = "Missing: $missing — tap to configure in Storage & Settings",
                            color = SgColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SgColors.Medium)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "SECURITY SUMMARY",
            color = SgColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        // 2x2 Quick Summary Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryMetricCard(
                title = "Critical Threats",
                value = snapshot.criticalCount.toString(),
                subtitle = "${snapshot.highCount} high risk",
                accent = if (snapshot.criticalCount > 0) SgColors.Critical else SgColors.Safe,
                icon = Icons.Default.GppBad,
                modifier = Modifier.weight(1f),
                onClick = { onOpenThreats(ThreatFilter.HIGH_RISK) }
            )
            SummaryMetricCard(
                title = "Sideloaded Apps",
                value = snapshot.sideloadedCount.toString(),
                subtitle = "${snapshot.hiddenCount} hidden/iconless",
                accent = if (snapshot.sideloadedCount > 0) SgColors.High else SgColors.Safe,
                icon = Icons.Default.Download,
                modifier = Modifier.weight(1f),
                onClick = { onOpenThreats(ThreatFilter.SIDELOADED) }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryMetricCard(
                title = "Unnecessary Perms",
                value = snapshot.unnecessaryPermCount.toString(),
                subtitle = "across ${snapshot.apps.size} apps",
                accent = if (snapshot.unnecessaryPermCount > 0) SgColors.Medium else SgColors.Safe,
                icon = Icons.Default.LockOpen,
                modifier = Modifier.weight(1f),
                onClick = onOpenPermissions
            )
            SummaryMetricCard(
                title = "Active Hijack Svcs",
                value = snapshot.hijackCount.toString(),
                subtitle = "Admin / Access. / Overlay",
                accent = if (snapshot.hijackCount > 0) SgColors.Critical else SgColors.Safe,
                icon = Icons.Default.AdminPanelSettings,
                modifier = Modifier.weight(1f),
                onClick = { onOpenThreats(ThreatFilter.ACTIVE_PRIVILEGED) }
            )
        }

        // Top Flagged Apps Preview
        val topFlagged = snapshot.apps.filter { it.riskLevel != RiskLevel.SAFE }.take(5)
        if (topFlagged.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOP FLAGGED APPS",
                    color = SgColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "View all",
                    color = SgColors.Cyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onOpenThreats(ThreatFilter.ALL) }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            topFlagged.forEach { app ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .border(1.dp, SgColors.Border, RoundedCornerShape(14.dp))
                        .clickable { onSelectApp(app) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(app.packageName, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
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
                                text = app.toxicCombos.firstOrNull()
                                    ?: app.riskReasons.firstOrNull()
                                    ?: app.packageName,
                                color = SgColors.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        RiskBadge(app.riskLevel, app.riskScore)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SecurityScoreGauge(score: Int, hasScanned: Boolean) {
    val animatedScore by animateFloatAsState(
        targetValue = score.toFloat(),
        animationSpec = tween(durationMillis = 800),
        label = "score_gauge"
    )
    val gaugeColor = if (hasScanned) scoreColor(score) else SgColors.CyanDim

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(168.dp)
    ) {
        Canvas(modifier = Modifier.size(156.dp)) {
            val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = SgColors.SurfaceElevated,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = gaugeColor,
                startAngle = 140f,
                sweepAngle = 260f * (animatedScore / 100f),
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (hasScanned) score.toString() else "--",
                color = gaugeColor,
                fontSize = 44.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = if (hasScanned) "SECURITY SCORE" else "NOT SCANNED",
                color = SgColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SgColors.Surface),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(1.dp, SgColors.Border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Text(
                    text = value,
                    color = accent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                color = SgColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = SgColors.TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
