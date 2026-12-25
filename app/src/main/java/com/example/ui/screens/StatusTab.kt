package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.StatusEntity

@Composable
fun StatusTab(
    statuses: List<StatusEntity>,
    onPostStatus: (String) -> Unit
) {
    var showPostDialog by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPostDialog = true },
                    headlineContent = { Text("Status Saya", style = MaterialTheme.typography.titleMedium) },
                    supportingContent = { Text("Ketuk untuk membuat pembaruan status", style = MaterialTheme.typography.bodySmall) },
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Pembaruan Terbaru", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }

            items(statuses) { status ->
                val timeStr = android.text.format.DateFormat.format("HH:mm", status.timestamp).toString()
                ListItem(
                    headlineContent = { Text(status.contactName, style = MaterialTheme.typography.titleMedium) },
                    supportingContent = { Text(status.text, style = MaterialTheme.typography.bodyMedium) },
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(status.contactName.take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
                        }
                    },
                    trailingContent = {
                        Text(timeStr, style = MaterialTheme.typography.labelSmall)
                    }
                )
                Divider(thickness = 0.5.dp)
            }
        }

        FloatingActionButton(
            onClick = { showPostDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_status_fab"),
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(Icons.Default.Add, contentDescription = "Tambah Status")
        }

        if (showPostDialog) {
            AlertDialog(
                onDismissRequest = { showPostDialog = false },
                title = { Text("Buat Status Baru") },
                text = {
                    OutlinedTextField(
                        value = statusText,
                        onValueChange = { statusText = it },
                        label = { Text("Tulis status...") },
                        modifier = Modifier.fillMaxWidth().testTag("status_input")
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        if (statusText.isNotBlank()) {
                            onPostStatus(statusText)
                            statusText = ""
                            showPostDialog = false
                        }
                    }) {
                        Text("Kirim")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPostDialog = false }) {
                        Text("Batal")
                    }
                }
            )
        }
    }
}
