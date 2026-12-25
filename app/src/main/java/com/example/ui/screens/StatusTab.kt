package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StatusEntity
import com.example.ui.theme.AvatarColors
import kotlin.math.abs

private val StatusComposerColors = listOf(
    Color(0xFF1CC6DC), // Cyan cerah seperti tangkapan layar
    Color(0xFF108B78), // Emerald CuitCuit
    Color(0xFF3B82F6), // Biru langit
    Color(0xFF7C3AED), // Ungu tenang
    Color(0xFFEC4899), // Merah muda ceria
    Color(0xFFEA580C), // Oranye senja
    Color(0xFF16A34A), // Hijau segar
    Color(0xFF1E293B)  // Slate gelap
)

private data class StatusFontStyle(
    val label: String,
    val family: FontFamily,
    val weight: FontWeight,
    val style: FontStyle
)

private val StatusFontStyles = listOf(
    StatusFontStyle("Normal", FontFamily.SansSerif, FontWeight.Normal, FontStyle.Normal),
    StatusFontStyle("Tebal", FontFamily.SansSerif, FontWeight.Bold, FontStyle.Normal),
    StatusFontStyle("Serif", FontFamily.Serif, FontWeight.Medium, FontStyle.Normal),
    StatusFontStyle("Miring", FontFamily.SansSerif, FontWeight.Medium, FontStyle.Italic),
    StatusFontStyle("Mono", FontFamily.Monospace, FontWeight.SemiBold, FontStyle.Normal)
)

@Composable
fun StatusTab(
    statuses: List<StatusEntity>,
    onPostStatus: (String) -> Unit
) {
    var showComposer by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showComposer = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(modifier = Modifier.size(56.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Status Saya",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ketuk untuk menulis status teks, foto, video, atau suara",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Pembaruan Terbaru",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 2.dp)
                )
            }

            if (statuses.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada pembaruan status. Ketuk Status Saya untuk menulis status baru!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(statuses) { status ->
                    val timeStr = android.text.format.DateFormat.format("HH:mm", status.timestamp).toString()
                    val avatarColor = AvatarColors[abs(status.contactName.hashCode()) % AvatarColors.size]
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(avatarColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = status.contactName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = avatarColor
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = status.contactName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = timeStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = status.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showComposer = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("fab_add_status")
        ) {
            Icon(Icons.Default.Edit, contentDescription = "Tulis Status")
        }
    }

    if (showComposer) {
        FullScreenStatusComposer(
            onDismiss = { showComposer = false },
            onPost = { text ->
                onPostStatus(text)
                showComposer = false
            }
        )
    }
}

@Composable
private fun FullScreenStatusComposer(
    onDismiss: () -> Unit,
    onPost: (String) -> Unit
) {
    val context = LocalContext.current
    var statusText by remember { mutableStateOf("") }
    var colorIndex by remember { mutableStateOf(0) }
    var fontIndex by remember { mutableStateOf(0) }
    val modes = listOf("Video", "Foto", "Teks", "Suara")
    var selectedMode by remember { mutableStateOf("Teks") }
    var isRecordingVoice by remember { mutableStateOf(false) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val label = if (selectedMode == "Video") "🎥 Status Video" else "📷 Status Foto"
            statusText = "$label: ${uri.lastPathSegment ?: "media"}"
        }
    }

    val bgColor = StatusComposerColors[colorIndex]
    val activeFont = StatusFontStyles[fontIndex]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
        ) {
            // Top bar: Close (X) on left, Aa & Palette on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(22.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.28f))
                            .clickable { fontIndex = (fontIndex + 1) % StatusFontStyles.size },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aa",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = activeFont.family
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.28f))
                            .clickable { colorIndex = (colorIndex + 1) % StatusComposerColors.size },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = "Ganti Warna", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }

            // Center text composer / mode content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                when (selectedMode) {
                    "Suara" -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(CircleShape)
                                    .background(if (isRecordingVoice) Color(0xFFEF4444) else Color.White.copy(alpha = 0.28f))
                                    .clickable {
                                        isRecordingVoice = !isRecordingVoice
                                        if (!isRecordingVoice) {
                                            statusText = "🎤 Status Suara (00:08)"
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = "Rekam Suara", tint = Color.White, modifier = Modifier.size(40.dp))
                            }
                            Text(
                                text = if (isRecordingVoice) "Merekam... ketuk untuk berhenti" else "Ketuk mikrofon untuk merekam status suara",
                                color = Color.White,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    else -> {
                        Box(contentAlignment = Alignment.Center) {
                            if (statusText.isEmpty()) {
                                Text(
                                    text = "Ketik status",
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 32.sp,
                                    fontFamily = activeFont.family,
                                    fontWeight = activeFont.weight,
                                    fontStyle = activeFont.style,
                                    textAlign = TextAlign.Center
                                )
                            }
                            BasicTextField(
                                value = statusText,
                                onValueChange = { statusText = it },
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 32.sp,
                                    fontFamily = activeFont.family,
                                    fontWeight = activeFont.weight,
                                    fontStyle = activeFont.style,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Send FAB appears when text or media is ready
            if (statusText.isNotBlank()) {
                FloatingActionButton(
                    onClick = {
                        onPost(statusText.trim())
                        Toast.makeText(context, "Status berhasil dibagikan", Toast.LENGTH_SHORT).show()
                    },
                    containerColor = Color.White,
                    contentColor = bgColor,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 20.dp, bottom = 84.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim Status")
                }
            }

            // Bottom dark bar with Video | Foto | Teks | Suara pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color(0xFF0E2A33).copy(alpha = 0.88f))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                modes.forEach { mode ->
                    val isActive = selectedMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isActive) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable {
                                selectedMode = mode
                                when (mode) {
                                    "Foto" -> mediaPicker.launch("image/*")
                                    "Video" -> mediaPicker.launch("video/*")
                                }
                            }
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode,
                            color = if (isActive) Color.White else Color.White.copy(alpha = 0.8f),
                            fontSize = 14.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
