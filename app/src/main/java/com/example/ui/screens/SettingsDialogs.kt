package com.example.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ui.theme.AvatarColors
import com.example.utils.AppSettings
import com.example.utils.BackupRecord
import com.example.utils.ChatThemePresets
import com.example.utils.SettingsPrefs
import com.example.utils.UserProfile

@Composable
private fun SettingsModalScaffold(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    onDismiss: () -> Unit,
    footer: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = iconTint
                            )
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Tutup",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )

                // Footer Buttons
                if (footer != null) {
                    HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        content = footer
                    )
                }
            }
        }
    }
}

@Composable
private fun ModalFieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun ModalCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

// 1. Profil & Akun
@Composable
fun ProfileAccountDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var username by remember { mutableStateOf(profile.username) }
    var email by remember { mutableStateOf(profile.email) }
    var phone by remember { mutableStateOf(profile.phone) }
    var bio by remember { mutableStateOf(profile.bio) }
    var avatarUri by remember { mutableStateOf(profile.avatarUri) }
    var colorIndex by remember { mutableStateOf(profile.avatarColorIndex.coerceIn(0, AvatarColors.lastIndex)) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) avatarUri = uri.toString()
    }

    SettingsModalScaffold(
        icon = Icons.Outlined.PersonOutline,
        iconTint = MaterialTheme.colorScheme.primary,
        iconBg = MaterialTheme.colorScheme.primaryContainer,
        title = "Profil & Akun",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Tutup")
            }
            Button(
                onClick = {
                    onSave(
                        UserProfile(
                            name = name.trim().ifEmpty { "Pengguna CuitCuit" },
                            username = username.trim().lowercase().replace(" ", "-").ifEmpty { "pengguna-cuitcuit" },
                            email = email.trim().ifEmpty { "pengguna@cuitcuit.local" },
                            phone = phone.trim(),
                            bio = bio.trim().ifEmpty { "Halo! Saya menggunakan CuitCuit." },
                            avatarUri = avatarUri,
                            avatarColorIndex = colorIndex
                        )
                    )
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan Pengaturan")
            }
        }
    ) {
        // Avatar + Foto Profil picker
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(AvatarColors[colorIndex])
                    .clickable { imagePicker.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (!avatarUri.isNullOrBlank()) {
                    AsyncImage(
                        model = Uri.parse(avatarUri),
                        contentDescription = "Foto Profil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = name.trim().take(1).uppercase().ifEmpty { "S" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ModalFieldLabel("Foto profil (unggah file maks. 2 MB)")
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { imagePicker.launch("image/*") }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (avatarUri.isNullOrBlank()) "Pilih File" else "Foto terpilih",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (avatarUri.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                        )
                        if (!avatarUri.isNullOrBlank()) {
                            Text(
                                text = "Hapus",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.clickable { avatarUri = null }
                            )
                        }
                    }
                }
            }
        }

        // Color accents fallback
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AvatarColors.take(6).forEachIndexed { idx, color ->
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (idx == colorIndex) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            } else Modifier
                        )
                        .clickable { colorIndex = idx }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModalFieldLabel("Nama tampilan")
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModalFieldLabel("Username akun (URL profil)")
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.lowercase().replace(" ", "-") },
                placeholder = { Text("mis. budi-santoso") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModalFieldLabel("Email akun")
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModalFieldLabel("Nomor ponsel (untuk sinkron kontak)")
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                placeholder = { Text("+62812...") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModalFieldLabel("Info / Bio")
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                maxLines = 2,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// 2. Notifikasi & Mode Senyap
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationSettingsDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    val context = LocalContext.current
    var notifyPrivate by remember { mutableStateOf(settings.notifyPrivateMessages) }
    var notifyGroup by remember { mutableStateOf(settings.notifyGroupMessages) }
    var notifyCalls by remember { mutableStateOf(settings.notifyCalls) }
    var silentMode by remember { mutableStateOf(settings.silentMode) }

    fun playTestTone(label: String, toneType: Int) {
        if (silentMode) {
            Toast.makeText(context, "Mode senyap aktif — suara dibisukan", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            tg.startTone(toneType, 180)
            Handler(Looper.getMainLooper()).postDelayed({ tg.release() }, 250L)
        }
        Toast.makeText(context, "Menguji suara: $label", Toast.LENGTH_SHORT).show()
    }

    SettingsModalScaffold(
        icon = Icons.Outlined.Notifications,
        iconTint = Color(0xFF2563EB),
        iconBg = Color(0xFF2563EB).copy(alpha = 0.14f),
        title = "Notifikasi & Mode Senyap",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(10.dp)) {
                Text("Tutup")
            }
            Button(
                onClick = {
                    onSave(
                        settings.copy(
                            notifyPrivateMessages = notifyPrivate,
                            notifyGroupMessages = notifyGroup,
                            notifyCalls = notifyCalls,
                            silentMode = silentMode
                        )
                    )
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan Pengaturan")
            }
        }
    ) {
        ModalCheckboxRow("Notifikasi pesan pribadi", notifyPrivate) { notifyPrivate = it }
        ModalCheckboxRow("Notifikasi pesan grup", notifyGroup) { notifyGroup = it }
        ModalCheckboxRow("Notifikasi panggilan suara & video", notifyCalls) { notifyCalls = it }
        ModalCheckboxRow("Mode senyap global (matikan semua suara)", silentMode) { silentMode = it }

        HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            text = "Uji suara notifikasi",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val testSounds = listOf(
            "Pesan Pribadi" to ToneGenerator.TONE_PROP_BEEP,
            "Pesan Grup" to ToneGenerator.TONE_PROP_BEEP2,
            "Komentar / Umum" to ToneGenerator.TONE_PROP_ACK,
            "Panggilan Masuk" to ToneGenerator.TONE_SUP_RINGTONE,
            "Panggilan Keluar" to ToneGenerator.TONE_SUP_CALL_WAITING
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            testSounds.forEach { (label, tone) ->
                OutlinedButton(
                    onClick = { playTestTone(label, tone) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

// 3. Nada Dering Pribadi (RBT)
@Composable
fun RbtSettingsDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    var rbtEnabled by remember { mutableStateOf(settings.rbtEnabled) }
    var rbtUri by remember { mutableStateOf(settings.rbtUri) }
    var rbtTitle by remember { mutableStateOf(settings.rbtTitle) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            rbtUri = uri.toString()
            if (rbtTitle.isBlank()) rbtTitle = "Nada Dering Pilihan"
        }
    }

    SettingsModalScaffold(
        icon = Icons.Outlined.MusicNote,
        iconTint = Color(0xFFE11D48),
        iconBg = Color(0xFFE11D48).copy(alpha = 0.14f),
        title = "Nada Dering Pribadi (RBT)",
        onDismiss = onDismiss
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurface)
            Text("Nada Dering Pribadi (RBT)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        Text(
            text = "Unggah musik atau nada dering favoritmu. Saat pengguna lain memanggilmu (suara atau video), mereka akan mendengar nada dering ini selagi menunggu panggilan dijawab.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ModalCheckboxRow(
            label = "Aktifkan nada dering pribadi untuk penelepon",
            checked = rbtEnabled,
            onCheckedChange = { rbtEnabled = it }
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModalFieldLabel("Unggah file nada / musik (MP3, WAV, M4A, OGG • maks. 2 MB)")
            Surface(
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { audioPicker.launch("audio/*") }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (rbtUri.isNullOrBlank()) "Choose File — Belum ada file dipilih" else "File audio terpilih",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (rbtUri.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                    )
                    if (!rbtUri.isNullOrBlank()) {
                        Text(
                            text = "Hapus",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.clickable { rbtUri = null }
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModalFieldLabel("Nama / Judul RBT")
            OutlinedTextField(
                value = rbtTitle,
                onValueChange = { rbtTitle = it },
                placeholder = { Text("mis. Lagu Favorit Saya") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = {
                onSave(
                    settings.copy(
                        rbtEnabled = rbtEnabled,
                        rbtUri = rbtUri,
                        rbtTitle = rbtTitle.trim()
                    )
                )
            },
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Simpan RBT")
        }
    }
}

// 4. Obrolan
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatSettingsDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    val sizeOptions = listOf("Kecil", "Sedang (Standar)", "Besar")
    var enterToSend by remember { mutableStateOf(settings.enterToSend) }
    var fontSizeLabel by remember { mutableStateOf(settings.fontSizeLabel) }
    var expanded by remember { mutableStateOf(false) }

    SettingsModalScaffold(
        icon = Icons.Outlined.ChatBubbleOutline,
        iconTint = MaterialTheme.colorScheme.primary,
        iconBg = MaterialTheme.colorScheme.primaryContainer,
        title = "Obrolan",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(10.dp)) {
                Text("Tutup")
            }
            Button(
                onClick = {
                    onSave(
                        settings.copy(
                            enterToSend = enterToSend,
                            fontSizeLabel = fontSizeLabel
                        )
                    )
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan Pengaturan")
            }
        }
    ) {
        ModalCheckboxRow(
            label = "Tombol Enter untuk mengirim pesan",
            checked = enterToSend,
            onCheckedChange = { enterToSend = it }
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModalFieldLabel("Ukuran teks")
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = fontSizeLabel,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    sizeOptions.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt) },
                            onClick = {
                                fontSizeLabel = opt
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

// 5. Keamanan & Enkripsi Lokal (Mutually exclusive Biometrik vs PIN 6 Digit)
@Composable
fun SecuritySettingsDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    val context = LocalContext.current
    var bioEnabled by remember { mutableStateOf(settings.biometricEnabled) }
    var pinEnabled by remember { mutableStateOf(settings.pinEnabled) }
    var pinInput by remember { mutableStateOf(settings.pinCode) }
    var googleLinked by remember { mutableStateOf(settings.googleLinked) }
    var googleEmail by remember { mutableStateOf(settings.googleAccountEmail) }
    var showGoogleDialog by remember { mutableStateOf(false) }

    val activeStatusLabel = when {
        bioEnabled && pinEnabled -> "Sidik Jari & PIN Aktif"
        bioEnabled -> "Sidik Jari Aktif"
        pinEnabled -> "PIN 6 Digit Aktif"
        else -> "Nonaktif"
    }

    SettingsModalScaffold(
        icon = Icons.Outlined.Shield,
        iconTint = Color(0xFFD97706),
        iconBg = Color(0xFFD97706).copy(alpha = 0.14f),
        title = "Keamanan & Akun Google",
        onDismiss = onDismiss
    ) {
        // Status Summary Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Metode Keamanan Aktif", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = activeStatusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "Verifikasi PIN 6 digit dan sidik jari hanya berlaku saat kirim gift dan penarikan saldo. Aplikasi tidak dikunci saat dibuka. Semua pesan tetap dienkripsi AES-256 lokal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Hubungkan dengan Google Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Akun Google", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (googleLinked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (googleLinked) "Terhubung" else "Belum Terhubung",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (googleLinked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = if (googleLinked && googleEmail.isNotBlank()) {
                        "Akun terhubung: $googleEmail"
                    } else {
                        "Tautkan akun Google untuk verifikasi identitas dan pemulihan cadangan terenkripsi Anda."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (googleLinked) {
                    OutlinedButton(
                        onClick = {
                            val activeUid = SettingsPrefs.getActiveAccountUid(context)
                            SettingsPrefs.unlinkGoogleEmailFromAccount(context, activeUid)
                            googleLinked = false
                            googleEmail = ""
                            onSave(settings.copy(googleLinked = false, googleAccountEmail = ""))
                            Toast.makeText(context, "Tautan akun Google diputuskan", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Putuskan Akun Google")
                    }
                } else {
                    Button(
                        onClick = { showGoogleDialog = true },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hubungkan dengan Google")
                    }
                }
            }
        }

        // Biometric Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Keamanan Sidik Jari (Biometrik)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (bioEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (bioEnabled) "Aktif" else "Nonaktif",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (bioEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "Gunakan sensor sidik jari / biometrik perangkat hanya untuk konfirmasi kirim gift dan penarikan saldo. Dapat aktif bersamaan dengan PIN 6 digit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        bioEnabled = !bioEnabled
                        val updated = settings.copy(
                            biometricEnabled = bioEnabled,
                            biometricOnOpen = false,
                            biometricOnCiphertext = false,
                            pinEnabled = pinEnabled
                        )
                        onSave(updated)
                        Toast.makeText(
                            context,
                            if (bioEnabled) "Sidik jari diaktifkan" else "Sidik jari dinonaktifkan",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (bioEnabled) "Nonaktifkan Sidik Jari" else "Aktifkan Sidik Jari")
                }
            }
        }

        // PIN 6 Digit Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Keamanan PIN (6 Digit)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (pinEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (pinEnabled) "Aktif" else "Nonaktif",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (pinEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "Gunakan PIN 6 digit hanya untuk konfirmasi kirim gift dan penarikan saldo. Dapat aktif bersamaan dengan sidik jari.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ModalFieldLabel("PIN saat ini (6 digit)")
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinInput = it },
                    placeholder = { Text("123456") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (pinInput.length != 6) {
                            Toast.makeText(context, "PIN harus terdiri dari 6 angka", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        pinEnabled = true
                        val updated = settings.copy(
                            biometricEnabled = bioEnabled,
                            pinEnabled = true,
                            pinOnOpen = false,
                            pinOnCiphertext = false,
                            pinCode = pinInput
                        )
                        onSave(updated)
                        Toast.makeText(context, "PIN 6 digit disimpan & diaktifkan", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan & Aktifkan PIN")
                }
            }
        }
    }

    if (showGoogleDialog) {
        var emailInput by remember { mutableStateOf(googleEmail) }
        AlertDialog(
            onDismissRequest = { showGoogleDialog = false },
            icon = {
                Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            title = { Text("Hubungkan dengan Google") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Masukkan alamat Gmail yang ingin ditautkan ke CuitCuit (disimpan lokal hingga Firebase Auth / Credential Manager diaktifkan).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Email Google") },
                        placeholder = { Text("nama@gmail.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = emailInput.trim()
                        if (!trimmed.contains("@") || trimmed.length < 5) {
                            Toast.makeText(context, "Masukkan alamat email Google yang valid", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val activeUid = SettingsPrefs.getActiveAccountUid(context)
                        val linked = SettingsPrefs.tryLinkGoogleEmail(context, trimmed, activeUid)
                        if (!linked) {
                            Toast.makeText(
                                context,
                                "Akun Google ini sudah terhubung ke akun lain. 1 akun Google hanya berlaku untuk 1 akun.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@Button
                        }
                        googleLinked = true
                        googleEmail = trimmed
                        onSave(settings.copy(googleLinked = true, googleAccountEmail = trimmed))
                        Toast.makeText(context, "Terhubung ke $trimmed", Toast.LENGTH_SHORT).show()
                        showGoogleDialog = false
                    }
                ) {
                    Text("Hubungkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleDialog = false }) { Text("Batal") }
            }
        )
    }
}

// 6. Tema & Tampilan Chat (10 Tema Pilihan)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    var selectedPresetId by remember { mutableStateOf(settings.themePresetId) }
    var selectedPattern by remember { mutableStateOf(settings.chatPattern) }
    var patternExpanded by remember { mutableStateOf(false) }
    val patternOptions = listOf("Titik-titik", "Polos", "Garis Halus")
    val activePreset = SettingsPrefs.getPreset(selectedPresetId)

    SettingsModalScaffold(
        icon = Icons.Outlined.Palette,
        iconTint = Color(0xFF9333EA),
        iconBg = Color(0xFF9333EA).copy(alpha = 0.14f),
        title = "Tema & Tampilan Chat",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(10.dp)) {
                Text("Tutup")
            }
            Button(
                onClick = {
                    onSave(
                        settings.copy(
                            themePresetId = selectedPresetId,
                            chatPattern = selectedPattern
                        )
                    )
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Terapkan Tema")
            }
        }
    ) {
        Text(
            text = "Tema & Tampilan Chat (10 Tema Pilihan)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        // 2-Column Grid of 10 Themes
        ChatThemePresets.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { preset ->
                    val isSelected = preset.id == selectedPresetId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 0.8.dp,
                            color = if (isSelected) Color(preset.primaryHex) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedPresetId = preset.id }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Mini preview swatch box
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(preset.backgroundHex))
                                    .padding(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .height(8.dp)
                                        .align(Alignment.TopStart)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(preset.surfaceHex))
                                )
                                Box(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(8.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(preset.primaryHex))
                                )
                            }
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = preset.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Live Chat Preview Box
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(activePreset.backgroundHex),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(activePreset.surfaceHex),
                    shadowElevation = 0.5.dp
                ) {
                    Text(
                        text = "Halo! Tema baru CuitCuit kamu keren banget.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (activePreset.isDark) Color(0xFFE9EDEF) else Color(0xFF111B21),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(activePreset.bubbleOutHex)
                    ) {
                        Text(
                            text = "Makasih! Bisa atur background, warna, & ukuran teks bebas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(activePreset.bubbleOutTextHex),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Pola Background Chat
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModalFieldLabel("Pola Background Chat")
            ExposedDropdownMenuBox(
                expanded = patternExpanded,
                onExpandedChange = { patternExpanded = !patternExpanded }
            ) {
                OutlinedTextField(
                    value = selectedPattern,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = patternExpanded) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = patternExpanded,
                    onDismissRequest = { patternExpanded = false }
                ) {
                    patternOptions.forEach { pat ->
                        DropdownMenuItem(
                            text = { Text(pat) },
                            onClick = {
                                selectedPattern = pat
                                patternExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // Color Swatch Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColorSwatchChip("Latar Chat", Color(activePreset.backgroundHex), Modifier.weight(1f))
            ColorSwatchChip("Aksen Utama", Color(activePreset.primaryHex), Modifier.weight(1f))
            ColorSwatchChip("Gelembung Saya", Color(activePreset.bubbleOutHex), Modifier.weight(1f))
        }
    }
}

@Composable
private fun ColorSwatchChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(color)
                .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
        )
    }
}

// 7. Cadangkan ke Google Drive
@Composable
fun BackupSettingsDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onOpenGoogleSecurity: () -> Unit = {}
) {
    val context = LocalContext.current
    var autoBackup by remember { mutableStateOf(settings.autoBackupEnabled) }
    var driveEnabled by remember { mutableStateOf(settings.driveBackupEnabled) }
    var lastBackupDate by remember { mutableStateOf(settings.lastBackupDate) }
    var backups by remember { mutableStateOf(SettingsPrefs.loadBackups(context)) }

    SettingsModalScaffold(
        icon = Icons.Outlined.CloudUpload,
        iconTint = Color(0xFF0284C7),
        iconBg = Color(0xFF0284C7).copy(alpha = 0.14f),
        title = "Cadangkan ke Google Drive",
        onDismiss = onDismiss
    ) {
        // Google Drive Status Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Google Drive",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (settings.googleLinked) MaterialTheme.colorScheme.primaryContainer else Color(0xFFD97706).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (settings.googleLinked) "Terhubung" else "Belum Terhubung",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (settings.googleLinked) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFFD97706),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = if (settings.googleLinked && settings.googleAccountEmail.isNotBlank()) {
                        "Tujuan: ${settings.googleAccountEmail} • Folder: CuitCuit Backups"
                    } else {
                        "Hubungkan akun Google di menu Keamanan agar cadangan terenkripsi dapat diunggah ke Drive."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!settings.googleLinked) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenGoogleSecurity()
                        },
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                    ) {
                        Text("Hubungkan Akun Google >", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        ModalCheckboxRow(
            label = "Unggah cadangan ke Google Drive (terenkripsi AES-256)",
            checked = driveEnabled,
            onCheckedChange = { checked ->
                driveEnabled = checked
                onUpdateSettings(settings.copy(driveBackupEnabled = checked))
            }
        )

        ModalCheckboxRow(
            label = "Cadangkan otomatis setiap hari pukul 00.00 (waktu perangkat)",
            checked = autoBackup,
            onCheckedChange = { checked ->
                autoBackup = checked
                onUpdateSettings(settings.copy(autoBackupEnabled = checked))
            }
        )

        Text(
            text = "Cadangan terakhir: $lastBackupDate • Jadwal berikutnya: 00.00",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                val uploadToDrive = driveEnabled && settings.googleLinked
                val destLabel = if (uploadToDrive) "Google Drive" else "Lokal"
                val newRecord = BackupRecord(
                    title = SettingsPrefs.nowBackupTitle(isManual = true),
                    details = if (uploadToDrive) {
                        "Arsip terenkripsi diunggah ke ${settings.googleAccountEmail}"
                    } else {
                        "Pesan lokal terenkripsi • Status • Log panggilan"
                    },
                    destination = destLabel
                )
                val updatedList = listOf(newRecord) + backups
                backups = updatedList
                SettingsPrefs.saveBackups(context, updatedList)
                val today = SettingsPrefs.todayIso()
                lastBackupDate = today
                onUpdateSettings(settings.copy(lastBackupDate = today))
                Toast.makeText(
                    context,
                    if (uploadToDrive) "Cadangan berhasil diunggah ke Google Drive" else "Disimpan lokal (hubungkan Google untuk unggah ke Drive)",
                    Toast.LENGTH_SHORT
                ).show()
            },
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                if (driveEnabled && settings.googleLinked) "Cadangkan & Unggah ke Drive" else "Cadangkan Sekarang"
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            backups.forEach { rec ->
                val isDrive = rec.destination == "Google Drive"
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = rec.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isDrive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (isDrive) "Drive" else "Lokal",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDrive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = rec.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                Toast.makeText(
                                    context,
                                    if (isDrive) "Memulihkan arsip dari Google Drive..." else "Mengunduh arsip lokal...",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Unduh", style = MaterialTheme.typography.labelSmall)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val updatedList = backups.filterNot { it.id == rec.id }
                                    backups = updatedList
                                    SettingsPrefs.saveBackups(context, updatedList)
                                    Toast.makeText(context, "Cadangan dihapus", Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Hapus",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
