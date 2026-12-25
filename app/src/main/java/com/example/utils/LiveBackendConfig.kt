package com.example.utils

import android.content.Context
import com.example.R

/**
 * Penanda status koneksi backend live (Firebase Auth + Cloud Firestore).
 */
object LiveBackendConfig {
    fun isFirebaseConfigured(context: Context): Boolean {
        return runCatching {
            val dbId = context.getString(R.string.firestore_database_id)
            val webClientId = context.getString(R.string.default_web_client_id)
            dbId.isNotBlank() && webClientId.isNotBlank()
        }.getOrDefault(false)
    }

    fun statusLabel(context: Context): String {
        return if (isFirebaseConfigured(context)) {
            "Backend Live Terhubung (Firebase Auth + Firestore)"
        } else {
            "Konfigurasi Firebase belum lengkap"
        }
    }
}
