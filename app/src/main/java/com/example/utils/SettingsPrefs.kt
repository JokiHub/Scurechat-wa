package com.example.utils

import android.content.Context
import android.content.SharedPreferences

enum class AppThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Terang"),
    DARK("Gelap")
}

data class UserProfile(
    val name: String = "Pengguna SecureChat",
    val email: String = "pengguna@securechat.local",
    val bio: String = "Halo! Saya menggunakan SecureChat.",
    val avatarColorIndex: Int = 4
)

data class AppSettings(
    val notificationsEnabled: Boolean = true,
    val silentMode: Boolean = false,
    val ringtone: String = "Emerald Chime",
    val enterToSend: Boolean = true,
    val readReceipts: Boolean = true,
    val appLockEnabled: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
)

object SettingsPrefs {
    private const val PREF_NAME = "securechat_settings"

    private const val KEY_NAME = "profile_name"
    private const val KEY_EMAIL = "profile_email"
    private const val KEY_BIO = "profile_bio"
    private const val KEY_AVATAR_COLOR = "profile_avatar_color"

    private const val KEY_NOTIF = "notif_enabled"
    private const val KEY_SILENT = "silent_mode"
    private const val KEY_RINGTONE = "ringtone"
    private const val KEY_ENTER_SEND = "enter_to_send"
    private const val KEY_READ_RECEIPTS = "read_receipts"
    private const val KEY_APP_LOCK = "app_lock"
    private const val KEY_THEME_MODE = "theme_mode"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadProfile(context: Context): UserProfile {
        val p = prefs(context)
        return UserProfile(
            name = p.getString(KEY_NAME, "Pengguna SecureChat") ?: "Pengguna SecureChat",
            email = p.getString(KEY_EMAIL, "pengguna@securechat.local") ?: "pengguna@securechat.local",
            bio = p.getString(KEY_BIO, "Halo! Saya menggunakan SecureChat.") ?: "Halo! Saya menggunakan SecureChat.",
            avatarColorIndex = p.getInt(KEY_AVATAR_COLOR, 4)
        )
    }

    fun saveProfile(context: Context, profile: UserProfile) {
        prefs(context).edit()
            .putString(KEY_NAME, profile.name.trim())
            .putString(KEY_EMAIL, profile.email.trim())
            .putString(KEY_BIO, profile.bio.trim())
            .putInt(KEY_AVATAR_COLOR, profile.avatarColorIndex)
            .apply()
    }

    fun loadSettings(context: Context): AppSettings {
        val p = prefs(context)
        val themeName = p.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        val themeMode = runCatching { AppThemeMode.valueOf(themeName ?: "") }
            .getOrDefault(AppThemeMode.SYSTEM)
        return AppSettings(
            notificationsEnabled = p.getBoolean(KEY_NOTIF, true),
            silentMode = p.getBoolean(KEY_SILENT, false),
            ringtone = p.getString(KEY_RINGTONE, "Emerald Chime") ?: "Emerald Chime",
            enterToSend = p.getBoolean(KEY_ENTER_SEND, true),
            readReceipts = p.getBoolean(KEY_READ_RECEIPTS, true),
            appLockEnabled = p.getBoolean(KEY_APP_LOCK, false),
            themeMode = themeMode
        )
    }

    fun saveSettings(context: Context, settings: AppSettings) {
        prefs(context).edit()
            .putBoolean(KEY_NOTIF, settings.notificationsEnabled)
            .putBoolean(KEY_SILENT, settings.silentMode)
            .putString(KEY_RINGTONE, settings.ringtone)
            .putBoolean(KEY_ENTER_SEND, settings.enterToSend)
            .putBoolean(KEY_READ_RECEIPTS, settings.readReceipts)
            .putBoolean(KEY_APP_LOCK, settings.appLockEnabled)
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .apply()
    }
}
