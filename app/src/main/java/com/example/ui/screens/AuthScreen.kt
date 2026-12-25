package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.utils.CuitCuitFeatureStore
import com.example.utils.SettingsPrefs
import kotlin.math.sin

// Palet desain mengikuti https://cuitcuit.vercel.app/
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

private enum class AuthViewMode { SIGN_IN, SIGN_UP, FORGOT_PASSWORD }

@Composable
fun AuthScreen(
    onAuthenticated: () -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(AuthViewMode.SIGN_IN) }

    var fullName by remember { mutableStateOf("") }
    var emailOrPhone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var resetEmail by remember { mutableStateOf("") }
    var showGoogleDialog by remember { mutableStateOf(false) }

    // Animasi partikel titik-titik hijau pudar seperti latar cuitcuit.vercel.app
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
        // Canvas partikel titik-titik halus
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

            // Kartu Formulir Utama (RoundedCornerShape 21dp, border 1dp #E5ECE9)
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
                    when (mode) {
                        AuthViewMode.SIGN_IN -> {
                            EyebrowText("RUANG KECIL, CERITA BESAR")
                            Text(
                                text = "Masuk",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = (-1.2).sp,
                                color = CuitHeading
                            )
                            Text(
                                text = "Pesan pribadi, terasa lebih dekat.",
                                fontSize = 14.sp,
                                color = CuitSubtitle
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            LabeledCuitField(
                                label = "Email atau Nomor HP",
                                value = emailOrPhone,
                                onValueChange = { emailOrPhone = it },
                                placeholder = "nama@email.com",
                                keyboardType = KeyboardType.Email
                            )
                            LabeledCuitField(
                                label = "Kata sandi",
                                value = password,
                                onValueChange = { password = it },
                                placeholder = "Minimal 8 karakter",
                                isPassword = true
                            )

                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                Text(
                                    text = "Lupa kata sandi?",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CuitPrimary,
                                    modifier = Modifier
                                        .clickable { mode = AuthViewMode.FORGOT_PASSWORD }
                                        .padding(vertical = 2.dp)
                                )
                            }

                            CuitPrimaryButton(
                                text = "Masuk dengan Email",
                                onClick = {
                                    val cleanId = emailOrPhone.trim()
                                    val cleanPass = password.trim()
                                    if (cleanId.length < 4) {
                                        Toast.makeText(context, "Masukkan email atau nomor HP yang valid", Toast.LENGTH_SHORT).show()
                                        return@CuitPrimaryButton
                                    }
                                    if (cleanPass.length < 6) {
                                        Toast.makeText(context, "Kata sandi minimal 6 karakter", Toast.LENGTH_SHORT).show()
                                        return@CuitPrimaryButton
                                    }
                                    val profile = SettingsPrefs.loadProfile(context)
                                    val newProfile = if (cleanId.contains("@")) {
                                        profile.copy(email = cleanId)
                                    } else {
                                        profile.copy(phone = cleanId)
                                    }
                                    SettingsPrefs.saveProfile(context, newProfile)
                                    CuitCuitFeatureStore.setAuthSession(
                                        context,
                                        true,
                                        if (cleanId.contains("@")) "Email" else "Nomor HP",
                                        cleanId
                                    )
                                    Toast.makeText(context, "Berhasil masuk ke CuitCuit", Toast.LENGTH_SHORT).show()
                                    onAuthenticated()
                                }
                            )

                            OrDivider()

                            CuitGoogleButton(onClick = { showGoogleDialog = true })

                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Belum punya akun? ",
                                    fontSize = 13.sp,
                                    color = CuitSubtitle
                                )
                                Text(
                                    text = "Daftar",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CuitPrimary,
                                    modifier = Modifier.clickable { mode = AuthViewMode.SIGN_UP }
                                )
                            }
                        }

                        AuthViewMode.SIGN_UP -> {
                            EyebrowText("RUANG KECIL, CERITA BESAR")
                            Text(
                                text = "Daftar",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = (-1.2).sp,
                                color = CuitHeading
                            )
                            Text(
                                text = "Buat akun barumu dan mulai obrolan pribadi.",
                                fontSize = 14.sp,
                                color = CuitSubtitle
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            LabeledCuitField(
                                label = "Nama lengkap",
                                value = fullName,
                                onValueChange = { fullName = it },
                                placeholder = "Nama tampilan Anda"
                            )
                            LabeledCuitField(
                                label = "Email",
                                value = emailOrPhone,
                                onValueChange = { emailOrPhone = it },
                                placeholder = "nama@email.com",
                                keyboardType = KeyboardType.Email
                            )
                            LabeledCuitField(
                                label = "Kata sandi",
                                value = password,
                                onValueChange = { password = it },
                                placeholder = "Minimal 8 karakter",
                                helperText = "Gunakan minimal 8 karakter.",
                                isPassword = true
                            )
                            LabeledCuitField(
                                label = "Konfirmasi kata sandi",
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                placeholder = "Ulangi kata sandi",
                                isPassword = true
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            CuitPrimaryButton(
                                text = "Daftar dengan Email",
                                onClick = {
                                    val cleanName = fullName.trim()
                                    val cleanEmail = emailOrPhone.trim()
                                    val cleanPass = password.trim()
                                    if (cleanName.length < 2) {
                                        Toast.makeText(context, "Masukkan nama lengkap minimal 2 huruf", Toast.LENGTH_SHORT).show()
                                        return@CuitPrimaryButton
                                    }
                                    if (!cleanEmail.contains("@") && cleanEmail.filter { it.isDigit() }.length < 8) {
                                        Toast.makeText(context, "Masukkan email atau nomor HP yang valid", Toast.LENGTH_SHORT).show()
                                        return@CuitPrimaryButton
                                    }
                                    if (cleanPass.length < 8) {
                                        Toast.makeText(context, "Gunakan kata sandi minimal 8 karakter", Toast.LENGTH_SHORT).show()
                                        return@CuitPrimaryButton
                                    }
                                    if (cleanPass != confirmPassword.trim()) {
                                        Toast.makeText(context, "Konfirmasi kata sandi belum cocok", Toast.LENGTH_SHORT).show()
                                        return@CuitPrimaryButton
                                    }
                                    val username = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "pengguna" }
                                    val profile = SettingsPrefs.loadProfile(context)
                                    SettingsPrefs.saveProfile(
                                        context,
                                        profile.copy(
                                            name = cleanName,
                                            username = username,
                                            email = if (cleanEmail.contains("@")) cleanEmail else profile.email,
                                            phone = if (!cleanEmail.contains("@")) cleanEmail else profile.phone
                                        )
                                    )
                                    CuitCuitFeatureStore.setAuthSession(context, true, "Email", cleanEmail)
                                    Toast.makeText(context, "Akun CuitCuit berhasil dibuat", Toast.LENGTH_SHORT).show()
                                    onAuthenticated()
                                }
                            )

                            OrDivider()

                            CuitGoogleButton(onClick = { showGoogleDialog = true })

                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Sudah punya akun? ",
                                    fontSize = 13.sp,
                                    color = CuitSubtitle
                                )
                                Text(
                                    text = "Masuk",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CuitPrimary,
                                    modifier = Modifier.clickable { mode = AuthViewMode.SIGN_IN }
                                )
                            }
                        }

                        AuthViewMode.FORGOT_PASSWORD -> {
                            EyebrowText("PEMULIHAN AKUN")
                            Text(
                                text = "Lupa Kata Sandi",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = (-1.2).sp,
                                color = CuitHeading
                            )
                            Text(
                                text = "Kami akan mengirimkan tautan pemulihan ke alamat email terdaftar Anda.",
                                fontSize = 14.sp,
                                color = CuitSubtitle
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            LabeledCuitField(
                                label = "Email terdaftar",
                                value = resetEmail,
                                onValueChange = { resetEmail = it },
                                placeholder = "nama@email.com",
                                keyboardType = KeyboardType.Email
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            CuitPrimaryButton(
                                text = "Kirim Tautan Reset",
                                onClick = {
                                    if (!resetEmail.trim().contains("@")) {
                                        Toast.makeText(context, "Masukkan alamat email yang valid", Toast.LENGTH_SHORT).show()
                                        return@CuitPrimaryButton
                                    }
                                    Toast.makeText(context, "Tautan reset dikirim ke ${resetEmail.trim()}", Toast.LENGTH_SHORT).show()
                                    mode = AuthViewMode.SIGN_IN
                                }
                            )

                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { mode = AuthViewMode.SIGN_IN }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = CuitPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Kembali ke halaman masuk",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CuitPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Footer
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Masuk dengan aman, tetap dekat.",
                fontSize = 12.sp,
                color = CuitMuted,
                textAlign = TextAlign.Center
            )
        }
    }

    if (showGoogleDialog) {
        val currentSettings = remember { SettingsPrefs.loadSettings(context) }
        var googleEmail by remember { mutableStateOf(currentSettings.googleAccountEmail) }
        AlertDialog(
            onDismissRequest = { showGoogleDialog = false },
            containerColor = CuitSurface,
            shape = RoundedCornerShape(21.dp),
            icon = { Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = CuitPrimary) },
            title = { Text("Masuk dengan Google", color = CuitHeading) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Masukkan alamat email Google Anda untuk melanjutkan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CuitSubtitle
                    )
                    OutlinedTextField(
                        value = googleEmail,
                        onValueChange = { googleEmail = it },
                        placeholder = { Text("nama@gmail.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CuitInputBg,
                            unfocusedContainerColor = CuitInputBg,
                            focusedBorderColor = CuitPrimary,
                            unfocusedBorderColor = CuitBorder
                        ),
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
                    },
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CuitPrimary)
                ) {
                    Text("Lanjutkan", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleDialog = false }) {
                    Text("Batal", color = CuitSubtitle)
                }
            }
        )
    }
}

@Composable
private fun EyebrowText(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp,
        color = CuitPrimary
    )
}

@Composable
private fun LabeledCuitField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    helperText: String? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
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
            placeholder = { Text(placeholder, color = CuitDividerText, fontSize = 14.sp) },
            visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPassword) KeyboardType.Password else keyboardType
            ),
            singleLine = true,
            shape = RoundedCornerShape(11.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CuitInputBg,
                unfocusedContainerColor = CuitInputBg,
                focusedBorderColor = CuitPrimary,
                unfocusedBorderColor = CuitBorder,
                focusedTextColor = CuitHeading,
                unfocusedTextColor = CuitHeading
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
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
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = CuitPrimary,
            contentColor = Color.White
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun CuitGoogleButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.dp, CuitBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CuitSurface,
            contentColor = CuitHeading
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.AccountCircle,
            contentDescription = null,
            tint = CuitPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Lanjutkan dengan Google",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = CuitHeading
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = CuitHeading,
            modifier = Modifier.size(16.dp)
        )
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
