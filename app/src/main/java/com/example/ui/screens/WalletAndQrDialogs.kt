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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AvatarColors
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
    var balance by remember { mutableStateOf(CuitCuitFeatureStore.getCoinBalance(context)) }
    var selectedBank by remember { mutableStateOf(CuitCuitFeatureStore.getSelectedBank(context)) }
    var transactions by remember { mutableStateOf(CuitCuitFeatureStore.loadTransactions(context)) }
    var showGiftDialog by remember { mutableStateOf(false) }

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
                                .background(Color(0xFFFEF3C7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = Color(0xFFD97706))
                        }
                        Text("Dompet, Koin & Hadiah", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                    // Balance Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Saldo Koin CuitCuit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                text = "%,d Koin".format(balance).replace(",", "."),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Bank utama: $selectedBank",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // Quick Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                balance = CuitCuitFeatureStore.recordTransaction(context, "Top-Up Koin ($selectedBank)", 5000, selectedBank)
                                transactions = CuitCuitFeatureStore.loadTransactions(context)
                                Toast.makeText(context, "+5.000 koin berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Top-Up +5K", style = MaterialTheme.typography.labelMedium)
                        }
                        FilledTonalButton(
                            onClick = { showGiftDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hadiah", style = MaterialTheme.typography.labelMedium)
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
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("QR Saya", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onOpenQrScanner,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pindai QR", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Bank Selection
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Dukungan Bank Transaksi", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CuitCuitFeatureStore.supportedBanks.take(3).forEach { bank ->
                            FilterChip(
                                selected = selectedBank == bank,
                                onClick = {
                                    selectedBank = bank
                                    CuitCuitFeatureStore.setSelectedBank(context, bank)
                                },
                                label = { Text(bank, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CuitCuitFeatureStore.supportedBanks.drop(3).forEach { bank ->
                            FilterChip(
                                selected = selectedBank == bank,
                                onClick = {
                                    selectedBank = bank
                                    CuitCuitFeatureStore.setSelectedBank(context, bank)
                                },
                                label = { Text(bank, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Transaction History
                    Text("Riwayat Transaksi Koin", style = MaterialTheme.typography.labelLarge)
                    transactions.take(8).forEach { tx ->
                        val isPositive = tx.amount >= 0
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
                                    Text("${tx.dateLabel} • ${tx.bank}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "${if (isPositive) "+" else ""}${tx.amount}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPositive) Color(0xFF15803D) else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGiftDialog) {
        SendGiftDialog(
            recipientName = "Kontak / Grup Pilihan",
            onDismiss = { showGiftDialog = false },
            onSent = {
                balance = CuitCuitFeatureStore.getCoinBalance(context)
                transactions = CuitCuitFeatureStore.loadTransactions(context)
                showGiftDialog = false
            }
        )
    }
}

@Composable
fun SendGiftDialog(
    recipientName: String,
    onDismiss: () -> Unit,
    onSent: () -> Unit = onDismiss
) {
    val context = LocalContext.current
    val gifts = listOf("Kopi" to 250, "Mawar" to 500, "Bintang" to 1000, "Mahkota" to 2500)
    var selectedGift by remember { mutableStateOf(gifts.first()) }
    var target by remember { mutableStateOf(recipientName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.CardGiftcard, contentDescription = null, tint = Color(0xFFE11D48)) },
        title = { Text("Kirim Hadiah Koin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    val balance = CuitCuitFeatureStore.getCoinBalance(context)
                    if (balance < selectedGift.second) {
                        Toast.makeText(context, "Saldo koin tidak mencukupi", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    CuitCuitFeatureStore.recordTransaction(
                        context,
                        "Hadiah ${selectedGift.first} ke $target",
                        -selectedGift.second,
                        "Dompet"
                    )
                    Toast.makeText(context, "Hadiah ${selectedGift.first} terkirim!", Toast.LENGTH_SHORT).show()
                    onSent()
                }
            ) {
                Text("Kirim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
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

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Pemindai Kode QR") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0B141A)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Arahkan kamera ke Kode QR Hadiah\n(atau masukkan kode manual di bawah)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    label = { Text("Kode QR / @username") },
                    placeholder = { Text("cuitcuit.app/gift/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = codeInput.trim().ifEmpty { "pengguna-demo" }
                    CuitCuitFeatureStore.recordTransaction(context, "Klaim QR ($target)", 500, "QR")
                    Toast.makeText(context, "QR dipindai: +500 koin bonus dari $target", Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            ) {
                Text("Proses QR")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
fun PublicProfileDialog(
    name: String,
    username: String,
    bio: String,
    onDismiss: () -> Unit,
    onSendGift: () -> Unit = {}
) {
    val avatarColor = AvatarColors[abs(name.hashCode()) % AvatarColors.size]
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profil Publik") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name.take(1).uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("@$username", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(bio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            Button(onClick = onSendGift) {
                Icon(Icons.Outlined.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Kirim Hadiah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
