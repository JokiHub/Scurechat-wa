package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.AvatarColors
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
    onThemePresetChange: (String) -> Unit = {},
    totalContacts: Int = 0,
    onLogout: () -> Unit = {},
    onUpdateProfile: (UserProfile, () -> Unit) -> Unit = { _, cb -> cb() }
) {
    val context = LocalContext.current
    val activeUid = remember { SettingsPrefs.getActiveAccountUid(context) }
    var profile by remember(activeUid) { mutableStateOf(SettingsPrefs.loadProfile(context)) }
    var settings by remember(activeUid) { mutableStateOf(SettingsPrefs.loadSettings(context)) }
    var activeDialog by remember { mutableStateOf<SettingsDialogType?>(null) }

    val avatarColor = AvatarColors[profile.avatarColorIndex.coerceIn(0, AvatarColors.lastIndex)]
    val initial = profile.name.trim().take(1).uppercase().ifEmpty { "C" }
    val activePreset = SettingsPrefs.getPreset(settings.themePresetId)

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
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    if (!profile.avatarUri.isNullOrBlank()) {
                        AsyncImage(
                            model = Uri.parse(profile.avatarUri),
                            contentDescription = "Foto Profil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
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

        // Core 7 Personal Settings Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsMenuRow(
                    icon = Icons.Outlined.PersonOutline,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    title = "Profil & Akun",
                    subtitle = "@${profile.username}",
                    onClick = { activeDialog = SettingsDialogType.EDIT_PROFILE }
                )
                HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

                SettingsMenuRow(
                    icon = Icons.Outlined.Notifications,
                    iconTint = Color(0xFF2563EB),
                    iconBg = Color(0xFF2563EB).copy(alpha = 0.14f),
                    title = "Notifikasi & Mode Senyap",
                    subtitle = if (settings.silentMode) "Mode senyap global aktif" else "Notifikasi aktif",
                    onClick = { activeDialog = SettingsDialogType.NOTIFICATIONS }
                )
                HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

                SettingsMenuRow(
                    icon = Icons.Outlined.MusicNote,
                    iconTint = Color(0xFFE11D48),
                    iconBg = Color(0xFFE11D48).copy(alpha = 0.14f),
                    title = "Nada Dering Pribadi (RBT)",
                    subtitle = if (settings.rbtEnabled && settings.rbtTitle.isNotBlank()) settings.rbtTitle else if (settings.rbtEnabled) "Aktif" else "Nonaktif",
                    onClick = { activeDialog = SettingsDialogType.RINGTONE }
                )
                HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

                SettingsMenuRow(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    title = "Obrolan",
                    subtitle = "Ukuran teks: ${settings.fontSizeLabel}",
                    onClick = { activeDialog = SettingsDialogType.CHAT }
                )
                HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

                SettingsMenuRow(
                    icon = Icons.Outlined.Shield,
                    iconTint = Color(0xFFD97706),
                    iconBg = Color(0xFFD97706).copy(alpha = 0.14f),
                    title = "Keamanan & Akun Google",
                    subtitle = buildString {
                        append(
                            when {
                                settings.biometricEnabled && settings.pinEnabled -> "Sidik Jari & PIN • Gift & Penarikan"
                                settings.biometricEnabled -> "Sidik Jari • Gift & Penarikan"
                                settings.pinEnabled -> "PIN 6 Digit • Gift & Penarikan"
                                else -> "AES-256 Aktif"
                            }
                        )
                        if (settings.googleLinked) append(" • Google Terhubung")
                    },
                    onClick = { activeDialog = SettingsDialogType.SECURITY }
                )
                HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

                SettingsMenuRow(
                    icon = Icons.Outlined.Palette,
                    iconTint = Color(0xFF9333EA),
                    iconBg = Color(0xFF9333EA).copy(alpha = 0.14f),
                    title = "Tema & Tampilan Chat",
                    subtitle = "${activePreset.name} • ${settings.chatPattern}",
                    onClick = { activeDialog = SettingsDialogType.THEME }
                )
                HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

                SettingsMenuRow(
                    icon = Icons.Outlined.Storage,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    iconBg = MaterialTheme.colorScheme.surfaceVariant,
                    title = "Cadangkan",
                    subtitle = if (settings.driveBackupEnabled && settings.googleLinked) {
                        "Google Drive • ${settings.lastBackupDate}"
                    } else if (settings.autoBackupEnabled) {
                        "Otomatis 00.00 • ${settings.lastBackupDate}"
                    } else {
                        "Manual • ${settings.lastBackupDate}"
                    },
                    onClick = { activeDialog = SettingsDialogType.BACKUP }
                )
            }
        }

        Text(
            text = "CuitCuit v1.0.0 • Enkripsi End-to-End Lokal (AES-256)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 4.dp, bottom = 12.dp)
        )
    }

    when (activeDialog) {
        SettingsDialogType.EDIT_PROFILE -> {
            ProfileAccountDialog(
                profile = profile,
                onDismiss = { activeDialog = null },
                onSave = { updated ->
                    onUpdateProfile(updated) {
                        profile = updated
                        Toast.makeText(context, "Profil disimpan ke database", Toast.LENGTH_SHORT).show()
                        activeDialog = null
                    }
                }
            )
        }
        SettingsDialogType.NOTIFICATIONS -> {
            NotificationSettingsDialog(
                settings = settings,
                onDismiss = { activeDialog = null },
                onSave = { updated ->
                    settings = updated
                    SettingsPrefs.saveSettings(context, updated)
                    Toast.makeText(context, "Pengaturan notifikasi disimpan", Toast.LENGTH_SHORT).show()
                    activeDialog = null
                }
            )
        }
        SettingsDialogType.RINGTONE -> {
            RbtSettingsDialog(
                settings = settings,
                onDismiss = { activeDialog = null },
                onSave = { updated ->
                    settings = updated
                    SettingsPrefs.saveSettings(context, updated)
                    Toast.makeText(context, "Pengaturan RBT disimpan", Toast.LENGTH_SHORT).show()
                    activeDialog = null
                }
            )
        }
        SettingsDialogType.CHAT -> {
            ChatSettingsDialog(
                settings = settings,
                onDismiss = { activeDialog = null },
                onSave = { updated ->
                    settings = updated
                    SettingsPrefs.saveSettings(context, updated)
                    Toast.makeText(context, "Pengaturan obrolan disimpan", Toast.LENGTH_SHORT).show()
                    activeDialog = null
                }
            )
        }
        SettingsDialogType.SECURITY -> {
            SecuritySettingsDialog(
                settings = settings,
                onDismiss = { activeDialog = null },
                onSave = { updated ->
                    settings = updated
                    SettingsPrefs.saveSettings(context, updated)
                }
            )
        }
        SettingsDialogType.THEME -> {
            ThemeSettingsDialog(
                settings = settings,
                onDismiss = { activeDialog = null },
                onSave = { updated ->
                    settings = updated
                    SettingsPrefs.saveSettings(context, updated)
                    onThemePresetChange(updated.themePresetId)
                    Toast.makeText(context, "Tema diterapkan", Toast.LENGTH_SHORT).show()
                    activeDialog = null
                }
            )
        }
        SettingsDialogType.BACKUP -> {
            BackupSettingsDialog(
                settings = settings,
                onDismiss = { activeDialog = null },
                onUpdateSettings = { updated ->
                    settings = updated
                    SettingsPrefs.saveSettings(context, updated)
                },
                onOpenGoogleSecurity = {
                    activeDialog = SettingsDialogType.SECURITY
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
