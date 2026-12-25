package com.example.utils

import android.content.Context
import android.util.Log
import android.util.Patterns
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.Locale

enum class AdminRole {
    PRIMARY,
    ASSISTANT,
    NONE
}

data class AdminRoleState(
    val primaryAdminEmail: String = AdminRoleManager.PRIMARY_ADMIN_EMAIL,
    val assistantEmails: List<String> = emptyList(),
    val role: AdminRole = AdminRole.NONE,
    val isLoading: Boolean = true,
    val error: String? = null
) {
    val canAccessAdminPanel: Boolean
        get() = role == AdminRole.PRIMARY || role == AdminRole.ASSISTANT

    val canManageAssistants: Boolean
        get() = role == AdminRole.PRIMARY
}

object AdminRoleManager {
    const val PRIMARY_ADMIN_EMAIL = "jokihub.ai@gmail.com"
    const val MAX_ASSISTANTS = 50
    private const val COLLECTION_APP_CONFIG = "appConfig"
    private const val DOC_ADMIN_ROLES = "adminRoles"
    private const val TAG = "AdminRoleManager"

    fun normalizeEmail(email: String?): String =
        email?.trim()?.lowercase(Locale.ROOT).orEmpty()

    fun isVerifiedPrimaryAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        val email = normalizeEmail(user.email)
        return email == PRIMARY_ADMIN_EMAIL && user.isEmailVerified
    }

    fun resolveRole(user: FirebaseUser?, assistantEmails: List<String>): AdminRole {
        if (user == null) return AdminRole.NONE
        val email = normalizeEmail(user.email)
        if (email.isBlank() || !user.isEmailVerified) return AdminRole.NONE
        if (email == PRIMARY_ADMIN_EMAIL) return AdminRole.PRIMARY
        val normalizedAssistants = assistantEmails.map { normalizeEmail(it) }.toSet()
        return if (email in normalizedAssistants) AdminRole.ASSISTANT else AdminRole.NONE
    }

    fun getFirestore(context: Context): FirebaseFirestore =
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

    fun observeAdminRoles(
        context: Context,
        user: FirebaseUser?,
        onStateChanged: (AdminRoleState) -> Unit
    ): ListenerRegistration? {
        if (user == null) {
            onStateChanged(AdminRoleState(role = AdminRole.NONE, isLoading = false))
            return null
        }

        val immediateRole = resolveRole(user, emptyList())
        onStateChanged(AdminRoleState(role = immediateRole, isLoading = true))

        val db = getFirestore(context)
        val docRef = db.collection(COLLECTION_APP_CONFIG).document(DOC_ADMIN_ROLES)

        return docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(
                    TAG,
                    "Firestore Error: {\"error\":\"${error.message}\",\"operationType\":\"get\",\"path\":\"$COLLECTION_APP_CONFIG/$DOC_ADMIN_ROLES\"}"
                )
                onStateChanged(
                    AdminRoleState(
                        primaryAdminEmail = PRIMARY_ADMIN_EMAIL,
                        assistantEmails = emptyList(),
                        role = resolveRole(user, emptyList()),
                        isLoading = false,
                        error = error.message
                    )
                )
                return@addSnapshotListener
            }

            val assistants = extractAssistantEmails(snapshot?.get("assistantEmails"))
            onStateChanged(
                AdminRoleState(
                    primaryAdminEmail = PRIMARY_ADMIN_EMAIL,
                    assistantEmails = assistants,
                    role = resolveRole(user, assistants),
                    isLoading = false,
                    error = null
                )
            )
        }
    }

    suspend fun addAssistant(
        context: Context,
        currentAssistants: List<String>,
        rawEmail: String
    ): Result<List<String>> {
        val currentUser = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Anda belum login."))
        if (!isVerifiedPrimaryAdmin(currentUser)) {
            return Result.failure(
                SecurityException("Hanya Admin Utama ($PRIMARY_ADMIN_EMAIL) yang dapat menambahkan asisten.")
            )
        }

        val normalized = normalizeEmail(rawEmail)
        if (normalized.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(normalized).matches()) {
            return Result.failure(IllegalArgumentException("Format email asisten tidak valid."))
        }
        if (normalized == PRIMARY_ADMIN_EMAIL) {
            return Result.failure(IllegalArgumentException("$PRIMARY_ADMIN_EMAIL sudah menjadi Admin Utama."))
        }
        val cleanCurrent = currentAssistants.map { normalizeEmail(it) }.filter { it.isNotBlank() }.distinct()
        if (normalized in cleanCurrent) {
            return Result.failure(IllegalArgumentException("Email tersebut sudah terdaftar sebagai asisten."))
        }
        if (cleanCurrent.size >= MAX_ASSISTANTS) {
            return Result.failure(IllegalStateException("Jumlah asisten mencapai batas maksimum ($MAX_ASSISTANTS)."))
        }

        val updated = cleanCurrent + normalized
        return saveAssistants(context, currentUser.uid, updated)
    }

    suspend fun removeAssistant(
        context: Context,
        currentAssistants: List<String>,
        emailToRemove: String
    ): Result<List<String>> {
        val currentUser = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Anda belum login."))
        if (!isVerifiedPrimaryAdmin(currentUser)) {
            return Result.failure(
                SecurityException("Hanya Admin Utama ($PRIMARY_ADMIN_EMAIL) yang dapat menghapus asisten.")
            )
        }

        val normalized = normalizeEmail(emailToRemove)
        if (normalized == PRIMARY_ADMIN_EMAIL) {
            return Result.failure(IllegalArgumentException("Admin Utama tidak dapat dihapus."))
        }
        val updated = currentAssistants
            .map { normalizeEmail(it) }
            .filter { it.isNotBlank() && it != normalized }
            .distinct()

        return saveAssistants(context, currentUser.uid, updated)
    }

    private suspend fun saveAssistants(
        context: Context,
        adminUid: String,
        updatedAssistants: List<String>
    ): Result<List<String>> {
        return try {
            val db = getFirestore(context)
            val payload = hashMapOf(
                "primaryAdminEmail" to PRIMARY_ADMIN_EMAIL,
                "assistantEmails" to updatedAssistants,
                "updatedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_ADMIN_ROLES)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(updatedAssistants)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: FirebaseFirestoreException) {
            Log.e(
                TAG,
                "Firestore Error: {\"error\":\"${e.message}\",\"operationType\":\"write\",\"path\":\"$COLLECTION_APP_CONFIG/$DOC_ADMIN_ROLES\"}"
            )
            Result.failure(Exception("Gagal menyimpan daftar asisten: ${e.message ?: "izin ditolak"}"))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update admin assistants", e)
            Result.failure(Exception("Gagal menyimpan daftar asisten: ${e.message ?: "terjadi kesalahan"}"))
        }
    }

    private fun extractAssistantEmails(raw: Any?): List<String> {
        if (raw !is List<*>) return emptyList()
        return raw.mapNotNull { item ->
            (item as? String)?.let { normalizeEmail(it) }?.takeIf { it.isNotBlank() && it != PRIMARY_ADMIN_EMAIL }
        }.distinct()
    }
}
