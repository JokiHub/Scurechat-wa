package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.utils.attemptAutoSignIn
import com.example.utils.onGoogleSignInClicked
import com.example.utils.startPhoneNumberVerification
import com.example.utils.verifyPhoneOtpCode
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import kotlin.math.sin

// Palet desain cuit cuit
private val CuitPrimary = Color(0xFF108B78)
private val CuitBackground = Color(0xFFF4F7F6)
private val CuitSurface = Color(0xFFFFFFFF)
private val CuitInputBg = Color(0xFFFBFCFC)
private val CuitBorder = Color(0xFFE5ECE9)
private val CuitHeading = Color(0xFF17312E)
private val CuitLabel = Color(0xFF3C514D)
private val CuitSubtitle = Color(0xFF71817E)
private val CuitMuted = Color(0xFF879591)
private val CuitDividerText = Color(0xFF91A09D)
private val CuitErrorBg = Color(0xFFFFE4E6)
private val CuitErrorBorder = Color(0xFFFECDD3)
private val CuitErrorText = Color(0xFF9F1239)

private enum class AuthViewMode { SIGN_IN, SIGN_UP }

@Composable
fun AuthScreen(
    onAuthenticated: (displayName: String?, bio: String?, isRegister: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var mode by remember { mutableStateOf(AuthViewMode.SIGN_IN) }

    var phoneInput by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }

    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var normalizedSentPhone by remember { mutableStateOf("") }
    var resendCountdown by remember { mutableIntStateOf(0) }

    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val isBusy = isSendingOtp || isVerifyingOtp || isGoogleLoading

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthenticated(null, null, false)
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope
        )
    }

    LaunchedEffect(resendCountdown) {
        if (resendCountdown > 0) {
            delay(1000L)
            resendCountdown -= 1
        }
    }

    val completeAuth: (viaGoogle: Boolean) -> Unit = { _ ->
        val isReg = mode == AuthViewMode.SIGN_UP
        onAuthenticated(null, null, isReg)
    }

    val triggerSendOtp: (isResend: Boolean) -> Unit = sendOtp@{ isResend ->
        errorMessage = null
        val targetPhone = if (isResend && normalizedSentPhone.isNotBlank()) {
            normalizedSentPhone
        } else {
            phoneInput.trim()
        }
        if (targetPhone.isBlank()) {
            errorMessage = "Masukkan nomor HP Anda terlebih dahulu (contoh: +6281234567890)."
            return@sendOtp
        }
        isSendingOtp = true
        startPhoneNumberVerification(
            context = context,
            rawPhone = targetPhone,
            scope = scope,
            resendToken = if (isResend) resendToken else null,
            onCodeSent = { verId, token, normalized ->
                isSendingOtp = false
                verificationId = verId
                resendToken = token
                normalizedSentPhone = normalized
                otpCode = ""
                resendCountdown = 60
                errorMessage = null
            },
            onAutoVerified = {
                isSendingOtp = false
                completeAuth(false)
            },
            onError = { msg ->
                isSendingOtp = false
                errorMessage = msg
            }
        )
    }

    val triggerVerifyOtp: () -> Unit = verifyOtp@{
        val verId = verificationId ?: return@verifyOtp
        errorMessage = null
        isVerifyingOtp = true
        verifyPhoneOtpCode(
            verificationId = verId,
            otpCode = otpCode,
            scope = scope,
            onSuccess = {
                isVerifyingOtp = false
                completeAuth(false)
            },
            onError = { msg ->
                isVerifyingOtp = false
                errorMessage = msg
            }
        )
    }

    val triggerGoogleSignIn: () -> Unit = {
        errorMessage = null
        isGoogleLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isGoogleLoading = false
                completeAuth(true)
            },
            onAuthError = { msg ->
                isGoogleLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isGoogleLoading = false
            }
        )
    }

    // Animasi partikel titik-titik hijau pudar
    val infiniteTransition = rememberInfiniteTransition(label = "bg_particles")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CuitBackground)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dots = listOf(
                Triple(0.10f, 0.14f, 4.5f),
                Triple(0.24f, 0.08f, 3.0f),
                Triple(0.84f, 0.12f, 5.0f),
                Triple(0.92f, 0.28f, 3.5f),
                Triple(0.06f, 0.42f, 4.0f),
                Triple(0.16f, 0.62f, 3.2f),
                Triple(0.88f, 0.56f, 4.8f),
                Triple(0.76f, 0.78f, 3.6f),
                Triple(0.12f, 0.86f, 5.2f),
                Triple(0.38f, 0.92f, 3.0f),
                Triple(0.64f, 0.18f, 2.8f),
                Triple(0.52f, 0.88f, 3.4f)
            )
            dots.forEachIndexed { idx, (fx, fy, radius) ->
                val offsetY = sin(driftPhase + idx * 0.9f) * 8f
                val alpha = 0.10f + (idx % 3) * 0.04f
                drawCircle(
                    color = CuitPrimary.copy(alpha = alpha),
                    radius = radius.dp.toPx(),
                    center = Offset(w * fx, h * fy + offsetY)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Brand Header (ikon maskot + wordmark "cuit cuit")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CuitSurface,
                    border = BorderStroke(1.dp, CuitBorder),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.cuitcuit_logo),
                            contentDescription = "CuitCuit"
                        )
                    }
                }
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = CuitHeading, fontWeight = FontWeight.Bold)) {
                            append("cuit ")
                        }
                        withStyle(SpanStyle(color = CuitPrimary, fontWeight = FontWeight.Bold)) {
                            append("cuit")
                        }
                    },
                    fontSize = 32.sp,
                    letterSpacing = (-1.6).sp
                )
            }

            // Kartu Formulir Utama
            Surface(
                shape = RoundedCornerShape(21.dp),
                color = CuitSurface,
                border = BorderStroke(1.dp, CuitBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 430.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(21.dp),
                        ambientColor = CuitHeading.copy(alpha = 0.06f),
                        spotColor = CuitHeading.copy(alpha = 0.06f)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 26.dp, end = 26.dp, top = 30.dp, bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (isCheckingAutoSignIn) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = CuitPrimary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Memeriksa sesi akun Anda...",
                                fontSize = 14.sp,
                                color = CuitSubtitle
                            )
                        }
                    } else {
                        Text(
                            text = if (mode == AuthViewMode.SIGN_IN) "Masuk" else "Daftar",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-1.2).sp,
                            color = CuitHeading
                        )
                        if (verificationId != null) {
                            Text(
                                text = "Masukkan 6 digit kode OTP yang dikirim ke $normalizedSentPhone.",
                                fontSize = 14.sp,
                                color = CuitSubtitle
                            )
                        }

                        if (errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = CuitErrorBg,
                                border = BorderStroke(1.dp, CuitErrorBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = "Kesalahan",
                                        tint = CuitErrorText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        color = CuitErrorText
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        if (verificationId == null) {
                            LabeledCuitField(
                                label = "Nomor HP",
                                value = phoneInput,
                                onValueChange = { phoneInput = it },
                                placeholder = "+6281234567890",
                                helperText = "Format 08... otomatis diubah ke +62.",
                                keyboardType = KeyboardType.Phone,
                                enabled = !isBusy,
                                leadingIcon = Icons.Outlined.PhoneAndroid,
                                testTag = "phone_number_input"
                            )

                            CuitPrimaryButton(
                                text = if (mode == AuthViewMode.SIGN_IN) {
                                    "Kirim Kode OTP"
                                } else {
                                    "Daftar & Kirim OTP"
                                },
                                loading = isSendingOtp,
                                enabled = !isBusy,
                                onClick = { triggerSendOtp(false) },
                                testTag = "send_otp_button"
                            )
                        } else {
                            LabeledCuitField(
                                label = "Kode OTP (6 digit)",
                                value = otpCode,
                                onValueChange = { input ->
                                    otpCode = input.filter { it.isDigit() }.take(6)
                                },
                                placeholder = "123456",
                                helperText = "Periksa SMS masuk pada $normalizedSentPhone.",
                                keyboardType = KeyboardType.NumberPassword,
                                enabled = !isBusy,
                                leadingIcon = Icons.Outlined.Sms,
                                testTag = "otp_code_input"
                            )

                            CuitPrimaryButton(
                                text = if (mode == AuthViewMode.SIGN_IN) {
                                    "Verifikasi & Masuk"
                                } else {
                                    "Verifikasi & Daftar"
                                },
                                loading = isVerifyingOtp,
                                enabled = !isBusy && otpCode.length == 6,
                                onClick = triggerVerifyOtp,
                                testTag = "verify_otp_button"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        verificationId = null
                                        otpCode = ""
                                        errorMessage = null
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("change_phone_button")
                                ) {
                                    Text(
                                        text = "Ganti Nomor",
                                        fontSize = 13.sp,
                                        color = CuitSubtitle
                                    )
                                }

                                TextButton(
                                    onClick = { triggerSendOtp(true) },
                                    enabled = !isBusy && resendCountdown == 0,
                                    modifier = Modifier.testTag("resend_otp_button")
                                ) {
                                    Text(
                                        text = if (resendCountdown > 0) {
                                            "Kirim ulang (${resendCountdown}d)"
                                        } else {
                                            "Kirim ulang OTP"
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (resendCountdown > 0) CuitMuted else CuitPrimary
                                    )
                                }
                            }
                        }

                        OrDivider()

                        CuitGoogleButton(
                            text = if (mode == AuthViewMode.SIGN_IN) {
                                "Lanjutkan dengan Google"
                            } else {
                                "Daftar dengan Google"
                            },
                            loading = isGoogleLoading,
                            enabled = !isBusy,
                            onClick = triggerGoogleSignIn,
                            testTag = "google_sign_in_button"
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (mode == AuthViewMode.SIGN_IN) {
                                    "Belum punya akun? "
                                } else {
                                    "Sudah punya akun? "
                                },
                                fontSize = 13.sp,
                                color = CuitSubtitle
                            )
                            Text(
                                text = if (mode == AuthViewMode.SIGN_IN) "Daftar" else "Masuk",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CuitPrimary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = !isBusy) {
                                        mode = if (mode == AuthViewMode.SIGN_IN) {
                                            AuthViewMode.SIGN_UP
                                        } else {
                                            AuthViewMode.SIGN_IN
                                        }
                                        verificationId = null
                                        otpCode = ""
                                        errorMessage = null
                                    }
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                                    .testTag(
                                        if (mode == AuthViewMode.SIGN_IN) {
                                            "auth_mode_register"
                                        } else {
                                            "auth_mode_login"
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledCuitField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    helperText: String? = null,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    testTag: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = CuitLabel
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            placeholder = { Text(placeholder, color = CuitDividerText, fontSize = 14.sp) },
            leadingIcon = if (leadingIcon != null) {
                {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = CuitPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = true,
            shape = RoundedCornerShape(11.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CuitInputBg,
                unfocusedContainerColor = CuitInputBg,
                disabledContainerColor = CuitInputBg,
                focusedBorderColor = CuitPrimary,
                unfocusedBorderColor = CuitBorder,
                disabledBorderColor = CuitBorder,
                focusedTextColor = CuitHeading,
                unfocusedTextColor = CuitHeading
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
        if (helperText != null) {
            Text(
                text = helperText,
                fontSize = 12.sp,
                color = CuitSubtitle
            )
        }
    }
}

@Composable
private fun CuitPrimaryButton(
    text: String,
    onClick: () -> Unit,
    loading: Boolean = false,
    enabled: Boolean = true,
    testTag: String? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(11.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = CuitPrimary,
            contentColor = Color.White,
            disabledContainerColor = CuitPrimary.copy(alpha = 0.5f),
            disabledContentColor = Color.White.copy(alpha = 0.85f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (!loading) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CuitGoogleButton(
    text: String,
    onClick: () -> Unit,
    loading: Boolean = false,
    enabled: Boolean = true,
    testTag: String? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.dp, CuitBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CuitSurface,
            contentColor = CuitHeading
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = CuitPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.AccountCircle,
                contentDescription = null,
                tint = CuitPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = CuitHeading
        )
        if (!loading) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = CuitHeading,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun OrDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = CuitBorder)
        Text(
            text = "atau",
            fontSize = 12.sp,
            color = CuitDividerText
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = CuitBorder)
    }
}
