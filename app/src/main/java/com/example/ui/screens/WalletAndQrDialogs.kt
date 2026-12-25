package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AvatarColors
import com.example.utils.CoinTransaction
import com.example.utils.CuitCuitFeatureStore
import com.example.utils.SettingsPrefs
import kotlin.math.abs

@Composable
fun WalletDialog(
    onDismiss: () -> Unit,
    onOpenQrCard: () -> Unit,
    onOpenQrScanner: () -> Unit
) {
    val context = LocalContext.current
    var coinBalance by remember { mutableStateOf(CuitCuitFeatureStore.getCoinBalance(context)) }
    var rupiahBalance by remember { mutableStateOf(CuitCuitFeatureStore.getRupiahBalance(context)) }
    var commissionBalance by remember { mutableStateOf(CuitCuitFeatureStore.getCommissionBalance(context)) }
    var savedAccounts by remember { mutableStateOf(CuitCuitFeatureStore.loadSavedAccounts(context)) }
    var transactions by remember { mutableStateOf(CuitCuitFeatureStore.loadTransactions(context)) }

    var showCommissionDialog by remember { mutableStateOf(false) }
    var showAccountsDialog by remember { mutableStateOf(false) }
    var showDepositDisabledDialog by remember { mutableStateOf(false) }
    var showDepositRequestDialog by remember { mutableStateOf(false) }
    val adminConfig = remember { CuitCuitFeatureStore.loadAdminConfig(context) }
    var showConvertDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showGiftDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    fun refreshAll() {
        coinBalance = CuitCuitFeatureStore.getCoinBalance(context)
        rupiahBalance = CuitCuitFeatureStore.getRupiahBalance(context)
        commissionBalance = CuitCuitFeatureStore.getCommissionBalance(context)
        savedAccounts = CuitCuitFeatureStore.loadSavedAccounts(context)
        transactions = CuitCuitFeatureStore.loadTransactions(context)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 720.dp)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFD97706).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = Color(0xFFD97706))
                        }
                        Column {
                            Text("Dompet & Komisi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Kelola saldo, rekening, konversi & hadiah", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Dual Balance Summary Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Saldo Utama (Rupiah)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                                    Text(
                                        text = CuitCuitFeatureStore.formatRupiah(rupiahBalance),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Saldo Koin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                                    Text(
                                        text = "${"%,d".format(coinBalance).replace(",", ".")} Koin",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Komisi siap klaim: ${CuitCuitFeatureStore.formatRupiah(commissionBalance)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Kurs 1 Koin = Rp${adminConfig.coinToRupiahRate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }

                    // 8 Grouped Menu Items
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 1. Komisi
                            WalletMenuRow(
                                icon = Icons.Outlined.TrendingUp,
                                iconBg = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.primary,
                                title = "1. Komisi",
                                subtitle = "Saldo komisi: ${CuitCuitFeatureStore.formatRupiah(commissionBalance)} • Referral, promosi & bagi hasil",
                                onClick = { showCommissionDialog = true }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // 2. Rekening Tersimpan (x/5)
                            WalletMenuRow(
                                icon = Icons.Outlined.AccountBalance,
                                iconBg = Color(0xFF2563EB).copy(alpha = 0.14f),
                                iconTint = Color(0xFF2563EB),
                                title = "2. Rekening Tersimpan (${savedAccounts.size}/${CuitCuitFeatureStore.MAX_SAVED_ACCOUNTS})",
                                subtitle = if (savedAccounts.isEmpty()) "Belum ada rekening bank / e-wallet" else "${savedAccounts.first().bankName} • ${savedAccounts.first().accountNumber}",
                                onClick = { showAccountsDialog = true }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // 3. Deposit Saldo (mengikuti status di Panel Admin)
                            WalletMenuRow(
                                icon = Icons.Outlined.AddCard,
                                iconBg = if (adminConfig.depositEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                iconTint = if (adminConfig.depositEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                title = "3. Deposit Saldo",
                                subtitle = if (adminConfig.depositEnabled) {
                                    "${adminConfig.depositBankName} • ${adminConfig.depositAccountNumber}"
                                } else {
                                    "Sedang dinonaktifkan sementara oleh pengelola"
                                },
                                badgeText = if (adminConfig.depositEnabled) "Aktif" else "Nonaktif",
                                badgeBg = if (adminConfig.depositEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                badgeTint = if (adminConfig.depositEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                onClick = {
                                    if (adminConfig.depositEnabled) {
                                        showDepositRequestDialog = true
                                    } else {
                                        showDepositDisabledDialog = true
                                    }
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // 4. Konversi Koin <-> Rupiah
                            WalletMenuRow(
                                icon = Icons.Outlined.SwapHoriz,
                                iconBg = Color(0xFF7C3AED).copy(alpha = 0.14f),
                                iconTint = Color(0xFF7C3AED),
                                title = "4. Konversi Koin ↔ Rupiah",
                                subtitle = "Tukar dua arah • Min. ${CuitCuitFeatureStore.MIN_CONVERT_COINS} Koin / Rp${CuitCuitFeatureStore.MIN_CONVERT_RUPIAH}",
                                onClick = { showConvertDialog = true }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // 5. Penarikan Saldo
                            WalletMenuRow(
                                icon = Icons.Outlined.Payments,
                                iconBg = Color(0xFFD97706).copy(alpha = 0.14f),
                                iconTint = Color(0xFFD97706),
                                title = "5. Penarikan Saldo",
                                subtitle = "Min. ${CuitCuitFeatureStore.formatRupiah(CuitCuitFeatureStore.MIN_WITHDRAW_RUPIAH)} • Admin ${CuitCuitFeatureStore.formatRupiah(CuitCuitFeatureStore.WITHDRAW_ADMIN_FEE)}",
                                onClick = { showWithdrawDialog = true }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // 6. Transfer / Gift
                            WalletMenuRow(
                                icon = Icons.Outlined.CardGiftcard,
                                iconBg = Color(0xFFE11D48).copy(alpha = 0.14f),
                                iconTint = Color(0xFFE11D48),
                                title = "6. Transfer / Gift",
                                subtitle = "Kirim koin & hadiah ke pengguna atau grup/komunitas",
                                onClick = { showGiftDialog = true }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // 7. QR Gift
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF0284C7).copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = Color(0xFF0284C7), modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("7. QR Gift", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Kartu QR pribadi & pemindai QR hadiah cepat", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onOpenQrCard,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("QR Saya", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Button(
                                        onClick = onOpenQrScanner,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pindai QR", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // 8. Riwayat Transaksi
                            WalletMenuRow(
                                icon = Icons.Outlined.ReceiptLong,
                                iconBg = Color(0xFF4F46E5).copy(alpha = 0.14f),
                                iconTint = Color(0xFF4F46E5),
                                title = "8. Riwayat Transaksi",
                                subtitle = "${transactions.size} catatan arus keluar-masuk dompet",
                                onClick = { showHistoryDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCommissionDialog) {
        CommissionDialog(
            commissionBalance = commissionBalance,
            onDismiss = { showCommissionDialog = false },
            onClaimed = {
                refreshAll()
                showCommissionDialog = false
            }
        )
    }

    if (showAccountsDialog) {
        SavedAccountsDialog(
            accounts = savedAccounts,
            onDismiss = { showAccountsDialog = false },
            onChanged = { refreshAll() }
        )
    }

    if (showDepositDisabledDialog) {
        AlertDialog(
            onDismissRequest = { showDepositDisabledDialog = false },
            icon = { Icon(Icons.Outlined.Info, contentDescription = null, tint = Color(0xFFB91C1C)) },
            title = { Text("Deposit Saldo Dinonaktifkan") },
            text = {
                Text(
                    "Layanan pengisian ulang (top-up) saldo Rupiah sedang dinonaktifkan sementara oleh pengelola. Pengguna belum dapat melakukan penambahan saldo baru hingga layanan dibuka kembali.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(onClick = { showDepositDisabledDialog = false }) {
                    Text("Mengerti")
                }
            }
        )
    }

    if (showDepositRequestDialog) {
        var depositAmountInput by remember { mutableStateOf("") }
        var senderNoteInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDepositRequestDialog = false },
            icon = { Icon(Icons.Outlined.AddCard, contentDescription = null, tint = Color(0xFF15803D)) },
            title = { Text("Deposit Saldo Rupiah") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${adminConfig.depositBankName} • ${adminConfig.depositAccountNumber}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("a.n. ${adminConfig.depositAccountHolder.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                            if (adminConfig.depositSupportContact.isNotBlank()) {
                                Text("Kontak: ${adminConfig.depositSupportContact}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = depositAmountInput,
                        onValueChange = { depositAmountInput = it.filter(Char::isDigit) },
                        label = { Text("Nominal Deposit (Rp)") },
                        placeholder = { Text("Min. 10000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = senderNoteInput,
                        onValueChange = { senderNoteInput = it },
                        label = { Text("Nama Pengirim / Catatan (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = depositAmountInput.toLongOrNull() ?: 0L
                        val err = CuitCuitFeatureStore.requestDeposit(context, amt, senderNoteInput.trim())
                        if (err != null) {
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Pengajuan deposit dikirim ke antrean admin", Toast.LENGTH_SHORT).show()
                            showDepositRequestDialog = false
                            refreshAll()
                        }
                    }
                ) { Text("Ajukan Deposit") }
            },
            dismissButton = {
                TextButton(onClick = { showDepositRequestDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showConvertDialog) {
        ConvertCoinRupiahDialog(
            coinBalance = coinBalance,
            rupiahBalance = rupiahBalance,
            onDismiss = { showConvertDialog = false },
            onConverted = {
                refreshAll()
                showConvertDialog = false
            }
        )
    }

    if (showWithdrawDialog) {
        WithdrawDialog(
            rupiahBalance = rupiahBalance,
            accounts = savedAccounts,
            onDismiss = { showWithdrawDialog = false },
            onManageAccounts = {
                showWithdrawDialog = false
                showAccountsDialog = true
            },
            onRequested = {
                refreshAll()
                showWithdrawDialog = false
            }
        )
    }

    if (showGiftDialog) {
        SendGiftDialog(
            recipientName = "Pengguna / Grup Pilihan",
            onDismiss = { showGiftDialog = false },
            onSent = {
                refreshAll()
                showGiftDialog = false
            }
        )
    }

    if (showHistoryDialog) {
        TransactionHistoryDialog(
            transactions = transactions,
            onDismiss = { showHistoryDialog = false }
        )
    }
}

@Composable
private fun WalletMenuRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgeBg: Color = Color(0xFFE0F2FE),
    badgeTint: Color = Color(0xFF0369A1),
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (badgeText != null) {
                    Surface(shape = RoundedCornerShape(999.dp), color = badgeBg) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeTint,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CommissionDialog(
    commissionBalance: Long,
    onDismiss: () -> Unit,
    onClaimed: () -> Unit
) {
    val context = LocalContext.current
    val commissions = remember(commissionBalance) { CuitCuitFeatureStore.loadCommissions(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Pendapatan Komisi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Komisi Siap Diklaim", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                        Text(
                            CuitCuitFeatureStore.formatRupiah(commissionBalance),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Text(
                    "Komisi tercatat otomatis dari referral, promosi, atau bagi hasil hadiah setelah aktivitas terverifikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (commissions.isEmpty()) {
                    Text(
                        "Belum ada riwayat komisi yang tercatat.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    commissions.take(5).forEach { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(c.source, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(c.dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = CuitCuitFeatureStore.formatRupiah(c.amountRupiah),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (c.claimed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = commissionBalance > 0L,
                onClick = {
                    val claimed = CuitCuitFeatureStore.claimCommissionToRupiah(context)
                    Toast.makeText(context, "${CuitCuitFeatureStore.formatRupiah(claimed)} dipindahkan ke Saldo Utama", Toast.LENGTH_SHORT).show()
                    onClaimed()
                }
            ) {
                Text("Klaim ke Saldo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun SavedAccountsDialog(
    accounts: List<com.example.utils.SavedBankAccount>,
    onDismiss: () -> Unit,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    var showAddForm by remember { mutableStateOf(false) }
    var selectedBank by remember { mutableStateOf(CuitCuitFeatureStore.supportedBanks.first()) }
    var accountNumber by remember { mutableStateOf("") }
    var holderName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Rekening Tersimpan (${accounts.size}/${CuitCuitFeatureStore.MAX_SAVED_ACCOUNTS})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Maksimal 5 rekening bank atau dompet digital per akun. Pastikan nama pemilik sesuai identitas untuk kelancaran verifikasi penarikan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (accounts.isEmpty()) {
                    Text(
                        "Belum ada rekening yang tersimpan.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    accounts.forEach { acc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${acc.bankName} • ${acc.accountNumber}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(acc.holderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = {
                                        CuitCuitFeatureStore.deleteSavedAccount(context, acc.id)
                                        onChanged()
                                    }
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                if (accounts.size < CuitCuitFeatureStore.MAX_SAVED_ACCOUNTS) {
                    if (!showAddForm) {
                        OutlinedButton(
                            onClick = { showAddForm = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Rekening / E-Wallet")
                        }
                    } else {
                        HorizontalDivider()
                        Text("Pilih Bank / E-Wallet", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        CuitCuitFeatureStore.supportedBanks.chunked(3).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEach { bank ->
                                    FilterChip(
                                        selected = selectedBank == bank,
                                        onClick = { selectedBank = bank },
                                        label = { Text(bank, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = accountNumber,
                            onValueChange = { accountNumber = it },
                            label = { Text("Nomor Rekening / No. E-Wallet") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = holderName,
                            onValueChange = { holderName = it },
                            label = { Text("Nama Pemilik Rekening") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (accountNumber.trim().length < 6 || holderName.trim().length < 2) {
                                    Toast.makeText(context, "Lengkapi nomor rekening & nama pemilik", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val ok = CuitCuitFeatureStore.addSavedAccount(context, selectedBank, accountNumber, holderName)
                                if (ok) {
                                    accountNumber = ""
                                    holderName = ""
                                    showAddForm = false
                                    onChanged()
                                    Toast.makeText(context, "Rekening berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Batas maksimal 5 rekening tercapai", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Simpan Rekening")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Selesai") }
        }
    )
}

@Composable
private fun ConvertCoinRupiahDialog(
    coinBalance: Int,
    rupiahBalance: Long,
    onDismiss: () -> Unit,
    onConverted: () -> Unit
) {
    val context = LocalContext.current
    var coinToRupiah by remember { mutableStateOf(true) }
    var amountInput by remember { mutableStateOf("") }

    val adminConfig = remember { CuitCuitFeatureStore.loadAdminConfig(context) }
    val coinToRpRate = adminConfig.coinToRupiahRate.coerceAtLeast(1L)
    val rpToCoinRate = adminConfig.rupiahToCoinRate.coerceAtLeast(1L)
    val parsedAmount = amountInput.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val bonusPct = if (!coinToRupiah) CuitCuitFeatureStore.getConversionBonusPercent(adminConfig, parsedAmount) else 0
    val estimatedResult = if (coinToRupiah) {
        CuitCuitFeatureStore.formatRupiah(parsedAmount * coinToRpRate)
    } else {
        val baseCoins = parsedAmount / rpToCoinRate
        val bonusCoins = (baseCoins * bonusPct) / 100
        if (bonusCoins > 0) "${baseCoins + bonusCoins} Koin (termasuk bonus +$bonusCoins)" else "$baseCoins Koin"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = Color(0xFF6D28D9)) },
        title = { Text("Konversi Koin ↔ Rupiah") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = coinToRupiah,
                        onClick = {
                            coinToRupiah = true
                            amountInput = ""
                        },
                        label = { Text("Koin → Rp") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !coinToRupiah,
                        onClick = {
                            coinToRupiah = false
                            amountInput = ""
                        },
                        label = { Text("Rp → Koin") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = if (coinToRupiah) {
                        "Saldo Koin: $coinBalance • Kurs: 1 Koin = Rp$coinToRpRate (Min. ${CuitCuitFeatureStore.MIN_CONVERT_COINS} Koin)"
                    } else {
                        "Saldo Rupiah: ${CuitCuitFeatureStore.formatRupiah(rupiahBalance)} • Kurs: Rp$rpToCoinRate = 1 Koin (Min. Rp${CuitCuitFeatureStore.MIN_CONVERT_RUPIAH})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text(if (coinToRupiah) "Jumlah Koin" else "Jumlah Rupiah") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Estimasi diterima: $estimatedResult",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = if (coinToRupiah) {
                        CuitCuitFeatureStore.convertCoinsToRupiah(context, parsedAmount.toInt())
                    } else {
                        CuitCuitFeatureStore.convertRupiahToCoins(context, parsedAmount)
                    }
                    if (err != null) {
                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Konversi berhasil dicatat", Toast.LENGTH_SHORT).show()
                        onConverted()
                    }
                }
            ) {
                Text("Konversi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun WithdrawDialog(
    rupiahBalance: Long,
    accounts: List<com.example.utils.SavedBankAccount>,
    onDismiss: () -> Unit,
    onManageAccounts: () -> Unit,
    onRequested: () -> Unit
) {
    val context = LocalContext.current
    var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()) }
    var amountInput by remember { mutableStateOf("") }
    var showSecurityVerify by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Payments, contentDescription = null, tint = Color(0xFFD97706)) },
        title = { Text("Penarikan Saldo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Saldo tersedia: ${CuitCuitFeatureStore.formatRupiah(rupiahBalance)}\nMinimum penarikan: ${CuitCuitFeatureStore.formatRupiah(CuitCuitFeatureStore.MIN_WITHDRAW_RUPIAH)} • Biaya admin: ${CuitCuitFeatureStore.formatRupiah(CuitCuitFeatureStore.WITHDRAW_ADMIN_FEE)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (accounts.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Tambahkan minimal 1 rekening bank / e-wallet terlebih dahulu sebelum mengajukan penarikan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            TextButton(onClick = onManageAccounts) {
                                Text("Buka Rekening Tersimpan")
                            }
                        }
                    }
                } else {
                    Text("Rekening Tujuan:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    accounts.forEach { acc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedAccount = acc }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedAccount?.id == acc.id,
                                onClick = { selectedAccount = acc }
                            )
                            Column {
                                Text("${acc.bankName} • ${acc.accountNumber}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(acc.holderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Nominal Penarikan (Rupiah)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Penarikan memerlukan verifikasi PIN atau sidik jari sebelum masuk antrean admin.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = accounts.isNotEmpty() && selectedAccount != null,
                onClick = {
                    val amount = amountInput.toLongOrNull() ?: 0L
                    if (amount < CuitCuitFeatureStore.MIN_WITHDRAW_RUPIAH) {
                        Toast.makeText(context, "Minimum penarikan ${CuitCuitFeatureStore.formatRupiah(CuitCuitFeatureStore.MIN_WITHDRAW_RUPIAH)}", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (amount + CuitCuitFeatureStore.WITHDRAW_ADMIN_FEE > rupiahBalance) {
                        Toast.makeText(context, "Saldo tidak mencukupi termasuk biaya admin", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    showSecurityVerify = true
                }
            ) {
                Text("Ajukan Penarikan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (showSecurityVerify) {
        val amount = amountInput.toLongOrNull() ?: 0L
        val acc = selectedAccount
        SecurityVerifyDialog(
            title = "Verifikasi Penarikan Saldo",
            subtitle = "Konfirmasi penarikan ${CuitCuitFeatureStore.formatRupiah(amount)} dengan sidik jari atau PIN 6 digit.",
            onVerified = {
                showSecurityVerify = false
                if (acc != null) {
                    val err = CuitCuitFeatureStore.requestWithdraw(context, amount, acc)
                    if (err != null) {
                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Pengajuan penarikan masuk antrean verifikasi admin", Toast.LENGTH_SHORT).show()
                        onRequested()
                    }
                }
            },
            onDismiss = { showSecurityVerify = false }
        )
    }
}

@Composable
private fun TransactionHistoryDialog(
    transactions: List<CoinTransaction>,
    onDismiss: () -> Unit
) {
    val filters = listOf("Semua", "Komisi", "Konversi", "Penarikan", "Transfer / Gift")
    var activeFilter by remember { mutableStateOf("Semua") }
    val filtered = remember(transactions, activeFilter) {
        if (activeFilter == "Semua") transactions else transactions.filter { it.category == activeFilter }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Riwayat Transaksi Dompet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Tutup")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filters.take(3).forEach { f ->
                            FilterChip(
                                selected = activeFilter == f,
                                onClick = { activeFilter = f },
                                label = { Text(f, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filters.drop(3).forEach { f ->
                            FilterChip(
                                selected = activeFilter == f,
                                onClick = { activeFilter = f },
                                label = { Text(f, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            Text(
                                "Belum ada transaksi untuk kategori ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        } else {
                            filtered.forEach { tx ->
                                val isPositive = tx.amount >= 0
                                val statusColor = when (tx.status) {
                                    "Menunggu" -> Color(0xFFD97706)
                                    "Gagal" -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                val formattedAmount = if (tx.currency == "RP") {
                                    "${if (isPositive) "+" else ""}${CuitCuitFeatureStore.formatRupiah(tx.amount.toLong())}"
                                } else {
                                    "${if (isPositive) "+" else ""}${tx.amount} Koin"
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tx.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${tx.category} • ${tx.dateLabel} • ${tx.bank}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formattedAmount,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                text = tx.status,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusColor,
                                                fontWeight = FontWeight.SemiBold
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

@Composable
fun SendGiftDialog(
    recipientName: String,
    onDismiss: () -> Unit,
    onSent: () -> Unit = onDismiss,
    onSentDetails: ((String, Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val gifts = listOf("Kopi" to 250, "Mawar" to 500, "Bintang" to 1000, "Mahkota" to 2500)
    var selectedGift by remember { mutableStateOf(gifts.first()) }
    var target by remember { mutableStateOf(recipientName) }
    var showSecurityVerify by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.CardGiftcard, contentDescription = null, tint = Color(0xFFE11D48)) },
        title = { Text("Kirim Hadiah Koin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Transaksi hadiah bersifat final dan memerlukan verifikasi sidik jari atau PIN 6 digit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("Penerima (Pengguna / Grup)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                gifts.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { gift ->
                            val isSelected = selectedGift == gift
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 0.8.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedGift = gift }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(gift.first, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text("${gift.second} koin", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minGift = CuitCuitFeatureStore.loadAdminConfig(context).minSendGiftCoins.coerceAtLeast(1)
                    if (selectedGift.second < minGift) {
                        Toast.makeText(context, "Minimum kirim gift adalah $minGift koin", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val balance = CuitCuitFeatureStore.getCoinBalance(context)
                    if (balance < selectedGift.second) {
                        Toast.makeText(context, "Saldo koin tidak mencukupi", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    showSecurityVerify = true
                }
            ) {
                Text("Kirim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (showSecurityVerify) {
        SecurityVerifyDialog(
            title = "Verifikasi Kirim Gift",
            subtitle = "Konfirmasi hadiah ${selectedGift.first} (${selectedGift.second} koin) ke $target dengan sidik jari atau PIN 6 digit.",
            onVerified = {
                showSecurityVerify = false
                CuitCuitFeatureStore.recordTransaction(
                    context = context,
                    title = "Hadiah ${selectedGift.first} ke $target",
                    amount = -selectedGift.second,
                    bank = "Dompet",
                    category = "Transfer / Gift",
                    currency = "KOIN",
                    status = "Berhasil"
                )
                Toast.makeText(context, "Hadiah ${selectedGift.first} terkirim!", Toast.LENGTH_SHORT).show()
                onSentDetails?.invoke(selectedGift.first, selectedGift.second)
                onSent()
            },
            onDismiss = { showSecurityVerify = false }
        )
    }
}

@Composable
fun PersonalQrCardDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val profile = remember { SettingsPrefs.loadProfile(context) }
    val qrSeed = remember(profile.username) { abs("CUITCUIT_QR_${profile.username}".hashCode()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Kartu QR Hadiah Pribadi") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = Color.White,
                    modifier = Modifier.padding(4.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(164.dp)
                            .padding(14.dp)
                    ) {
                        val grid = 11
                        val cell = size.width / grid
                        var state = qrSeed
                        for (r in 0 until grid) {
                            for (c in 0 until grid) {
                                val isFinder = (r < 3 && c < 3) || (r < 3 && c >= grid - 3) || (r >= grid - 3 && c < 3)
                                state = (state * 1103515245 + 12345) and 0x7fffffff
                                val drawIt = isFinder || (state % 2 == 0)
                                if (drawIt) {
                                    drawRect(
                                        color = Color(0xFF111B21),
                                        topLeft = Offset(c * cell, r * cell),
                                        size = Size(cell * 0.9f, cell * 0.9f)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(profile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("@${profile.username} • cuitcuit.app/gift/${profile.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Kirim hadiah ke @${profile.username} di CuitCuit: https://cuitcuit.app/gift/${profile.username}")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Kartu QR"))
                }
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bagikan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
fun QrScannerDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var codeInput by remember { mutableStateOf("") }
    var giftAmountInput by remember { mutableStateOf("250") }
    var showQrSecurityVerify by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Pemindai QR Gift") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0B141A)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Arahkan kamera ke Kode QR Hadiah\n(atau masukkan kode/username penerima di bawah)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    label = { Text("Kode QR / @username Penerima") },
                    placeholder = { Text("cuitcuit.app/gift/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = giftAmountInput,
                    onValueChange = { giftAmountInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Jumlah Koin Hadiah") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = codeInput.trim()
                    val amount = giftAmountInput.toIntOrNull() ?: 0
                    if (target.isBlank()) {
                        Toast.makeText(context, "Masukkan kode QR atau username penerima", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (amount <= 0) {
                        Toast.makeText(context, "Masukkan jumlah koin yang valid", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val balance = CuitCuitFeatureStore.getCoinBalance(context)
                    if (balance < amount) {
                        Toast.makeText(context, "Saldo koin tidak mencukupi untuk mengirim $amount koin", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    showQrSecurityVerify = true
                }
            ) {
                Text("Kirim Hadiah QR")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )

    if (showQrSecurityVerify) {
        val target = codeInput.trim()
        val amount = giftAmountInput.toIntOrNull() ?: 0
        SecurityVerifyDialog(
            title = "Verifikasi Hadiah QR",
            subtitle = "Konfirmasi kirim $amount koin via QR Gift ke $target dengan sidik jari atau PIN 6 digit.",
            onVerified = {
                showQrSecurityVerify = false
                CuitCuitFeatureStore.recordTransaction(
                    context = context,
                    title = "QR Gift ke $target",
                    amount = -amount,
                    bank = "QR Gift",
                    category = "Transfer / Gift",
                    currency = "KOIN",
                    status = "Berhasil"
                )
                Toast.makeText(context, "Berhasil mengirim $amount koin via QR Gift ke $target", Toast.LENGTH_SHORT).show()
                onDismiss()
            },
            onDismiss = { showQrSecurityVerify = false }
        )
    }
}

@Composable
fun PublicProfileDialog(
    name: String,
    username: String,
    bio: String,
    phone: String = "-",
    joinedLabel: String = "Bergabung Desember 2026",
    onDismiss: () -> Unit,
    onChat: (() -> Unit)? = null,
    onVoiceCall: (() -> Unit)? = null,
    onVideoCall: (() -> Unit)? = null,
    onSendGift: () -> Unit = {}
) {
    val avatarColor = AvatarColors[abs(name.hashCode()) % AvatarColors.size]
    val sheetBg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val giftAccent = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = sheetBg,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color.Black.copy(alpha = 0.16f),
                    spotColor = Color.Black.copy(alpha = 0.16f)
                )
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Floating close button (top-right)
                Surface(
                    shape = CircleShape,
                    color = cardBg,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 18.dp, end = 18.dp)
                        .size(40.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.10f),
                            spotColor = Color.Black.copy(alpha = 0.10f)
                        )
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Tutup profil",
                            tint = secondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Large circular avatar
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .shadow(
                                elevation = 12.dp,
                                shape = CircleShape,
                                ambientColor = avatarColor.copy(alpha = 0.35f),
                                spotColor = avatarColor.copy(alpha = 0.35f)
                            )
                            .clip(CircleShape)
                            .background(avatarColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = name.trim().take(1).uppercase().ifEmpty { "?" },
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = name,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = joinedLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // 4-action quick row: Obrolan, Suara, Video, Gift
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileActionCard(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            label = "Obrolan",
                            iconTint = primaryText,
                            labelColor = primaryText,
                            containerColor = cardBg,
                            borderColor = dividerColor,
                            modifier = Modifier.weight(1f),
                            onClick = { onChat?.invoke() ?: onDismiss() }
                        )
                        ProfileActionCard(
                            icon = Icons.Outlined.Call,
                            label = "Suara",
                            iconTint = primaryText,
                            labelColor = primaryText,
                            containerColor = cardBg,
                            borderColor = dividerColor,
                            modifier = Modifier.weight(1f),
                            onClick = { onVoiceCall?.invoke() ?: onDismiss() }
                        )
                        ProfileActionCard(
                            icon = Icons.Outlined.Videocam,
                            label = "Video",
                            iconTint = primaryText,
                            labelColor = primaryText,
                            containerColor = cardBg,
                            borderColor = dividerColor,
                            modifier = Modifier.weight(1f),
                            onClick = { onVideoCall?.invoke() ?: onDismiss() }
                        )
                        ProfileActionCard(
                            icon = Icons.Outlined.CardGiftcard,
                            label = "Gift",
                            iconTint = giftAccent,
                            labelColor = primaryText,
                            containerColor = cardBg,
                            borderColor = dividerColor,
                            modifier = Modifier.weight(1f),
                            onClick = onSendGift
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Grouped info card: Ponsel, Username, Bio
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(0.8.dp, dividerColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ProfileInfoRow(
                                value = phone.trim().ifBlank { "-" },
                                label = "Ponsel",
                                valueColor = primaryText,
                                labelColor = secondaryText
                            )
                            HorizontalDivider(color = dividerColor, thickness = 0.8.dp)
                            ProfileInfoRow(
                                value = username.trim().removePrefix("@").let {
                                    if (it.isBlank()) "-" else "@$it"
                                },
                                label = "Username",
                                valueColor = primaryText,
                                labelColor = secondaryText
                            )
                            HorizontalDivider(color = dividerColor, thickness = 0.8.dp)
                            ProfileInfoRow(
                                value = bio.trim().ifBlank { "Halo! Saya menggunakan CuitCuit." },
                                label = "Bio",
                                valueColor = primaryText,
                                labelColor = secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileActionCard(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    labelColor: Color,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(0.8.dp, borderColor),
        tonalElevation = 0.dp,
        modifier = modifier
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = Color.Black.copy(alpha = 0.05f),
                spotColor = Color.Black.copy(alpha = 0.05f)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = labelColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProfileInfoRow(
    value: String,
    label: String,
    valueColor: Color,
    labelColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
        Text(
            text = label,
            fontSize = 13.sp,
            color = labelColor
        )
    }
}
