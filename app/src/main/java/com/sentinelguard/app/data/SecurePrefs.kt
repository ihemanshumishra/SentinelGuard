package com.sentinelguard.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurePrefs(context: Context) {

    private val prefs: SharedPreferences = createEncryptedPrefs(context)

    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Throwable) {
            // Fallback only if hardware keystore fails on certain OEM ROMs
            context.getSharedPreferences("${PREFS_NAME}_fallback", Context.MODE_PRIVATE)
        }
    }

    fun getVirusTotalApiKey(): String = prefs.getString(KEY_VT_API, "")?.trim().orEmpty()

    fun setVirusTotalApiKey(key: String) {
        prefs.edit().putString(KEY_VT_API, key.trim()).apply()
    }

    fun getIncludeAllSystemApps(): Boolean = prefs.getBoolean(KEY_INCLUDE_SYSTEM, false)

    fun setIncludeAllSystemApps(include: Boolean) {
        prefs.edit().putBoolean(KEY_INCLUDE_SYSTEM, include).apply()
    }

    companion object {
        private const val PREFS_NAME = "sentinel_guard_secure_prefs"
        private const val KEY_VT_API = "virustotal_api_key"
        private const val KEY_INCLUDE_SYSTEM = "include_all_system_apps"
    }
}
