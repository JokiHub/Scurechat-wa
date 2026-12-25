package com.example.data

import com.example.utils.CryptoUtils
import com.example.utils.OperationType
import com.example.utils.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreChatRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google sebelum mengakses Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(128).ifBlank { UUID.randomUUID().toString() }
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        phone: String = "",
        bio: String = "",
        updateIfExists: Boolean = false
    ): Result<FirestoreUserProfile?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val safePhone = phone.trim().take(40)
            val safeName = displayName.trim().ifBlank {
                email.substringBefore("@").ifBlank {
                    safePhone.ifBlank { "Pengguna CuitCuit" }
                }
            }.take(80)
            val safeUsername = safeName.lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .ifBlank { "pengguna" }
                .take(50)
            val safeEmail = email.trim().take(120)
            val safeBio = bio.trim().ifBlank { "Halo! Saya menggunakan CuitCuit." }.take(200)

            if (snapshot.exists()) {
                if (updateIfExists && displayName.isNotBlank()) {
                    val updates = mutableMapOf<String, Any>(
                        "name" to safeName,
                        "username" to safeUsername,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (bio.isNotBlank()) updates["bio"] = safeBio
                    if (safePhone.isNotBlank()) updates["phone"] = safePhone
                    if (safeEmail.isNotBlank()) updates["email"] = safeEmail
                    docRef.update(updates).await()
                }
                val existing = docRef.get().await().toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                Result.success(existing)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "username" to safeUsername,
                    "email" to safeEmail,
                    "phone" to safePhone,
                    "bio" to safeBio,
                    "avatarColorIndex" to 4L,
                    "coinBalance" to 0L,
                    "plan" to "Gratis",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                val created = docRef.get().await().toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeContacts(): Flow<List<ContactEntity>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/contacts"
        emitAll(
            db.collection("users").document(uid).collection("contacts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreContact::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { c ->
                        ContactEntity(
                            id = c.id,
                            name = c.name,
                            phone = c.phone,
                            about = c.about,
                            avatarColor = c.avatarColor,
                            isOnline = c.online,
                            lastSeen = c.lastSeen,
                            publicKeyFingerprint = c.publicKeyFingerprint
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessagesForChat(chatId: String): Flow<List<MessageEntity>> = flow {
        val uid = requireUserId()
        val safeChatId = sanitizeId(chatId)
        val path = "users/$uid/messages"
        emitAll(
            db.collection("users").document(uid).collection("messages")
                .whereEqualTo("chatId", safeChatId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                        .mapIndexed { idx, m ->
                            val decrypted = CryptoUtils.decryptMessage(m.ciphertext)
                            MessageEntity(
                                id = m.id.hashCode().toLong().let { if (it == 0L) idx.toLong() + 1L else it },
                                chatId = m.chatId,
                                senderId = m.senderId,
                                ciphertext = m.ciphertext,
                                plaintextPreview = decrypted,
                                timestamp = m.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                                status = m.status
                            )
                        }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeStatuses(): Flow<List<StatusEntity>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/statuses"
        emitAll(
            db.collection("users").document(uid).collection("statuses")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreStatus::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).mapIndexed { idx, s ->
                        StatusEntity(
                            id = s.id.hashCode().toLong().let { if (it == 0L) idx.toLong() + 1L else it },
                            contactId = s.contactId,
                            contactName = s.contactName,
                            text = s.text,
                            timestamp = s.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCalls(): Flow<List<CallEntity>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/calls"
        emitAll(
            db.collection("users").document(uid).collection("calls")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreCall::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).mapIndexed { idx, c ->
                        CallEntity(
                            id = c.id.hashCode().toLong().let { if (it == 0L) idx.toLong() + 1L else it },
                            contactId = c.contactId,
                            contactName = c.contactName,
                            callType = c.callType,
                            isVideo = c.video,
                            timestamp = c.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            duration = c.duration
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addContact(name: String, phone: String, about: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/contacts"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(80)
            require(safeName.isNotEmpty()) { "Nama kontak tidak boleh kosong." }
            val safePhone = phone.trim().take(40)
            val safeAbout = about.trim().ifEmpty { "Available 🔒 End-to-End Encrypted" }.take(200)
            val contactId = sanitizeId("contact_${System.currentTimeMillis()}")
            val docRef = db.collection("users").document(uid).collection("contacts").document(contactId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to safeName,
                "phone" to safePhone,
                "about" to safeAbout,
                "avatarColor" to "#25D366",
                "online" to true,
                "lastSeen" to "Online",
                "publicKeyFingerprint" to CryptoUtils.generateFingerprint(contactId).take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(chatId: String, text: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.isNotEmpty()) { "Pesan tidak boleh kosong." }
            val ciphertext = CryptoUtils.encryptMessage(cleanText)
            require(ciphertext.length <= 10000) { "Pesan terlalu panjang untuk dienkripsi." }
            val safeChatId = sanitizeId(chatId)
            val messageId = sanitizeId("msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}")
            val docRef = db.collection("users").document(uid).collection("messages").document(messageId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "chatId" to safeChatId,
                "senderId" to "me",
                "ciphertext" to ciphertext,
                "status" to "delivered",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun postStatus(contactName: String, text: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/statuses"
        return try {
            val uid = requireUserId()
            val safeText = text.trim().take(500)
            require(safeText.isNotEmpty()) { "Status tidak boleh kosong." }
            val safeName = contactName.trim().ifBlank { "Saya" }.take(80)
            val statusId = sanitizeId("status_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}")
            val docRef = db.collection("users").document(uid).collection("statuses").document(statusId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "contactId" to "me",
                "contactName" to safeName,
                "text" to safeText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logCall(contactId: String, contactName: String, isVideo: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/calls"
        return try {
            val uid = requireUserId()
            val safeContactId = sanitizeId(contactId)
            val safeName = contactName.trim().ifBlank { "Kontak" }.take(80)
            val callId = sanitizeId("call_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}")
            val docRef = db.collection("users").document(uid).collection("calls").document(callId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "contactId" to safeContactId,
                "contactName" to safeName,
                "callType" to "outgoing",
                "video" to isVideo,
                "duration" to "01:30",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearChat(chatId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val safeChatId = sanitizeId(chatId)
            val colRef = db.collection("users").document(uid).collection("messages")
            path = colRef.path
            val snapshot = colRef.whereEqualTo("chatId", safeChatId).get().await()
            if (!snapshot.isEmpty) {
                val batch = db.batch()
                snapshot.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
