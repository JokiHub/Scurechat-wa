package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.ContactEntity
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun CallScreen(
    contact: ContactEntity,
    onEndCall: () -> Unit,
    initialIncoming: Boolean = false
) {
    var isIncomingRinging by remember { mutableStateOf(initialIncoming) }
    var isMuted by remember { mutableStateOf(false) }
    var isVideoEnabled by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableStateOf(0) }
    var swipeOffsetX by remember { mutableStateOf(0f) }

    LaunchedEffect(isIncomingRinging) {
        if (!isIncomingRinging) {
            while (true) {
                delay(1000L)
                elapsedSeconds++
            }
        }
    }

    val durationText = String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B141A)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.name.take(1).uppercase(),
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = contact.name,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isIncomingRinging) {
                    "Panggilan Masuk Terenkripsi..."
                } else {
                    "Panggilan Terenkripsi End-to-End • $durationText"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF8696A0)
            )
            Spacer(modifier = Modifier.height(56.dp))

            if (isIncomingRinging) {
                // Swipe gesture slider to Answer / Decline
                Text(
                    text = "Geser kiri untuk tolak • Geser kanan untuk jawab",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF8696A0)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .height(64.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xFF1F2C34))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "Tolak", tint = Color(0xFFEA4335))
                        Icon(Icons.Default.Call, contentDescription = "Jawab", tint = Color(0xFF25D366))
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(swipeOffsetX.roundToInt(), 0) }
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        when {
                                            swipeOffsetX > 140f -> isIncomingRinging = false
                                            swipeOffsetX < -140f -> onEndCall()
                                        }
                                        swipeOffsetX = 0f
                                    },
                                    onHorizontalDrag = { _, dragAmount ->
                                        swipeOffsetX = (swipeOffsetX + dragAmount).coerceIn(-220f, 220f)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = Color(0xFF0B141A))
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (isMuted) Color.White else Color(0xFF222D34))
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = if (isMuted) "Nyalakan Mikrofon" else "Bisukan",
                            tint = if (isMuted) Color(0xFF0B141A) else Color.White
                        )
                    }
                    IconButton(
                        onClick = onEndCall,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEA4335))
                            .testTag("end_call_button")
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "Tutup Panggilan", tint = Color.White)
                    }
                    IconButton(
                        onClick = { isVideoEnabled = !isVideoEnabled },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (isVideoEnabled) Color.White else Color(0xFF222D34))
                    ) {
                        Icon(
                            imageVector = if (isVideoEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            contentDescription = if (isVideoEnabled) "Matikan Video" else "Aktifkan Video",
                            tint = if (isVideoEnabled) Color(0xFF0B141A) else Color.White
                        )
                    }
                }
            }
        }
    }
}
