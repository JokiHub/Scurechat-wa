package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CallEntity
import com.example.data.ContactEntity
import com.example.data.FirestoreDirectoryEntry
import com.example.data.StatusEntity
import com.example.utils.AdminRole
import com.example.utils.AdminRoleManager
import com.example.utils.AdminRoleState
import com.example.utils.SearchUtils
import com.example.utils.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class BottomNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private enum class MenuOverlayDialog {
    WALLET,
    QR_CARD,
    QR_SCANNER,
    ADS_TEXT,
    SUPPORT,
    ADMIN_PANEL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainChatScreen(
    contacts: List<ContactEntity>,
    unreadCounts: Map<String, Int> = emptyMap(),
    directoryResults: List<FirestoreDirectoryEntry> = emptyList(),
    directoryAll: List<FirestoreDirectoryEntry> = emptyList(),
    isSearchingDirectory: Boolean = false,
    onSearchDirectory: (String) -> Unit = {},
    onSelectDirectoryEntry: (FirestoreDirectoryEntry) -> Unit = {},
    statuses: List<StatusEntity>,
    calls: List<CallEntity>,
    onContactClick: (ContactEntity) -> Unit,
    onAddContact: (String, String, String) -> Unit,
    onPostStatus: (String) -> Unit,
    onCallClick: (String, String, Boolean) -> Unit,
    onThemePresetChange: (String) -> Unit = {},
    onLogout: () -> Unit = {},
    onUpdateProfile: (UserProfile, () -> Unit) -> Unit = { _, cb -> cb() }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val currentFirebaseUser = remember { Firebase.auth.currentUser }
    var adminRoleState by remember(currentFirebaseUser?.uid) {
        mutableStateOf(
            AdminRoleState(role = AdminRoleManager.resolveRole(currentFirebaseUser, emptyList()))
        )
    }
    DisposableEffect(currentFirebaseUser?.uid) {
        val registration = AdminRoleManager.observeAdminRoles(context, currentFirebaseUser) { updated ->
            adminRoleState = updated
        }
        onDispose { registration?.remove() }
    }

    var selectedTab by remember { mutableStateOf(0) } // 0=Chat,1=Status,2=Panggilan,3=Grup,4=Pengaturan (via Menu)
    var showMenu by remember { mutableStateOf(false) }
    var showNewContactDialog by remember { mutableStateOf(false) }
    var showContactSyncDialog by remember { mutableStateOf(false) }
    var showEncryptionAboutDialog by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var prefillContactName by remember { mutableStateOf("") }
    var prefillContactPhone by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(searchQuery) {
        onSearchDirectory(searchQuery)
    }
    LaunchedEffect(isSearchActive, selectedTab) {
        if (isSearchActive && selectedTab == 0) {
            kotlinx.coroutines.delay(100)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }
    var activeOverlayDialog by remember { mutableStateOf<MenuOverlayDialog?>(null) }
    var profileDialogContact by remember { mutableStateOf<ContactEntity?>(null) }
    var giftDialogContact by remember { mutableStateOf<ContactEntity?>(null) }

    val navItems = remember {
        listOf(
            BottomNavItem(
                label = "Chat",
                selectedIcon = Icons.Filled.Chat,
                unselectedIcon = Icons.Outlined.Chat
            ),
            BottomNavItem(
                label = "Status",
                selectedIcon = Icons.Filled.DonutLarge,
                unselectedIcon = Icons.Outlined.DonutLarge
            ),
            BottomNavItem(
                label = "Panggilan",
                selectedIcon = Icons.Filled.Call,
                unselectedIcon = Icons.Outlined.Call
            ),
            BottomNavItem(
                label = "Grup",
                selectedIcon = Icons.Filled.Groups,
                unselectedIcon = Icons.Outlined.Groups
            ),
            BottomNavItem(
                label = "Menu",
                selectedIcon = Icons.Filled.Menu,
                unselectedIcon = Icons.Outlined.Menu
            )
        )
    }

    val filteredContacts = remember(contacts, searchQuery) {
        if (searchQuery.isBlank()) {
            contacts
        } else {
            contacts.filter { contact ->
                SearchUtils.matchesContact(contact, searchQuery)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(280.dp)
            ) {
                // Header: Logo + Cuit Cuit
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.cuitcuit_logo),
                        contentDescription = "Cuit Cuit",
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "Cuit Cuit",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                DrawerMenuRow(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    label = "Dompet & Komisi",
                    onClick = {
                        scope.launch { drawerState.close() }
                        activeOverlayDialog = MenuOverlayDialog.WALLET
                    }
                )
                DrawerMenuRow(
                    icon = Icons.Outlined.Campaign,
                    label = "Iklan Teks",
                    onClick = {
                        scope.launch { drawerState.close() }
                        activeOverlayDialog = MenuOverlayDialog.ADS_TEXT
                    }
                )
                DrawerMenuRow(
                    icon = Icons.Outlined.HelpOutline,
                    label = "Kontak Support",
                    onClick = {
                        scope.launch { drawerState.close() }
                        activeOverlayDialog = MenuOverlayDialog.SUPPORT
                    }
                )
                if (adminRoleState.canAccessAdminPanel) {
                    DrawerMenuRow(
                        icon = Icons.Outlined.Shield,
                        label = if (adminRoleState.role == AdminRole.PRIMARY) "Panel Admin (Utama)" else "Panel Admin (Asisten)",
                        onClick = {
                            scope.launch { drawerState.close() }
                            activeOverlayDialog = MenuOverlayDialog.ADMIN_PANEL
                        }
                    )
                }
                DrawerMenuRow(
                    icon = Icons.Outlined.Settings,
                    label = "Pengaturan",
                    onClick = {
                        scope.launch { drawerState.close() }
                        isSearchActive = false
                        searchQuery = ""
                        selectedTab = 4
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                DrawerMenuRow(
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    label = "Keluar",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = {
                        scope.launch { drawerState.close() }
                        Toast.makeText(context, "Berhasil keluar", Toast.LENGTH_SHORT).show()
                        onLogout()
                    }
                )
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        navigationIcon = {
                            if (selectedTab == 4) {
                                IconButton(onClick = { selectedTab = 0 }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                                }
                            }
                        },
                        title = {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.cuitcuit_logo),
                                        contentDescription = "CuitCuit",
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "CuitCuit",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                modifier = Modifier.size(11.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = "E2EE",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = when (selectedTab) {
                                        0 -> "${contacts.size} obrolan terenkripsi"
                                        1 -> "Pembaruan status lokal"
                                        2 -> "Riwayat panggilan aman"
                                        3 -> "Grup & Halaman (FP)"
                                        else -> "Pengaturan pribadi"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            if (selectedTab == 0) {
                                IconButton(
                                    onClick = {
                                        isSearchActive = !isSearchActive
                                        if (!isSearchActive) searchQuery = ""
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                                        contentDescription = if (isSearchActive) "Tutup pencarian" else "Cari"
                                    )
                                }
                            }
                            Box {
                                IconButton(onClick = { showMenu = !showMenu }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "Menu Lainnya")
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Tambah Kontak") },
                                        leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            showNewContactDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Tentang Enkripsi Lokal") },
                                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            showEncryptionAboutDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    )

                    AnimatedVisibility(
                        visible = isSearchActive && selectedTab == 0,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        text = "Cari nama, no. HP, atau @username...",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Hapus pencarian",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { keyboardController?.hide() }
                                ),
                                shape = RoundedCornerShape(28.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
                                    unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    focusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    cursorColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .focusRequester(searchFocusRequester)
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEachIndexed { index, item ->
                            val isMenuButton = index == 4
                            val isSelected = if (isMenuButton) {
                                drawerState.isOpen || selectedTab == 4
                            } else {
                                selectedTab == index
                            }
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    if (isMenuButton) {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    } else {
                                        selectedTab = index
                                        if (index != 0) {
                                            isSearchActive = false
                                            searchQuery = ""
                                        }
                                    }
                                },
                                icon = {
                                    val totalUnread = unreadCounts.values.sum()
                                    if (index == 0 && totalUnread > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ) {
                                                    Text(
                                                        text = totalUnread.coerceAtMost(99).toString(),
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab == 0) {
                    FloatingActionButton(
                        onClick = { showNewContactDialog = true },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = "Tambah Kontak"
                        )
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Crossfade(targetState = selectedTab, label = "tab_transition") { tab ->
                    when (tab) {
                        0 -> ChatsTab(
                            contacts = filteredContacts,
                            unreadCounts = unreadCounts,
                            directoryResults = directoryResults,
                            isSearchingDirectory = isSearchingDirectory,
                            onSelectDirectoryEntry = onSelectDirectoryEntry,
                            onContactClick = onContactClick,
                            onAvatarClick = { contact -> profileDialogContact = contact },
                            isSearching = searchQuery.isNotBlank(),
                            searchQuery = searchQuery,
                            onAddFromSearch = { query ->
                                val trimmed = query.trim()
                                val digitCount = trimmed.count { it.isDigit() }
                                if (digitCount >= 6) {
                                    prefillContactPhone = trimmed
                                    prefillContactName = ""
                                } else {
                                    prefillContactName = trimmed.removePrefix("@")
                                    prefillContactPhone = ""
                                }
                                showNewContactDialog = true
                            },
                            onStartNewChat = { showContactSyncDialog = true }
                        )
                        1 -> StatusTab(
                            statuses = statuses,
                            onPostStatus = onPostStatus
                        )
                        2 -> CallsTab(
                            calls = calls,
                            onCallClick = onCallClick,
                            registeredContacts = contacts
                        )
                        3 -> GroupPageTab()
                        4 -> SettingsTab(
                            onThemePresetChange = onThemePresetChange,
                            totalContacts = contacts.size,
                            onLogout = onLogout,
                            onUpdateProfile = onUpdateProfile
                        )
                    }
                }
            }
        }
    }

    if (showContactSyncDialog) {
        DeviceContactSyncDialog(
            registeredContacts = contacts,
            directoryEntries = directoryAll,
            modeLabel = "Mulai Obrolan • Sinkron Kontak",
            onDismiss = { showContactSyncDialog = false },
            onSelectRegisteredChat = { contact -> onContactClick(contact) },
            onSelectDirectoryEntry = { entry -> onSelectDirectoryEntry(entry) },
            onAddManualClick = { showNewContactDialog = true }
        )
    }

    if (showNewContactDialog) {
        NewContactDialog(
            onDismiss = {
                showNewContactDialog = false
                prefillContactName = ""
                prefillContactPhone = ""
            },
            onAddContact = { name, phone, about ->
                onAddContact(name, phone, about)
                prefillContactName = ""
                prefillContactPhone = ""
            },
            initialName = prefillContactName,
            initialPhone = prefillContactPhone
        )
    }

    if (showEncryptionAboutDialog) {
        AlertDialog(
            onDismissRequest = { showEncryptionAboutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Tentang Enkripsi Lokal") },
            text = {
                Text(
                    "Semua pesan di CuitCuit dienkripsi dengan AES-256 sebelum dikirim dan disinkronkan secara aman melalui Cloud Firestore antar akun terdaftar.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showEncryptionAboutDialog = false }) {
                    Text("Mengerti")
                }
            }
        )
    }

    when (activeOverlayDialog) {
        MenuOverlayDialog.WALLET -> {
            WalletDialog(
                onDismiss = { activeOverlayDialog = null },
                onOpenQrCard = { activeOverlayDialog = MenuOverlayDialog.QR_CARD },
                onOpenQrScanner = { activeOverlayDialog = MenuOverlayDialog.QR_SCANNER }
            )
        }
        MenuOverlayDialog.QR_CARD -> {
            PersonalQrCardDialog(onDismiss = { activeOverlayDialog = null })
        }
        MenuOverlayDialog.QR_SCANNER -> {
            QrScannerDialog(onDismiss = { activeOverlayDialog = null })
        }
        MenuOverlayDialog.ADS_TEXT -> {
            AdsPromoUpgradeDialog(onDismiss = { activeOverlayDialog = null })
        }
        MenuOverlayDialog.SUPPORT -> {
            HelpSupportDialog(onDismiss = { activeOverlayDialog = null })
        }
        MenuOverlayDialog.ADMIN_PANEL -> {
            AdminPanelDialog(
                totalContacts = contacts.size,
                adminRoleState = adminRoleState,
                onDismiss = { activeOverlayDialog = null }
            )
        }
        null -> Unit
    }

    profileDialogContact?.let { contact ->
        PublicProfileDialog(
            name = contact.name,
            username = SearchUtils.toUsernameSlug(contact.name),
            bio = contact.about,
            phone = contact.phone,
            onDismiss = { profileDialogContact = null },
            onChat = {
                profileDialogContact = null
                onContactClick(contact)
            },
            onVoiceCall = {
                profileDialogContact = null
                onCallClick(contact.id, contact.name, false)
            },
            onVideoCall = {
                profileDialogContact = null
                onCallClick(contact.id, contact.name, true)
            },
            onSendGift = {
                profileDialogContact = null
                giftDialogContact = contact
            }
        )
    }

    giftDialogContact?.let { contact ->
        SendGiftDialog(
            recipientName = contact.name,
            onDismiss = { giftDialogContact = null },
            onSent = { giftDialogContact = null }
        )
    }
}

@Composable
private fun DrawerMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}
