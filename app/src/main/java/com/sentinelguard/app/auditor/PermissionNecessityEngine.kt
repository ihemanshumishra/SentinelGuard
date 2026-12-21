package com.sentinelguard.app.auditor

import android.Manifest
import android.content.pm.ApplicationInfo
import android.os.Build
import com.sentinelguard.app.data.AppCategory
import com.sentinelguard.app.data.AuditedPermission
import com.sentinelguard.app.data.PermissionStatus
import com.sentinelguard.app.data.ResourceGroup
import java.util.Locale

object PermissionNecessityEngine {

    data class TrackedPermission(
        val permission: String,
        val shortLabel: String,
        val group: ResourceGroup
    )

    val trackedPermissions: List<TrackedPermission> = listOf(
        TrackedPermission(Manifest.permission.CAMERA, "Camera", ResourceGroup.CAMERA),
        TrackedPermission(Manifest.permission.RECORD_AUDIO, "Microphone", ResourceGroup.MICROPHONE),
        TrackedPermission(Manifest.permission.ACCESS_FINE_LOCATION, "Fine Location", ResourceGroup.LOCATION_FG),
        TrackedPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION, "Background Location", ResourceGroup.LOCATION_BG),
        TrackedPermission(Manifest.permission.READ_SMS, "Read SMS", ResourceGroup.SMS),
        TrackedPermission(Manifest.permission.RECEIVE_SMS, "Receive SMS", ResourceGroup.SMS),
        TrackedPermission(Manifest.permission.SEND_SMS, "Send SMS", ResourceGroup.SMS),
        TrackedPermission(Manifest.permission.READ_CALL_LOG, "Read Call Log", ResourceGroup.CALL_LOG),
        TrackedPermission(Manifest.permission.READ_CONTACTS, "Read Contacts", ResourceGroup.CONTACTS),
        TrackedPermission("android.permission.MANAGE_EXTERNAL_STORAGE", "All Files Access", ResourceGroup.ALL_FILES),
        TrackedPermission(Manifest.permission.SYSTEM_ALERT_WINDOW, "Screen Overlay", ResourceGroup.OVERLAY),
        TrackedPermission("android.permission.REQUEST_INSTALL_PACKAGES", "Install Unknown Apps", ResourceGroup.INSTALL_UNKNOWN),
        TrackedPermission(Manifest.permission.BIND_ACCESSIBILITY_SERVICE, "Accessibility Service", ResourceGroup.ACCESSIBILITY),
        TrackedPermission(Manifest.permission.BIND_DEVICE_ADMIN, "Device Admin", ResourceGroup.DEVICE_ADMIN)
    )

    fun classifyApp(
        appInfo: ApplicationInfo,
        appLabel: String,
        isSystemApp: Boolean
    ): AppCategory {
        val text = "${appInfo.packageName} $appLabel".lowercase(Locale.ROOT)

        // Keyword heuristics first for high-precision utility detection
        when {
            matchesAny(text, "calculator", "calc ", ".calc", "mathsolver", "calcy") -> return AppCategory.CALCULATOR
            matchesAny(text, "flashlight", "torch", "strobe", "ledlight") -> return AppCategory.FLASHLIGHT
            matchesAny(text, "wallpaper", "wallcraft", "zedge", "livepaper", "backgrounds", "ringtone") -> return AppCategory.WALLPAPER
            matchesAny(text, "pdf", "docscan", "camscanner", "acrobat", "wps", "reader", "document", "office", "sheets", "slides", "ebook", "kindle") -> return AppCategory.PDF_DOCUMENT
            matchesAny(text, "cleaner", "booster", "antivirus", "junk", "speedup", "battery", "saver", "filemanager", "explorer", "shareit", "xender", "utility", "toolbox", "qr", "scanner", "compass", "clock", "alarm", "weather", "notes", "keep") -> return AppCategory.UTILITY_CLEANER
            matchesAny(text, "bank", "pay", "upi", "wallet", "finance", "crypto", "trading", "stock", "loan", "credit", "insurance", "phonepe", "gpay", "paytm", "bhim", "razorpay", "paypal", "cash", "zerodha", "groww", "sbi", "hdfc", "icici", "axis", "kotak") -> return AppCategory.BANKING_FINANCE
            matchesAny(text, "shop", "amazon", "flipkart", "myntra", "meesho", "ajio", "ebay", "aliexpress", "walmart", "nykaa", "swiggy", "zomato", "blinkit", "zepto", "bigbasket", "store", "mart", "commerce") -> return AppCategory.SHOPPING
            matchesAny(text, "chrome", "firefox", "browser", "opera", "brave", "edge", "duckduckgo", "ucbrowser", "safari", "vivaldi", "kiwi") -> return AppCategory.BROWSER
            matchesAny(text, "whatsapp", "telegram", "signal", "messenger", "instagram", "facebook", "snapchat", "twitter", "x.com", "discord", "slack", "teams", "zoom", "meet", "chat", "social", "reddit", "linkedin", "threads", "tiktok", "sharechat", "moj") -> return AppCategory.SOCIAL_MESSAGING
            matchesAny(text, "camera", "gallery", "photo", "video", "youtube", "netflix", "hotstar", "primevideo", "spotify", "music", "player", "mxplayer", "vlc", "editor", "pixellab", "picsart", "lightroom", "canva", "capcut", "inshot", "reels", "podcast") -> return AppCategory.MEDIA_PHOTO
            matchesAny(text, "game", "pubg", "bgmi", "freefire", "codm", "clash", "candy", "minecraft", "roblox", "ludo", "chess", "racing", "subway", "temple", "chess", "fantasy", "dream11", "puzzle", "arcade") -> return AppCategory.GAME
        }

        // Fall back to Android's ApplicationInfo.category (API 26+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAME
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA_PHOTO
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL_MESSAGING
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_NEWS -> return AppCategory.BROWSER
            }
        }

        return if (isSystemApp) AppCategory.SYSTEM else AppCategory.OTHER
    }

    fun evaluatePermission(
        category: AppCategory,
        permission: String,
        shortLabel: String,
        group: ResourceGroup,
        isSystemApp: Boolean
    ): AuditedPermission {
        if (isSystemApp && category == AppCategory.SYSTEM) {
            val status = if (group == ResourceGroup.ACCESSIBILITY || group == ResourceGroup.DEVICE_ADMIN) {
                PermissionStatus.QUESTIONABLE
            } else {
                PermissionStatus.NECESSARY
            }
            val reason = if (status == PermissionStatus.QUESTIONABLE) {
                "Privileged system component — verify this service is intentional."
            } else {
                "Standard access for core Android system component."
            }
            return AuditedPermission(permission, shortLabel, group, status, reason)
        }

        val (status, reason) = matrixDecision(category, group)
        return AuditedPermission(permission, shortLabel, group, status, reason)
    }

    private fun matrixDecision(category: AppCategory, group: ResourceGroup): Pair<PermissionStatus, String> {
        return when (category) {
            AppCategory.CALCULATOR,
            AppCategory.FLASHLIGHT,
            AppCategory.WALLPAPER -> when (group) {
                ResourceGroup.CAMERA -> if (category == AppCategory.FLASHLIGHT) {
                    PermissionStatus.NECESSARY to "Flashlight needs camera hardware access to toggle the LED torch."
                } else {
                    PermissionStatus.UNNECESSARY to "A ${category.displayName.lowercase()} has no legitimate reason to access your Camera."
                }
                ResourceGroup.OVERLAY -> PermissionStatus.QUESTIONABLE to "Overlay allows drawing over other apps — verify it is needed."
                else -> PermissionStatus.UNNECESSARY to "A ${category.displayName.lowercase()} does not need ${group.displayName} access — strong spyware/abuse indicator."
            }

            AppCategory.GAME -> when (group) {
                ResourceGroup.MICROPHONE -> PermissionStatus.QUESTIONABLE to "Only needed if this game uses in-game voice chat."
                ResourceGroup.CAMERA -> PermissionStatus.QUESTIONABLE to "Only needed for AR features or avatar scanning."
                ResourceGroup.OVERLAY -> PermissionStatus.QUESTIONABLE to "Used by some game boosters/floating tools, also abused by adware."
                ResourceGroup.LOCATION_FG -> PermissionStatus.QUESTIONABLE to "Only needed for location-based games (e.g., AR maps)."
                ResourceGroup.CONTACTS -> PermissionStatus.UNNECESSARY to "Games rarely need full Contacts access — verify before keeping enabled."
                ResourceGroup.SMS,
                ResourceGroup.CALL_LOG,
                ResourceGroup.LOCATION_BG,
                ResourceGroup.ALL_FILES,
                ResourceGroup.INSTALL_UNKNOWN,
                ResourceGroup.ACCESSIBILITY,
                ResourceGroup.DEVICE_ADMIN,
                ResourceGroup.NOTIFICATION_LISTENER -> PermissionStatus.UNNECESSARY to "Games should never require ${group.displayName} — common spyware/trojan red flag."
            }

            AppCategory.PDF_DOCUMENT -> when (group) {
                ResourceGroup.CAMERA -> PermissionStatus.NECESSARY to "Used for scanning documents into PDFs."
                ResourceGroup.ALL_FILES -> PermissionStatus.NECESSARY to "Document apps may need broad storage access to manage files."
                ResourceGroup.MICROPHONE,
                ResourceGroup.LOCATION_FG -> PermissionStatus.QUESTIONABLE to "Rarely required for reading or editing documents."
                ResourceGroup.CONTACTS -> PermissionStatus.QUESTIONABLE to "Only needed if picking recipients directly inside the app."
                else -> PermissionStatus.UNNECESSARY to "PDF/document apps do not need ${group.displayName} access."
            }

            AppCategory.UTILITY_CLEANER -> when (group) {
                ResourceGroup.ALL_FILES -> PermissionStatus.NECESSARY to "File managers/cleaners need storage access to inspect files."
                ResourceGroup.CAMERA -> PermissionStatus.QUESTIONABLE to "Only needed for QR/barcode scanning utilities."
                ResourceGroup.LOCATION_FG -> PermissionStatus.QUESTIONABLE to "Only needed for weather, compass, or Wi-Fi scanning tools."
                ResourceGroup.OVERLAY -> PermissionStatus.QUESTIONABLE to "Floating widgets use overlay — watch for unexpected popups."
                ResourceGroup.MICROPHONE -> PermissionStatus.QUESTIONABLE to "Only expected for voice recorder or assistant utilities."
                ResourceGroup.INSTALL_UNKNOWN -> PermissionStatus.QUESTIONABLE to "File managers may sideload APKs — revoke if unused."
                ResourceGroup.ACCESSIBILITY -> PermissionStatus.UNNECESSARY to "Accessibility in a cleaner/utility can read screen content and auto-click prompts."
                ResourceGroup.DEVICE_ADMIN -> PermissionStatus.UNNECESSARY to "Device Admin prevents easy uninstallation — high ransomware/lock risk."
                ResourceGroup.SMS,
                ResourceGroup.CALL_LOG,
                ResourceGroup.CONTACTS,
                ResourceGroup.LOCATION_BG,
                ResourceGroup.NOTIFICATION_LISTENER -> PermissionStatus.UNNECESSARY to "Utility apps typically do not require ${group.displayName} access."
            }

            AppCategory.MEDIA_PHOTO -> when (group) {
                ResourceGroup.CAMERA,
                ResourceGroup.MICROPHONE -> PermissionStatus.NECESSARY to "Expected for recording/capturing photo, audio, or video media."
                ResourceGroup.ALL_FILES -> PermissionStatus.QUESTIONABLE to "Modern Android uses MediaStore; All Files Access is broader than usually needed."
                ResourceGroup.LOCATION_FG -> PermissionStatus.QUESTIONABLE to "Used only for geotagging photos or regional media."
                ResourceGroup.OVERLAY -> PermissionStatus.QUESTIONABLE to "Used for picture-in-picture or floating players."
                else -> PermissionStatus.UNNECESSARY to "Media apps should not require ${group.displayName} access."
            }

            AppCategory.SOCIAL_MESSAGING -> when (group) {
                ResourceGroup.CAMERA,
                ResourceGroup.MICROPHONE,
                ResourceGroup.CONTACTS -> PermissionStatus.NECESSARY to "Core feature for calls, media sharing, and finding friends."
                ResourceGroup.LOCATION_FG -> PermissionStatus.QUESTIONABLE to "Needed only for sharing live location or nearby posts."
                ResourceGroup.OVERLAY -> PermissionStatus.QUESTIONABLE to "Used for chat bubbles — verify if you use floating chats."
                ResourceGroup.SMS,
                ResourceGroup.CALL_LOG -> PermissionStatus.QUESTIONABLE to "Only needed if this app is your default SMS/phone handler."
                ResourceGroup.ALL_FILES -> PermissionStatus.QUESTIONABLE to "Broad storage access — verify if document sharing requires it."
                ResourceGroup.LOCATION_BG -> PermissionStatus.QUESTIONABLE to "Tracks location even when app is closed — check live-location usage."
                ResourceGroup.INSTALL_UNKNOWN -> PermissionStatus.UNNECESSARY to "Messaging apps do not need permission to install unknown APKs."
                ResourceGroup.ACCESSIBILITY,
                ResourceGroup.DEVICE_ADMIN -> PermissionStatus.UNNECESSARY to "Messaging apps must never control screen actions or Device Admin."
                ResourceGroup.NOTIFICATION_LISTENER -> PermissionStatus.UNNECESSARY to "Social apps do not need to read notifications from other apps."
            }

            AppCategory.BANKING_FINANCE -> when (group) {
                ResourceGroup.CAMERA -> PermissionStatus.NECESSARY to "Commonly used for QR payments and KYC verification."
                ResourceGroup.LOCATION_FG -> PermissionStatus.NECESSARY to "Used by banking/UPI apps for fraud detection and branch search."
                ResourceGroup.CONTACTS -> PermissionStatus.NECESSARY to "Used to pick contacts for instant UPI/wallet transfers."
                ResourceGroup.SMS -> PermissionStatus.NECESSARY to "Often used for SIM binding and OTP verification."
                ResourceGroup.CALL_LOG -> PermissionStatus.QUESTIONABLE to "Some UPI apps check call state for fraud prevention; verify necessity."
                ResourceGroup.MICROPHONE -> PermissionStatus.QUESTIONABLE to "Only needed for voice-assisted payments or KYC video calls."
                ResourceGroup.LOCATION_BG -> PermissionStatus.UNNECESSARY to "Banking apps generally do not need continuous background location."
                ResourceGroup.OVERLAY,
                ResourceGroup.ACCESSIBILITY,
                ResourceGroup.DEVICE_ADMIN,
                ResourceGroup.INSTALL_UNKNOWN,
                ResourceGroup.ALL_FILES,
                ResourceGroup.NOTIFICATION_LISTENER -> PermissionStatus.UNNECESSARY to "Legitimate finance apps rarely request ${group.displayName} — verify immediately."
            }

            AppCategory.SHOPPING -> when (group) {
                ResourceGroup.LOCATION_FG -> PermissionStatus.NECESSARY to "Used to detect delivery address and nearby stores."
                ResourceGroup.CAMERA -> PermissionStatus.NECESSARY to "Used for visual search, barcode scanning, or reviews."
                ResourceGroup.MICROPHONE -> PermissionStatus.QUESTIONABLE to "Only needed for voice search."
                ResourceGroup.CONTACTS -> PermissionStatus.QUESTIONABLE to "Only needed for gift cards or referrals."
                else -> PermissionStatus.UNNECESSARY to "Shopping apps should not require ${group.displayName} access."
            }

            AppCategory.BROWSER -> when (group) {
                ResourceGroup.CAMERA,
                ResourceGroup.MICROPHONE,
                ResourceGroup.LOCATION_FG -> PermissionStatus.QUESTIONABLE to "Browsers request this for websites — ensure you only allow trusted sites."
                ResourceGroup.INSTALL_UNKNOWN -> PermissionStatus.QUESTIONABLE to "Allows installing downloaded APKs — revoke if you only install from Play Store."
                ResourceGroup.ALL_FILES -> PermissionStatus.QUESTIONABLE to "Broad file access isn't required for normal browsing."
                ResourceGroup.OVERLAY -> PermissionStatus.QUESTIONABLE to "Only needed for pop-up video/floating windows."
                else -> PermissionStatus.UNNECESSARY to "Web browsers should not have ${group.displayName} access."
            }

            AppCategory.PRODUCTIVITY -> when (group) {
                ResourceGroup.CAMERA,
                ResourceGroup.MICROPHONE,
                ResourceGroup.CONTACTS,
                ResourceGroup.ALL_FILES -> PermissionStatus.QUESTIONABLE to "Verify whether you actively use this feature in the app."
                ResourceGroup.LOCATION_FG,
                ResourceGroup.OVERLAY -> PermissionStatus.QUESTIONABLE to "Optional feature access — review if needed."
                else -> PermissionStatus.UNNECESSARY to "Productivity apps do not normally require ${group.displayName} access."
            }

            AppCategory.SYSTEM -> PermissionStatus.NECESSARY to "System component access."

            AppCategory.OTHER -> when (group) {
                ResourceGroup.CAMERA,
                ResourceGroup.MICROPHONE,
                ResourceGroup.LOCATION_FG,
                ResourceGroup.CONTACTS -> PermissionStatus.QUESTIONABLE to "Unclassified app category — verify this permission matches what the app does."
                ResourceGroup.OVERLAY,
                ResourceGroup.ALL_FILES,
                ResourceGroup.INSTALL_UNKNOWN -> PermissionStatus.QUESTIONABLE to "Elevated capability — revoke if you don't explicitly need it."
                ResourceGroup.SMS,
                ResourceGroup.CALL_LOG,
                ResourceGroup.LOCATION_BG,
                ResourceGroup.ACCESSIBILITY,
                ResourceGroup.DEVICE_ADMIN,
                ResourceGroup.NOTIFICATION_LISTENER -> PermissionStatus.UNNECESSARY to "Highly sensitive ${group.displayName} access in an unclassified app — inspect carefully."
            }
        }
    }

    private fun matchesAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
