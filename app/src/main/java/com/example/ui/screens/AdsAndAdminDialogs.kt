package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.utils.AdCampaign
import com.example.utils.AdminConfig
import com.example.utils.AdminRole
import com.example.utils.AdminRoleManager
import com.example.utils.AdminRoleState
import com.example.utils.ConversionBonusTier
import com.example.utils.CuitCuitFeatureStore
import com.example.utils.GroupPageStore
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

private val AdminTeal @Composable get() = MaterialTheme.colorScheme.primary
private val AdminSurfaceBg @Composable get() = MaterialTheme.colorScheme.background
private val AdminHeading @Composable get() = MaterialTheme.colorScheme.onSurface
private val AdminSubtext @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val AdminBorder @Composable get() = MaterialTheme.colorScheme.outlineVariant

@Composable
fun AdsPromoUpgradeDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var ads by remember { mutableStateOf(CuitCuitFeatureStore.loadAds(context)) }
    var currentPlan by remember { mutableStateOf(CuitCuitFeatureStore.getAccountPlan(context)) }
    var newAdTitle by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFEA580C).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Campaign, contentDescription = null, tint = Color(0xFFEA580C))
                        }
                        Text("Iklan, Promosi & Upgrade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Tutup")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Slot Banner Iklan Aktif", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("Promosikan Grup & Fanpage Anda ke lebih banyak pengguna CuitCuit.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newAdTitle,
                            onValueChange = { newAdTitle = it },
                            placeholder = { Text("Judul kampanye banner...") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val title = newAdTitle.trim().ifEmpty { "Promosi Entitas Baru" }
                                val updated = listOf(AdCampaign(title = title, type = "Banner", target = "Direktori & Chat", isActive = true)) + ads
                                ads = updated
                                CuitCuitFeatureStore.saveAds(context, updated)
                                newAdTitle = ""
                                Toast.makeText(context, "Kampanye ditambahkan", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Tambah")
                        }
                    }

                    Text("Kampanye Iklan (${ads.size})", style = MaterialTheme.typography.labelLarge)
                    ads.forEach { ad ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ad.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${ad.type} • ${ad.target}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = ad.isActive,
                                    onCheckedChange = { checked ->
                                        val updated = ads.map { if (it.id == ad.id) it.copy(isActive = checked) else it }
                                        ads = updated
                                        CuitCuitFeatureStore.saveAds(context, updated)
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Upgrade Akun & Paket Fitur", style = MaterialTheme.typography.labelLarge)
                    }
                    CuitCuitFeatureStore.upgradePlans.forEach { (planName, price, desc) ->
                        val isCurrent = currentPlan == planName
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                if (isCurrent) 2.dp else 0.8.dp,
                                if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    currentPlan = planName
                                    CuitCuitFeatureStore.setAccountPlan(context, planName)
                                    Toast.makeText(context, "Paket diubah ke $planName", Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$planName • $price", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isCurrent) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = "Aktif", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class AdminSection {
    HOME,
    ASSISTANTS,
    QUEUE,
    COMMISSION,
    SUPPORT,
    DEPOSIT,
    CONVERSION,
    TEXT_ADS,
    VIDEO_ADS,
    GROUP_PROMO
}

@Composable
fun AdminPanelDialog(
    totalContacts: Int,
    adminRoleState: AdminRoleState = AdminRoleState(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeSection by remember { mutableStateOf(AdminSection.HOME) }
    var config by remember { mutableStateOf(CuitCuitFeatureStore.loadAdminConfig(context)) }
    var financeQueue by remember { mutableStateOf(CuitCuitFeatureStore.loadAdminFinanceQueue(context)) }
    var adQueue by remember { mutableStateOf(CuitCuitFeatureStore.loadAdminAdQueue(context)) }
    val groupCount = remember { GroupPageStore.loadItems(context).size }

    var assistantEmailInput by remember { mutableStateOf("") }
    var isUpdatingAssistant by remember { mutableStateOf(false) }
    var assistantFeedbackError by remember { mutableStateOf<String?>(null) }

    if (!adminRoleState.canAccessAdminPanel) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Akses Ditolak") },
            text = {
                Text(
                    "Panel Admin hanya dapat diakses oleh Admin Utama (${AdminRoleManager.PRIMARY_ADMIN_EMAIL}) atau asisten yang telah ditambahkan."
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        )
        return
    }

    fun saveConfigAndToast(updated: AdminConfig, message: String) {
        config = updated
        CuitCuitFeatureStore.saveAdminConfig(context, updated)
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val isSubModal = activeSection != AdminSection.HOME && activeSection != AdminSection.QUEUE

    Dialog(
        onDismissRequest = {
            if (isSubModal) activeSection = AdminSection.HOME else onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isSubModal) MaterialTheme.colorScheme.surface else AdminSurfaceBg,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 740.dp)
        ) {
            when (activeSection) {
                AdminSection.HOME -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Shield, contentDescription = null, tint = AdminHeading, modifier = Modifier.size(24.dp))
                                Text("Panel Admin", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AdminHeading)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (adminRoleState.role == AdminRole.PRIMARY) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = if (adminRoleState.role == AdminRole.PRIMARY) "Utama" else "Asisten",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (adminRoleState.role == AdminRole.PRIMARY) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            AdminCloseCircleButton(onClick = onDismiss)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Pilih kategori panel admin di bawah untuk membuka halaman pengaturan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSubtext,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            OutlinedButton(
                                onClick = { activeSection = AdminSection.QUEUE },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = AdminTeal),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Outlined.Inbox, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Antrean & Daftar Iklan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AdminMenuRow(
                                    icon = Icons.Outlined.Shield,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                                    title = "Admin & Asisten",
                                    subtitle = if (adminRoleState.canManageAssistants) {
                                        "Utama: ${AdminRoleManager.PRIMARY_ADMIN_EMAIL} · ${adminRoleState.assistantEmails.size} asisten terdaftar."
                                    } else {
                                        "${adminRoleState.assistantEmails.size} asisten terdaftar · Hanya Admin Utama dapat mengelola."
                                    },
                                    onClick = { activeSection = AdminSection.ASSISTANTS }
                                )
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                AdminMenuRow(
                                    icon = Icons.Outlined.AutoAwesome,
                                    iconTint = Color(0xFFD97706),
                                    iconBg = Color(0xFFFEF3C7),
                                    title = "Komisi & Syarat",
                                    subtitle = "Bonus login ${config.loginBonusCoins} Koin · Umur grup/FP ${config.minGroupAgeDays} hari.",
                                    onClick = { activeSection = AdminSection.COMMISSION }
                                )
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                AdminMenuRow(
                                    icon = Icons.Outlined.HeadsetMic,
                                    iconTint = Color(0xFF0F766E),
                                    iconBg = Color(0xFFCCFBF1),
                                    title = "Kontak Support",
                                    subtitle = "Atur email, nomor telepon, jam layanan, dan catatan bantuan.",
                                    onClick = { activeSection = AdminSection.SUPPORT }
                                )
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                AdminMenuRow(
                                    icon = Icons.Outlined.AccountBalance,
                                    iconTint = Color(0xFFDC2626),
                                    iconBg = Color(0xFFFEE2E2),
                                    title = "Pengaturan Deposit",
                                    subtitle = "${if (config.depositEnabled) "Deposit Aktif" else "Deposit Nonaktif"} · ${config.depositBankName} (${config.depositAccountNumber})",
                                    onClick = { activeSection = AdminSection.DEPOSIT }
                                )
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                AdminMenuRow(
                                    icon = Icons.Outlined.CurrencyExchange,
                                    iconTint = Color(0xFF2563EB),
                                    iconBg = Color(0xFFDBEAFE),
                                    title = "Konversi & Koin",
                                    subtitle = "Kelola kurs konversi, paket koin, bonus tier, dan transaksi koin.",
                                    onClick = { activeSection = AdminSection.CONVERSION }
                                )
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                AdminMenuRow(
                                    icon = Icons.Outlined.Campaign,
                                    iconTint = Color(0xFF16A34A),
                                    iconBg = Color(0xFFDCFCE7),
                                    title = "Iklan Teks",
                                    subtitle = "${CuitCuitFeatureStore.formatRupiahSpaced(config.textAdPricePerDay)} / hari · Target ${CuitCuitFeatureStore.formatDots(config.textAdDailyImpressions)} tayang / hari.",
                                    onClick = { activeSection = AdminSection.TEXT_ADS }
                                )
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                AdminMenuRow(
                                    icon = Icons.Outlined.VideoLibrary,
                                    iconTint = Color(0xFF9333EA),
                                    iconBg = Color(0xFFF3E8FF),
                                    title = "Iklan Video",
                                    subtitle = "Moderasi dan kelola kampanye iklan video pengguna.",
                                    onClick = { activeSection = AdminSection.VIDEO_ADS }
                                )
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                AdminMenuRow(
                                    icon = Icons.Outlined.Inbox,
                                    iconTint = Color(0xFF4F46E5),
                                    iconBg = Color(0xFFE0E7FF),
                                    title = "Promosi Grup/HP",
                                    subtitle = "Moderasi permintaan promosi grup dan halaman komunitas.",
                                    onClick = { activeSection = AdminSection.GROUP_PROMO }
                                )
                            }
                        }
                    }
                }

                AdminSection.ASSISTANTS -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AdminModalHeader(
                            icon = Icons.Outlined.Shield,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            title = "Admin Utama & Asisten",
                            subtitle = if (adminRoleState.canManageAssistants) {
                                "Tambahkan atau hapus email akun Google asisten admin."
                            } else {
                                "Daftar admin aktif untuk operasional aplikasi."
                            },
                            onClose = { activeSection = AdminSection.HOME }
                        )
                        HorizontalDivider(color = AdminBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Primary Admin Card (locked)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = AdminRoleManager.PRIMARY_ADMIN_EMAIL,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AdminHeading
                                        )
                                        Text(
                                            text = "Admin Utama (permanen & tidak dapat dihapus)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AdminSubtext
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "Utama",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (adminRoleState.canManageAssistants) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(0.8.dp, AdminBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Tambah Asisten Admin",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AdminHeading
                                        )
                                        OutlinedTextField(
                                            value = assistantEmailInput,
                                            onValueChange = {
                                                assistantEmailInput = it
                                                assistantFeedbackError = null
                                            },
                                            placeholder = {
                                                Text(
                                                    "email.asisten@gmail.com",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                                )
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedBorderColor = AdminBorder,
                                                focusedBorderColor = AdminTeal
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        assistantFeedbackError?.let { msg ->
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                if (isUpdatingAssistant) return@Button
                                                isUpdatingAssistant = true
                                                assistantFeedbackError = null
                                                scope.launch {
                                                    val result = AdminRoleManager.addAssistant(
                                                        context = context,
                                                        currentAssistants = adminRoleState.assistantEmails,
                                                        rawEmail = assistantEmailInput
                                                    )
                                                    isUpdatingAssistant = false
                                                    result.onSuccess {
                                                        assistantEmailInput = ""
                                                        Toast.makeText(context, "Asisten admin berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                                                    }.onFailure { err ->
                                                        assistantFeedbackError = err.message ?: "Gagal menambahkan asisten"
                                                    }
                                                }
                                            },
                                            enabled = !isUpdatingAssistant && assistantEmailInput.isNotBlank(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AdminTeal,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                        ) {
                                            if (isUpdatingAssistant) {
                                                CircularProgressIndicator(
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Menyimpan...")
                                            } else {
                                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Tambah Asisten", fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(0.8.dp, AdminBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Anda masuk sebagai Asisten Admin. Hanya Admin Utama (${AdminRoleManager.PRIMARY_ADMIN_EMAIL}) yang dapat menambah atau menghapus asisten.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AdminSubtext,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            AdminQueueSectionCard(
                                title = "Daftar Asisten (${adminRoleState.assistantEmails.size})",
                                emptyText = "Belum ada asisten admin yang ditambahkan."
                            ) {
                                adminRoleState.assistantEmails.forEach { email ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(0.8.dp, AdminBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = email,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AdminHeading,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Asisten Admin • Akses operasional",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AdminSubtext
                                                )
                                            }
                                            if (adminRoleState.canManageAssistants) {
                                                IconButton(
                                                    onClick = {
                                                        if (isUpdatingAssistant) return@IconButton
                                                        isUpdatingAssistant = true
                                                        scope.launch {
                                                            val result = AdminRoleManager.removeAssistant(
                                                                context = context,
                                                                currentAssistants = adminRoleState.assistantEmails,
                                                                emailToRemove = email
                                                            )
                                                            isUpdatingAssistant = false
                                                            result.onSuccess {
                                                                Toast.makeText(context, "Asisten dihapus", Toast.LENGTH_SHORT).show()
                                                            }.onFailure { err ->
                                                                Toast.makeText(context, err.message ?: "Gagal menghapus asisten", Toast.LENGTH_LONG).show()
                                                            }
                                                        }
                                                    },
                                                    enabled = !isUpdatingAssistant
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.DeleteOutline,
                                                        contentDescription = "Hapus asisten $email",
                                                        tint = MaterialTheme.colorScheme.error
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

                AdminSection.QUEUE -> {
                    val pendingFinance = financeQueue.filter { it.status == "Menunggu" }
                    val pendingAds = adQueue.filter { it.status == "Menunggu" }
                    val processedTextAds = adQueue.filter { it.adType == "Teks" && it.status != "Menunggu" }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Inbox, contentDescription = null, tint = AdminHeading, modifier = Modifier.size(24.dp))
                                Text("Antrean & Daftar Iklan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AdminHeading, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            AdminCloseCircleButton(onClick = onDismiss)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Kelola persetujuan deposit, penarikan saldo, konfirmasi iklan baru, dan daftar iklan teks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSubtext,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            OutlinedButton(
                                onClick = { activeSection = AdminSection.HOME },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = AdminTeal),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pengaturan Admin", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }

                        AdminQueueSectionCard(
                            title = "Antrean Deposit & Penarikan (${pendingFinance.size})",
                            emptyText = "Tidak ada permintaan menunggu persetujuan."
                        ) {
                            pendingFinance.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.8.dp, AdminBorder),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = AdminHeading)
                                                Text("${item.type} • ${item.subtitle.ifBlank { item.dateLabel }}", style = MaterialTheme.typography.labelSmall, color = AdminSubtext)
                                            }
                                            Text(CuitCuitFeatureStore.formatRupiahSpaced(item.amountRupiah), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = AdminTeal)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    val updated = financeQueue.map { if (it.id == item.id) it.copy(status = "Disetujui") else it }
                                                    financeQueue = updated
                                                    CuitCuitFeatureStore.saveAdminFinanceQueue(context, updated)
                                                    if (item.type == "Deposit") {
                                                        val newRp = CuitCuitFeatureStore.getRupiahBalance(context) + item.amountRupiah
                                                        CuitCuitFeatureStore.setRupiahBalance(context, newRp)
                                                        CuitCuitFeatureStore.recordTransaction(
                                                            context = context,
                                                            title = "Deposit Disetujui (${item.title})",
                                                            amount = item.amountRupiah.toInt(),
                                                            bank = "Admin",
                                                            category = "Deposit",
                                                            currency = "RP",
                                                            status = "Berhasil"
                                                        )
                                                    }
                                                    Toast.makeText(context, "${item.type} disetujui", Toast.LENGTH_SHORT).show()
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = AdminTeal),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) { Text("Setujui", style = MaterialTheme.typography.labelSmall) }
                                            OutlinedButton(
                                                onClick = {
                                                    val updated = financeQueue.map { if (it.id == item.id) it.copy(status = "Ditolak") else it }
                                                    financeQueue = updated
                                                    CuitCuitFeatureStore.saveAdminFinanceQueue(context, updated)
                                                    if (item.type == "Penarikan") {
                                                        val refund = item.amountRupiah + CuitCuitFeatureStore.WITHDRAW_ADMIN_FEE
                                                        CuitCuitFeatureStore.setRupiahBalance(context, CuitCuitFeatureStore.getRupiahBalance(context) + refund)
                                                        CuitCuitFeatureStore.recordTransaction(
                                                            context = context,
                                                            title = "Pengembalian Penarikan Ditolak",
                                                            amount = refund.toInt(),
                                                            bank = "Admin",
                                                            category = "Penarikan",
                                                            currency = "RP",
                                                            status = "Berhasil"
                                                        )
                                                    }
                                                    Toast.makeText(context, "${item.type} ditolak", Toast.LENGTH_SHORT).show()
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, Color(0xFFDC2626)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) { Text("Tolak", style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                        }

                        AdminQueueSectionCard(
                            title = "Antrean Konfirmasi Iklan (${pendingAds.size})",
                            emptyText = "Tidak ada iklan yang menunggu konfirmasi."
                        ) {
                            pendingAds.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.8.dp, AdminBorder),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = AdminHeading)
                                        Text("${item.adType} • Target: ${item.target} • ${CuitCuitFeatureStore.formatRupiahSpaced(item.dailyBudget)}/hari", style = MaterialTheme.typography.labelSmall, color = AdminSubtext)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    val updated = adQueue.map { if (it.id == item.id) it.copy(status = "Disetujui", isActive = true) else it }
                                                    adQueue = updated
                                                    CuitCuitFeatureStore.saveAdminAdQueue(context, updated)
                                                    Toast.makeText(context, "Iklan disetujui", Toast.LENGTH_SHORT).show()
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = AdminTeal),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) { Text("Setujui", style = MaterialTheme.typography.labelSmall) }
                                            OutlinedButton(
                                                onClick = {
                                                    val updated = adQueue.map { if (it.id == item.id) it.copy(status = "Ditolak", isActive = false) else it }
                                                    adQueue = updated
                                                    CuitCuitFeatureStore.saveAdminAdQueue(context, updated)
                                                    Toast.makeText(context, "Iklan ditolak", Toast.LENGTH_SHORT).show()
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, Color(0xFFDC2626)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) { Text("Tolak", style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                        }

                        AdminQueueSectionCard(
                            title = "Daftar Iklan Teks (${processedTextAds.size})",
                            emptyText = "Belum ada iklan yang sudah diproses."
                        ) {
                            processedTextAds.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.8.dp, AdminBorder),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = AdminHeading)
                                            Text("${item.status} • ${item.target}", style = MaterialTheme.typography.labelSmall, color = if (item.status == "Disetujui") Color(0xFF15803D) else Color(0xFFDC2626))
                                        }
                                        if (item.status == "Disetujui") {
                                            Switch(
                                                checked = item.isActive,
                                                onCheckedChange = { checked ->
                                                    val updated = adQueue.map { if (it.id == item.id) it.copy(isActive = checked) else it }
                                                    adQueue = updated
                                                    CuitCuitFeatureStore.saveAdminAdQueue(context, updated)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 1. Komisi & Syarat (Screenshot 1)
                AdminSection.COMMISSION -> {
                    var loginBonus by remember { mutableStateOf(config.loginBonusCoins.toString()) }
                    var groupComm by remember { mutableStateOf(config.groupCommissionPerActiveMember.toString()) }
                    var groupAge by remember { mutableStateOf(config.minGroupAgeDays.toString()) }
                    var groupTotalMem by remember { mutableStateOf(config.minGroupTotalMembers.toString()) }
                    var groupActiveMem by remember { mutableStateOf(config.minGroupActiveMembers.toString()) }
                    var groupActiveDays by remember { mutableStateOf(config.minGroupActiveDaysPerMonth.toString()) }
                    var pageComm by remember { mutableStateOf(config.pageCommissionPer1000Views.toString()) }
                    var pageAge by remember { mutableStateOf(config.minPageAgeDays.toString()) }
                    var pageFollowers by remember { mutableStateOf(config.minPageFollowers.toString()) }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        AdminModalHeader(
                            icon = Icons.Outlined.AutoAwesome,
                            iconTint = Color(0xFFD97706),
                            iconBg = Color(0xFFFEF3C7),
                            title = "Komisi & Syarat",
                            subtitle = "Bonus login ${config.loginBonusCoins} Koin · Umur grup/FP ${config.minGroupAgeDays} hari.",
                            onClose = { activeSection = AdminSection.HOME }
                        )
                        HorizontalDivider(color = AdminBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AdminLabeledNumberField("Bonus Login Harian (Koin)", loginBonus) { loginBonus = it }
                            AdminLabeledNumberField("Komisi Grup per Anggota Aktif Harian (Koin, default 100)", groupComm) { groupComm = it }
                            AdminLabeledNumberField("Syarat Umur Grup (hari, default 60)", groupAge) { groupAge = it }
                            AdminLabeledNumberField("Syarat Minimal Total Anggota Grup (default 5000)", groupTotalMem) { groupTotalMem = it }
                            AdminLabeledNumberField("Syarat Minimal Anggota Aktif/Online Grup (default 200)", groupActiveMem) { groupActiveMem = it }
                            AdminLabeledNumberField("Syarat Minimal Hari Aktif per Anggota / Bulan (1–30 hari, default 20)", groupActiveDays) { groupActiveDays = it }
                            AdminLabeledNumberField("Komisi Halaman per 1.000 Views (Koin)", pageComm) { pageComm = it }
                            AdminLabeledNumberField("Syarat Umur Halaman / Fans Page (hari, default 60)", pageAge) { pageAge = it }
                            AdminLabeledNumberField("Syarat Minimal Follower Halaman / FP (default 5000)", pageFollowers) { pageFollowers = it }

                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    saveConfigAndToast(
                                        config.copy(
                                            loginBonusCoins = loginBonus.toIntOrNull() ?: 10,
                                            groupCommissionPerActiveMember = groupComm.toIntOrNull() ?: 500,
                                            minGroupAgeDays = groupAge.toIntOrNull() ?: 60,
                                            minGroupTotalMembers = groupTotalMem.toIntOrNull() ?: 5000,
                                            minGroupActiveMembers = groupActiveMem.toIntOrNull() ?: 3000,
                                            minGroupActiveDaysPerMonth = (groupActiveDays.toIntOrNull() ?: 20).coerceIn(1, 30),
                                            pageCommissionPer1000Views = pageComm.toIntOrNull() ?: 100,
                                            minPageAgeDays = pageAge.toIntOrNull() ?: 60,
                                            minPageFollowers = pageFollowers.toIntOrNull() ?: 5000
                                        ),
                                        "Komisi & syarat berhasil disimpan"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AdminTeal),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                            ) {
                                Text("Simpan Komisi & Syarat", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 2. Kontak Support (Screenshot 2)
                AdminSection.SUPPORT -> {
                    var emailInput by remember { mutableStateOf(config.supportEmail) }
                    var phoneInput by remember { mutableStateOf(config.supportPhone) }
                    var hoursInput by remember { mutableStateOf(config.supportHours) }
                    var notesInput by remember { mutableStateOf(config.supportNotes) }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        AdminModalHeader(
                            icon = Icons.Outlined.HeadsetMic,
                            iconTint = Color(0xFF0F766E),
                            iconBg = Color(0xFFCCFBF1),
                            title = "Kontak Support",
                            subtitle = "Atur email, nomor telepon, jam layanan, dan catatan bantuan.",
                            onClose = { activeSection = AdminSection.HOME }
                        )
                        HorizontalDivider(color = AdminBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Pengaturan Kontak Support", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = AdminHeading)
                            Text(
                                "Informasi ini akan ditampilkan kepada pengguna di halaman Kontak Support dan Pengaturan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSubtext
                            )
                            AdminLabeledTextField("Email Support", emailInput, "support@domainanda.com", KeyboardType.Email) { emailInput = it }
                            AdminLabeledTextField("Nomor Telepon / Pesan", phoneInput, "0812xxxxxxxx", KeyboardType.Phone) { phoneInput = it }
                            AdminLabeledTextField("Jam Layanan", hoursInput, "Senin–Jumat, 09.00–17.00 WIB") { hoursInput = it }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Catatan Bantuan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = AdminHeading)
                                OutlinedTextField(
                                    value = notesInput,
                                    onValueChange = { notesInput = it },
                                    placeholder = { Text("Pesan singkat untuk pengguna yang membutuhkan bantuan.", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)) },
                                    minLines = 3,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = AdminBorder,
                                        focusedBorderColor = AdminTeal
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    saveConfigAndToast(
                                        config.copy(
                                            supportEmail = emailInput,
                                            supportPhone = phoneInput,
                                            supportHours = hoursInput,
                                            supportNotes = notesInput
                                        ),
                                        "Kontak Support disimpan"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AdminTeal),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                            ) {
                                Text("Simpan Kontak Support", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 3. Pengaturan Deposit (Screenshot 3)
                AdminSection.DEPOSIT -> {
                    var depositEnabled by remember { mutableStateOf(config.depositEnabled) }
                    var bankInput by remember { mutableStateOf(config.depositBankName) }
                    var accNumInput by remember { mutableStateOf(config.depositAccountNumber) }
                    var accHolderInput by remember { mutableStateOf(config.depositAccountHolder) }
                    var supportContactInput by remember { mutableStateOf(config.depositSupportContact) }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        AdminModalHeader(
                            icon = Icons.Outlined.AccountBalance,
                            iconTint = Color(0xFFDC2626),
                            iconBg = Color(0xFFFEE2E2),
                            title = "Pengaturan Deposit",
                            subtitle = "${if (depositEnabled) "Deposit Aktif" else "Deposit Nonaktif"} · ${bankInput.ifBlank { "Sinarmas" }} (${accNumInput.ifBlank { "0018324865" }})",
                            onClose = { activeSection = AdminSection.HOME }
                        )
                        HorizontalDivider(color = AdminBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Card 1: Status Fitur Deposit
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, AdminBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Status Fitur Deposit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AdminHeading)
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (depositEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                            border = BorderStroke(
                                                0.6.dp,
                                                if (depositEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                                            )
                                        ) {
                                            Text(
                                                text = if (depositEnabled) "Aktif" else "Nonaktif",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (depositEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (depositEnabled) {
                                            "Pengajuan deposit saldo dan deposit koin baru sedang dibuka untuk pengguna."
                                        } else {
                                            "Pengajuan deposit saldo dan deposit koin baru sedang ditutup untuk pengguna."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AdminSubtext
                                    )
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Button(
                                            onClick = {
                                                depositEnabled = !depositEnabled
                                                saveConfigAndToast(
                                                    config.copy(depositEnabled = depositEnabled),
                                                    if (depositEnabled) "Fitur deposit diaktifkan" else "Fitur deposit dinonaktifkan"
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (depositEnabled) MaterialTheme.colorScheme.error else AdminTeal,
                                                contentColor = if (depositEnabled) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                                        ) {
                                            Text(if (depositEnabled) "Nonaktifkan Deposit" else "Aktifkan Deposit", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            // Card 2: Rekening Tujuan Deposit
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, AdminBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Rekening Tujuan Deposit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = AdminHeading)
                                    Text(
                                        "Informasi ini akan ditampilkan kepada pengguna setelah menekan tombol Deposit.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AdminSubtext
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            AdminLabeledTextField("Bank / E-Wallet", bankInput, "Sinarmas") { bankInput = it }
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            AdminLabeledTextField("Nomor Rekening", accNumInput, "0018324865", KeyboardType.Number) { accNumInput = it }
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            AdminLabeledTextField("Nama Penerima", accHolderInput, "AHMAD MUJIB") { accHolderInput = it }
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            AdminLabeledTextField("Kontak Support", supportContactInput, "08137736907 ( WA )") { supportContactInput = it }
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            saveConfigAndToast(
                                                config.copy(
                                                    depositEnabled = depositEnabled,
                                                    depositBankName = bankInput.ifBlank { "Sinarmas" },
                                                    depositAccountNumber = accNumInput.ifBlank { "0018324865" },
                                                    depositAccountHolder = accHolderInput,
                                                    depositSupportContact = supportContactInput
                                                ),
                                                "Rekening deposit disimpan"
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AdminTeal),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                                    ) {
                                        Text("Simpan Rekening Deposit", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Konversi & Koin (Screenshot 4)
                AdminSection.CONVERSION -> {
                    var rpToCoin by remember { mutableStateOf(config.rupiahToCoinRate.toString()) }
                    var coinToRp by remember { mutableStateOf(config.coinToRupiahRate.toString()) }
                    var minGift by remember { mutableStateOf(config.minSendGiftCoins.toString()) }
                    var tiers by remember { mutableStateOf(config.conversionBonusTiers) }

                    val activeRpToCoin = rpToCoin.toLongOrNull() ?: config.rupiahToCoinRate
                    val activeCoinToRp = coinToRp.toLongOrNull() ?: config.coinToRupiahRate
                    val activeMinGift = minGift.toIntOrNull() ?: config.minSendGiftCoins

                    Column(modifier = Modifier.fillMaxWidth()) {
                        AdminModalHeader(
                            icon = Icons.Outlined.CurrencyExchange,
                            iconTint = Color(0xFF2563EB),
                            iconBg = Color(0xFFDBEAFE),
                            title = "Konversi & Koin",
                            subtitle = "Kelola kurs konversi, paket koin, bonus tier, dan transaksi koin.",
                            onClose = { activeSection = AdminSection.HOME }
                        )
                        HorizontalDivider(color = AdminBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Atur kurs konversi dua arah, minimal kirim Gift, dan bonus nominal tertentu di bawah.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSubtext
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(modifier = Modifier.weight(1f)) {
                                    AdminLabeledNumberField("Kurs Rupiah → Koin (Rp per 1 Koin)", rpToCoin) { rpToCoin = it }
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    AdminLabeledNumberField("Kurs Koin → Rupiah (Rp per 1 Koin)", coinToRp) { coinToRp = it }
                                }
                            }
                            AdminLabeledNumberField("Minimal Kirim Gift (Koin, default 2)", minGift) { minGift = it }

                            // Summary Bar
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(0.8.dp, AdminBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Aktif: Rupiah → Koin: Rp $activeRpToCoin/Koin · Koin → Rupiah: Rp $activeCoinToRp/Koin · Min. Gift: $activeMinGift Koin",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = AdminHeading,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Bonus Konversi Rupiah → Koin",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminHeading,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val nextMin = (tiers.maxOfOrNull { it.minRupiah } ?: 0L) + 50000L
                                        tiers = tiers + ConversionBonusTier(minRupiah = nextMin, bonusPercent = 5)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AdminBorder),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = AdminTeal)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tambah Tier Bonus", style = MaterialTheme.typography.labelMedium, color = AdminTeal)
                                }
                            }

                            tiers.forEach { tier ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(0.8.dp, AdminBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Column(modifier = Modifier.weight(1.6f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Minimal Konversi (Rp)", style = MaterialTheme.typography.labelSmall, color = AdminSubtext)
                                            OutlinedTextField(
                                                value = if (tier.minRupiah == 0L) "" else tier.minRupiah.toString(),
                                                onValueChange = { value ->
                                                    if (value.all(Char::isDigit)) {
                                                        val parsed = value.toLongOrNull() ?: 0L
                                                        tiers = tiers.map { if (it.id == tier.id) it.copy(minRupiah = parsed) else it }
                                                    }
                                                },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    unfocusedBorderColor = AdminBorder,
                                                    focusedBorderColor = AdminTeal
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        Column(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Bonus (%)", style = MaterialTheme.typography.labelSmall, color = AdminSubtext)
                                            OutlinedTextField(
                                                value = tier.bonusPercent.toString(),
                                                onValueChange = { value ->
                                                    if (value.all(Char::isDigit)) {
                                                        val parsed = (value.toIntOrNull() ?: 0).coerceIn(0, 100)
                                                        tiers = tiers.map { if (it.id == tier.id) it.copy(bonusPercent = parsed) else it }
                                                    }
                                                },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    unfocusedBorderColor = AdminBorder,
                                                    focusedBorderColor = AdminTeal
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        OutlinedIconButton(
                                            onClick = { tiers = tiers.filterNot { it.id == tier.id } },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                            colors = IconButtonDefaults.outlinedIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                contentColor = Color(0xFFDC2626)
                                            ),
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus tier", modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    saveConfigAndToast(
                                        config.copy(
                                            rupiahToCoinRate = (rpToCoin.toLongOrNull() ?: 12L).coerceAtLeast(1L),
                                            coinToRupiahRate = (coinToRp.toLongOrNull() ?: 10L).coerceAtLeast(1L),
                                            minSendGiftCoins = (minGift.toIntOrNull() ?: 2).coerceAtLeast(1),
                                            conversionBonusTiers = tiers
                                        ),
                                        "Kurs & bonus tier disimpan"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AdminTeal),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Simpan Kurs & Bonus", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 5. Iklan Teks (Screenshot 5)
                AdminSection.TEXT_ADS -> {
                    var priceInput by remember { mutableStateOf(config.textAdPricePerDay.toString()) }
                    var impInput by remember { mutableStateOf(config.textAdDailyImpressions.toString()) }
                    var disc1 by remember { mutableStateOf(config.textAdDiscount1Day.toString()) }
                    var disc3 by remember { mutableStateOf(config.textAdDiscount3Days.toString()) }
                    var disc7 by remember { mutableStateOf(config.textAdDiscount7Days.toString()) }
                    var disc14 by remember { mutableStateOf(config.textAdDiscount14Days.toString()) }
                    var disc30 by remember { mutableStateOf(config.textAdDiscount30Days.toString()) }
                    var selectedPkgDays by remember { mutableStateOf(1) }

                    val dailyPrice = priceInput.toLongOrNull() ?: 0L
                    val dailyImp = impInput.toIntOrNull() ?: 0

                    val packages = listOf(
                        Triple(1, "1 Hari", disc1.toIntOrNull() ?: 0),
                        Triple(3, "3 Hari", disc3.toIntOrNull() ?: 0),
                        Triple(7, "1 Minggu (7 Hari)", disc7.toIntOrNull() ?: 0),
                        Triple(14, "2 Minggu (14 Hari)", disc14.toIntOrNull() ?: 0),
                        Triple(30, "1 Bulan (30 Hari)", disc30.toIntOrNull() ?: 0)
                    )
                    val activePkg = packages.firstOrNull { it.first == selectedPkgDays } ?: packages.first()
                    val activeBaseCost = dailyPrice * activePkg.first
                    val activeFinalCost = (activeBaseCost * (100 - activePkg.third.coerceIn(0, 100)) / 100.0).roundToLong()

                    Column(modifier = Modifier.fillMaxWidth()) {
                        AdminModalHeader(
                            icon = Icons.Outlined.Campaign,
                            iconTint = Color(0xFF16A34A),
                            iconBg = Color(0xFFDCFCE7),
                            title = "Iklan Teks",
                            subtitle = "${CuitCuitFeatureStore.formatRupiahSpaced(dailyPrice)} / hari · Target ${CuitCuitFeatureStore.formatDots(dailyImp)} tayang / hari.",
                            onClose = { activeSection = AdminSection.HOME }
                        )
                        HorizontalDivider(color = AdminBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AdminLabeledNumberField("Biaya Iklan per Hari (Rp)", priceInput) { priceInput = it }
                            AdminLabeledNumberField("Target Tayangan per Hari", impInput) { impInput = it }

                            // Simulasi Paket Durasi Iklan Card
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, AdminBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Simulasi Paket Durasi Iklan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AdminHeading)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        packages.forEach { (days, label, _) ->
                                            val isSelected = selectedPkgDays == days
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (isSelected) AdminTeal else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, if (isSelected) AdminTeal else AdminBorder),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { selectedPkgDays = days }
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else AdminHeading,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(0.8.dp, AdminBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Paket ${activePkg.second}: Biaya ${CuitCuitFeatureStore.formatRupiahSpaced(activeFinalCost)} · Target ${CuitCuitFeatureStore.formatDots(dailyImp * activePkg.first)} tayangan",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AdminHeading,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }

                                    // Table Header
                                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                        Text("Paket Durasi", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AdminHeading, modifier = Modifier.weight(1.3f))
                                        Text("Diskon (%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AdminHeading, modifier = Modifier.weight(0.9f))
                                        Text("Biaya Akhir", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AdminHeading, modifier = Modifier.weight(1.4f))
                                        Text("Tayangan", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AdminHeading, modifier = Modifier.weight(1f))
                                    }
                                    HorizontalDivider(color = AdminBorder)

                                    DurationDiscountRow("1 Hari", disc1, dailyPrice * 1, "${CuitCuitFeatureStore.formatDots(dailyImp * 1)}", selectedPkgDays == 1, onSelect = { selectedPkgDays = 1 }) { disc1 = it }
                                    DurationDiscountRow("3 Hari", disc3, dailyPrice * 3, "${CuitCuitFeatureStore.formatDots(dailyImp * 3)}", selectedPkgDays == 3, onSelect = { selectedPkgDays = 3 }) { disc3 = it }
                                    DurationDiscountRow("1 Minggu", disc7, dailyPrice * 7, "${CuitCuitFeatureStore.formatDots(dailyImp * 7)}", selectedPkgDays == 7, onSelect = { selectedPkgDays = 7 }) { disc7 = it }
                                    DurationDiscountRow("2 Minggu", disc14, dailyPrice * 14, "${CuitCuitFeatureStore.formatDots(dailyImp * 14)}", selectedPkgDays == 14, onSelect = { selectedPkgDays = 14 }) { disc14 = it }
                                    DurationDiscountRow("1 Bulan", disc30, dailyPrice * 30, "${CuitCuitFeatureStore.formatDots(dailyImp * 30)}", selectedPkgDays == 30, onSelect = { selectedPkgDays = 30 }) { disc30 = it }
                                }
                            }

                            Button(
                                onClick = {
                                    saveConfigAndToast(
                                        config.copy(
                                            textAdPricePerDay = dailyPrice,
                                            textAdDailyImpressions = dailyImp,
                                            textAdDiscount1Day = (disc1.toIntOrNull() ?: 0).coerceIn(0, 100),
                                            textAdDiscount3Days = (disc3.toIntOrNull() ?: 0).coerceIn(0, 100),
                                            textAdDiscount7Days = (disc7.toIntOrNull() ?: 5).coerceIn(0, 100),
                                            textAdDiscount14Days = (disc14.toIntOrNull() ?: 10).coerceIn(0, 100),
                                            textAdDiscount30Days = (disc30.toIntOrNull() ?: 25).coerceIn(0, 100)
                                        ),
                                        "Pengaturan iklan teks disimpan"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AdminTeal),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                            ) {
                                Text("Simpan Pengaturan Iklan", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 6. Promosi Grup/HP (Screenshot 6)
                AdminSection.GROUP_PROMO -> {
                    var promoEnabled by remember { mutableStateOf(config.groupPromoEnabled) }
                    var requireApproval by remember { mutableStateOf(config.groupPromoRequireApproval) }
                    var priceInput by remember { mutableStateOf(config.groupPromoPricePerDay.toString()) }
                    var maxSlotsInput by remember { mutableStateOf(config.groupPromoMaxSlots.toString()) }
                    var disc1 by remember { mutableStateOf(config.groupPromoDiscount1Day.toString()) }
                    var disc3 by remember { mutableStateOf(config.groupPromoDiscount3Days.toString()) }
                    var disc7 by remember { mutableStateOf(config.groupPromoDiscount7Days.toString()) }
                    var disc14 by remember { mutableStateOf(config.groupPromoDiscount14Days.toString()) }
                    var disc30 by remember { mutableStateOf(config.groupPromoDiscount30Days.toString()) }

                    val dailyPrice = priceInput.toLongOrNull() ?: 0L
                    val promoItems = adQueue.filter { it.adType == "Promosi Grup/FP" }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        AdminModalHeader(
                            icon = Icons.Outlined.Inbox,
                            iconTint = Color(0xFF4F46E5),
                            iconBg = Color(0xFFE0E7FF),
                            title = "Promosi Grup/HP",
                            subtitle = "Moderasi permintaan promosi grup dan halaman komunitas.",
                            onClose = { activeSection = AdminSection.HOME }
                        )
                        HorizontalDivider(color = AdminBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, AdminBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Outlined.Campaign, contentDescription = null, tint = AdminHeading, modifier = Modifier.size(18.dp))
                                        Text("Pengaturan Iklan Grup & Halaman", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AdminHeading)
                                    }
                                    Text(
                                        "Atur tarif per hari, diskon durasi, batas slot tampil di menu Grup/Halaman, dan apakah perlu persetujuan admin.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AdminSubtext
                                    )

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { promoEnabled = !promoEnabled }
                                        ) {
                                            Checkbox(
                                                checked = promoEnabled,
                                                onCheckedChange = { promoEnabled = it },
                                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2563EB))
                                            )
                                            Text("Aktifkan fitur iklan grup & halaman", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AdminHeading)
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { requireApproval = !requireApproval }
                                        ) {
                                            Checkbox(
                                                checked = requireApproval,
                                                onCheckedChange = { requireApproval = it },
                                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2563EB))
                                            )
                                            Text("Wajib persetujuan admin sebelum tayang", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AdminHeading)
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            AdminLabeledNumberField("Tarif per Hari (Rp)", priceInput) { priceInput = it }
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            AdminLabeledNumberField("Maksimal Slot Tampil (1–20)", maxSlotsInput) { maxSlotsInput = it }
                                        }
                                    }

                                    // Table Header
                                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                        Text("Durasi", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AdminHeading, modifier = Modifier.weight(1.4f))
                                        Text("Diskon (%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AdminHeading, modifier = Modifier.weight(0.9f))
                                        Text("Harga Akhir", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AdminHeading, modifier = Modifier.weight(1.5f))
                                    }
                                    HorizontalDivider(color = AdminBorder)

                                    DurationDiscountRow("1 Hari", disc1, dailyPrice * 1, null, false, onSelect = {}) { disc1 = it }
                                    DurationDiscountRow("3 Hari", disc3, dailyPrice * 3, null, false, onSelect = {}) { disc3 = it }
                                    DurationDiscountRow("7 Hari (1 Minggu)", disc7, dailyPrice * 7, null, false, onSelect = {}) { disc7 = it }
                                    DurationDiscountRow("14 Hari (2 Minggu)", disc14, dailyPrice * 14, null, false, onSelect = {}) { disc14 = it }
                                    DurationDiscountRow("30 Hari (1 Bulan)", disc30, dailyPrice * 30, null, false, onSelect = {}) { disc30 = it }

                                    Button(
                                        onClick = {
                                            saveConfigAndToast(
                                                config.copy(
                                                    groupPromoEnabled = promoEnabled,
                                                    groupPromoRequireApproval = requireApproval,
                                                    groupPromoPricePerDay = dailyPrice,
                                                    groupPromoMaxSlots = (maxSlotsInput.toIntOrNull() ?: 4).coerceIn(1, 20),
                                                    groupPromoDiscount1Day = (disc1.toIntOrNull() ?: 0).coerceIn(0, 100),
                                                    groupPromoDiscount3Days = (disc3.toIntOrNull() ?: 0).coerceIn(0, 100),
                                                    groupPromoDiscount7Days = (disc7.toIntOrNull() ?: 5).coerceIn(0, 100),
                                                    groupPromoDiscount14Days = (disc14.toIntOrNull() ?: 10).coerceIn(0, 100),
                                                    groupPromoDiscount30Days = (disc30.toIntOrNull() ?: 25).coerceIn(0, 100)
                                                ),
                                                "Pengaturan iklan Grup/Halaman disimpan"
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AdminTeal),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                                    ) {
                                        Text("Simpan Pengaturan Iklan Grup/Halaman", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            AdminQueueSectionCard(
                                title = "Permintaan Promosi Grup & Halaman (${promoItems.size})",
                                emptyText = "Tidak ada permintaan promosi grup atau halaman komunitas saat ini."
                            ) {
                                promoItems.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = AdminHeading)
                                            Text("${item.target} • ${item.status}", style = MaterialTheme.typography.labelSmall, color = AdminSubtext)
                                        }
                                        if (item.status == "Menunggu") {
                                            FilledTonalButton(
                                                onClick = {
                                                    val updated = adQueue.map { if (it.id == item.id) it.copy(status = "Disetujui", isActive = true) else it }
                                                    adQueue = updated
                                                    CuitCuitFeatureStore.saveAdminAdQueue(context, updated)
                                                    Toast.makeText(context, "Promosi disetujui", Toast.LENGTH_SHORT).show()
                                                },
                                                shape = RoundedCornerShape(8.dp)
                                            ) { Text("Setujui", style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Iklan Video
                AdminSection.VIDEO_ADS -> {
                    var videoEnabled by remember { mutableStateOf(config.videoAdsEnabled) }
                    var videoPriceInput by remember { mutableStateOf(config.videoAdPricePerDay.toString()) }
                    val videoCampaigns = adQueue.filter { it.adType == "Video" }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        AdminModalHeader(
                            icon = Icons.Outlined.VideoLibrary,
                            iconTint = Color(0xFF9333EA),
                            iconBg = Color(0xFFF3E8FF),
                            title = "Iklan Video",
                            subtitle = "Moderasi dan kelola kampanye iklan video pengguna.",
                            onClose = { activeSection = AdminSection.HOME }
                        )
                        HorizontalDivider(color = AdminBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Aktifkan Slot Iklan Video", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = AdminHeading)
                                Switch(
                                    checked = videoEnabled,
                                    onCheckedChange = {
                                        videoEnabled = it
                                        saveConfigAndToast(
                                            config.copy(videoAdsEnabled = it),
                                            if (it) "Iklan video diaktifkan" else "Iklan video dinonaktifkan"
                                        )
                                    }
                                )
                            }
                            AdminLabeledNumberField("Harga Iklan Video per Hari (Rp)", videoPriceInput) { videoPriceInput = it }
                            Button(
                                onClick = {
                                    saveConfigAndToast(
                                        config.copy(
                                            videoAdsEnabled = videoEnabled,
                                            videoAdPricePerDay = videoPriceInput.toLongOrNull() ?: 35000L
                                        ),
                                        "Pengaturan iklan video disimpan"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AdminTeal)
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Simpan Pengaturan")
                            }
                            AdminQueueSectionCard(
                                title = "Moderasi Kampanye Video (${videoCampaigns.size})",
                                emptyText = "Belum ada kampanye iklan video yang diajukan."
                            ) {
                                videoCampaigns.forEach { item ->
                                    Text("• ${item.title} (${item.status})", style = MaterialTheme.typography.bodySmall, color = AdminHeading)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminModalHeader(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AdminHeading)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = AdminSubtext, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        AdminCloseCircleButton(onClick = onClose)
    }
}

@Composable
private fun AdminCloseCircleButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .border(1.dp, AdminBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Tutup", tint = AdminHeading, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun AdminLabeledNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = AdminHeading)
        OutlinedTextField(
            value = value,
            onValueChange = { if (it.all(Char::isDigit)) onValueChange(it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = AdminBorder,
                focusedBorderColor = AdminTeal
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AdminLabeledTextField(
    label: String,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = AdminHeading)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)) },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = AdminBorder,
                focusedBorderColor = AdminTeal
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DurationDiscountRow(
    label: String,
    discountStr: String,
    baseCost: Long,
    impressionsText: String?,
    isHighlighted: Boolean,
    onSelect: () -> Unit,
    onDiscountChange: (String) -> Unit
) {
    val discountPct = (discountStr.toIntOrNull() ?: 0).coerceIn(0, 100)
    val finalCost = (baseCost * (100 - discountPct) / 100.0).roundToLong()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isHighlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent)
            .clickable(onClick = onSelect)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium, color = AdminHeading, modifier = Modifier.weight(1.3f))
        OutlinedTextField(
            value = discountStr,
            onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) onDiscountChange(it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = AdminBorder,
                focusedBorderColor = AdminTeal
            ),
            modifier = Modifier.weight(0.9f)
        )
        Column(modifier = Modifier.weight(1.4f)) {
            if (discountPct > 0 && baseCost > 0) {
                Text(
                    text = CuitCuitFeatureStore.formatRupiahSpaced(baseCost),
                    style = MaterialTheme.typography.labelSmall,
                    textDecoration = TextDecoration.LineThrough,
                    color = AdminSubtext
                )
            }
            Text(
                text = CuitCuitFeatureStore.formatRupiahSpaced(finalCost),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = AdminHeading
            )
        }
        if (impressionsText != null) {
            Text(impressionsText, style = MaterialTheme.typography.bodySmall, color = AdminHeading, modifier = Modifier.weight(1f))
        }
    }
    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun AdminMenuRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AdminHeading)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = AdminSubtext, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(imageVector = Icons.Outlined.ChevronRight, contentDescription = null, tint = AdminSubtext, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun AdminQueueSectionCard(
    title: String,
    emptyText: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AdminBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = AdminHeading)
            if (emptyText.isNotEmpty() && title.endsWith("(0)")) {
                Text(text = emptyText, style = MaterialTheme.typography.bodySmall, color = AdminSubtext)
            } else {
                content()
            }
        }
    }
}

@Composable
fun HelpSupportDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val config = remember { CuitCuitFeatureStore.loadAdminConfig(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Pusat Bantuan & Dukungan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Butuh bantuan menggunakan CuitCuit?", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                val email = config.supportEmail.ifBlank { "support@cuitcuit.local" }
                val phoneLine = if (config.supportPhone.isNotBlank()) "\n• Telepon / WA: ${config.supportPhone}" else ""
                val hours = config.supportHours.ifBlank { "08.00 – 22.00 WIB" }
                val notes = config.supportNotes.ifBlank { "FAQ: Enkripsi lokal, pencadangan Google Drive, Dompet Koin, dan manajemen Grup/FP." }
                Text("• Email dukungan: $email$phoneLine\n• Jam layanan: $hours\n• $notes", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
