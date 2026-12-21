package com.sentinelguard.app.data

enum class AppCategory(val displayName: String) {
    CALCULATOR("Calculator"),
    FLASHLIGHT("Flashlight"),
    WALLPAPER("Wallpaper"),
    PDF_DOCUMENT("PDF / Document"),
    UTILITY_CLEANER("Utility / Cleaner"),
    GAME("Game"),
    MEDIA_PHOTO("Media / Photo"),
    SOCIAL_MESSAGING("Social / Messaging"),
    BANKING_FINANCE("Banking / Finance"),
    SHOPPING("Shopping"),
    BROWSER("Browser"),
    PRODUCTIVITY("Productivity"),
    SYSTEM("System"),
    OTHER("Other")
}

enum class PermissionStatus(val label: String) {
    NECESSARY("NECESSARY"),
    QUESTIONABLE("QUESTIONABLE"),
    UNNECESSARY("UNNECESSARY / SUSPICIOUS")
}

enum class RiskLevel(val label: String) {
    CRITICAL("CRITICAL"),
    HIGH("HIGH"),
    MEDIUM("MEDIUM"),
    SAFE("SAFE")
}

enum class ResourceGroup(val displayName: String, val shortName: String) {
    CAMERA("Camera", "Cam"),
    MICROPHONE("Microphone", "Mic"),
    LOCATION_FG("Location (Foreground)", "Location"),
    LOCATION_BG("Location (Background)", "BG Loc"),
    SMS("SMS / Messages", "SMS"),
    CALL_LOG("Call Logs", "Calls"),
    CONTACTS("Contacts", "Contacts"),
    ALL_FILES("All Files Storage", "All Files"),
    OVERLAY("Screen Overlay", "Overlay"),
    INSTALL_UNKNOWN("Install Unknown Apps", "Installs"),
    ACCESSIBILITY("Accessibility Service", "Access."),
    DEVICE_ADMIN("Device Admin", "Admin"),
    NOTIFICATION_LISTENER("Notification Listener", "Notif.")
}

data class AuditedPermission(
    val permission: String,
    val shortLabel: String,
    val resourceGroup: ResourceGroup,
    val status: PermissionStatus,
    val reason: String
)

data class VirusTotalResult(
    val sha256: String,
    val malicious: Int = 0,
    val suspicious: Int = 0,
    val harmless: Int = 0,
    val undetected: Int = 0,
    val permalink: String,
    val error: String? = null,
    val notFound: Boolean = false,
    val rateLimited: Boolean = false,
    val checkedAtMs: Long = System.currentTimeMillis()
) {
    val totalEngines: Int get() = malicious + suspicious + harmless + undetected
}

data class AppSecurityInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val category: AppCategory,
    val isSystemApp: Boolean,
    val isUpdatedSystemApp: Boolean,
    val installerPackage: String?,
    val installerLabel: String,
    val isSideloaded: Boolean,
    val isDeviceAdminActive: Boolean,
    val isAccessibilityActive: Boolean,
    val isNotificationListenerActive: Boolean,
    val hasActiveOverlay: Boolean,
    val requestsBootCompleted: Boolean,
    val isHiddenIconless: Boolean,
    val isDebugSigned: Boolean,
    val signerSubject: String,
    val sha256Hash: String,
    val apkSizeBytes: Long,
    val sourceDir: String,
    val lastTimeUsedMs: Long,
    val isIgnoringBatteryOptimizations: Boolean,
    val grantedPermissions: List<AuditedPermission>,
    val toxicCombos: List<String>,
    val riskReasons: List<String>,
    val riskScore: Int,
    val riskLevel: RiskLevel,
    val virusTotalResult: VirusTotalResult? = null
) {
    val unnecessaryPermissions: List<AuditedPermission>
        get() = grantedPermissions.filter { it.status == PermissionStatus.UNNECESSARY }

    val questionablePermissions: List<AuditedPermission>
        get() = grantedPermissions.filter { it.status == PermissionStatus.QUESTIONABLE }

    val hasActiveHijack: Boolean
        get() = isDeviceAdminActive || isAccessibilityActive || isNotificationListenerActive || hasActiveOverlay
}

data class ResourceSummary(
    val group: ResourceGroup,
    val totalApps: Int,
    val unnecessaryCount: Int,
    val questionableCount: Int,
    val apps: List<AppSecurityInfo>
)

data class SuspiciousFile(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val sha256Hash: String,
    val category: String,
    val reason: String,
    val isDeleted: Boolean = false
)

data class SystemAccessStatus(
    val hasAllFilesAccess: Boolean = false,
    val hasUsageAccess: Boolean = false
)

data class ScanProgress(
    val isScanning: Boolean = false,
    val currentStep: String = "",
    val progress: Float = 0f,
    val processedCount: Int = 0,
    val totalCount: Int = 0
)

enum class ThreatFilter(val label: String) {
    ALL("All"),
    HIGH_RISK("High Risk"),
    SIDELOADED("Sideloaded"),
    HIDDEN("Hidden"),
    ACTIVE_PRIVILEGED("Active Admin/Accessibility")
}

enum class PermissionsViewMode {
    BY_APP,
    BY_RESOURCE
}

data class SecuritySnapshot(
    val apps: List<AppSecurityInfo> = emptyList(),
    val resourceSummaries: List<ResourceSummary> = emptyList(),
    val suspiciousFiles: List<SuspiciousFile> = emptyList(),
    val overallScore: Int = 100,
    val criticalCount: Int = 0,
    val highCount: Int = 0,
    val mediumCount: Int = 0,
    val sideloadedCount: Int = 0,
    val hiddenCount: Int = 0,
    val hijackCount: Int = 0,
    val unnecessaryPermCount: Int = 0,
    val scanTimestampMs: Long = 0L,
    val hasScannedApps: Boolean = false,
    val hasScannedStorage: Boolean = false
)
