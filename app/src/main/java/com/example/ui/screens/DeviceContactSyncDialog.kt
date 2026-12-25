package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ContactEntity
import com.example.data.FirestoreDirectoryEntry
import com.example.ui.theme.AvatarColors
import com.example.utils.SearchUtils
import kotlin.math.abs

data class SyncedDeviceContact(
    val name: String,
    val phone: String,
    val normalizedPhone: String,
    val isRegistered: Boolean,
    val matchedContact: ContactEntity? = null,
    val matchedDirectoryEntry: FirestoreDirectoryEntry? = null,
    val publicUsername: String = "",
    val publicBio: String = ""
)

private fun normalizePhone(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.startsWith("62") -> digits
        digits.startsWith("0") -> "62" + digits.drop(1)
        else -> digits
    }
}

private fun readAndMatchDeviceContacts(
    context: Context,
    registeredContacts: List<ContactEntity>,
    directoryEntries: List<FirestoreDirectoryEntry>
): List<SyncedDeviceContact> {
    val regMap = registeredContacts.associateBy { normalizePhone(it.phone) }
    val dirMap = directoryEntries
        .filter { it.phoneNormalized.isNotBlank() }
        .associateBy { normalizePhone(it.phoneNormalized) }
    val seen = mutableSetOf<String>()
    val result = mutableListOf<SyncedDeviceContact>()

    runCatching {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIdx)?.trim().orEmpty()
                val rawPhone = cursor.getString(numIdx)?.trim().orEmpty()
                val norm = normalizePhone(rawPhone)
                if (name.isBlank() || norm.length < 6 || !seen.add(norm)) continue

                val matchedDir = dirMap[norm]
                val matched = regMap[norm]
                val usernameSlug = matchedDir?.username?.ifBlank { null }
                    ?: name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "pengguna" }
                result.add(
                    SyncedDeviceContact(
                        name = matchedDir?.name ?: matched?.name ?: name,
                        phone = rawPhone,
                        normalizedPhone = norm,
                        isRegistered = matchedDir != null || matched != null,
                        matchedContact = matched,
                        matchedDirectoryEntry = matchedDir,
                        publicUsername = usernameSlug,
                        publicBio = matchedDir?.bio?.ifBlank { null } ?: matched?.about ?: "Pengguna terdaftar CuitCuit"
                    )
                )
            }
        }
    }

    return result.sortedWith(compareByDescending<SyncedDeviceContact> { it.isRegistered }.thenBy { it.name.lowercase() })
}

@Composable
fun DeviceContactSyncDialog(
    registeredContacts: List<ContactEntity>,
    directoryEntries: List<FirestoreDirectoryEntry> = emptyList(),
    modeLabel: String = "Mulai Obrolan",
    onDismiss: () -> Unit,
    onSelectRegisteredChat: ((ContactEntity) -> Unit)? = null,
    onSelectDirectoryEntry: ((FirestoreDirectoryEntry) -> Unit)? = null,
    onSelectRegisteredCall: ((String, String, Boolean) -> Unit)? = null,
    onAddManualClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isSyncing by remember { mutableStateOf(false) }
    var syncedList by remember { mutableStateOf<List<SyncedDeviceContact>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }

    fun performSync() {
        isSyncing = true
        syncedList = readAndMatchDeviceContacts(context, registeredContacts, directoryEntries)
        isSyncing = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            performSync()
        } else {
            Toast.makeText(context, "Izin baca kontak diperlukan untuk menyinkronkan perangkat", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (hasPermission) {
            performSync()
        } else {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val filtered = remember(syncedList, searchQuery) {
        if (searchQuery.isBlank()) syncedList
        else syncedList.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                SearchUtils.matchesPhone(it.phone, searchQuery) ||
                SearchUtils.matchesUsername(it.publicUsername, searchQuery)
        }
    }

    val registeredCount = remember(syncedList) { syncedList.count { it.isRegistered } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(min = 380.dp, max = 690.dp)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = modeLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (hasPermission) {
                                "${syncedList.size} kontak perangkat • $registeredCount terdaftar di CuitCuit"
                            } else {
                                "Izinkan akses kontak untuk menyinkronkan"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(
                            onClick = {
                                if (hasPermission) {
                                    performSync()
                                    Toast.makeText(context, "Kontak perangkat disegarkan", Toast.LENGTH_SHORT).show()
                                } else {
                                    permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Sinkron Ulang")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "Tutup")
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari nama, no. HP, atau @username...", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
                        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )

                // Content area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 220.dp, max = 440.dp)
                ) {
                    when {
                        !hasPermission -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Akses kontak perangkat belum diizinkan. Berikan izin agar CuitCuit dapat menemukan teman yang sudah terdaftar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Izinkan & Sinkron Kontak")
                                }
                            }
                        }
                        isSyncing -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        filtered.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "Tidak ada kontak bernomor telepon yang ditemukan di perangkat ini."
                                    } else {
                                        "Kontak \"$searchQuery\" tidak ditemukan."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filtered, key = { it.normalizedPhone }) { item ->
                                    val avatarColor = AvatarColors[abs(item.name.hashCode()) % AvatarColors.size]
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (item.isRegistered) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = item.isRegistered && (item.matchedDirectoryEntry != null || item.matchedContact != null)) {
                                                val dirEntry = item.matchedDirectoryEntry
                                                val target = item.matchedContact
                                                when {
                                                    dirEntry != null && onSelectDirectoryEntry != null -> {
                                                        onSelectDirectoryEntry(dirEntry)
                                                        onDismiss()
                                                    }
                                                    target != null && onSelectRegisteredChat != null -> {
                                                        onSelectRegisteredChat(target)
                                                        onDismiss()
                                                    }
                                                    target != null && onSelectRegisteredCall != null -> {
                                                        onSelectRegisteredCall(target.id, target.name, false)
                                                        onDismiss()
                                                    }
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            // Avatar with CuitCuit badge if registered
                                            Box(modifier = Modifier.size(46.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(46.dp)
                                                        .clip(CircleShape)
                                                        .background(avatarColor.copy(alpha = 0.16f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = item.name.take(1).uppercase(),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = avatarColor
                                                    )
                                                }
                                                if (item.isRegistered) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .align(Alignment.BottomEnd)
                                                            .clip(CircleShape)
                                                            .background(Color.White)
                                                            .padding(2.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Image(
                                                            painter = painterResource(id = R.drawable.cuitcuit_logo),
                                                            contentDescription = "Terdaftar di CuitCuit"
                                                        )
                                                    }
                                                }
                                            }

                                            // Name & public info / phone
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = item.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (item.isRegistered) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Verified,
                                                            contentDescription = "Terdaftar",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                                if (item.isRegistered) {
                                                    Text(
                                                        text = "@${item.publicUsername} • ${item.publicBio}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                } else {
                                                    Text(
                                                        text = "${item.phone} • Belum terdaftar",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            // Action button: Chat / Call for registered, Undang for unregistered
                                            if (item.isRegistered && (item.matchedDirectoryEntry != null || item.matchedContact != null)) {
                                                val dirEntry = item.matchedDirectoryEntry
                                                val target = item.matchedContact
                                                if (onSelectRegisteredCall != null && target != null) {
                                                    IconButton(
                                                        onClick = {
                                                            onSelectRegisteredCall(target.id, target.name, false)
                                                            onDismiss()
                                                        }
                                                    ) {
                                                        Icon(Icons.Outlined.Call, contentDescription = "Panggil", tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                } else if (dirEntry != null && onSelectDirectoryEntry != null) {
                                                    FilledTonalIconButton(
                                                        onClick = {
                                                            onSelectDirectoryEntry(dirEntry)
                                                            onDismiss()
                                                        }
                                                    ) {
                                                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Chat", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                    }
                                                } else if (target != null && onSelectRegisteredChat != null) {
                                                    FilledTonalIconButton(
                                                        onClick = {
                                                            onSelectRegisteredChat(target)
                                                            onDismiss()
                                                        }
                                                    ) {
                                                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Chat", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            } else {
                                                OutlinedButton(
                                                    onClick = {
                                                        val share = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(
                                                                Intent.EXTRA_TEXT,
                                                                "Halo ${item.name}, yuk ngobrol aman dan terenkripsi di CuitCuit! Download & daftar di https://cuitcuit.app/invite"
                                                            )
                                                        }
                                                        context.startActivity(Intent.createChooser(share, "Undang ${item.name} ke CuitCuit"))
                                                    },
                                                    shape = RoundedCornerShape(999.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                                ) {
                                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Undang", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer button: Add contact manually
                if (onAddManualClick != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = {
                            onDismiss()
                            onAddManualClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tambah Kontak Manual")
                    }
                }
            }
        }
    }
}
