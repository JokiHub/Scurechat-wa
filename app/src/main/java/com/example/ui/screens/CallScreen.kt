package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.core.content.ContextCompat
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ContactEntity
import com.example.utils.CallThemePreset
import com.example.utils.CallThemePresets
import com.example.utils.SettingsPrefs
import com.example.utils.SoundAndNotificationManager
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private fun contactInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

@Composable
fun CallScreen(
    contact: ContactEntity,
    onEndCall: (duration: String) -> Unit,
    initialIncoming: Boolean = false,
    isVideoCall: Boolean = false,
    signalStatus: String = "ringing",
    isRealRemote: Boolean = false,
    onAcceptCall: () -> Unit = {},
    onDeclineCall: () -> Unit = {},
    onMinimize: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(SettingsPrefs.loadSettings(context)) }
    var isIncomingRinging by remember(initialIncoming, signalStatus) {
        mutableStateOf(initialIncoming && signalStatus == "ringing")
    }
    var isSpeakerOn by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isVideoEnabled by remember { mutableStateOf(isVideoCall) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) cameraError = null
    }
    LaunchedEffect(isVideoEnabled) {
        if (isVideoEnabled && !hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
    var elapsedSeconds by remember { mutableStateOf(0) }
    var isConnected by remember(signalStatus) { mutableStateOf(signalStatus == "accepted") }
    var swipeOffsetX by remember { mutableStateOf(0f) }
    var showThemePicker by remember { mutableStateOf(false) }

    val activeTheme = remember(isIncomingRinging, settings.outgoingCallThemeId, settings.incomingCallThemeId) {
        if (isIncomingRinging) {
            SettingsPrefs.getCallTheme(settings.incomingCallThemeId)
        } else {
            SettingsPrefs.getCallTheme(settings.outgoingCallThemeId)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            SoundAndNotificationManager.stopCallAudio()
            SoundAndNotificationManager.cancelIncomingCallNotification(context)
        }
    }

    LaunchedEffect(isIncomingRinging, isConnected, contact.name, isVideoEnabled) {
        when {
            isIncomingRinging -> {
                SoundAndNotificationManager.showIncomingCallNotification(
                    context = context,
                    callerName = contact.name,
                    isVideo = isVideoEnabled
                )
                SoundAndNotificationManager.startIncomingRingtone(context)
            }
            !isConnected -> {
                SoundAndNotificationManager.cancelIncomingCallNotification(context)
                SoundAndNotificationManager.startOutgoingRingback(context)
            }
            else -> {
                SoundAndNotificationManager.stopCallAudio()
                SoundAndNotificationManager.cancelIncomingCallNotification(context)
            }
        }
    }

    LaunchedEffect(isConnected) {
        if (isConnected) {
            while (true) {
                delay(1000L)
                elapsedSeconds++
            }
        }
    }

    val durationText = String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
    val statusDisplayText = when {
        isConnected -> durationText
        signalStatus == "local_only" -> "Akun belum terdaftar (Lokal)"
        isRealRemote && signalStatus == "ringing" -> "Berdering di tujuan..."
        else -> "Memanggil..."
    }

    val infiniteTransition = rememberInfiniteTransition(label = "call_anim")
    val driftProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bubble_drift"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_pulse"
    )

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(activeTheme.topHex),
            Color(activeTheme.midHex),
            Color(activeTheme.bottomHex)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        if (isVideoEnabled && hasCameraPermission && cameraError == null) {
            LiveCameraPreview(
                useFrontCamera = useFrontCamera,
                modifier = Modifier.fillMaxSize(),
                onCameraError = { err -> cameraError = err }
            )
            // Subtle gradient scrim so call identity & buttons stay crisp over live video
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.52f),
                                Color.Black.copy(alpha = 0.14f),
                                Color.Black.copy(alpha = 0.62f)
                            )
                        )
                    )
            )
        } else {
            // Floating translucent glass bubbles background for voice calls / fallback
            FloatingGlassBubbles(
                driftProgress = driftProgress,
                bubbleAlpha = activeTheme.bubbleAlpha,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isIncomingRinging) {
            IncomingCallContent(
                contact = contact,
                theme = activeTheme,
                isVideoCall = isVideoEnabled,
                pulseScale = pulseScale,
                swipeOffsetX = swipeOffsetX,
                onSwipeChange = { swipeOffsetX = it },
                onAccept = {
                    SoundAndNotificationManager.stopCallAudio()
                    SoundAndNotificationManager.cancelIncomingCallNotification(context)
                    SoundAndNotificationManager.playCallConnectedSound(context)
                    swipeOffsetX = 0f
                    isIncomingRinging = false
                    isConnected = true
                    onAcceptCall()
                },
                onDecline = {
                    SoundAndNotificationManager.stopCallAudio()
                    SoundAndNotificationManager.cancelIncomingCallNotification(context)
                    swipeOffsetX = 0f
                    onDeclineCall()
                },
                onOpenThemePicker = { showThemePicker = true }
            )
        } else {
            OutgoingActiveCallContent(
                contact = contact,
                theme = activeTheme,
                statusText = statusDisplayText,
                isVideoPreviewLive = isVideoEnabled && hasCameraPermission && cameraError == null,
                videoNotice = when {
                    isVideoEnabled && !hasCameraPermission -> "Izinkan kamera untuk menampilkan gambar video"
                    isVideoEnabled && cameraError != null -> cameraError
                    isVideoEnabled && isRealRemote -> "Kamera Anda aktif • Video lawan butuh server WebRTC"
                    else -> null
                },
                needsCameraPermissionButton = isVideoEnabled && !hasCameraPermission,
                onRequestCameraPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                pulseScale = pulseScale,
                isSpeakerOn = isSpeakerOn,
                isVideoEnabled = isVideoEnabled,
                isMuted = isMuted,
                onToggleSpeaker = { isSpeakerOn = !isSpeakerOn },
                onToggleVideo = {
                    cameraError = null
                    isVideoEnabled = !isVideoEnabled
                },
                onSwitchCamera = { useFrontCamera = !useFrontCamera },
                onToggleMute = { isMuted = !isMuted },
                onEndCall = { onEndCall(durationText) },
                onMinimize = { onMinimize?.invoke() ?: onEndCall(durationText) },
                onOpenThemePicker = { showThemePicker = true }
            )
        }
    }

    if (showThemePicker) {
        CallThemePickerDialog(
            isIncoming = isIncomingRinging,
            outgoingThemeId = settings.outgoingCallThemeId,
            incomingThemeId = settings.incomingCallThemeId,
            onSelectOutgoing = { id ->
                val updated = settings.copy(outgoingCallThemeId = id)
                settings = updated
                SettingsPrefs.saveSettings(context, updated)
            },
            onSelectIncoming = { id ->
                val updated = settings.copy(incomingCallThemeId = id)
                settings = updated
                SettingsPrefs.saveSettings(context, updated)
            },
            onPreviewToggle = { incoming ->
                isIncomingRinging = incoming
            },
            onDismiss = { showThemePicker = false }
        )
    }
}

@Composable
private fun FloatingGlassBubbles(
    driftProgress: Float,
    bubbleAlpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shift = (driftProgress - 0.5f) * 32f

        data class BubbleSpec(val x: Float, val y: Float, val r: Float, val factor: Float)

        val specs = listOf(
            BubbleSpec(w * 0.25f, h * 0.28f, w * 0.21f, 0.9f),
            BubbleSpec(w * 0.77f, h * 0.26f, w * 0.20f, -0.7f),
            BubbleSpec(w * 0.85f, h * 0.53f, w * 0.19f, 1.1f),
            BubbleSpec(w * 0.19f, h * 0.68f, w * 0.22f, -0.8f),
            BubbleSpec(w * 0.64f, h * 0.72f, w * 0.24f, 0.6f)
        )

        specs.forEach { b ->
            val center = Offset(b.x + shift * b.factor * 0.6f, b.y + shift * b.factor)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = bubbleAlpha * 0.9f),
                        Color.White.copy(alpha = bubbleAlpha * 0.28f),
                        Color.White.copy(alpha = bubbleAlpha * 0.05f)
                    ),
                    center = Offset(center.x - b.r * 0.28f, center.y - b.r * 0.28f),
                    radius = b.r * 1.15f
                ),
                radius = b.r,
                center = center
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = bubbleAlpha * 1.35f),
                        Color.White.copy(alpha = 0.02f),
                        Color.White.copy(alpha = bubbleAlpha * 0.55f)
                    ),
                    start = Offset(center.x - b.r, center.y - b.r),
                    end = Offset(center.x + b.r, center.y + b.r)
                ),
                radius = b.r,
                center = center,
                style = Stroke(width = 1.8.dp.toPx())
            )
        }
    }
}

@Composable
private fun OutgoingActiveCallContent(
    contact: ContactEntity,
    theme: CallThemePreset,
    statusText: String,
    isVideoPreviewLive: Boolean = false,
    videoNotice: String? = null,
    needsCameraPermissionButton: Boolean = false,
    onRequestCameraPermission: () -> Unit = {},
    pulseScale: Float,
    isSpeakerOn: Boolean,
    isVideoEnabled: Boolean,
    isMuted: Boolean,
    onToggleSpeaker: () -> Unit,
    onToggleVideo: () -> Unit,
    onSwitchCamera: () -> Unit = {},
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit,
    onMinimize: () -> Unit,
    onOpenThemePicker: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top bar: Minimize, Switch Camera (when video live), Palette theme picker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMinimize) {
                Icon(
                    imageVector = Icons.Default.CloseFullscreen,
                    contentDescription = "Perkecil",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isVideoPreviewLive) {
                    IconButton(
                        onClick = onSwitchCamera,
                        modifier = Modifier.testTag("switch_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = "Balik Kamera",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                IconButton(onClick = onOpenThemePicker) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "Tema Panggilan",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // Center identity (compact when live video is playing so the picture stays unobstructed)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (!isVideoPreviewLive) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size((154 * pulseScale).dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .background(Color(theme.ringHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = contactInitials(contact.name),
                            color = Color.White,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
            Text(
                text = contact.name,
                color = Color.White,
                fontSize = if (isVideoPreviewLive) 26.sp else 30.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = statusText,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            if (!videoNotice.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.48f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = videoNotice,
                        color = Color.White,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
            if (needsCameraPermissionButton) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRequestCameraPermission,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Izinkan Kamera")
                }
            }
        }

        // Bottom 4-button action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            CallActionButton(
                icon = Icons.Default.VolumeUp,
                label = "Pengeras",
                containerColor = if (isSpeakerOn) Color(theme.accentHex) else Color.White.copy(alpha = 0.24f),
                iconTint = Color.White,
                onClick = onToggleSpeaker
            )
            CallActionButton(
                icon = if (isVideoEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                label = if (isVideoEnabled) "Stop Video" else "Mulai Video",
                containerColor = if (isVideoEnabled) Color(theme.accentHex) else Color.White,
                iconTint = if (isVideoEnabled) Color.White else Color(0xFF1F2937),
                onClick = onToggleVideo
            )
            CallActionButton(
                icon = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                label = if (isMuted) "Aktifkan" else "Senyapkan",
                containerColor = if (isMuted) Color.White else Color.White.copy(alpha = 0.24f),
                iconTint = if (isMuted) Color(0xFF1F2937) else Color.White,
                onClick = onToggleMute
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF5222D))
                        .clickable(onClick = onEndCall)
                        .testTag("end_call_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "Tutup",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tutup",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CallActionButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(containerColor)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun IncomingCallContent(
    contact: ContactEntity,
    theme: CallThemePreset,
    isVideoCall: Boolean,
    pulseScale: Float,
    swipeOffsetX: Float,
    onSwipeChange: (Float) -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onOpenThemePicker: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Theme picker button in top right corner
        IconButton(
            onClick = onOpenThemePicker,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = "Tema Panggilan",
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(24.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top incoming call header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 18.dp)
            ) {
                Text(
                    text = if (isVideoCall) "PANGGILAN VIDEO MASUK" else "PANGGILAN SUARA MASUK",
                    color = Color(theme.labelHex),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = contact.name,
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Berdering...",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Center circular avatar with thick colored ring
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size((186 * pulseScale).dp)
                        .clip(CircleShape)
                        .background(Color(theme.ringHex).copy(alpha = 0.25f))
                )
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .clip(CircleShape)
                        .background(Color(theme.ringHex)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1F3B32)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = contactInitials(contact.name),
                            color = Color.White,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Bottom swipe slider track
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(88.dp)
                        .clip(RoundedCornerShape(44.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(44.dp))
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "<<<",
                            color = Color(0xFFEF5350).copy(alpha = 0.72f),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = ">>>",
                            color = Color(0xFF66BB6A).copy(alpha = 0.78f),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                    }

                    val density = LocalDensity.current
                    val maxDragPx = with(density) { 108.dp.toPx() }
                    val triggerPx = with(density) { 72.dp.toPx() }
                    val currentAccept by rememberUpdatedState(onAccept)
                    val currentDecline by rememberUpdatedState(onDecline)
                    val currentSwipeChange by rememberUpdatedState(onSwipeChange)
                    var dragOffsetX by remember { mutableFloatStateOf(0f) }

                    val dragFraction = (dragOffsetX / triggerPx).coerceIn(-1f, 1f)
                    val thumbColor = when {
                        dragFraction > 0.15f -> lerp(Color.White, Color(0xFF22C55E), dragFraction)
                        dragFraction < -0.15f -> lerp(Color.White, Color(0xFFEF4444), -dragFraction)
                        else -> Color.White
                    }
                    val iconTint = when {
                        dragFraction > 0.45f -> Color.White
                        dragFraction < -0.15f -> if (dragFraction < -0.45f) Color.White else Color(0xFFEF4444)
                        else -> Color(0xFF22C55E)
                    }
                    val thumbIcon = if (dragOffsetX < -24f) Icons.Default.CallEnd else Icons.Default.Call

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(dragOffsetX.roundToInt(), 0) }
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(thumbColor)
                            .pointerInput(maxDragPx, triggerPx) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        val finalOffset = dragOffsetX
                                        when {
                                            finalOffset >= triggerPx -> {
                                                dragOffsetX = 0f
                                                currentSwipeChange(0f)
                                                currentAccept()
                                            }
                                            finalOffset <= -triggerPx -> {
                                                dragOffsetX = 0f
                                                currentSwipeChange(0f)
                                                currentDecline()
                                            }
                                            else -> {
                                                dragOffsetX = 0f
                                                currentSwipeChange(0f)
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        dragOffsetX = 0f
                                        currentSwipeChange(0f)
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetX = (dragOffsetX + dragAmount).coerceIn(-maxDragPx, maxDragPx)
                                        currentSwipeChange(dragOffsetX)
                                    }
                                )
                            }
                            .testTag("incoming_call_slider_thumb"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = thumbIcon,
                            contentDescription = "Geser kanan untuk angkat, geser kiri untuk tolak",
                            tint = iconTint,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "← Tolak  •  Angkat →",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CallThemePickerDialog(
    isIncoming: Boolean,
    outgoingThemeId: String,
    incomingThemeId: String,
    onSelectOutgoing: (String) -> Unit,
    onSelectIncoming: (String) -> Unit,
    onPreviewToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Tema & Gaya Panggilan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Toggle preview between outgoing and incoming
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isIncoming,
                        onClick = { onPreviewToggle(false) },
                        label = { Text("Keluar / Aktif") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = isIncoming,
                        onClick = { onPreviewToggle(true) },
                        label = { Text("Masuk (Geser)") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (isIncoming) "Pilih tema panggilan masuk:" else "Pilih tema panggilan keluar:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                val selectedId = if (isIncoming) incomingThemeId else outgoingThemeId
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CallThemePresets.forEach { preset ->
                        val isSelected = preset.id == selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .clickable {
                                    if (isIncoming) onSelectIncoming(preset.id)
                                    else onSelectOutgoing(preset.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(preset.topHex), Color(preset.bottomHex))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(onClick = onDismiss) {
                        Text("Selesai")
                    }
                }
            }
        }
    }
}
