package com.sentinelguard.app.scanner

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.sentinelguard.app.data.RiskLevel
import com.sentinelguard.app.data.SecuritySnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    fun buildTextReport(snapshot: SecuritySnapshot): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val ts = if (snapshot.scanTimestampMs > 0L) fmt.format(Date(snapshot.scanTimestampMs)) else "Not scanned yet"

        return buildString {
            appendLine("======================================")
            appendLine("  SentinelGuard Security Audit Report ")
            appendLine("======================================")
            appendLine("Generated: $ts")
            appendLine("Overall Security Score: ${snapshot.overallScore}/100")
            appendLine("Apps Scanned: ${snapshot.apps.size}")
            appendLine("Critical Threats: ${snapshot.criticalCount}")
            appendLine("High Risk Apps: ${snapshot.highCount}")
            appendLine("Sideloaded Apps: ${snapshot.sideloadedCount}")
            appendLine("Hidden/Iconless Apps: ${snapshot.hiddenCount}")
            appendLine("Active Hijack Privileges: ${snapshot.hijackCount}")
            appendLine("Unnecessary Permissions: ${snapshot.unnecessaryPermCount}")
            appendLine("Suspicious Storage Files: ${snapshot.suspiciousFiles.count { !it.isDeleted }}")
            appendLine()

            val flagged = snapshot.apps.filter { it.riskLevel != RiskLevel.SAFE }
            appendLine("--- FLAGGED APPS (${flagged.size}) ---")
            if (flagged.isEmpty()) {
                appendLine("No flagged apps detected.")
            } else {
                flagged.forEach { app ->
                    appendLine()
                    appendLine("[${app.riskLevel.label} | ${app.riskScore}/100] ${app.appName} (${app.packageName})")
                    appendLine("  Category: ${app.category.displayName} | Installer: ${app.installerLabel}")
                    appendLine("  SHA-256: ${app.sha256Hash}")
                    if (app.isDebugSigned) appendLine("  WARNING: Debug-signed APK (CN=Android Debug)")
                    if (app.isHiddenIconless) appendLine("  WARNING: Hidden app (no launcher icon)")
                    if (app.toxicCombos.isNotEmpty()) {
                        appendLine("  Toxic Combos:")
                        app.toxicCombos.forEach { appendLine("    - $it") }
                    }
                    if (app.riskReasons.isNotEmpty()) {
                        appendLine("  Risk Indicators:")
                        app.riskReasons.forEach { appendLine("    - $it") }
                    }
                    if (app.unnecessaryPermissions.isNotEmpty()) {
                        appendLine("  Unnecessary Permissions:")
                        app.unnecessaryPermissions.forEach { appendLine("    - ${it.shortLabel}: ${it.reason}") }
                    }
                    app.virusTotalResult?.let { vt ->
                        if (vt.error == null) {
                            appendLine("  VirusTotal: ${vt.malicious} malicious / ${vt.suspicious} suspicious / ${vt.totalEngines} engines")
                        }
                    }
                }
            }

            appendLine()
            val files = snapshot.suspiciousFiles.filter { !it.isDeleted }
            appendLine("--- SUSPICIOUS STORAGE FILES (${files.size}) ---")
            if (files.isEmpty()) {
                appendLine("No suspicious files detected.")
            } else {
                files.forEach { f ->
                    appendLine("- [${f.category}] ${f.name} (${formatBytes(f.sizeBytes)})")
                    appendLine("  Path: ${f.path}")
                    appendLine("  SHA-256: ${f.sha256Hash}")
                    appendLine("  Reason: ${f.reason}")
                }
            }
        }
    }

    fun buildJsonReport(snapshot: SecuritySnapshot): String {
        val root = JSONObject()
        root.put("app", "SentinelGuard")
        root.put("scanTimestampMs", snapshot.scanTimestampMs)
        root.put("overallScore", snapshot.overallScore)
        root.put("totalAppsScanned", snapshot.apps.size)
        root.put("criticalCount", snapshot.criticalCount)
        root.put("highCount", snapshot.highCount)
        root.put("sideloadedCount", snapshot.sideloadedCount)
        root.put("hiddenCount", snapshot.hiddenCount)
        root.put("hijackCount", snapshot.hijackCount)
        root.put("unnecessaryPermissionCount", snapshot.unnecessaryPermCount)

        val appsArr = JSONArray()
        snapshot.apps.forEach { app ->
            val obj = JSONObject().apply {
                put("packageName", app.packageName)
                put("appName", app.appName)
                put("versionName", app.versionName)
                put("category", app.category.displayName)
                put("riskScore", app.riskScore)
                put("riskLevel", app.riskLevel.label)
                put("isSideloaded", app.isSideloaded)
                put("installer", app.installerLabel)
                put("isDeviceAdminActive", app.isDeviceAdminActive)
                put("isAccessibilityActive", app.isAccessibilityActive)
                put("isNotificationListenerActive", app.isNotificationListenerActive)
                put("hasActiveOverlay", app.hasActiveOverlay)
                put("isHiddenIconless", app.isHiddenIconless)
                put("isDebugSigned", app.isDebugSigned)
                put("signerSubject", app.signerSubject)
                put("sha256", app.sha256Hash)
                put("lastTimeUsedMs", app.lastTimeUsedMs)
                put("isIgnoringBatteryOptimizations", app.isIgnoringBatteryOptimizations)
                put("toxicCombos", JSONArray(app.toxicCombos))
                put("riskReasons", JSONArray(app.riskReasons))
                val permsArr = JSONArray()
                app.grantedPermissions.forEach { p ->
                    permsArr.put(JSONObject().apply {
                        put("permission", p.permission)
                        put("label", p.shortLabel)
                        put("status", p.status.label)
                        put("reason", p.reason)
                    })
                }
                put("grantedPermissions", permsArr)
                app.virusTotalResult?.let { vt ->
                    put("virusTotal", JSONObject().apply {
                        put("malicious", vt.malicious)
                        put("suspicious", vt.suspicious)
                        put("harmless", vt.harmless)
                        put("undetected", vt.undetected)
                        put("permalink", vt.permalink)
                        if (vt.error != null) put("error", vt.error)
                    })
                }
            }
            appsArr.put(obj)
        }
        root.put("apps", appsArr)

        val filesArr = JSONArray()
        snapshot.suspiciousFiles.filter { !it.isDeleted }.forEach { f ->
            filesArr.put(JSONObject().apply {
                put("name", f.name)
                put("path", f.path)
                put("sizeBytes", f.sizeBytes)
                put("category", f.category)
                put("reason", f.reason)
                put("sha256", f.sha256Hash)
            })
        }
        root.put("suspiciousFiles", filesArr)

        return root.toString(2)
    }

    fun shareTextReport(context: Context, snapshot: SecuritySnapshot) {
        val text = buildTextReport(snapshot)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "SentinelGuard Security Audit Report")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Security Report"))
    }

    fun shareJsonReport(context: Context, snapshot: SecuritySnapshot) {
        try {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(reportsDir, "sentinelguard_report_$stamp.json")
            outFile.writeText(buildJsonReport(snapshot))

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "SentinelGuard JSON Security Report")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Export JSON Security Report"))
        } catch (_: Exception) {
            shareTextReport(context, snapshot)
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.2f MB", mb)
        return String.format(Locale.US, "%.2f GB", mb / 1024.0)
    }
}
