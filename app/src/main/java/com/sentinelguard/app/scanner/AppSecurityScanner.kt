package com.sentinelguard.app.scanner

import android.Manifest
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.sentinelguard.app.auditor.PermissionNecessityEngine
import com.sentinelguard.app.data.AppSecurityInfo
import com.sentinelguard.app.data.AuditedPermission
import com.sentinelguard.app.data.PermissionStatus
import com.sentinelguard.app.data.ResourceGroup
import com.sentinelguard.app.data.ResourceSummary
import com.sentinelguard.app.data.RiskLevel
import com.sentinelguard.app.storage.StorageDropperScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Locale

class AppSecurityScanner(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val devicePolicyManager: DevicePolicyManager? =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
    private val appOpsManager: AppOpsManager? =
        context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
    private val powerManager: PowerManager? =
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val usageStatsManager: UsageStatsManager? =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    fun hasUsageAccess(): Boolean {
        return try {
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOpsManager?.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOpsManager?.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.packageName
                )
            }
            if (mode == AppOpsManager.MODE_ALLOWED) {
                true
            } else if (mode == AppOpsManager.MODE_DEFAULT) {
                context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun scanInstalledApps(
        includeAllSystemApps: Boolean,
        onProgress: (step: String, processed: Int, total: Int) -> Unit = { _, _, _ -> }
    ): Pair<List<AppSecurityInfo>, List<ResourceSummary>> = withContext(Dispatchers.IO) {
        onProgress("Querying active Device Admins & Accessibility services...", 0, 1)

        val activeDeviceAdmins = getActiveDeviceAdminPackages()
        val enabledAccessibility = getEnabledServicePackages(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        val enabledNotificationListeners = getEnabledServicePackages("enabled_notification_listeners")
        val usageMap = if (hasUsageAccess()) queryLastUsedMap() else emptyMap()

        onProgress("Enumerating installed packages...", 0, 1)
        val flags = PackageManager.GET_PERMISSIONS or signingFlag()
        val packages: List<PackageInfo> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstalledPackages(flags)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val filtered = packages.filter { pkgInfo ->
            val ai = pkgInfo.applicationInfo ?: return@filter false
            if (pkgInfo.packageName == context.packageName) return@filter false
            val isSystem = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            includeAllSystemApps || !isSystem || isUpdatedSystem
        }

        val total = filtered.size.coerceAtLeast(1)
        val results = mutableListOf<AppSecurityInfo>()

        filtered.forEachIndexed { index, pkgInfo ->
            val ai = pkgInfo.applicationInfo ?: return@forEachIndexed
            val pkgName = pkgInfo.packageName
            val appName = try {
                packageManager.getApplicationLabel(ai).toString()
            } catch (_: Exception) {
                pkgName
            }

            if (index % 3 == 0 || index == filtered.lastIndex) {
                onProgress("Analyzing $appName (${index + 1}/$total)", index + 1, total)
            }

            val isSystemApp = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystemApp = (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val category = PermissionNecessityEngine.classifyApp(ai, appName, isSystemApp && !isUpdatedSystemApp)

            val installerPkg = getInstallerPackage(pkgName)
            val installerLabel = friendlyInstallerName(installerPkg)
            val isSideloaded = (!isSystemApp || isUpdatedSystemApp) && isInstallerSideloaded(installerPkg)

            val isAdmin = pkgName in activeDeviceAdmins
            val isAccessibility = pkgName in enabledAccessibility
            val isNotifListener = pkgName in enabledNotificationListeners
            val hasOverlay = checkAppOpAllowed("android:system_alert_window", ai.uid, pkgName)
            val hasAllFilesOp = checkAppOpAllowed("android:manage_external_storage", ai.uid, pkgName)
            val hasInstallUnknownOp = checkAppOpAllowed("android:request_install_packages", ai.uid, pkgName)

            val requestedPerms = pkgInfo.requestedPermissions ?: emptyArray()
            val requestedFlags = pkgInfo.requestedPermissionsFlags ?: IntArray(0)
            val requestsBootCompleted = requestedPerms.contains(Manifest.permission.RECEIVE_BOOT_COMPLETED)

            val auditedPermissions = buildAuditedPermissions(
                category = category,
                isSystemOnly = isSystemApp && !isUpdatedSystemApp,
                requestedPerms = requestedPerms,
                requestedFlags = requestedFlags,
                isAdminActive = isAdmin,
                isAccessibilityActive = isAccessibility,
                isNotifListenerActive = isNotifListener,
                hasOverlayActive = hasOverlay,
                hasAllFilesActive = hasAllFilesOp,
                hasInstallUnknownActive = hasInstallUnknownOp
            )

            val isHiddenIconless = !isSystemApp &&
                (packageManager.getLaunchIntentForPackage(pkgName) == null)

            val (isDebugSigned, signerSubject) = inspectCertificate(pkgInfo)

            val sourceDir = ai.sourceDir.orEmpty()
            val apkFile = if (sourceDir.isNotEmpty()) File(sourceDir) else null
            val apkSize = if (apkFile != null && apkFile.exists()) apkFile.length() else 0L
            val sha256 = if (apkFile != null && apkFile.exists() && apkFile.canRead()) {
                StorageDropperScanner.computeSha256(apkFile)
            } else {
                "Unavailable"
            }

            val lastUsedMs = usageMap[pkgName] ?: 0L
            val ignoringBattery = try {
                powerManager?.isIgnoringBatteryOptimizations(pkgName) ?: false
            } catch (_: Exception) {
                false
            }

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }

            val toxicCombos = detectToxicCombos(
                isSideloaded = isSideloaded,
                isAdmin = isAdmin,
                isAccessibility = isAccessibility,
                isNotifListener = isNotifListener,
                hasOverlay = hasOverlay,
                requestsBootCompleted = requestsBootCompleted,
                isHiddenIconless = isHiddenIconless,
                hasInstallUnknown = hasInstallUnknownOp,
                auditedPermissions = auditedPermissions
            )

            val (riskScore, riskReasons) = calculateRiskScore(
                isSideloaded = isSideloaded,
                installerLabel = installerLabel,
                isAdmin = isAdmin,
                isAccessibility = isAccessibility,
                isNotifListener = isNotifListener,
                hasOverlay = hasOverlay,
                isHiddenIconless = isHiddenIconless,
                isDebugSigned = isDebugSigned,
                isIgnoringBattery = ignoringBattery,
                requestsBootCompleted = requestsBootCompleted,
                isSystemOnly = isSystemApp && !isUpdatedSystemApp,
                auditedPermissions = auditedPermissions,
                toxicCombos = toxicCombos
            )

            val riskLevel = when {
                riskScore >= 70 -> RiskLevel.CRITICAL
                riskScore >= 45 -> RiskLevel.HIGH
                riskScore >= 20 -> RiskLevel.MEDIUM
                else -> RiskLevel.SAFE
            }

            results.add(
                AppSecurityInfo(
                    packageName = pkgName,
                    appName = appName,
                    versionName = pkgInfo.versionName ?: "N/A",
                    versionCode = versionCode,
                    category = category,
                    isSystemApp = isSystemApp,
                    isUpdatedSystemApp = isUpdatedSystemApp,
                    installerPackage = installerPkg,
                    installerLabel = installerLabel,
                    isSideloaded = isSideloaded,
                    isDeviceAdminActive = isAdmin,
                    isAccessibilityActive = isAccessibility,
                    isNotificationListenerActive = isNotifListener,
                    hasActiveOverlay = hasOverlay,
                    requestsBootCompleted = requestsBootCompleted,
                    isHiddenIconless = isHiddenIconless,
                    isDebugSigned = isDebugSigned,
                    signerSubject = signerSubject,
                    sha256Hash = sha256,
                    apkSizeBytes = apkSize,
                    sourceDir = sourceDir,
                    lastTimeUsedMs = lastUsedMs,
                    isIgnoringBatteryOptimizations = ignoringBattery,
                    grantedPermissions = auditedPermissions,
                    toxicCombos = toxicCombos,
                    riskReasons = riskReasons,
                    riskScore = riskScore,
                    riskLevel = riskLevel
                )
            )
        }

        val sortedApps = results.sortedWith(
            compareByDescending<AppSecurityInfo> { it.riskScore }
                .thenByDescending { it.unnecessaryPermissions.size }
                .thenBy { it.appName.lowercase(Locale.ROOT) }
        )

        onProgress("Building resource privacy audit...", total, total)
        val resourceSummaries = buildResourceSummaries(sortedApps)

        Pair(sortedApps, resourceSummaries)
    }

    private fun buildAuditedPermissions(
        category: com.sentinelguard.app.data.AppCategory,
        isSystemOnly: Boolean,
        requestedPerms: Array<String>,
        requestedFlags: IntArray,
        isAdminActive: Boolean,
        isAccessibilityActive: Boolean,
        isNotifListenerActive: Boolean,
        hasOverlayActive: Boolean,
        hasAllFilesActive: Boolean,
        hasInstallUnknownActive: Boolean
    ): List<AuditedPermission> {
        val output = mutableListOf<AuditedPermission>()
        val addedKeys = HashSet<String>()

        requestedPerms.forEachIndexed { i, perm ->
            val tracked = PermissionNecessityEngine.trackedPermissions.find { it.permission == perm }
                ?: return@forEachIndexed
            val isFlagGranted = i < requestedFlags.size &&
                (requestedFlags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0

            val effectiveGranted = when (perm) {
                Manifest.permission.SYSTEM_ALERT_WINDOW -> hasOverlayActive || isFlagGranted
                "android.permission.MANAGE_EXTERNAL_STORAGE" -> hasAllFilesActive || isFlagGranted
                "android.permission.REQUEST_INSTALL_PACKAGES" -> hasInstallUnknownActive
                Manifest.permission.BIND_ACCESSIBILITY_SERVICE -> isAccessibilityActive
                Manifest.permission.BIND_DEVICE_ADMIN -> isAdminActive
                else -> isFlagGranted
            }

            if (effectiveGranted && addedKeys.add(perm)) {
                output.add(
                    PermissionNecessityEngine.evaluatePermission(
                        category = category,
                        permission = perm,
                        shortLabel = tracked.shortLabel,
                        group = tracked.group,
                        isSystemApp = isSystemOnly
                    )
                )
            }
        }

        // Catch active special privileges even if declared differently
        if (isAdminActive && addedKeys.add(Manifest.permission.BIND_DEVICE_ADMIN)) {
            output.add(
                PermissionNecessityEngine.evaluatePermission(
                    category, Manifest.permission.BIND_DEVICE_ADMIN, "Device Admin (Active)", ResourceGroup.DEVICE_ADMIN, isSystemOnly
                )
            )
        }
        if (isAccessibilityActive && addedKeys.add(Manifest.permission.BIND_ACCESSIBILITY_SERVICE)) {
            output.add(
                PermissionNecessityEngine.evaluatePermission(
                    category, Manifest.permission.BIND_ACCESSIBILITY_SERVICE, "Accessibility (Active)", ResourceGroup.ACCESSIBILITY, isSystemOnly
                )
            )
        }
        if (isNotifListenerActive && addedKeys.add("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE")) {
            output.add(
                PermissionNecessityEngine.evaluatePermission(
                    category,
                    "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
                    "Notification Listener (Active)",
                    ResourceGroup.NOTIFICATION_LISTENER,
                    isSystemOnly
                )
            )
        }
        if (hasOverlayActive && addedKeys.add(Manifest.permission.SYSTEM_ALERT_WINDOW)) {
            output.add(
                PermissionNecessityEngine.evaluatePermission(
                    category, Manifest.permission.SYSTEM_ALERT_WINDOW, "Screen Overlay (Active)", ResourceGroup.OVERLAY, isSystemOnly
                )
            )
        }
        if (hasAllFilesActive && addedKeys.add("android.permission.MANAGE_EXTERNAL_STORAGE")) {
            output.add(
                PermissionNecessityEngine.evaluatePermission(
                    category, "android.permission.MANAGE_EXTERNAL_STORAGE", "All Files Access", ResourceGroup.ALL_FILES, isSystemOnly
                )
            )
        }
        if (hasInstallUnknownActive && addedKeys.add("android.permission.REQUEST_INSTALL_PACKAGES")) {
            output.add(
                PermissionNecessityEngine.evaluatePermission(
                    category, "android.permission.REQUEST_INSTALL_PACKAGES", "Install Unknown Apps", ResourceGroup.INSTALL_UNKNOWN, isSystemOnly
                )
            )
        }

        return output.sortedBy {
            when (it.status) {
                PermissionStatus.UNNECESSARY -> 0
                PermissionStatus.QUESTIONABLE -> 1
                PermissionStatus.NECESSARY -> 2
            }
        }
    }

    private fun detectToxicCombos(
        isSideloaded: Boolean,
        isAdmin: Boolean,
        isAccessibility: Boolean,
        isNotifListener: Boolean,
        hasOverlay: Boolean,
        requestsBootCompleted: Boolean,
        isHiddenIconless: Boolean,
        hasInstallUnknown: Boolean,
        auditedPermissions: List<AuditedPermission>
    ): List<String> {
        val groups = auditedPermissions.map { it.resourceGroup }.toSet()
        val combos = mutableListOf<String>()

        if (isSideloaded && isAccessibility) {
            combos.add("Sideloaded + Accessibility Service (Ransomware / Banking Trojan risk)")
        }
        if (isSideloaded && hasOverlay) {
            combos.add("Sideloaded + Screen Overlay (Credential Phishing / Hijack risk)")
        }
        if (isSideloaded && isAdmin) {
            combos.add("Sideloaded + Device Admin (Locker Ransomware / Anti-uninstall risk)")
        }
        if (ResourceGroup.SMS in groups && requestsBootCompleted && ResourceGroup.LOCATION_BG in groups) {
            combos.add("SMS + Boot Persistence + Background Location (Spyware / Stalkerware risk)")
        }
        if (isAccessibility && isNotifListener && hasOverlay) {
            combos.add("Accessibility + Notification Listener + Overlay (Full Banking Trojan combo)")
        }
        if (isSideloaded && hasInstallUnknown) {
            combos.add("Sideloaded + Install Unknown Apps (Secondary Payload Dropper risk)")
        }
        if (isSideloaded && isHiddenIconless) {
            combos.add("Sideloaded + No Launcher Icon (Stealth Malware / Hidden Agent risk)")
        }
        return combos
    }

    private fun calculateRiskScore(
        isSideloaded: Boolean,
        installerLabel: String,
        isAdmin: Boolean,
        isAccessibility: Boolean,
        isNotifListener: Boolean,
        hasOverlay: Boolean,
        isHiddenIconless: Boolean,
        isDebugSigned: Boolean,
        isIgnoringBattery: Boolean,
        requestsBootCompleted: Boolean,
        isSystemOnly: Boolean,
        auditedPermissions: List<AuditedPermission>,
        toxicCombos: List<String>
    ): Pair<Int, List<String>> {
        var score = 0
        val reasons = mutableListOf<String>()

        if (isAdmin) {
            score += if (isSystemOnly) 10 else 35
            reasons.add("Active Device Admin privilege (${if (isSystemOnly) "system" else "prevents easy uninstall"})")
        }
        if (isAccessibility) {
            score += if (isSystemOnly) 10 else 30
            reasons.add("Active Accessibility Service (can read screen & perform actions)")
        }
        if (isNotifListener) {
            score += if (isSystemOnly) 5 else 20
            reasons.add("Active Notification Listener (can intercept OTPs and messages)")
        }
        if (hasOverlay && !isSystemOnly) {
            score += 18
            reasons.add("Active Screen Overlay permission (can draw over other apps)")
        }
        if (isSideloaded) {
            score += 20
            reasons.add("Sideloaded outside official stores (source: $installerLabel)")
        }
        if (isDebugSigned) {
            score += 22
            reasons.add("Signed with Android Debug certificate (CN=Android Debug)")
        }
        if (isHiddenIconless) {
            score += 18
            reasons.add("No launcher icon — hidden user-installed app")
        }

        val unnecessaryCount = auditedPermissions.count { it.status == PermissionStatus.UNNECESSARY }
        if (unnecessaryCount > 0) {
            val penalty = (unnecessaryCount * 10).coerceAtMost(35)
            score += penalty
            reasons.add("$unnecessaryCount unnecessary/suspicious permission(s) granted")
        }

        if (toxicCombos.isNotEmpty()) {
            score += (toxicCombos.size * 15).coerceAtMost(30)
        }

        if (isIgnoringBattery && !isSystemOnly && (isSideloaded || requestsBootCompleted || unnecessaryCount > 0)) {
            score += 8
            reasons.add("Exempted from Battery Optimization (persistent background execution)")
        }

        return score.coerceIn(0, 100) to reasons
    }

    private fun buildResourceSummaries(apps: List<AppSecurityInfo>): List<ResourceSummary> {
        return ResourceGroup.values().mapNotNull { group ->
            val matchingApps = apps.filter { app ->
                app.grantedPermissions.any { it.resourceGroup == group }
            }.sortedWith(
                compareByDescending<AppSecurityInfo> { app ->
                    app.grantedPermissions.any { it.resourceGroup == group && it.status == PermissionStatus.UNNECESSARY }
                }.thenByDescending { it.riskScore }
            )

            if (matchingApps.isEmpty()) return@mapNotNull null

            val unnecessary = matchingApps.count { app ->
                app.grantedPermissions.any { it.resourceGroup == group && it.status == PermissionStatus.UNNECESSARY }
            }
            val questionable = matchingApps.count { app ->
                app.grantedPermissions.any { it.resourceGroup == group && it.status == PermissionStatus.QUESTIONABLE }
            }

            ResourceSummary(
                group = group,
                totalApps = matchingApps.size,
                unnecessaryCount = unnecessary,
                questionableCount = questionable,
                apps = matchingApps
            )
        }.sortedWith(
            compareByDescending<ResourceSummary> { it.unnecessaryCount }
                .thenByDescending { it.totalApps }
        )
    }

    private fun getActiveDeviceAdminPackages(): Set<String> {
        return try {
            devicePolicyManager?.activeAdmins
                ?.map { it.packageName }
                ?.toSet()
                .orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun getEnabledServicePackages(secureSettingKey: String): Set<String> {
        return try {
            val raw = Settings.Secure.getString(context.contentResolver, secureSettingKey).orEmpty()
            if (raw.isBlank()) return emptySet()
            raw.split(':')
                .mapNotNull { entry ->
                    ComponentName.unflattenFromString(entry)?.packageName
                        ?: entry.substringBefore('/').takeIf { it.isNotBlank() }
                }
                .toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun checkAppOpAllowed(opStr: String, uid: Int, packageName: String): Boolean {
        val manager = appOpsManager ?: return false
        return try {
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                manager.unsafeCheckOpNoThrow(opStr, uid, packageName)
            } else {
                @Suppress("DEPRECATION")
                manager.checkOpNoThrow(opStr, uid, packageName)
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    private fun getInstallerPackage(packageName: String): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                packageManager.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstallerPackageName(packageName)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun isInstallerSideloaded(installerPackage: String?): Boolean {
        if (installerPackage.isNullOrBlank()) return true
        return installerPackage !in OFFICIAL_STORES
    }

    private fun friendlyInstallerName(installerPackage: String?): String = when (installerPackage) {
        null, "" -> "Unknown / Direct Install"
        "com.android.vending" -> "Google Play Store"
        "com.sec.android.app.samsungapps" -> "Samsung Galaxy Store"
        "com.huawei.appmarket" -> "Huawei AppGallery"
        "com.xiaomi.mipicks", "com.xiaomi.discover" -> "Xiaomi GetApps"
        "com.heytap.market", "com.oppo.market" -> "OPPO App Market"
        "com.vivo.appstore" -> "vivo V-Appstore"
        "com.amazon.venezuela", "com.amazon.venezuelatest" -> "Amazon Appstore"
        "com.google.android.packageinstaller", "com.android.packageinstaller" -> "Package Installer (Sideload)"
        else -> installerPackage
    }

    private fun signingFlag(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
    }

    private fun inspectCertificate(pkgInfo: PackageInfo): Pair<Boolean, String> {
        return try {
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = pkgInfo.signingInfo
                val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }

            if (certBytes == null) return false to "Unknown signer"

            val factory = CertificateFactory.getInstance("X.509")
            val cert = factory.generateCertificate(ByteArrayInputStream(certBytes)) as X509Certificate
            val subject = cert.subjectX500Principal?.name ?: "Unknown"
            val isDebug = subject.contains("CN=Android Debug", ignoreCase = true)
            isDebug to subject
        } catch (_: Exception) {
            false to "Unavailable"
        }
    }

    private fun queryLastUsedMap(): Map<String, Long> {
        return try {
            val endTime = System.currentTimeMillis()
            val startTime = endTime - 30L * 24L * 60L * 60L * 1000L // Last 30 days
            val stats = usageStatsManager?.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startTime,
                endTime
            ).orEmpty()

            val map = HashMap<String, Long>()
            for (item in stats) {
                val prev = map[item.packageName] ?: 0L
                if (item.lastTimeUsed > prev) {
                    map[item.packageName] = item.lastTimeUsed
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    companion object {
        private val OFFICIAL_STORES = setOf(
            "com.android.vending",
            "com.sec.android.app.samsungapps",
            "com.huawei.appmarket",
            "com.xiaomi.mipicks",
            "com.xiaomi.discover",
            "com.heytap.market",
            "com.oppo.market",
            "com.vivo.appstore",
            "com.amazon.venezuela",
            "com.amazon.venezuelatest"
        )
    }
}
