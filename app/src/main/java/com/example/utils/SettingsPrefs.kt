package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class AppThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Terang"),
    DARK("Gelap")
}

data class ChatThemePreset(
    val id: String,
    val name: String,
    val description: String,
    val isDark: Boolean,
    val primaryHex: Long,
    val primaryContainerHex: Long,
    val onPrimaryContainerHex: Long,
    val bubbleOutHex: Long,
    val bubbleOutTextHex: Long,
    val backgroundHex: Long,
    val surfaceHex: Long
)

val ChatThemePresets: List<ChatThemePreset> = listOf(
    ChatThemePreset(
        id = "emerald",
        name = "Emerald Segar",
        description = "Hijau toska lembut bawaan CuitCuit",
        isDark = false,
        primaryHex = 0xFF108B78,
        primaryContainerHex = 0xFFD7F7EC,
        onPrimaryContainerHex = 0xFF004D3D,
        bubbleOutHex = 0xFFD9FDD3,
        bubbleOutTextHex = 0xFF0B3B34,
        backgroundHex = 0xFFF4F7F6,
        surfaceHex = 0xFFFFFFFF
    ),
    ChatThemePreset(
        id = "ocean",
        name = "Biru Samudra",
        description = "Segar dan modern bernuansa laut",
        isDark = false,
        primaryHex = 0xFF0284C7,
        primaryContainerHex = 0xFFE0F2FE,
        onPrimaryContainerHex = 0xFF075985,
        bubbleOutHex = 0xFFBAE6FD,
        bubbleOutTextHex = 0xFF0C4A6E,
        backgroundHex = 0xFFF0F7FB,
        surfaceHex = 0xFFFFFFFF
    ),
    ChatThemePreset(
        id = "sunset",
        name = "Senja Hangat",
        description = "Koral dan oranye senja yang akrab",
        isDark = false,
        primaryHex = 0xFFEA580C,
        primaryContainerHex = 0xFFFFEDD5,
        onPrimaryContainerHex = 0xFF9A3412,
        bubbleOutHex = 0xFFFED7AA,
        bubbleOutTextHex = 0xFF7C2D12,
        backgroundHex = 0xFFFFF8F1,
        surfaceHex = 0xFFFFFFFF
    ),
    ChatThemePreset(
        id = "lavender",
        name = "Lavender Tenang",
        description = "Ungu pastel lembut dan elegan",
        isDark = false,
        primaryHex = 0xFF7C3AED,
        primaryContainerHex = 0xFFEDE9FE,
        onPrimaryContainerHex = 0xFF5B21B6,
        bubbleOutHex = 0xFFDDD6FE,
        bubbleOutTextHex = 0xFF4C1D95,
        backgroundHex = 0xFFF7F5FF,
        surfaceHex = 0xFFFFFFFF
    ),
    ChatThemePreset(
        id = "sakura",
        name = "Sakura Pastel",
        description = "Merah muda manis dan ceria",
        isDark = false,
        primaryHex = 0xFFDB2777,
        primaryContainerHex = 0xFFFCE7F3,
        onPrimaryContainerHex = 0xFF9D174D,
        bubbleOutHex = 0xFFFBCFE8,
        bubbleOutTextHex = 0xFF831843,
        backgroundHex = 0xFFFFF5F9,
        surfaceHex = 0xFFFFFFFF
    ),
    ChatThemePreset(
        id = "midnight",
        name = "Malam Gelap",
        description = "Gelap nyaman di mata saat malam",
        isDark = true,
        primaryHex = 0xFF25D366,
        primaryContainerHex = 0xFF0F3D33,
        onPrimaryContainerHex = 0xFF7FFFD4,
        bubbleOutHex = 0xFF005C4B,
        bubbleOutTextHex = 0xFFE9EDEF,
        backgroundHex = 0xFF0B141A,
        surfaceHex = 0xFF111B21
    ),
    ChatThemePreset(
        id = "pine",
        name = "Hutan Pinus",
        description = "Hijau alam tenang dan sejuk",
        isDark = false,
        primaryHex = 0xFF15803D,
        primaryContainerHex = 0xFFDCFCE7,
        onPrimaryContainerHex = 0xFF14532D,
        bubbleOutHex = 0xFFBBF7D0,
        bubbleOutTextHex = 0xFF14532D,
        backgroundHex = 0xFFF2FBF4,
        surfaceHex = 0xFFFFFFFF
    ),
    ChatThemePreset(
        id = "mocha",
        name = "Kopi Mocha",
        description = "Nuansa krem cokelat klasik hangat",
        isDark = false,
        primaryHex = 0xFF78350F,
        primaryContainerHex = 0xFFF5EBE0,
        onPrimaryContainerHex = 0xFF451A03,
        bubbleOutHex = 0xFFE6CCB2,
        bubbleOutTextHex = 0xFF3E2723,
        backgroundHex = 0xFFFAF6F1,
        surfaceHex = 0xFFFFFFFF
    ),
    ChatThemePreset(
        id = "amber",
        name = "Emas Amber",
        description = "Kuning madu cerah penuh energi",
        isDark = false,
        primaryHex = 0xFFD97706,
        primaryContainerHex = 0xFFFEF3C7,
        onPrimaryContainerHex = 0xFF78350F,
        bubbleOutHex = 0xFFFDE68A,
        bubbleOutTextHex = 0xFF78350F,
        backgroundHex = 0xFFFFFBEB,
        surfaceHex = 0xFFFFFFFF
    ),
    ChatThemePreset(
        id = "minimal",
        name = "Abu Minimalis",
        description = "Monokrom bersih dan fokus",
        isDark = false,
        primaryHex = 0xFF334155,
        primaryContainerHex = 0xFFE2E8F0,
        onPrimaryContainerHex = 0xFF0F172A,
        bubbleOutHex = 0xFFCBD5E1,
        bubbleOutTextHex = 0xFF0F172A,
        backgroundHex = 0xFFF8FAFC,
        surfaceHex = 0xFFFFFFFF
    )
)

data class CallThemePreset(
    val id: String,
    val name: String,
    val topHex: Long,
    val midHex: Long,
    val bottomHex: Long,
    val accentHex: Long,
    val bubbleAlpha: Float,
    val ringHex: Long,
    val labelHex: Long
)

val CallThemePresets: List<CallThemePreset> = listOf(
    CallThemePreset(
        id = "ocean_blue",
        name = "Biru Langit",
        topHex = 0xFF2EA7FA,
        midHex = 0xFF3E7BF5,
        bottomHex = 0xFF4B55EE,
        accentHex = 0xFF00C4E0,
        bubbleAlpha = 0.22f,
        ringHex = 0xFFF05A37,
        labelHex = 0xFFFFFFFF
    ),
    CallThemePreset(
        id = "emerald_dark",
        name = "Emerald Gelap",
        topHex = 0xFF152E26,
        midHex = 0xFF10251F,
        bottomHex = 0xFF0C1D18,
        accentHex = 0xFF25D366,
        bubbleAlpha = 0.14f,
        ringHex = 0xFF11613F,
        labelHex = 0xFF69F0AE
    ),
    CallThemePreset(
        id = "sunset_coral",
        name = "Senja Koral",
        topHex = 0xFFFF8C5A,
        midHex = 0xFFEA580C,
        bottomHex = 0xFFB93815,
        accentHex = 0xFFFACC15,
        bubbleAlpha = 0.20f,
        ringHex = 0xFFFB923C,
        labelHex = 0xFFFFEDD5
    ),
    CallThemePreset(
        id = "lavender_night",
        name = "Ungu Malam",
        topHex = 0xFF7C3AED,
        midHex = 0xFF5B21B6,
        bottomHex = 0xFF2E1065,
        accentHex = 0xFFC084FC,
        bubbleAlpha = 0.18f,
        ringHex = 0xFF9333EA,
        labelHex = 0xFFE9D5FF
    ),
    CallThemePreset(
        id = "teal_mint",
        name = "Toska CuitCuit",
        topHex = 0xFF14B8A6,
        midHex = 0xFF0D9488,
        bottomHex = 0xFF0F766E,
        accentHex = 0xFF5EEAD4,
        bubbleAlpha = 0.20f,
        ringHex = 0xFF2DD4BF,
        labelHex = 0xFFCCFBF1
    )
)

data class UserProfile(
    val name: String = "Pengguna CuitCuit",
    val username: String = "pengguna-cuitcuit",
    val email: String = "pengguna@cuitcuit.local",
    val phone: String = "+62812...",
    val bio: String = "Halo! Saya menggunakan CuitCuit.",
    val avatarUri: String? = null,
    val avatarColorIndex: Int = 4
)

data class AppSettings(
    // Notifikasi
    val notifyPrivateMessages: Boolean = true,
    val notifyGroupMessages: Boolean = true,
    val notifyCalls: Boolean = true,
    val silentMode: Boolean = false,
    // RBT
    val rbtEnabled: Boolean = false,
    val rbtUri: String? = null,
    val rbtTitle: String = "",
    // Obrolan
    val enterToSend: Boolean = true,
    val fontSizeLabel: String = "Sedang (Standar)",
    // Keamanan (PIN & sidik jari hanya berlaku saat kirim gift dan penarikan)
    val biometricEnabled: Boolean = true,
    val biometricOnOpen: Boolean = false,
    val biometricOnCiphertext: Boolean = false,
    val pinEnabled: Boolean = true,
    val pinOnOpen: Boolean = false,
    val pinOnCiphertext: Boolean = false,
    val pinCode: String = "123456",
    val googleLinked: Boolean = false,
    val googleAccountEmail: String = "",
    // Tema & Tampilan
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val themePresetId: String = "emerald",
    val chatPattern: String = "Titik-titik",
    // Tema Panggilan
    val outgoingCallThemeId: String = "ocean_blue",
    val incomingCallThemeId: String = "emerald_dark",
    // Cadangkan
    val autoBackupEnabled: Boolean = true,
    val driveBackupEnabled: Boolean = true,
    val lastBackupDate: String = "2026-12-25"
)

data class BackupRecord(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val details: String,
    val destination: String = "Google Drive"
)

object SettingsPrefs {
    private const val PREF_NAME = "securechat_settings"
    private const val GOOGLE_BINDINGS_PREF_NAME = "securechat_google_bindings"
    private const val ACTIVE_UID_PREF_NAME = "securechat_active_session"
    private const val KEY_ACTIVE_UID = "active_uid"
    private const val KEY_GOOGLE_AUTO_SYNCED = "sec_google_auto_synced"

    private const val KEY_NAME = "profile_name"
    private const val KEY_USERNAME = "profile_username"
    private const val KEY_EMAIL = "profile_email"
    private const val KEY_PHONE = "profile_phone"
    private const val KEY_BIO = "profile_bio"
    private const val KEY_AVATAR_URI = "profile_avatar_uri"
    private const val KEY_AVATAR_COLOR = "profile_avatar_color"

    private const val KEY_NOTIFY_PRIVATE = "notify_private"
    private const val KEY_NOTIFY_GROUP = "notify_group"
    private const val KEY_NOTIFY_CALLS = "notify_calls"
    private const val KEY_SILENT = "silent_mode"

    private const val KEY_RBT_ENABLED = "rbt_enabled"
    private const val KEY_RBT_URI = "rbt_uri"
    private const val KEY_RBT_TITLE = "rbt_title"

    private const val KEY_ENTER_SEND = "enter_to_send"
    private const val KEY_FONT_SIZE = "font_size_label"

    private const val KEY_BIO_ENABLED = "sec_bio_enabled"
    private const val KEY_BIO_OPEN = "sec_bio_open"
    private const val KEY_BIO_CIPHER = "sec_bio_cipher"
    private const val KEY_PIN_ENABLED = "sec_pin_enabled"
    private const val KEY_PIN_OPEN = "sec_pin_open"
    private const val KEY_PIN_CIPHER = "sec_pin_cipher"
    private const val KEY_PIN_CODE = "sec_pin_code"
    private const val KEY_GOOGLE_LINKED = "sec_google_linked"
    private const val KEY_GOOGLE_EMAIL = "sec_google_email"

    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_THEME_PRESET = "theme_preset_id"
    private const val KEY_CHAT_PATTERN = "chat_pattern"
    private const val KEY_OUTGOING_CALL_THEME = "outgoing_call_theme_id"
    private const val KEY_INCOMING_CALL_THEME = "incoming_call_theme_id"

    private const val KEY_AUTO_BACKUP = "auto_backup_enabled"
    private const val KEY_DRIVE_BACKUP = "drive_backup_enabled"
    private const val KEY_LAST_BACKUP = "last_backup_date"
    private const val KEY_BACKUP_LIST = "backup_records_json"

    private fun sanitizeUid(uid: String): String =
        uid.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")

    fun setActiveAccountUid(context: Context, uid: String?) {
        val clean = uid?.trim().orEmpty()
        context.getSharedPreferences(ACTIVE_UID_PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_UID, clean)
            .apply()
    }

    fun getActiveAccountUid(context: Context): String {
        val liveUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()?.trim().orEmpty()
        if (liveUid.isNotBlank()) return liveUid
        return context.getSharedPreferences(ACTIVE_UID_PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE_UID, "")
            .orEmpty()
            .trim()
    }

    private fun prefs(context: Context): SharedPreferences {
        val uid = getActiveAccountUid(context)
        val name = if (uid.isNotBlank()) "${PREF_NAME}_${sanitizeUid(uid)}" else PREF_NAME
        return context.getSharedPreferences(name, Context.MODE_PRIVATE)
    }

    private fun googleBindingsPrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(GOOGLE_BINDINGS_PREF_NAME, Context.MODE_PRIVATE)

    private fun normalizeEmail(email: String): String = email.trim().lowercase()

    fun getGoogleEmailOwnerUid(context: Context, email: String): String? {
        val key = normalizeEmail(email)
        if (key.isBlank()) return null
        return googleBindingsPrefs(context).getString(key, null)?.takeIf { it.isNotBlank() }
    }

    /**
     * Memastikan 1 akun Google hanya terhubung ke 1 akun aplikasi (UID).
     * Mengembalikan false jika email sudah dipakai oleh UID lain di perangkat ini.
     */
    fun tryLinkGoogleEmail(context: Context, email: String, uid: String = getActiveAccountUid(context)): Boolean {
        val key = normalizeEmail(email)
        val cleanUid = uid.trim()
        if (key.isBlank() || cleanUid.isBlank()) return false
        val bindings = googleBindingsPrefs(context)
        val existingOwner = bindings.getString(key, null)?.takeIf { it.isNotBlank() }
        if (existingOwner != null && existingOwner != cleanUid) {
            return false
        }
        // Lepas tautan email Google lama milik UID ini jika berbeda
        val editor = bindings.edit()
        for ((boundEmail, owner) in bindings.all) {
            if (owner == cleanUid && boundEmail != key) {
                editor.remove(boundEmail)
            }
        }
        editor.putString(key, cleanUid).apply()
        return true
    }

    fun unlinkGoogleEmailFromAccount(context: Context, uid: String = getActiveAccountUid(context)) {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return
        val bindings = googleBindingsPrefs(context)
        val editor = bindings.edit()
        for ((boundEmail, owner) in bindings.all) {
            if (owner == cleanUid) {
                editor.remove(boundEmail)
            }
        }
        editor.apply()
    }

    /**
     * Sinkronisasi status keamanan Google sesuai metode login akun:
     * - Login Google: otomatis terhubung & aktif untuk UID tersebut.
     * - Login/Daftar Nomor HP: default nonaktif (harus dihubungkan manual per akun).
     */
    fun syncGoogleLinkForAuthUser(context: Context, user: FirebaseUser): AppSettings {
        val uid = user.uid.trim()
        setActiveAccountUid(context, uid)
        val accountPrefs = context.getSharedPreferences("${PREF_NAME}_${sanitizeUid(uid)}", Context.MODE_PRIVATE)
        val isGoogleProvider = user.providerData.any { it.providerId == "google.com" }
        val userEmail = user.email?.trim().orEmpty()

        if (isGoogleProvider && userEmail.isNotBlank()) {
            val linkedOk = tryLinkGoogleEmail(context, userEmail, uid)
            if (linkedOk) {
                accountPrefs.edit()
                    .putBoolean(KEY_GOOGLE_LINKED, true)
                    .putString(KEY_GOOGLE_EMAIL, userEmail)
                    .putBoolean(KEY_GOOGLE_AUTO_SYNCED, true)
                    .apply()
            } else {
                accountPrefs.edit()
                    .putBoolean(KEY_GOOGLE_LINKED, false)
                    .putString(KEY_GOOGLE_EMAIL, "")
                    .putBoolean(KEY_GOOGLE_AUTO_SYNCED, true)
                    .apply()
            }
        } else {
            // Login/daftar via nomor HP: jangan pernah aktifkan otomatis dari sesi lain.
            // Jika belum pernah dihubungkan manual pada UID ini, pastikan status nonaktif.
            val hasManualSync = accountPrefs.getBoolean(KEY_GOOGLE_AUTO_SYNCED, false)
            if (!hasManualSync) {
                accountPrefs.edit()
                    .putBoolean(KEY_GOOGLE_LINKED, false)
                    .putString(KEY_GOOGLE_EMAIL, "")
                    .putBoolean(KEY_GOOGLE_AUTO_SYNCED, true)
                    .apply()
            }
        }
        return loadSettings(context)
    }

    fun loadProfile(context: Context): UserProfile {
        val p = prefs(context)
        return UserProfile(
            name = p.getString(KEY_NAME, "Pengguna CuitCuit") ?: "Pengguna CuitCuit",
            username = p.getString(KEY_USERNAME, "pengguna-cuitcuit") ?: "pengguna-cuitcuit",
            email = p.getString(KEY_EMAIL, "pengguna@cuitcuit.local") ?: "pengguna@cuitcuit.local",
            phone = p.getString(KEY_PHONE, "+62812...") ?: "+62812...",
            bio = p.getString(KEY_BIO, "Halo! Saya menggunakan CuitCuit.") ?: "Halo! Saya menggunakan CuitCuit.",
            avatarUri = p.getString(KEY_AVATAR_URI, null)?.takeIf { it.isNotBlank() },
            avatarColorIndex = p.getInt(KEY_AVATAR_COLOR, 4)
        )
    }

    fun saveProfile(context: Context, profile: UserProfile) {
        prefs(context).edit()
            .putString(KEY_NAME, profile.name.trim())
            .putString(KEY_USERNAME, profile.username.trim())
            .putString(KEY_EMAIL, profile.email.trim())
            .putString(KEY_PHONE, profile.phone.trim())
            .putString(KEY_BIO, profile.bio.trim())
            .putString(KEY_AVATAR_URI, profile.avatarUri ?: "")
            .putInt(KEY_AVATAR_COLOR, profile.avatarColorIndex)
            .apply()
    }

    fun loadSettings(context: Context): AppSettings {
        val p = prefs(context)
        val themeName = p.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        val themeMode = runCatching { AppThemeMode.valueOf(themeName ?: "") }
            .getOrDefault(AppThemeMode.SYSTEM)
        val presetId = p.getString(KEY_THEME_PRESET, "emerald") ?: "emerald"
        return AppSettings(
            notifyPrivateMessages = p.getBoolean(KEY_NOTIFY_PRIVATE, true),
            notifyGroupMessages = p.getBoolean(KEY_NOTIFY_GROUP, true),
            notifyCalls = p.getBoolean(KEY_NOTIFY_CALLS, true),
            silentMode = p.getBoolean(KEY_SILENT, false),
            rbtEnabled = p.getBoolean(KEY_RBT_ENABLED, false),
            rbtUri = p.getString(KEY_RBT_URI, null)?.takeIf { it.isNotBlank() },
            rbtTitle = p.getString(KEY_RBT_TITLE, "") ?: "",
            enterToSend = p.getBoolean(KEY_ENTER_SEND, true),
            fontSizeLabel = p.getString(KEY_FONT_SIZE, "Sedang (Standar)") ?: "Sedang (Standar)",
            biometricEnabled = p.getBoolean(KEY_BIO_ENABLED, true),
            biometricOnOpen = false,
            biometricOnCiphertext = false,
            pinEnabled = p.getBoolean(KEY_PIN_ENABLED, true),
            pinOnOpen = false,
            pinOnCiphertext = false,
            pinCode = p.getString(KEY_PIN_CODE, "123456") ?: "123456",
            googleLinked = p.getBoolean(KEY_GOOGLE_LINKED, false),
            googleAccountEmail = p.getString(KEY_GOOGLE_EMAIL, "") ?: "",
            themeMode = themeMode,
            themePresetId = presetId,
            chatPattern = p.getString(KEY_CHAT_PATTERN, "Titik-titik") ?: "Titik-titik",
            outgoingCallThemeId = p.getString(KEY_OUTGOING_CALL_THEME, "ocean_blue") ?: "ocean_blue",
            incomingCallThemeId = p.getString(KEY_INCOMING_CALL_THEME, "emerald_dark") ?: "emerald_dark",
            autoBackupEnabled = p.getBoolean(KEY_AUTO_BACKUP, true),
            driveBackupEnabled = p.getBoolean(KEY_DRIVE_BACKUP, true),
            lastBackupDate = p.getString(KEY_LAST_BACKUP, "2026-12-25") ?: "2026-12-25"
        )
    }

    fun saveSettings(context: Context, settings: AppSettings) {
        prefs(context).edit()
            .putBoolean(KEY_NOTIFY_PRIVATE, settings.notifyPrivateMessages)
            .putBoolean(KEY_NOTIFY_GROUP, settings.notifyGroupMessages)
            .putBoolean(KEY_NOTIFY_CALLS, settings.notifyCalls)
            .putBoolean(KEY_SILENT, settings.silentMode)
            .putBoolean(KEY_RBT_ENABLED, settings.rbtEnabled)
            .putString(KEY_RBT_URI, settings.rbtUri ?: "")
            .putString(KEY_RBT_TITLE, settings.rbtTitle.trim())
            .putBoolean(KEY_ENTER_SEND, settings.enterToSend)
            .putString(KEY_FONT_SIZE, settings.fontSizeLabel)
            .putBoolean(KEY_BIO_ENABLED, settings.biometricEnabled)
            .putBoolean(KEY_BIO_OPEN, false)
            .putBoolean(KEY_BIO_CIPHER, false)
            .putBoolean(KEY_PIN_ENABLED, settings.pinEnabled)
            .putBoolean(KEY_PIN_OPEN, false)
            .putBoolean(KEY_PIN_CIPHER, false)
            .putString(KEY_PIN_CODE, settings.pinCode)
            .putBoolean(KEY_GOOGLE_LINKED, settings.googleLinked)
            .putString(KEY_GOOGLE_EMAIL, settings.googleAccountEmail.trim())
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putString(KEY_THEME_PRESET, settings.themePresetId)
            .putString(KEY_CHAT_PATTERN, settings.chatPattern)
            .putString(KEY_OUTGOING_CALL_THEME, settings.outgoingCallThemeId)
            .putString(KEY_INCOMING_CALL_THEME, settings.incomingCallThemeId)
            .putBoolean(KEY_AUTO_BACKUP, settings.autoBackupEnabled)
            .putBoolean(KEY_DRIVE_BACKUP, settings.driveBackupEnabled)
            .putString(KEY_LAST_BACKUP, settings.lastBackupDate)
            .apply()
    }

    private fun defaultBackups(): List<BackupRecord> = listOf(
        BackupRecord(
            title = "25 Des 2026, 00.01 • Otomatis 00.00",
            details = "26 pesan pribadi • 6 pesan grup • 12 file/voice/video • 43 log panggilan"
        ),
        BackupRecord(
            title = "24 Des 2026, 00.03 • Otomatis 00.00",
            details = "24 pesan pribadi • 4 pesan grup • 11 file/voice/video • 43 log panggilan"
        ),
        BackupRecord(
            title = "23 Des 2026, 00.01 • Otomatis 00.00",
            details = "22 pesan pribadi • 2 pesan grup • 10 file/voice/video • 31 log panggilan"
        )
    )

    fun loadBackups(context: Context): List<BackupRecord> {
        val raw = prefs(context).getString(KEY_BACKUP_LIST, null) ?: return defaultBackups().also {
            saveBackups(context, it)
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        BackupRecord(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title", "Cadangan Lokal"),
                            details = o.optString("details", "Room Database terenkripsi"),
                            destination = o.optString("destination", "Google Drive")
                        )
                    )
                }
            }
        }.getOrElse { defaultBackups() }
    }

    fun saveBackups(context: Context, list: List<BackupRecord>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("details", b.details)
                    put("destination", b.destination)
                }
            )
        }
        prefs(context).edit().putString(KEY_BACKUP_LIST, arr.toString()).apply()
    }

    fun nowBackupTitle(isManual: Boolean = true): String {
        val fmt = SimpleDateFormat("dd MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID"))
        return "${fmt.format(Date())} • ${if (isManual) "Manual" else "Otomatis 00.00"}"
    }

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun getPreset(presetId: String): ChatThemePreset =
        ChatThemePresets.find { it.id == presetId } ?: ChatThemePresets.first()

    fun getCallTheme(themeId: String): CallThemePreset =
        CallThemePresets.find { it.id == themeId } ?: CallThemePresets.first()
}
