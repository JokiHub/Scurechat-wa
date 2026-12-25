package com.example.utils

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

fun normalizePhoneToE164(raw: String): String {
    val stripped = raw.trim().replace(Regex("[\\s\\-()]"), "")
    return when {
        stripped.startsWith("+") -> stripped
        stripped.startsWith("00") -> "+" + stripped.drop(2)
        stripped.startsWith("0") -> "+62" + stripped.drop(1)
        stripped.startsWith("62") -> "+$stripped"
        stripped.startsWith("8") -> "+62$stripped"
        else -> stripped
    }
}

fun isValidE164Phone(phone: String): Boolean {
    return Regex("^\\+[1-9]\\d{7,14}$").matches(phone)
}

fun startPhoneNumberVerification(
    context: android.content.Context,
    rawPhone: String,
    scope: CoroutineScope,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken, normalizedPhone: String) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onError("Konteks Activity tidak tersedia untuk verifikasi nomor HP.")
        return
    }
    val e164Phone = normalizePhoneToE164(rawPhone)
    if (!isValidE164Phone(e164Phone)) {
        onError("Format nomor HP tidak valid. Contoh: +6281234567890 atau 081234567890.")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    Firebase.auth.signInWithCredential(credential).await()
                    onAutoVerified()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("PhoneAuth", "Auto verification sign-in failed", e)
                    onError(mapPhoneAuthError(e))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("PhoneAuth", "Phone verification failed: ${e.message}", e)
            onError(mapPhoneAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token, e164Phone)
        }
    }

    val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(e164Phone)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)

    if (resendToken != null) {
        builder.setForceResendingToken(resendToken)
    }

    try {
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: Exception) {
        Log.e("PhoneAuth", "Failed to start verifyPhoneNumber", e)
        onError(mapPhoneAuthError(e))
    }
}

fun verifyPhoneOtpCode(
    verificationId: String,
    otpCode: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanCode = otpCode.filter { it.isDigit() }
    if (cleanCode.length != 6) {
        onError("Masukkan 6 digit kode OTP yang diterima melalui SMS.")
        return
    }
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("PhoneAuth", "OTP sign-in failed", e)
            onError(mapPhoneAuthError(e))
        }
    }
}

private fun mapPhoneAuthError(e: Exception): String {
    val rawMessage = e.message.orEmpty()
    if (rawMessage.contains("region", ignoreCase = true) || rawMessage.contains("17006")) {
        return "Wilayah SMS untuk nomor ini (mis. Indonesia +62) belum diizinkan di Firebase Console proyek gen-lang-client-0524836471. Buka Firebase Console → Authentication → Settings → SMS region policy → tambahkan Indonesia (+62) ke daftar Allow, atau gunakan nomor uji di Authentication → Sign-in method → Phone."
    }
    if (rawMessage.contains("Recaptcha Enterprise", ignoreCase = true) ||
        rawMessage.contains("siteKey", ignoreCase = true) ||
        rawMessage.contains("BILLING_NOT_ENABLED", ignoreCase = true)
    ) {
        return "Konfigurasi reCAPTCHA Enterprise / Phone Auth belum aktif di Firebase Console (proyek gen-lang-client-0524836471). Aktifkan Phone di Authentication → Sign-in method, dan gunakan nomor uji atau aktifkan reCAPTCHA/Play Integrity. Sementara itu, Anda dapat langsung masuk menggunakan tombol Masuk dengan Google."
    }
    return when (e) {
        is FirebaseTooManyRequestsException ->
            "Terlalu banyak permintaan SMS dari perangkat ini. Coba lagi beberapa saat nanti."
        is FirebaseAuthInvalidCredentialsException ->
            "Nomor HP atau kode OTP tidak valid. Periksa kembali lalu coba lagi."
        is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Login Nomor HP (Phone) belum diaktifkan di Firebase Console. Buka Authentication → Sign-in method → aktifkan Phone."
            "ERROR_INVALID_PHONE_NUMBER" ->
                "Format nomor HP tidak valid. Gunakan format +62812..."
            "ERROR_SESSION_EXPIRED" ->
                "Sesi OTP sudah kedaluwarsa. Kirim ulang kode OTP baru."
            "ERROR_INVALID_VERIFICATION_CODE" ->
                "Kode OTP salah. Pastikan 6 digit sesuai SMS yang masuk."
            "ERROR_QUOTA_EXCEEDED" ->
                "Kuota SMS OTP Firebase sementara habis. Gunakan nomor uji di Firebase Console atau coba lagi nanti."
            "ERROR_APP_NOT_AUTHORIZED" ->
                "Aplikasi belum diotorisasi untuk Phone Auth. Pastikan SHA-1 dan SHA-256 terdaftar di Firebase Console."
            "ERROR_CAPTCHA_CHECK_FAILED" ->
                "Verifikasi keamanan (reCAPTCHA / Play Integrity) gagal. Pastikan koneksi stabil dan coba lagi."
            else -> e.localizedMessage ?: "Gagal memverifikasi nomor HP (${e.errorCode})."
        }
        else -> e.localizedMessage ?: "Gagal memverifikasi nomor HP."
    }
}
