package com.example.utils

import android.content.Context

/**
 * Penanda status koneksi backend live (Firebase Auth + Firestore).
 *
 * Untuk mengaktifkan akun riil lintas perangkat secara penuh:
 * 1. Tambahkan file google-services.json dari Firebase Console ke folder app/.
 * 2. Aktifkan dependensi Firebase Auth, Credential Manager, dan Firestore di app/build.gradle.kts.
 * 3. Aktifkan metode login Phone / Email / Google di Firebase Console -> Authentication.
 *
 * Lihat panduan lengkap pada file SETUP_LIVE_ACCOUNT.md di root proyek.
 */
object LiveBackendConfig {
    fun isFirebaseConfigured(context: Context): Boolean {
        val resId = context.resources.getIdentifier("google_app_id", "string", context.packageName)
        return resId != 0 && runCatching { context.getString(resId).isNotBlank() }.getOrDefault(false)
    }

    fun statusLabel(context: Context): String {
        return if (isFirebaseConfigured(context)) {
            "Backend Live Terhubung (Firebase)"
        } else {
            "Mode Akun Lokal (Tambahkan google-services.json untuk Live Cloud)"
        }
    }
}
