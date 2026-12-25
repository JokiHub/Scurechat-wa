package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CallEntity
import com.example.ui.theme.AvatarColors
import kotlin.math.abs

private fun readDeviceContactCount(context: Context): Int {
    return runCatching {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor -> cursor.count } ?: 0
    }.getOrDefault(0)
}

@Composable
fun CallsTab(
    calls: List<CallEntity>,
    onCallClick: (String, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var showGroupCallDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var refreshTick by remember { mutableStateOf(0) }

    val contactPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val count = readDeviceContactCount(context)
            Toast.makeText(context, "Berhasil menyinkronkan $count kontak dari perangkat", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Izin akses kontak diperlukan untuk sinkronisasi", Toast.LENGTH_SHORT).show()
        }
    }

    val filteredCalls = remember(calls, searchQuery, refreshTick) {
        if (searchQuery.isBlank()) calls
        else calls.filter {
            it.contactName.contains(searchQuery, ignoreCase = true) ||
                (if (it.isVideo) "video" else "suara").contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top action row: Sinkron Kontak | Panggil Banyak | Segarkan
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    val hasPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_CONTACTS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        val count = readDeviceContactCount(context)
                        Toast.makeText(context, "Sinkron selesai: $count kontak ditemukan", Toast.LENGTH_SHORT).show()
                    } else {
                        contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sinkron Kontak", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = { showGroupCallDialog = true },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Panggil Banyak", style = MaterialTheme.typography.labelMedium)
            }

            TextButton(
                onClick = {
                    refreshTick++
                    Toast.makeText(context, "Riwayat panggilan disegarkan", Toast.LENGTH_SHORT).show()
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text("Segarkan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Cari riwayat panggilan atau grup...", style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Grouped Card: Riwayat Panggilan
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Call,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Riwayat Panggilan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (filteredCalls.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) {
                                "Belum ada riwayat panggilan. Ketuk Sinkron Kontak atau mulai panggilan baru."
                            } else {
                                "Tidak ada panggilan yang cocok dengan \"$searchQuery\"."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredCalls) { call ->
                            val timeStr = android.text.format.DateFormat.format("dd MMM, HH.mm", call.timestamp).toString()
                            val avatarColor = AvatarColors[abs(call.contactName.hashCode()) % AvatarColors.size]
                            val isMissed = call.callType.equals("missed", ignoreCase = true) || call.duration == "00:00"
                            val statusColor = if (isMissed) Color(0xFFB91C1C) else MaterialTheme.colorScheme.primary
                            val typeLabel = if (call.isVideo) "Video" else "Suara"
                            val durationLabel = if (isMissed) "Tak terjawab" else call.duration

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(avatarColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = call.contactName.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = avatarColor
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = call.contactName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isMissed) Color(0xFFB91C1C) else MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isMissed) Icons.AutoMirrored.Filled.CallMissed else Icons.AutoMirrored.Filled.CallReceived,
                                                contentDescription = null,
                                                tint = statusColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "$typeLabel • $durationLabel • $timeStr",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMissed) Color(0xFFB91C1C) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onCallClick(call.contactId, call.contactName, false) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Call,
                                                    contentDescription = "Panggilan Suara",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onCallClick(call.contactId, call.contactName, true) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Videocam,
                                                    contentDescription = "Panggilan Video",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGroupCallDialog) {
        val participants = listOf("Ahmad", "Budi", "Citra", "Dewi")
        var selected by remember { mutableStateOf(setOf("Ahmad", "Budi")) }
        AlertDialog(
            onDismissRequest = { showGroupCallDialog = false },
            icon = { Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Panggilan Banyak Peserta") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pilih peserta untuk panggilan grup:", style = MaterialTheme.typography.bodySmall)
                    participants.forEach { p ->
                        val isChecked = selected.contains(p)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (isChecked) selected - p else selected + p
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = {
                                    selected = if (it) selected + p else selected - p
                                }
                            )
                            Text(p, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (selected.isEmpty()) {
                            Toast.makeText(context, "Pilih minimal 1 peserta", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val groupLabel = "Grup (${selected.joinToString(", ")})"
                        onCallClick("group_call", groupLabel, false)
                        showGroupCallDialog = false
                    }
                ) {
                    Text("Mulai Panggilan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGroupCallDialog = false }) { Text("Batal") }
            }
        )
    }
}
