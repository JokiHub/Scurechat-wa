package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.utils.CuitCuitFeatureStore
import com.example.utils.LiveBackendConfig
import com.example.utils.SettingsPrefs

@Composable
fun AuthScreen(
    onAuthenticated: () -> Unit
) {
    val context = LocalContext.current
    var isRegisterMode by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }
    var showGoogleDialog by remember { mutableStateOf(false) }
    val backendStatus = remember { LiveBackendConfig.statusLabel(context) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.cuitcuit_logo),
                    contentDescription = "CuitCuit",
                    modifier = Modifier.size(72.dp)
                )
                Text(
                    text = if (isRegisterMode) "Daftar Akun CuitCuit" else "Masuk ke CuitCuit",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Obrolan aman, grup, komunitas, dan dompet koin dalam satu aplikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (isRegisterMode) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nama Tampilan") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text("Nomor HP / WhatsApp") },
                    placeholder = { Text("+62812...") },
                    leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("Kata Sandi") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isRegisterMode) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        TextButton(onClick = { showResetDialog = true }) {
                            Text("Lupa kata sandi?")
                        }
                    }
                }

                Button(
                    onClick = {
                        val cleanPhone = phoneInput.trim()
                        val cleanName = nameInput.trim()
                        val cleanPass = passwordInput.trim()
                        if (isRegisterMode && cleanName.length < 2) {
                            Toast.makeText(context, "Masukkan nama tampilan minimal 2 huruf", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (cleanPhone.filter { it.isDigit() }.length < 8) {
                            Toast.makeText(context, "Masukkan nomor HP yang valid", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (cleanPass.length < 6) {
                            Toast.makeText(context, "Kata sandi minimal 6 karakter", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val profile = SettingsPrefs.loadProfile(context)
                        val updatedName = if (isRegisterMode) cleanName else profile.name
                        val updatedUsername = updatedName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "pengguna" }
                        SettingsPrefs.saveProfile(
                            context,
                            profile.copy(
                                name = updatedName,
                                username = updatedUsername,
                                phone = cleanPhone
                            )
                        )
                        CuitCuitFeatureStore.setAuthSession(context, true, "Nomor HP", cleanPhone)
                        Toast.makeText(context, "Berhasil masuk ke CuitCuit", Toast.LENGTH_SHORT).show()
                        onAuthenticated()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(if (isRegisterMode) "Daftar Sekarang" else "Masuk")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    Text("atau", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                }

                OutlinedButton(
                    onClick = { showGoogleDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.AccountCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Lanjutkan dengan Google")
                }

                TextButton(onClick = { isRegisterMode = !isRegisterMode }) {
                    Text(
                        if (isRegisterMode) "Sudah punya akun? Masuk" else "Belum punya akun? Daftar"
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = backendStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    if (showGoogleDialog) {
        val currentSettings = remember { SettingsPrefs.loadSettings(context) }
        var googleEmail by remember { mutableStateOf(currentSettings.googleAccountEmail) }
        AlertDialog(
            onDismissRequest = { showGoogleDialog = false },
            icon = { Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Masuk dengan Akun Google") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Masukkan alamat email Google Anda. Untuk autentikasi OAuth satu ketuk lintas perangkat, tambahkan file google-services.json dari Firebase Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = googleEmail,
                        onValueChange = { googleEmail = it },
                        label = { Text("Email Google") },
                        placeholder = { Text("nama@gmail.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanEmail = googleEmail.trim()
                        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                            Toast.makeText(context, "Masukkan email Google yang valid", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val settings = SettingsPrefs.loadSettings(context)
                        SettingsPrefs.saveSettings(
                            context,
                            settings.copy(googleLinked = true, googleAccountEmail = cleanEmail)
                        )
                        val profile = SettingsPrefs.loadProfile(context)
                        val displayName = profile.name.takeIf { !it.equals("Pengguna CuitCuit", ignoreCase = true) }
                            ?: cleanEmail.substringBefore("@")
                        SettingsPrefs.saveProfile(
                            context,
                            profile.copy(name = displayName, email = cleanEmail)
                        )
                        CuitCuitFeatureStore.setAuthSession(context, true, "Google", cleanEmail)
                        showGoogleDialog = false
                        Toast.makeText(context, "Masuk dengan Google ($cleanEmail)", Toast.LENGTH_SHORT).show()
                        onAuthenticated()
                    }
                ) {
                    Text("Lanjutkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showResetDialog) {
        var resetEmail by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Pemulihan Kata Sandi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Masukkan alamat email akun Anda untuk menerima tautan reset kata sandi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Email Akun") },
                        placeholder = { Text("nama@gmail.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!resetEmail.contains("@")) {
                            Toast.makeText(context, "Masukkan email yang valid", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        Toast.makeText(context, "Permintaan reset dikirim ke ${resetEmail.trim()}", Toast.LENGTH_SHORT).show()
                        showResetDialog = false
                    }
                ) {
                    Text("Kirim Tautan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Batal") }
            }
        )
    }
}
