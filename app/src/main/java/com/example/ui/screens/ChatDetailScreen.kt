package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.ChatMessageItem
import com.example.data.ContactEntity
import com.example.data.SharedMessagePayload
import com.example.ui.theme.AvatarColors
import com.example.utils.MediaAttachmentUtils
import com.example.utils.SettingsPrefs
import com.example.utils.VoiceNotePlayer
import com.example.utils.VoiceNoteRecorder
import kotlinx.coroutines.delay
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    contact: ContactEntity,
    messages: List<ChatMessageItem>,
    showRawCiphertext: Boolean,
    onBack: () -> Unit,
    onSendRichMessage: (SharedMessagePayload) -> Unit,
    onToggleCiphertext: () -> Unit,
    onStartCall: (Boolean) -> Unit,
    onClearChat: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val appSettings = remember { SettingsPrefs.loadSettings(context) }
    val activePreset = remember(appSettings.themePresetId) {
        SettingsPrefs.getPreset(appSettings.themePresetId)
    }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val usePresetColors = activePreset.isDark == isDarkTheme
    val bubbleOutColor = if (usePresetColors) Color(activePreset.bubbleOutHex) else MaterialTheme.colorScheme.primaryContainer
    val bubbleOutTextColor = if (usePresetColors) Color(activePreset.bubbleOutTextHex) else MaterialTheme.colorScheme.onPrimaryContainer
    val bubbleInColor = if (usePresetColors) Color(activePreset.surfaceHex) else MaterialTheme.colorScheme.surfaceVariant
    val bubbleInTextColor = MaterialTheme.colorScheme.onSurface
    val chatBgColor = if (usePresetColors) Color(activePreset.backgroundHex) else MaterialTheme.colorScheme.background
    val patternDotColor = if (isDarkTheme) Color.White.copy(alpha = 0.055f) else Color.Black.copy(alpha = 0.055f)

    val messageFontSize = when (appSettings.fontSizeLabel) {
        "Kecil" -> 12.5.sp
        "Besar" -> 16.5.sp
        else -> 14.sp
    }

    val avatarColor = AvatarColors[abs(contact.name.hashCode()) % AvatarColors.size]
    val urlRegex = remember { Regex("""(https?://\S+|www\.\S+)""", RegexOption.IGNORE_CASE) }

    var textInput by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showEncryptionDialog by remember { mutableStateOf(false) }
    var showPublicProfile by remember { mutableStateOf(false) }
    var showGiftDialog by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var pinnedMessage by remember { mutableStateOf<String?>(null) }

    // Real voice note recorder & player
    val voiceRecorder = remember { VoiceNoteRecorder(context) }
    val voicePlayer = remember { VoiceNotePlayer(context) }
    var playingMsgId by remember { mutableStateOf<Long?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndDiscard()
            voicePlayer.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0
            while (isRecording) {
                delay(1000L)
                recordSeconds++
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val started = voiceRecorder.start()
            if (started) {
                isRecording = true
            } else {
                Toast.makeText(context, "Gagal mengakses mikrofon perangkat.", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Izin mikrofon diperlukan untuk merekam pesan suara.", Toast.LENGTH_SHORT).show()
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val attachment = MediaAttachmentUtils.readPickedFile(context, uri)
            val label = if (attachment.includedInline) {
                "📎 ${attachment.name} (${attachment.sizeLabel})"
            } else {
                "📎 ${attachment.name} (${attachment.sizeLabel} • melebihi batas kirim langsung 280 KB)"
            }
            onSendRichMessage(
                SharedMessagePayload(
                    msgType = "file",
                    text = label,
                    mediaName = attachment.name,
                    mediaSize = attachment.sizeLabel,
                    mediaMime = attachment.mimeType,
                    mediaBase64 = attachment.base64Data
                )
            )
            val toastMsg = if (attachment.includedInline) {
                "File ${attachment.name} dikirim"
            } else {
                "Info file terkirim (data > 280 KB tidak disertakan langsung)"
            }
            Toast.makeText(context, toastMsg, Toast.LENGTH_LONG).show()
        }
    }

    fun submitMessage() {
        if (textInput.isNotBlank()) {
            onSendRichMessage(SharedMessagePayload(msgType = "text", text = textInput))
            textInput = ""
            showEmojiPicker = false
        }
    }

    Scaffold(
        containerColor = chatBgColor,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showPublicProfile = true }
                                .padding(vertical = 2.dp, horizontal = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(avatarColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = contact.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = avatarColor
                                )
                            }
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = contact.lastSeen,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    },
                    actions = {
                        IconButton(onClick = { showGiftDialog = true }) {
                            Icon(Icons.Outlined.CardGiftcard, contentDescription = "Kirim Hadiah", tint = Color(0xFFE11D48))
                        }
                        IconButton(onClick = { onStartCall(false) }, modifier = Modifier.testTag("audio_call_button")) {
                            Icon(Icons.Default.Phone, contentDescription = "Panggilan Suara")
                        }
                        IconButton(onClick = { onStartCall(true) }, modifier = Modifier.testTag("video_call_button")) {
                            Icon(Icons.Default.Videocam, contentDescription = "Panggilan Video")
                        }
                        Box {
                            IconButton(onClick = { showMenu = !showMenu }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Lihat Profil Publik") },
                                    onClick = {
                                        showMenu = false
                                        showPublicProfile = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (showRawCiphertext) "Sembunyikan Enkripsi" else "Lihat Ciphertext (E2EE)") },
                                    leadingIcon = { Icon(Icons.Default.Code, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        onToggleCiphertext()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Info Enkripsi") },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showEncryptionDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Bersihkan Chat") },
                                    onClick = {
                                        showMenu = false
                                        pinnedMessage = null
                                        onClearChat()
                                    }
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // Pinned Message Banner
                if (!pinnedMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = pinnedMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { pinnedMessage = null },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Lepas sematan",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(chatBgColor)
        ) {
            // Messages List with Pattern Background
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (appSettings.chatPattern == "Titik-titik") {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 24.dp.toPx()
                        var y = step / 2f
                        while (y < size.height) {
                            var x = step / 2f
                            while (x < size.width) {
                                drawCircle(
                                    color = patternDotColor,
                                    radius = 1.6.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                x += step
                            }
                            y += step
                        }
                    }
                } else if (appSettings.chatPattern == "Garis Halus") {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 26.dp.toPx()
                        var y = step
                        while (y < size.height) {
                            drawLine(
                                color = patternDotColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                            y += step
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Pesan diamankan dengan enkripsi E2EE • Ketuk pesan untuk sematkan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    items(messages) { item ->
                        val message = item.entity
                        val isMe = message.senderId == "me"
                        val timeStr = android.text.format.DateFormat.format("HH:mm", message.timestamp).toString()
                        val displayContent = if (showRawCiphertext) message.ciphertext else message.plaintextPreview
                        val matchedUrl = remember(message.plaintextPreview) {
                            urlRegex.find(message.plaintextPreview)?.value
                        }
                        val bubbleShape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isMe) 16.dp else 4.dp,
                            bottomEnd = if (isMe) 4.dp else 16.dp
                        )

                        val isGiftMsg = !showRawCiphertext && (
                            item.msgType == "gift" ||
                                message.plaintextPreview.startsWith("🎁") ||
                                message.plaintextPreview.contains("Mengirim gift", ignoreCase = true) ||
                                message.plaintextPreview.contains("Mengirim Hadiah Koin", ignoreCase = true)
                        )
                        val isVoiceMsg = !showRawCiphertext && (item.msgType == "voice" || message.plaintextPreview.startsWith("[Pesan Suara"))
                        val isFileMsg = !showRawCiphertext && (item.msgType == "file" || message.plaintextPreview.startsWith("📎"))
                        val giftTimeStr = timeStr.replace(":", ".")

                        if (isGiftMsg) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                if (!isMe) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = contact.name.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                Box(
                                    modifier = Modifier
                                        .widthIn(min = 210.dp, max = 300.dp)
                                        .shadow(
                                            elevation = 10.dp,
                                            shape = RoundedCornerShape(16.dp),
                                            ambientColor = Color(0xFFF59E0B),
                                            spotColor = Color(0xFFFACC15)
                                        )
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFFB45309),
                                                    Color(0xFFF59E0B),
                                                    Color(0xFFFDE047)
                                                )
                                            )
                                        )
                                        .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(16.dp))
                                        .clickable {
                                            pinnedMessage = message.plaintextPreview
                                            Toast.makeText(context, "Pesan gift disematkan", Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = message.plaintextPreview,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = messageFontSize,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color(0xFF291704)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.align(Alignment.End),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = giftTimeStr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF452406).copy(alpha = 0.78f)
                                            )
                                            if (isMe) {
                                                MessageStatusCheckmark(
                                                    status = item.deliveryStatus,
                                                    dimColor = Color(0xFF452406).copy(alpha = 0.55f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Surface(
                                shape = bubbleShape,
                                color = if (isMe) bubbleOutColor else bubbleInColor,
                                shadowElevation = 0.5.dp,
                                modifier = Modifier
                                    .widthIn(max = 300.dp)
                                    .clip(bubbleShape)
                                    .clickable {
                                        pinnedMessage = message.plaintextPreview
                                        Toast.makeText(context, "Pesan disematkan", Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    when {
                                        showRawCiphertext -> {
                                            Text(
                                                text = "CIPHERTEXT (Encrypted in DB):",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = displayContent,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = (messageFontSize.value - 1.5f).sp
                                                ),
                                                color = if (isMe) bubbleOutTextColor else bubbleInTextColor
                                            )
                                        }
                                        isVoiceMsg -> {
                                            val isPlaying = playingMsgId == message.id
                                            val hasAudio = item.mediaBase64.isNotBlank()
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                FilledIconButton(
                                                    onClick = {
                                                        if (isPlaying) {
                                                            voicePlayer.stop()
                                                            playingMsgId = null
                                                        } else if (hasAudio) {
                                                            playingMsgId = message.id
                                                            voicePlayer.playBase64(
                                                                fileName = item.mediaName.ifBlank { "voice.m4a" },
                                                                base64Data = item.mediaBase64,
                                                                onComplete = { playingMsgId = null },
                                                                onError = { err ->
                                                                    playingMsgId = null
                                                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                                }
                                                            )
                                                        } else {
                                                            Toast.makeText(context, "Audio tidak tersedia (rekaman terlalu besar).", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier.size(38.dp),
                                                    colors = IconButtonDefaults.filledIconButtonColors(
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = Color.White
                                                    )
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                        contentDescription = if (isPlaying) "Berhenti" else "Putar pesan suara",
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = displayContent,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = messageFontSize,
                                                            fontWeight = FontWeight.Medium
                                                        ),
                                                        color = if (isMe) bubbleOutTextColor else bubbleInTextColor
                                                    )
                                                    Text(
                                                        text = if (hasAudio) {
                                                            if (isPlaying) "Memutar..." else "Ketuk putar • ${item.mediaSize}"
                                                        } else "Metadata saja",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isMe) bubbleOutTextColor.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        isFileMsg -> {
                                            val hasFileData = item.mediaBase64.isNotBlank()
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable(enabled = hasFileData) {
                                                        val saved = MediaAttachmentUtils.saveBase64ToCache(
                                                            context = context,
                                                            fileName = item.mediaName.ifBlank { "lampiran" },
                                                            base64Data = item.mediaBase64
                                                        )
                                                        if (saved != null) {
                                                            Toast.makeText(context, "File disimpan: ${saved.name}", Toast.LENGTH_LONG).show()
                                                        } else {
                                                            Toast.makeText(context, "Gagal menyimpan file.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
                                                    contentDescription = null,
                                                    tint = if (isMe) bubbleOutTextColor else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = item.mediaName.ifBlank { displayContent },
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = messageFontSize,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = if (isMe) bubbleOutTextColor else bubbleInTextColor,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = if (hasFileData) "${item.mediaSize} • Ketuk untuk simpan" else "${item.mediaSize} • >280 KB (info saja)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isMe) bubbleOutTextColor.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        else -> {
                                            Text(
                                                text = displayContent,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = messageFontSize),
                                                color = if (isMe) bubbleOutTextColor else bubbleInTextColor
                                            )
                                        }
                                    }

                                    // Automatic Link Preview Card
                                    if (!showRawCiphertext && matchedUrl != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Link,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Column {
                                                    Text(
                                                        text = "Pratinjau Tautan",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = matchedUrl,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        modifier = Modifier.align(Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = timeStr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isMe) bubbleOutTextColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isMe) {
                                            MessageStatusCheckmark(
                                                status = item.deliveryStatus,
                                                dimColor = bubbleOutTextColor.copy(alpha = 0.45f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Emoji Picker Bar
            AnimatedVisibility(visible = showEmojiPicker) {
                val emojis = listOf("😊", "😂", "❤️", "👍", "🙏", "🎉", "🔥", "😎", "😍", "🥳", "✨", "👏", "🤝", "☕", "🎁", "💯")
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        emojis.forEach { emoji ->
                            Text(
                                text = emoji,
                                fontSize = 24.sp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { textInput += emoji }
                                    .padding(6.dp)
                            )
                        }
                    }
                }
            }

            // Input Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { filePicker.launch("*/*") },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = "Lampirkan file",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { showEmojiPicker = !showEmojiPicker },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mood,
                            contentDescription = "Emoji",
                            tint = if (showEmojiPicker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    // Tombol Gift emas bercahaya seperti referensi
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(
                                elevation = 8.dp,
                                shape = RoundedCornerShape(12.dp),
                                ambientColor = Color(0xFFF59E0B),
                                spotColor = Color(0xFFFACC15)
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFF59E0B), Color(0xFFFDE047))
                                )
                            )
                            .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(12.dp))
                            .clickable { showGiftDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CardGiftcard,
                            contentDescription = "Kirim Gift",
                            tint = Color(0xFF3B1E02),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    OutlinedTextField(
                        value = if (isRecording) "Merekam suara... ${String.format("%02d:%02d", recordSeconds / 60, recordSeconds % 60)}" else textInput,
                        onValueChange = { if (!isRecording) textInput = it },
                        placeholder = { Text("Tulis pesan...") },
                        keyboardOptions = KeyboardOptions(
                            imeAction = if (appSettings.enterToSend) ImeAction.Send else ImeAction.Default
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (appSettings.enterToSend) submitMessage()
                            }
                        ),
                        readOnly = isRecording,
                        shape = RoundedCornerShape(26.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            focusedContainerColor = MaterialTheme.colorScheme.background
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("message_input"),
                        maxLines = 4
                    )

                    if (textInput.isBlank() && !isRecording) {
                        FilledIconButton(
                            onClick = {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) {
                                    val started = voiceRecorder.start()
                                    if (started) {
                                        isRecording = true
                                    } else {
                                        Toast.makeText(context, "Gagal mengakses mikrofon perangkat.", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.Mic, contentDescription = "Rekam suara")
                        }
                    } else if (isRecording) {
                        FilledIconButton(
                            onClick = {
                                isRecording = false
                                val dur = String.format("%02d:%02d", recordSeconds / 60, recordSeconds % 60)
                                val recorded = voiceRecorder.stopAndEncode()
                                if (recorded != null) {
                                    onSendRichMessage(
                                        SharedMessagePayload(
                                            msgType = "voice",
                                            text = "[Pesan Suara • $dur]",
                                            mediaName = recorded.name,
                                            mediaSize = dur,
                                            mediaMime = recorded.mimeType,
                                            mediaBase64 = recorded.base64Data
                                        )
                                    )
                                    val msg = if (recorded.includedInline) "Pesan suara terkirim" else "Pesan suara terlalu panjang (>280 KB)"
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Rekaman suara terlalu pendek atau gagal.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Kirim suara")
                        }
                    } else {
                        FilledIconButton(
                            onClick = { submitMessage() },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("send_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Kirim"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEncryptionDialog) {
        EncryptionInfoDialog(
            contactName = contact.name,
            contactId = contact.id,
            onDismiss = { showEncryptionDialog = false }
        )
    }

    if (showPublicProfile) {
        PublicProfileDialog(
            name = contact.name,
            username = contact.name.lowercase().replace(" ", "-"),
            bio = contact.about,
            phone = contact.phone,
            onDismiss = { showPublicProfile = false },
            onChat = { showPublicProfile = false },
            onVoiceCall = {
                showPublicProfile = false
                onStartCall(false)
            },
            onVideoCall = {
                showPublicProfile = false
                onStartCall(true)
            },
            onSendGift = {
                showPublicProfile = false
                showGiftDialog = true
            }
        )
    }

    if (showGiftDialog) {
        SendGiftDialog(
            recipientName = contact.name,
            onDismiss = { showGiftDialog = false },
            onSent = { showGiftDialog = false },
            onSentDetails = { giftName, coins ->
                onSendRichMessage(
                    SharedMessagePayload(
                        msgType = "gift",
                        text = "🎁 Mengirim gift $giftName sebesar $coins Koin",
                        mediaName = giftName,
                        giftCoins = coins.toLong()
                    )
                )
            }
        )
    }
}


@Composable
private fun MessageStatusCheckmark(
    status: String,
    dimColor: Color
) {
    if (status == "local_only") {
        Text(
            text = "Lokal",
            style = MaterialTheme.typography.labelSmall,
            color = dimColor,
            fontSize = 10.sp
        )
        return
    }
    val icon = when (status.lowercase()) {
        "delivered", "read" -> Icons.Default.DoneAll
        else -> Icons.Default.Check
    }
    val tint = when (status.lowercase()) {
        "read" -> Color(0xFF34B7F1)
        "delivered" -> dimColor
        else -> dimColor
    }
    Icon(
        imageVector = icon,
        contentDescription = when (status.lowercase()) {
            "read" -> "Dibaca"
            "delivered" -> "Diterima"
            else -> "Terkirim"
        },
        tint = tint,
        modifier = Modifier.size(15.dp)
    )
}
