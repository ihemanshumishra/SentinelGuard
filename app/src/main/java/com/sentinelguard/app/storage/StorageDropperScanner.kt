package com.sentinelguard.app.storage

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import com.sentinelguard.app.data.SuspiciousFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.Locale

class StorageDropperScanner(private val context: Context) {

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    suspend fun scanStorage(
        onProgress: (step: String, scannedCount: Int) -> Unit = { _, _ -> }
    ): List<SuspiciousFile> = withContext(Dispatchers.IO) {
        val findings = mutableListOf<SuspiciousFile>()
        val seenPaths = HashSet<String>()
        val root = Environment.getExternalStorageDirectory() ?: return@withContext emptyList()

        val targets = listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            File(root, "Telegram"),
            File(root, "WhatsApp/Media/WhatsApp Documents"),
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Documents"),
            root
        ).distinctBy { it.absolutePath }

        var scannedFiles = 0

        for (target in targets) {
            if (!target.exists() || !target.isDirectory || !target.canRead()) continue
            onProgress("Scanning ${target.name.ifBlank { "storage" }}...", scannedFiles)
            scanDirectory(
                dir = target,
                depth = 0,
                maxDepth = MAX_DEPTH,
                seenPaths = seenPaths,
                findings = findings,
                onFileVisited = {
                    scannedFiles++
                    if (scannedFiles % 50 == 0) {
                        onProgress("Scanned $scannedFiles files (${findings.size} flagged)...", scannedFiles)
                    }
                }
            )
        }

        findings.sortedWith(
            compareByDescending<SuspiciousFile> { severityOrder(it.category) }
                .thenByDescending { it.lastModifiedMs }
        )
    }

    private fun scanDirectory(
        dir: File,
        depth: Int,
        maxDepth: Int,
        seenPaths: MutableSet<String>,
        findings: MutableList<SuspiciousFile>,
        onFileVisited: () -> Unit
    ) {
        if (depth > maxDepth) return
        val children = try {
            dir.listFiles()
        } catch (_: SecurityException) {
            null
        } ?: return

        for (child in children) {
            val canonicalPath = try {
                child.canonicalPath
            } catch (_: Exception) {
                child.absolutePath
            }
            if (!seenPaths.add(canonicalPath)) continue

            // Avoid following directory symlinks into loops
            if (child.isDirectory) {
                if (child.name.equals("Android", ignoreCase = true) && depth == 0) {
                    // Only enter Android/media (Android/data is scoped on API 30+)
                    val mediaDir = File(child, "media")
                    if (mediaDir.exists() && mediaDir.canRead()) {
                        scanDirectory(mediaDir, depth + 1, maxDepth, seenPaths, findings, onFileVisited)
                    }
                    continue
                }
                scanDirectory(child, depth + 1, maxDepth, seenPaths, findings, onFileVisited)
            } else if (child.isFile) {
                onFileVisited()
                classifyFile(child)?.let { findings.add(it) }
            }
        }
    }

    private fun classifyFile(file: File): SuspiciousFile? {
        val name = file.name
        val lower = name.lowercase(Locale.ROOT)
        val isHidden = name.startsWith(".")

        val ext = lower.substringAfterLast('.', "")
        val categoryAndReason: Pair<String, String>? = when {
            ext in RANSOMWARE_EXTENSIONS -> {
                "Encrypted / Ransomware" to "Extension '.$ext' matches common ransomware-encrypted file patterns."
            }
            isHidden && ext in EXECUTABLE_AND_APK_EXTENSIONS -> {
                "Hidden Executable" to "Hidden dotfile containing '.$ext' payload — common malware dropper technique."
            }
            ext in APK_EXTENSIONS -> {
                "APK / Installer" to "Leftover Android installer package on storage. Delete if already installed or unknown."
            }
            ext in EXECUTABLE_EXTENSIONS -> {
                "Executable / Script" to "Raw '.$ext' executable/script file found in user storage — verify source."
            }
            else -> null
        }

        if (categoryAndReason == null) return null

        val size = file.length()
        val sha256 = if (size in 1..MAX_HASH_FILE_BYTES) {
            computeSha256(file)
        } else {
            "File too large (>150 MB) or unreadable"
        }

        return SuspiciousFile(
            path = file.absolutePath,
            name = name,
            sizeBytes = size,
            lastModifiedMs = file.lastModified(),
            sha256Hash = sha256,
            category = categoryAndReason.first,
            reason = categoryAndReason.second
        )
    }

    fun deleteFile(path: String): Boolean {
        return try {
            val file = File(path)
            if (file.exists() && file.isFile) file.delete() else false
        } catch (_: Exception) {
            false
        }
    }

    private fun severityOrder(category: String): Int = when (category) {
        "Encrypted / Ransomware" -> 4
        "Hidden Executable" -> 3
        "Executable / Script" -> 2
        "APK / Installer" -> 1
        else -> 0
    }

    companion object {
        private const val MAX_DEPTH = 4
        private const val MAX_HASH_FILE_BYTES = 150L * 1024L * 1024L

        private val APK_EXTENSIONS = setOf("apk", "xapk", "apks", "apkm")
        private val EXECUTABLE_EXTENSIONS = setOf("dex", "so", "sh")
        private val EXECUTABLE_AND_APK_EXTENSIONS = APK_EXTENSIONS + EXECUTABLE_EXTENSIONS
        private val RANSOMWARE_EXTENSIONS = setOf(
            "locked", "enc", "crypt", "encrypted", "crypto", "lockbit", "crypted", "wnry"
        )

        fun computeSha256(file: File): String {
            return try {
                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(64 * 1024)
                FileInputStream(file).use { fis ->
                    var read: Int
                    while (fis.read(buffer).also { read = it } != -1) {
                        digest.update(buffer, 0, read)
                    }
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            } catch (_: Exception) {
                "Unavailable"
            }
        }
    }
}
