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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.utils.AppSettings
import com.example.utils.SettingsPrefs

@Composable
fun SecurityVerifyDialog(
    title: String,
    subtitle: String,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val settings = remember { SettingsPrefs.loadSettings(context) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AppLockCard(
            settings = settings,
            title = title,
            subtitle = subtitle,
            alwaysOfferBothMethods = true,
            onUnlocked = onVerified,
            onCancel = onDismiss,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 390.dp)
        )
    }
}

@Composable
fun AppLockScreen(
    settings: AppSettings,
    title: String = "CuitCuit Terkunci",
    subtitle: String = "Verifikasi sidik jari atau masukkan PIN 6 digit untuk masuk ke sesi Anda.",
    onUnlocked: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        AppLockCard(
            settings = settings,
            title = title,
            subtitle = subtitle,
            alwaysOfferBothMethods = true,
            onUnlocked = onUnlocked,
            onCancel = null,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
        )
    }
}

@Composable
private fun AppLockCard(
    settings: AppSettings,
    title: String,
    subtitle: String,
    alwaysOfferBothMethods: Boolean,
    onUnlocked: () -> Unit,
    onCancel: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val biometricAllowed = alwaysOfferBothMethods || (settings.biometricEnabled && settings.biometricOnOpen)
    val pinAllowed = alwaysOfferBothMethods || settings.pinEnabled
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerBiometricPrompt(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val executor = ContextCompat.getMainExecutor(ctx)
                val cancelSignal = CancellationSignal()
                val prompt = BiometricPrompt.Builder(ctx)
                    .setTitle(title)
                    .setSubtitle("Sentuh sensor sidik jari atau biometrik Anda")
                    .setNegativeButton("Gunakan PIN", executor) { _, _ -> }
                    .build()
                prompt.authenticate(
                    cancelSignal,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            super.onAuthenticationSucceeded(result)
                            Toast.makeText(ctx, "Verifikasi berhasil", Toast.LENGTH_SHORT).show()
                            onUnlocked()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            super.onAuthenticationError(errorCode, errString)
                            if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                                errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                            ) {
                                errorMessage = errString?.toString()
                                    ?: "Sensor sidik jari tidak tersedia. Gunakan PIN 6 digit."
                            }
                        }

                        override fun onAuthenticationFailed() {
                            super.onAuthenticationFailed()
                            errorMessage = "Sidik jari tidak dikenali. Coba lagi atau gunakan PIN."
                        }
                    }
                )
            }.onFailure {
                errorMessage = "Sensor sidik jari tidak tersedia. Masukkan PIN 6 digit."
            }
        } else {
            errorMessage = "Perangkat tidak mendukung sidik jari. Masukkan PIN 6 digit."
        }
    }

    LaunchedEffect(Unit) {
        if (biometricAllowed && settings.biometricEnabled) {
            triggerBiometricPrompt(context)
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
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

            if (biometricAllowed) {
                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        triggerBiometricPrompt(context)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("verify_biometric_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = "Pindai Sidik Jari",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Verifikasi Sidik Jari",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (pinAllowed) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    repeat(6) { index ->
                        val filled = index < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf(if (biometricAllowed) "BIO" else "", "0", "DEL")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { key ->
                                if (key.isEmpty()) {
                                    Spacer(modifier = Modifier.size(60.dp))
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .testTag("pin_key_$key")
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
                                                        triggerBiometricPrompt(context)
                                                    }
                                                    else -> {
                                                        if (enteredPin.length < 6) {
                                                            enteredPin += key
                                                            errorMessage = null
                                                            if (enteredPin.length == 6) {
                                                                if (enteredPin == settings.pinCode) {
                                                                    Toast.makeText(context, "Verifikasi PIN berhasil", Toast.LENGTH_SHORT).show()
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
                                                "DEL" -> Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                    contentDescription = "Hapus",
                                                    tint = MaterialTheme.colorScheme.onSurface
                                                )
                                                "BIO" -> Icon(
                                                    imageVector = Icons.Outlined.Fingerprint,
                                                    contentDescription = "Sidik Jari",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                else -> Text(
                                                    text = key,
                                                    fontSize = 21.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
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

            if (onCancel != null) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Batal")
                }
            }
        }
    }
}
