package com.example.ui.screens

import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.utils.AppSettings

@Composable
fun AppLockScreen(
    settings: AppSettings,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val useBiometricFirst = settings.biometricEnabled && settings.biometricOnOpen
    var showPinFallback by remember { mutableStateOf(!useBiometricFirst) }
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerBiometricPrompt(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val executor = ContextCompat.getMainExecutor(ctx)
                val cancelSignal = CancellationSignal()
                val prompt = BiometricPrompt.Builder(ctx)
                    .setTitle("Buka Kunci CuitCuit")
                    .setSubtitle("Verifikasi sidik jari atau biometrik Anda")
                    .setNegativeButton("Gunakan PIN", executor) { _, _ ->
                        showPinFallback = true
                    }
                    .build()
                prompt.authenticate(
                    cancelSignal,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            super.onAuthenticationSucceeded(result)
                            onUnlocked()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            super.onAuthenticationError(errorCode, errString)
                            errorMessage = errString?.toString()
                            showPinFallback = true
                        }

                        override fun onAuthenticationFailed() {
                            super.onAuthenticationFailed()
                            errorMessage = "Sidik jari tidak dikenali. Coba lagi."
                        }
                    }
                )
            }.onFailure {
                errorMessage = "Sensor biometrik tidak tersedia. Gunakan PIN 6 digit."
                showPinFallback = true
            }
        } else {
            errorMessage = "Perangkat tidak mendukung BiometricPrompt. Gunakan PIN 6 digit."
            showPinFallback = true
        }
    }

    LaunchedEffect(useBiometricFirst) {
        if (useBiometricFirst) {
            triggerBiometricPrompt(context)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (!showPinFallback && useBiometricFirst) Icons.Outlined.Fingerprint else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = "CuitCuit Terkunci",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = if (!showPinFallback && useBiometricFirst) {
                        "Sentuh sensor sidik jari perangkat Anda untuk melanjutkan."
                    } else {
                        "Masukkan PIN 6 digit Anda untuk membuka aplikasi."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }

                if (!showPinFallback && useBiometricFirst) {
                    Button(
                        onClick = {
                            errorMessage = null
                            triggerBiometricPrompt(context)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pindai Sidik Jari")
                    }
                    TextButton(onClick = { showPinFallback = true }) {
                        Text("Gunakan PIN 6 Digit")
                    }
                } else {
                    // 6-digit PIN dot indicator
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        repeat(6) { index ->
                            val filled = index < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                    }

                    // Numeric keypad
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf(if (useBiometricFirst) "BIO" else "", "0", "DEL")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                row.forEach { key ->
                                    if (key.isEmpty()) {
                                        Spacer(modifier = Modifier.size(64.dp))
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    when (key) {
                                                        "DEL" -> {
                                                            if (enteredPin.isNotEmpty()) {
                                                                enteredPin = enteredPin.dropLast(1)
                                                                errorMessage = null
                                                            }
                                                        }
                                                        "BIO" -> {
                                                            errorMessage = null
                                                            showPinFallback = false
                                                            triggerBiometricPrompt(context)
                                                        }
                                                        else -> {
                                                            if (enteredPin.length < 6) {
                                                                enteredPin += key
                                                                errorMessage = null
                                                                if (enteredPin.length == 6) {
                                                                    if (enteredPin == settings.pinCode) {
                                                                        Toast.makeText(context, "Kunci dibuka", Toast.LENGTH_SHORT).show()
                                                                        onUnlocked()
                                                                    } else {
                                                                        errorMessage = "PIN salah. Coba lagi."
                                                                        enteredPin = ""
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                when (key) {
                                                    "DEL" -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Hapus")
                                                    "BIO" -> Icon(Icons.Outlined.Fingerprint, contentDescription = "Sidik Jari", tint = MaterialTheme.colorScheme.primary)
                                                    else -> Text(key, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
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
    }
}
