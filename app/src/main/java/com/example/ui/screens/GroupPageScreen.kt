package com.example.ui.screens

import android.net.Uri
import com.example.utils.MemberItem
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.CardGiftcard
import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.WhatsAppTealDark
import com.example.utils.CommunityItem
import com.example.utils.CommunityType
import com.example.utils.GroupPageStore

@Composable
fun GroupPageTab(
    initialType: CommunityType = CommunityType.GROUP,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(GroupPageStore.loadItems(context)) }
    var activeType by remember(initialType) { mutableStateOf(initialType) }
    var editingItem by remember { mutableStateOf<CommunityItem?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var followedIds by remember { mutableStateOf(setOf<String>()) }
    var giftTargetName by remember { mutableStateOf<String?>(null) }
    var memberDialogTarget by remember { mutableStateOf<CommunityItem?>(null) }
    val membersMap = remember {
        mutableStateMapOf<String, List<MemberItem>>()
    }

    val filtered = remember(items, activeType, searchQuery) {
        items.filter {
            it.type == activeType &&
                (searchQuery.isBlank() ||
                    it.name.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true) ||
                    it.username.contains(searchQuery, ignoreCase = true))
        }
    }

    if (editingItem != null) {
        CommunitySettingsEditor(
            item = editingItem!!,
            isNew = isCreatingNew,
            onBack = {
                editingItem = null
                isCreatingNew = false
            },
            onSave = { updated ->
                val newList = if (isCreatingNew) {
                    listOf(updated) + items
                } else {
                    items.map { if (it.id == updated.id) updated else it }
                }
                items = newList
                GroupPageStore.saveItems(context, newList)
                Toast.makeText(
                    context,
                    if (updated.type == CommunityType.GROUP) "Pengaturan grup disimpan" else "Pengaturan halaman disimpan",
                    Toast.LENGTH_SHORT
                ).show()
                editingItem = null
                isCreatingNew = false
            },
            onDelete = if (!isCreatingNew) {
                { targetId ->
                    val newList = items.filterNot { it.id == targetId }
                    items = newList
                    GroupPageStore.saveItems(context, newList)
                    Toast.makeText(context, "Berhasil dihapus", Toast.LENGTH_SHORT).show()
                    editingItem = null
                    isCreatingNew = false
                }
            } else null
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showBackButton) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                Text(
                    text = "Grup & Halaman (FP)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Segmented Selector: Grup vs Halaman (FP)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SegmentedTypeChip(
                    modifier = Modifier.weight(1f),
                    label = "Grup",
                    icon = Icons.Outlined.Groups,
                    selected = activeType == CommunityType.GROUP,
                    onClick = { activeType = CommunityType.GROUP }
                )
                SegmentedTypeChip(
                    modifier = Modifier.weight(1f),
                    label = "Halaman (FP)",
                    icon = Icons.Outlined.Flag,
                    selected = activeType == CommunityType.PAGE,
                    onClick = { activeType = CommunityType.PAGE }
                )
            }
        }

        // Directory Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(if (activeType == CommunityType.GROUP) "Cari grup..." else "Cari komunitas / FP...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // Action Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (activeType == CommunityType.GROUP) {
                    "Grup Anda (${filtered.size})"
                } else {
                    "Halaman / FP Anda (${filtered.size})"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            FilledTonalButton(
                onClick = {
                    isCreatingNew = true
                    editingItem = if (activeType == CommunityType.GROUP) {
                        CommunityItem(
                            type = CommunityType.GROUP,
                            name = "",
                            username = "",
                            description = "",
                            category = GroupPageStore.groupCategories.first(),
                            privacy = GroupPageStore.groupPrivacyOptions.first(),
                            avatarColorIndex = (items.size) % AvatarColors.size,
                            metricLabel = "1 anggota aktif",
                            ageLabel = "Baru dibuat"
                        )
                    } else {
                        CommunityItem(
                            type = CommunityType.PAGE,
                            name = "",
                            username = "",
                            description = "",
                            category = GroupPageStore.pageCategories.first(),
                            privacy = GroupPageStore.pagePrivacyOptions.first(),
                            avatarColorIndex = (items.size + 2) % AvatarColors.size,
                            metricLabel = "0 views",
                            ageLabel = "Umur 1/60 hari"
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (activeType == CommunityType.GROUP) "Buat Grup" else "Buat FP")
            }
        }

        // List of Groups / Pages
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (activeType == CommunityType.GROUP) Icons.Outlined.Groups else Icons.Outlined.Flag,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (activeType == CommunityType.GROUP) "Belum ada grup" else "Belum ada halaman (FP)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Ketuk tombol buat di atas untuk menambahkan dan mengatur profilnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    val isGroup = item.type == CommunityType.GROUP
                    val isFollowed = followedIds.contains(item.id)
                    val slug = item.username.ifBlank { GroupPageStore.slugify(item.name) }
                    val shareUrl = if (isGroup) "https://cuitcuit.app/group/$slug" else "https://cuitcuit.app/community/$slug"
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CommunityPreviewCard(
                            item = item,
                            showManageButton = true,
                            onManageClick = {
                                isCreatingNew = false
                                editingItem = item
                            }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!isGroup) {
                                FilledTonalButton(
                                    onClick = {
                                        followedIds = if (isFollowed) followedIds - item.id else followedIds + item.id
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isFollowed) "Mengikuti" else "Ikuti", style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = { memberDialogTarget = item },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Anggota", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Gabung di ${item.name} via CuitCuit: $shareUrl")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Tautan"))
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bagikan", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { giftTargetName = item.name },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.CardGiftcard, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Hadiah", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (giftTargetName != null) {
        SendGiftDialog(
            recipientName = giftTargetName!!,
            onDismiss = { giftTargetName = null }
        )
    }

    if (memberDialogTarget != null) {
        val target = memberDialogTarget!!
        val currentList = membersMap[target.id] ?: listOf(
            MemberItem("Anda", "Pemilik"),
            MemberItem("Ahmad", "Moderator"),
            MemberItem("Budi", "Anggota")
        )
        var newMemberName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { memberDialogTarget = null },
            title = { Text("Anggota & Moderator") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newMemberName,
                            onValueChange = { newMemberName = it },
                            placeholder = { Text("Undang nama/@username") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val nm = newMemberName.trim()
                                if (nm.isNotEmpty()) {
                                    membersMap[target.id] = currentList + MemberItem(nm, "Anggota")
                                    newMemberName = ""
                                }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Undang")
                        }
                    }
                    currentList.forEach { member ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(member.name, style = MaterialTheme.typography.bodyMedium)
                            FilterChip(
                                selected = member.role != "Anggota",
                                onClick = {
                                    if (member.role != "Pemilik") {
                                        val nextRole = if (member.role == "Moderator") "Anggota" else "Moderator"
                                        membersMap[target.id] = currentList.map {
                                            if (it.name == member.name) it.copy(role = nextRole) else it
                                        }
                                    }
                                },
                                label = { Text(member.role, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { memberDialogTarget = null }) { Text("Selesai") }
            }
        )
    }
}

@Composable
private fun SegmentedTypeChip(
    modifier: Modifier = Modifier,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        tonalElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CommunityPreviewCard(
    item: CommunityItem,
    showManageButton: Boolean = false,
    onManageClick: () -> Unit = {}
) {
    val isGroup = item.type == CommunityType.GROUP
    val avatarColor = AvatarColors[item.avatarColorIndex.coerceIn(0, AvatarColors.lastIndex)]
    val initials = item.name
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifEmpty { if (isGroup) "GR" else "FP" }
    val privacyShort = if (item.privacy.startsWith("Publik", ignoreCase = true)) {
        if (isGroup) "Grup Publik" else "Halaman Publik"
    } else {
        if (isGroup) "Grup Privat" else "Halaman Privat"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(WhatsAppTealDark, EmeraldPrimary)
                        )
                    )
            ) {
                if (!item.bannerUri.isNullOrBlank()) {
                    AsyncImage(
                        model = Uri.parse(item.bannerUri),
                        contentDescription = "Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Avatar + Title + Meta Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(avatarColor.copy(alpha = 0.16f))
                        .border(2.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.avatarUri.isNullOrBlank()) {
                        AsyncImage(
                            model = Uri.parse(item.avatarUri),
                            contentDescription = "Foto Profil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = avatarColor
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.name.ifBlank { if (isGroup) "Grup Baru" else "Halaman Baru" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isGroup && item.isOwner) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Pemilik",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val slug = item.username.ifBlank { GroupPageStore.slugify(item.name) }
                        if (!isGroup) {
                            Icon(
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "@$slug • ${item.category} • $privacyShort • ${item.ageLabel} • ${item.metricLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (showManageButton) {
                    FilledTonalIconButton(
                        onClick = onManageClick,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Atur"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommunitySettingsEditor(
    item: CommunityItem,
    isNew: Boolean,
    onBack: () -> Unit,
    onSave: (CommunityItem) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val isGroup = item.type == CommunityType.GROUP
    val categories = if (isGroup) GroupPageStore.groupCategories else GroupPageStore.pageCategories
    val privacyOptions = if (isGroup) GroupPageStore.groupPrivacyOptions else GroupPageStore.pagePrivacyOptions

    var name by remember { mutableStateOf(item.name) }
    var username by remember { mutableStateOf(item.username) }
    var description by remember { mutableStateOf(item.description) }
    var category by remember { mutableStateOf(item.category) }
    var privacy by remember { mutableStateOf(item.privacy) }
    var avatarUri by remember { mutableStateOf(item.avatarUri) }
    var bannerUri by remember { mutableStateOf(item.bannerUri) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var privacyExpanded by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            avatarUri = uri.toString()
        }
    }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            bannerUri = uri.toString()
        }
    }

    val previewItem = item.copy(
        name = name,
        username = username,
        description = description,
        category = category,
        privacy = privacy,
        avatarUri = avatarUri,
        bannerUri = bannerUri
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header with Back
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                Text(
                    text = if (isGroup) {
                        if (isNew) "Buat Grup Baru" else "Pengaturan Grup"
                    } else {
                        if (isNew) "Buat Halaman (FP)" else "Pengaturan Halaman"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (onDelete != null) {
                IconButton(onClick = { onDelete(item.id) }) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Live Preview Card (matches uploaded screenshots!)
        CommunityPreviewCard(item = previewItem, showManageButton = false)

        // Form Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isGroup) "Pengaturan Grup" else "Pengaturan Halaman",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Nama
                LabeledField(label = if (isGroup) "Nama Grup" else "Nama Halaman") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text(if (isGroup) "Masukkan nama grup" else "Masukkan nama halaman") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Username / URL
                val safeSlug = username.ifBlank { GroupPageStore.slugify(name) }
                LabeledField(label = if (isGroup) "Username / URL Grup" else "Username / URL Halaman") {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.lowercase().replace(" ", "-") },
                        placeholder = { Text(if (isGroup) "ngopi" else "nama-halaman") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (isGroup) "Tautan grup: /group/$safeSlug" else "Tautan halaman: /community/$safeSlug",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                    )
                }

                // Deskripsi
                LabeledField(label = "Deskripsi") {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        placeholder = { Text(if (isGroup) "Ceritakan tentang grup ini..." else "Ceritakan tentang halaman ini...") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Kategori Dropdown
                LabeledField(label = "Kategori") {
                    ExposedDropdownMenuBox(
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = !categoryExpanded }
                    ) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        category = cat
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Privasi Dropdown
                LabeledField(label = if (isGroup) "Privasi Grup" else "Privasi Halaman") {
                    ExposedDropdownMenuBox(
                        expanded = privacyExpanded,
                        onExpandedChange = { privacyExpanded = !privacyExpanded }
                    ) {
                        OutlinedTextField(
                            value = privacy,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = privacyExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = privacyExpanded,
                            onDismissRequest = { privacyExpanded = false }
                        ) {
                            privacyOptions.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt) },
                                    onClick = {
                                        privacy = opt
                                        privacyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Foto Profil Upload
                LabeledField(
                    label = if (isGroup) "Foto Profil Grup (maks. 2 MB)" else "Foto Profil Halaman (maks. 2 MB)"
                ) {
                    ImagePickerRow(
                        selectedUri = avatarUri,
                        placeholder = "Belum ada foto dipilih",
                        onPickClick = { avatarPicker.launch("image/*") },
                        onClearClick = { avatarUri = null }
                    )
                }

                // Banner Upload
                LabeledField(
                    label = if (isGroup) "Banner Grup (maks. 2 MB)" else "Banner Halaman (maks. 2 MB)"
                ) {
                    ImagePickerRow(
                        selectedUri = bannerUri,
                        placeholder = "Gunakan banner gradasi bawaan",
                        onPickClick = { bannerPicker.launch("image/*") },
                        onClearClick = { bannerUri = null }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Action Buttons Row (matching screenshot!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val finalName = name.trim().ifEmpty {
                                if (isGroup) "Grup CuitCuit" else "Halaman CuitCuit"
                            }
                            val finalSlug = username.trim().ifEmpty { GroupPageStore.slugify(finalName) }
                            onSave(
                                item.copy(
                                    name = finalName,
                                    username = finalSlug,
                                    description = description.trim(),
                                    category = category,
                                    privacy = privacy,
                                    avatarUri = avatarUri,
                                    bannerUri = bannerUri
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Simpan Pengaturan")
                    }

                    OutlinedButton(
                        onClick = {
                            Toast.makeText(
                                context,
                                if (isGroup) "Fitur promosi grup aktif secara lokal" else "Fitur iklankan halaman aktif secara lokal",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, Color(0xFFD97706)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFD97706)
                        )
                    ) {
                        Icon(Icons.Outlined.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isGroup) "Promosi" else "Iklankan")
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun LabeledField(
    label: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        content()
    }
}

@Composable
private fun ImagePickerRow(
    selectedUri: String?,
    placeholder: String,
    onPickClick: () -> Unit,
    onClearClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (selectedUri.isNullOrBlank()) placeholder else "Gambar terpilih",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedUri.isNullOrBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!selectedUri.isNullOrBlank()) {
                    TextButton(
                        onClick = onClearClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Hapus")
                    }
                }
                FilledTonalButton(
                    onClick = onPickClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Pilih File", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
