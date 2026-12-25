package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled. Chat
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.CallEntity
import com.example.data.ContactEntity
import com.example.data.StatusEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainChatScreen(
    contacts: List<ContactEntity>,
    statuses: List<StatusEntity>,
    calls: List<CallEntity>,
    onContactClick: (ContactEntity) -> Unit,
    onAddContact: (String, String, String) -> Unit,
    onPostStatus: (String) -> Unit,
    onCallClick: (String, String, Boolean) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }
    var showNewContactDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("SecureChat", style = MaterialTheme.typography.titleLarge)
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    actions = {
                        IconButton(onClick = { /* Search */ }) {
                            Icon(Icons.Default.Search, contentDescription = "Cari")
                        }
                        IconButton(onClick = { showMenu = !showMenu }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Menu Lainnya")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Tambah Kontak") },
                                onClick = {
                                    showMenu = false
                                    showNewContactDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Tentang Enkripsi Lokal") },
                                onClick = { showMenu = false }
                            )
                        }
                    }
                )
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("CHATS") },
                        icon = { Icon(Icons.Default.Chat, contentDescription = null) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("STATUS") },
                        icon = { Icon(Icons.Default.DonutLarge, contentDescription = null) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("CALLS") },
                        icon = { Icon(Icons.Default.Call, contentDescription = null) }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("SETTINGS") },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> ChatsTab(contacts = contacts, onContactClick = onContactClick)
                1 -> StatusTab(statuses = statuses, onPostStatus = onPostStatus)
                2 -> CallsTab(calls = calls, onCallClick = onCallClick)
                3 -> SettingsTab()
            }
        }
    }

    if (showNewContactDialog) {
        NewContactDialog(
            onDismiss = { showNewContactDialog = false },
            onAddContact = onAddContact
        )
    }
}
