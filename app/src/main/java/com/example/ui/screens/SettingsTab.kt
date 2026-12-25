package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AvatarColors
import com.example.utils.AppSettings
import com.example.utils.AppThemeMode
import com.example.utils.SettingsPrefs
import com.example.utils.UserProfile

private enum class SettingsDialogType {
    EDIT_PROFILE,
    NOTIFICATIONS,
    RINGTONE,
    CHAT,
    SECURITY,
    THEME,
    BACKUP
}

@Composable
fun SettingsTab(
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    onOpenGroupSettings: () -> Unit = {},
    onOpenPageSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    var profile by remember { mutableStateOf(SettingsPrefs.loadProfile(context)) }
    var settings by remember { mutableStateOf(SettingsPrefs.loadSettings(context)) }
    var activeDialog by remember { mutableStateOf<SettingsDialogType?>(null) }

    val avatarColor = AvatarColors[profile.avatarColorIndex.coerceIn(0, AvatarColors.lastIndex)]
    val initial = profile.name.trim().take(1).uppercase().ifEmpty { "S" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Pengaturan",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
        )

        // Profile Summary Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { activeDialog = SettingsDialogType.EDIT_PROFILE }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${profile.email} • ${profile.bio}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Edit Profil",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Grouped Menu Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsMenuRow(
                    icon = Icons.Outlined.PersonOutline,
                    iconTint = Color(0xFF00897B),
                    iconBg = Color(0xFFE0F2F1),
                    title = "Profil & Akun",
                    subtitle = profile.name,
                    onClick = { activeDialog = SettingsDialogType.EDIT_PROFILE }
                )
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                SettingsMenuRow(
                    icon = Icons.Outlined.Notifications,
                    iconTint = Color(0xFF2563EB),
                    iconBg = Color(0xFFE8F0FE),
                    title = "Notifikasi & Mode Senyap",
                    subtitle = if (settings.silentMode) "Mode senyap aktif" else if (settings.notificationsEnabled) "Aktif" else "Nonaktif",
                    onClick = { activeDialog = SettingsDialogType.NOTIFICATIONS }
                )
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                SettingsMenuRow(
                    icon = Icons.Outlined.MusicNote,
                    iconTint = Color(0xFFE11D48),
                    iconBg = Color(0xFFFCE7F3),
                    title = "Nada Dering Pribadi (RBT)",
                    subtitle = settings.ringtone,
                    onClick = { activeDialog = SettingsDialogType.RINGTONE }
                )
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                SettingsMenuRow(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    iconTint = Color(0xFF16A34A),
                    iconBg = Color(0xFFDCFCE7),
                    title = "Obrolan",
                    subtitle = if (settings.readReceipts) "Laporan baca aktif" else "Laporan baca nonaktif",
                    onClick = { activeDialog = SettingsDialogType.CHAT }
                )
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                SettingsMenuRow(
                    icon = Icons.Outlined.Groups,
                    iconTint = Color(0xFF0D9488),
                    iconBg = Color(0xFFCCFBF1),
                    title = "Pengaturan Grup",
                    subtitle = "Kelola nama, URL, privasi & banner grup",
                    onClick = onOpenGroupSettings
                )
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                SettingsMenuRow(
                    icon = Icons.Outlined.Flag,
                    iconTint = Color(0xFF0284C7),
                    iconBg = Color(0xFFE0F2FE),
                    title = "Pengaturan Halaman (FP)",
                    subtitle = "Kelola halaman publik, kategori & promosi",
                    onClick = onOpenPageSettings
                )
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                SettingsMenuRow(
                    icon = Icons.Outlined.Shield,
                    iconTint = Color(0xFFD97706),
                    iconBg = Color(0xFFFEF3C7),
                    title = "Keamanan & Enkripsi Lokal",
                    subtitle = if (settings.appLockEnabled) "AES-256 • Kunci app aktif" else "AES-256 aktif",
                    onClick = { activeDialog = SettingsDialogType.SECURITY }
                )
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                SettingsMenuRow(
                    icon = Icons.Outlined.Palette,
                    iconTint = Color(0xFF9333EA),
                    iconBg = Color(0xFFF3E8FF),
                    title = "Tema & Tampilan Chat",
                    subtitle = settings.themeMode.label,
                    onClick = { activeDialog = SettingsDialogType.THEME }
                )
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                SettingsMenuRow(
                    icon = Icons.Outlined.Storage,
                    iconTint = Color(0xFF475569),
                    iconBg = Color(0xFFF1F5F9),
                    title = "Cadangkan",
                    subtitle = "Room Database lokal (Zero Cloud)",
                    onClick = { activeDialog = SettingsDialogType.BACKUP }
                )
            }
        }

        // Subtle Footer Info
        Text(
            text = "SecureChat v1.0.0 • Enkripsi End-to-End Lokal (AES-256)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 4.dp, bottom = 12.dp)
        )
    }

    // Dialog Handlers
    when (activeDialog) {
        SettingsDialogType.EDIT_PROFILE -> {
            EditProfileDialog(
                profile = profile,
                onDismiss = { activeDialog = null },
                onSave = { updated ->
                    profile = updated
                    SettingsPrefs.saveProfile(context, updated)
                    activeDialog = null
                }
            )
        }
        SettingsDialogType.NOTIFICATIONS -> {
            var notifEnabled by remember { mutableStateOf(settings.notificationsEnabled) }
            var silentMode by remember { mutableStateOf(settings.silentMode) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Notifikasi & Mode Senyap") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingSwitchRow(
                            title = "Notifikasi Pesan",
                            subtitle = "Tampilkan peringatan saat pesan baru masuk",
                            checked = notifEnabled,
                            onCheckedChange = { notifEnabled = it }
                        )
                        SettingSwitchRow(
                            title = "Mode Senyap",
                            subtitle = "Bisukan suara notifikasi dan panggilan lokal",
                            checked = silentMode,
                            onCheckedChange = { silentMode = it }
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val updated = settings.copy(
                                notificationsEnabled = notifEnabled,
                                silentMode = silentMode
                            )
                            settings = updated
                            SettingsPrefs.saveSettings(context, updated)
                            activeDialog = null
                        }
                    ) {
                        Text("Simpan")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Batal") }
                }
            )
        }
        SettingsDialogType.RINGTONE -> {
            val ringtones = listOf("Emerald Chime", "Secure Pulse", "Soft Drop", "Classic Bell", "Hening")
            var selected by remember { mutableStateOf(settings.ringtone) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Nada Dering Pribadi (RBT)") },
                text = {
                    Column {
                        ringtones.forEach { tone ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selected = tone }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected == tone,
                                    onClick = { selected = tone }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tone, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val updated = settings.copy(ringtone = selected)
                            settings = updated
                            SettingsPrefs.saveSettings(context, updated)
                            activeDialog = null
                        }
                    ) {
                        Text("Pilih")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Batal") }
                }
            )
        }
        SettingsDialogType.CHAT -> {
            var enterToSend by remember { mutableStateOf(settings.enterToSend) }
            var readReceipts by remember { mutableStateOf(settings.readReceipts) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Pengaturan Obrolan") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingSwitchRow(
                            title = "Enter untuk Kirim",
                            subtitle = "Tekan tombol Enter keyboard untuk mengirim pesan",
                            checked = enterToSend,
                            onCheckedChange = { enterToSend = it }
                        )
                        SettingSwitchRow(
                            title = "Laporan Baca (Centang Biru)",
                            subtitle = "Tampilkan status pesan telah dibaca",
                            checked = readReceipts,
                            onCheckedChange = { readReceipts = it }
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val updated = settings.copy(
                                enterToSend = enterToSend,
                                readReceipts = readReceipts
                            )
                            settings = updated
                            SettingsPrefs.saveSettings(context, updated)
                            activeDialog = null
                        }
                    ) {
                        Text("Simpan")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Batal") }
                }
            )
        }
        SettingsDialogType.SECURITY -> {
            var appLock by remember { mutableStateOf(settings.appLockEnabled) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Keamanan & Enkripsi Lokal") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Pesan, status, dan panggilan dienkripsi secara lokal menggunakan AES-256 tanpa dikirim ke server cloud pihak ketiga.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingSwitchRow(
                            title = "Kunci Aplikasi",
                            subtitle = "Aktifkan preferensi penguncian lokal saat membuka SecureChat",
                            checked = appLock,
                            onCheckedChange = { appLock = it }
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val updated = settings.copy(appLockEnabled = appLock)
                            settings = updated
                            SettingsPrefs.saveSettings(context, updated)
                            activeDialog = null
                        }
                    ) {
                        Text("Simpan")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Tutup") }
                }
            )
        }
        SettingsDialogType.THEME -> {
            var selectedTheme by remember { mutableStateOf(settings.themeMode) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Tema & Tampilan Chat") },
                text = {
                    Column {
                        AppThemeMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedTheme = mode }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedTheme == mode,
                                    onClick = { selectedTheme = mode }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(mode.label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val updated = settings.copy(themeMode = selectedTheme)
                            settings = updated
                            SettingsPrefs.saveSettings(context, updated)
                            onThemeModeChange(selectedTheme)
                            activeDialog = null
                        }
                    ) {
                        Text("Terapkan")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Batal") }
                }
            )
        }
        SettingsDialogType.BACKUP -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Cadangkan & Penyimpanan Lokal") },
                text = {
                    Text(
                        "Semua data SecureChat tersimpan eksklusif di Room Database lokal perangkat Anda (Zero Cloud Backup). Demi keamanan maksimal, pencadangan otomatis ke cloud dinonaktifkan.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Mengerti") }
                }
            )
        }
        null -> Unit
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(21.dp),
                tint = iconTint
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var email by remember { mutableStateOf(profile.email) }
    var bio by remember { mutableStateOf(profile.bio) }
    var colorIndex by remember { mutableStateOf(profile.avatarColorIndex.coerceIn(0, AvatarColors.lastIndex)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profil") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(AvatarColors[colorIndex]),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = name.trim().take(1).uppercase().ifEmpty { "S" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    AvatarColors.take(6).forEachIndexed { idx, color ->
                        val isSelected = idx == colorIndex
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { colorIndex = idx }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Profil") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email / ID Lokal") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Info / Status") },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeName = name.trim().ifEmpty { "Pengguna SecureChat" }
                    onSave(
                        UserProfile(
                            name = safeName,
                            email = email.trim().ifEmpty { "pengguna@securechat.local" },
                            bio = bio.trim().ifEmpty { "Halo! Saya menggunakan SecureChat." },
                            avatarColorIndex = colorIndex
                        )
                    )
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
