package com.sentinelguard.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sentinelguard.app.data.AppSecurityInfo
import com.sentinelguard.app.data.PermissionsViewMode
import com.sentinelguard.app.data.RiskLevel
import com.sentinelguard.app.data.ScanProgress
import com.sentinelguard.app.data.SecurePrefs
import com.sentinelguard.app.data.SecuritySnapshot
import com.sentinelguard.app.data.SuspiciousFile
import com.sentinelguard.app.data.SystemAccessStatus
import com.sentinelguard.app.data.ThreatFilter
import com.sentinelguard.app.data.VirusTotalClient
import com.sentinelguard.app.scanner.AppSecurityScanner
import com.sentinelguard.app.storage.StorageDropperScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val snapshot: SecuritySnapshot = SecuritySnapshot(),
    val appScanProgress: ScanProgress = ScanProgress(),
    val storageScanProgress: ScanProgress = ScanProgress(),
    val systemAccess: SystemAccessStatus = SystemAccessStatus(),
    val threatFilter: ThreatFilter = ThreatFilter.ALL,
    val searchQuery: String = "",
    val permissionsViewMode: PermissionsViewMode = PermissionsViewMode.BY_APP,
    val includeAllSystemApps: Boolean = false,
    val vtApiKey: String = "",
    val vtCheckingPackages: Set<String> = emptySet(),
    val selectedAppPackage: String? = null,
    val statusMessage: String? = null
) {
    val selectedApp: AppSecurityInfo?
        get() = selectedAppPackage?.let { pkg -> snapshot.apps.find { it.packageName == pkg } }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = SecurePrefs(application)
    private val appScanner = AppSecurityScanner(application)
    private val storageScanner = StorageDropperScanner(application)
    private val vtClient = VirusTotalClient()

    private val _uiState = MutableStateFlow(
        MainUiState(
            includeAllSystemApps = prefs.getIncludeAllSystemApps(),
            vtApiKey = prefs.getVirusTotalApiKey(),
            systemAccess = readSystemAccess()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun refreshSystemAccess() {
        _uiState.update { it.copy(systemAccess = readSystemAccess()) }
    }

    private fun readSystemAccess(): SystemAccessStatus = SystemAccessStatus(
        hasAllFilesAccess = storageScanner.hasAllFilesAccess(),
        hasUsageAccess = appScanner.hasUsageAccess()
    )

    fun runFullDeepScan() {
        if (_uiState.value.appScanProgress.isScanning) return
        viewModelScope.launch {
            refreshSystemAccess()
            _uiState.update {
                it.copy(
                    appScanProgress = ScanProgress(
                        isScanning = true,
                        currentStep = "Starting deep security scan...",
                        progress = 0.05f
                    )
                )
            }

            val includeSystem = _uiState.value.includeAllSystemApps
            val (apps, resources) = appScanner.scanInstalledApps(includeSystem) { step, processed, total ->
                val frac = if (total > 0) (processed.toFloat() / total.toFloat()) * 0.8f else 0.1f
                _uiState.update {
                    it.copy(
                        appScanProgress = ScanProgress(
                            isScanning = true,
                            currentStep = step,
                            progress = (0.05f + frac).coerceIn(0.05f, 0.85f),
                            processedCount = processed,
                            totalCount = total
                        )
                    )
                }
            }

            var files: List<SuspiciousFile> = _uiState.value.snapshot.suspiciousFiles
            var scannedStorage = _uiState.value.snapshot.hasScannedStorage
            if (storageScanner.hasAllFilesAccess()) {
                _uiState.update {
                    it.copy(
                        appScanProgress = it.appScanProgress.copy(
                            currentStep = "Scanning storage for droppers & APKs...",
                            progress = 0.90f
                        )
                    )
                }
                files = storageScanner.scanStorage { step, _ ->
                    _uiState.update {
                        it.copy(appScanProgress = it.appScanProgress.copy(currentStep = step))
                    }
                }
                scannedStorage = true
            }

            val updatedSnapshot = buildSnapshot(
                apps = apps,
                resources = resources,
                files = files,
                hasScannedApps = true,
                hasScannedStorage = scannedStorage
            )

            _uiState.update {
                it.copy(
                    snapshot = updatedSnapshot,
                    appScanProgress = ScanProgress(isScanning = false, currentStep = "Scan complete", progress = 1f),
                    statusMessage = "Scanned ${apps.size} apps • Score ${updatedSnapshot.overallScore}/100"
                )
            }
        }
    }

    fun runStorageScan() {
        if (_uiState.value.storageScanProgress.isScanning) return
        if (!storageScanner.hasAllFilesAccess()) {
            _uiState.update {
                it.copy(statusMessage = "Grant All Files Access first to scan storage folders.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    storageScanProgress = ScanProgress(
                        isScanning = true,
                        currentStep = "Scanning Downloads & external storage...",
                        progress = 0.25f
                    )
                )
            }
            val files = storageScanner.scanStorage { step, count ->
                _uiState.update {
                    it.copy(
                        storageScanProgress = ScanProgress(
                            isScanning = true,
                            currentStep = step,
                            progress = 0.6f,
                            processedCount = count
                        )
                    )
                }
            }
            _uiState.update { state ->
                val newSnap = buildSnapshot(
                    apps = state.snapshot.apps,
                    resources = state.snapshot.resourceSummaries,
                    files = files,
                    hasScannedApps = state.snapshot.hasScannedApps,
                    hasScannedStorage = true
                )
                state.copy(
                    snapshot = newSnap,
                    storageScanProgress = ScanProgress(isScanning = false, progress = 1f),
                    statusMessage = "Storage scan complete: ${files.size} suspicious file(s) found"
                )
            }
        }
    }

    fun deleteSuspiciousFile(file: SuspiciousFile) {
        viewModelScope.launch {
            val deleted = storageScanner.deleteFile(file.path)
            if (deleted) {
                _uiState.update { state ->
                    val updatedFiles = state.snapshot.suspiciousFiles.map {
                        if (it.path == file.path) it.copy(isDeleted = true) else it
                    }
                    state.copy(
                        snapshot = buildSnapshot(
                            apps = state.snapshot.apps,
                            resources = state.snapshot.resourceSummaries,
                            files = updatedFiles,
                            hasScannedApps = state.snapshot.hasScannedApps,
                            hasScannedStorage = state.snapshot.hasScannedStorage
                        ),
                        statusMessage = "Deleted ${file.name}"
                    )
                }
            } else {
                _uiState.update { it.copy(statusMessage = "Failed to delete ${file.name}") }
            }
        }
    }

    fun checkVirusTotal(app: AppSecurityInfo) {
        if (app.packageName in _uiState.value.vtCheckingPackages) return
        val apiKey = _uiState.value.vtApiKey
        viewModelScope.launch {
            _uiState.update { it.copy(vtCheckingPackages = it.vtCheckingPackages + app.packageName) }
            val result = vtClient.lookupFileHash(app.sha256Hash, apiKey)
            _uiState.update { state ->
                val updatedApps = state.snapshot.apps.map { item ->
                    if (item.packageName == app.packageName) item.copy(virusTotalResult = result) else item
                }
                state.copy(
                    snapshot = state.snapshot.copy(apps = updatedApps),
                    vtCheckingPackages = state.vtCheckingPackages - app.packageName,
                    statusMessage = result.error ?: "VirusTotal: ${result.malicious} malicious / ${result.totalEngines} engines"
                )
            }
        }
    }

    fun setThreatFilter(filter: ThreatFilter) {
        _uiState.update { it.copy(threatFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setPermissionsViewMode(mode: PermissionsViewMode) {
        _uiState.update { it.copy(permissionsViewMode = mode) }
    }

    fun setIncludeAllSystemApps(include: Boolean) {
        prefs.setIncludeAllSystemApps(include)
        _uiState.update {
            it.copy(
                includeAllSystemApps = include,
                statusMessage = if (include) "System apps included — re-run scan to apply" else "User apps + updated system apps only"
            )
        }
    }

    fun saveVirusTotalApiKey(key: String) {
        prefs.setVirusTotalApiKey(key)
        _uiState.update {
            it.copy(
                vtApiKey = key.trim(),
                statusMessage = if (key.isBlank()) "VirusTotal API key cleared" else "VirusTotal API key saved securely"
            )
        }
    }

    fun selectApp(packageName: String?) {
        _uiState.update { it.copy(selectedAppPackage = packageName) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun buildSnapshot(
        apps: List<AppSecurityInfo>,
        resources: List<com.sentinelguard.app.data.ResourceSummary>,
        files: List<SuspiciousFile>,
        hasScannedApps: Boolean,
        hasScannedStorage: Boolean
    ): SecuritySnapshot {
        val critical = apps.count { it.riskLevel == RiskLevel.CRITICAL }
        val high = apps.count { it.riskLevel == RiskLevel.HIGH }
        val medium = apps.count { it.riskLevel == RiskLevel.MEDIUM }
        val sideloaded = apps.count { it.isSideloaded }
        val hidden = apps.count { it.isHiddenIconless }
        val hijack = apps.count { it.hasActiveHijack && (!it.isSystemApp || it.isUpdatedSystemApp) }
        val unnecessaryPerms = apps.sumOf { it.unnecessaryPermissions.size }

        val activeFiles = files.filter { !it.isDeleted }
        val severeFiles = activeFiles.count {
            it.category == "Encrypted / Ransomware" || it.category == "Hidden Executable"
        }
        val otherFiles = activeFiles.size - severeFiles

        val score = if (!hasScannedApps && !hasScannedStorage) {
            100
        } else {
            val penalty = (critical * 18).coerceAtMost(45) +
                (high * 8).coerceAtMost(24) +
                (medium * 2).coerceAtMost(10) +
                (hijack * 5).coerceAtMost(15) +
                (severeFiles * 10 + otherFiles * 2).coerceAtMost(12)
            (100 - penalty).coerceIn(0, 100)
        }

        return SecuritySnapshot(
            apps = apps,
            resourceSummaries = resources,
            suspiciousFiles = files,
            overallScore = score,
            criticalCount = critical,
            highCount = high,
            mediumCount = medium,
            sideloadedCount = sideloaded,
            hiddenCount = hidden,
            hijackCount = hijack,
            unnecessaryPermCount = unnecessaryPerms,
            scanTimestampMs = System.currentTimeMillis(),
            hasScannedApps = hasScannedApps,
            hasScannedStorage = hasScannedStorage
        )
    }
}
