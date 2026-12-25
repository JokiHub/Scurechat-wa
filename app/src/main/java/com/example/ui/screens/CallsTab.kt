package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CallEntity

@Composable
fun CallsTab(
    calls: List<CallEntity>,
    onCallClick: (String, String, Boolean) -> Unit
) {
    if (calls.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Belum ada riwayat panggilan.", style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(calls) { call ->
                val timeStr = android.text.format.DateFormat.format("dd MMM, HH:mm", call.timestamp).toString()
                ListItem(
                    headlineContent = { Text(call.contactName, style = MaterialTheme.typography.titleMedium) },
                    supportingContent = { Text("$timeStr • Durasi ${call.duration}", style = MaterialTheme.typography.bodySmall) },
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(call.contactName.take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
                        }
                    },
                    trailingContent = {
                        IconButton(onClick = { onCallClick(call.contactId, call.contactName, call.isVideo) }) {
                            Icon(
                                imageVector = if (call.isVideo) Icons.Default.Videocam else Icons.Default.Call,
                                contentDescription = "Panggil",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
                Divider(modifier = Modifier.padding(start = 74.dp), thickness = 0.5.dp)
            }
        }
    }
}
