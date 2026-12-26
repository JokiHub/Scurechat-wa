package com.example.data

import com.example.utils.AdCampaign
import com.example.utils.CoinTransaction
import com.example.utils.CommissionRecord
import com.example.utils.CryptoUtils
import com.example.utils.OperationType
import com.example.utils.SavedBankAccount
import com.example.utils.SearchUtils
import com.example.utils.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class SendMessageResult(
    val deliveredRemotely: Boolean,
    val peerUid: String,
    val note: String? = null
)

class FirestoreChatRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth
    private val peerUidCache = mutableMapOf<String, String>() // contactId -> peerUid

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk sebelum mengakses Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(128).ifBlank { UUID.randomUUID().toString() }
    }

    fun conversationIdFor(uidA: String, uidB: String): String {
        val sorted = listOf(uidA, uidB).sorted()
        return sanitizeId("${sorted[0]}_${sorted[1]}")
    }

    private fun maskPhone(rawPhone: String): String {
        val digits = SearchUtils.normalizePhoneDigits(rawPhone)
        if (digits.length < 7) return if (rawPhone.isNotBlank()) rawPhone.take(4) + "***" else ""
        return "+${digits.take(5)}****${digits.takeLast(3)}"
    }

    fun getCachedPeerUid(contactId: String): String? = peerUidCache[contactId]?.takeIf { it.isNotBlank() }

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
            val safeUsername = SearchUtils.toUsernameSlug(safeName).take(50)
            val safeEmail = email.trim().take(120)
            val safeBio = bio.trim().ifBlank { "Halo! Saya menggunakan CuitCuit." }.take(200)

            val savedProfile = if (snapshot.exists()) {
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
                docRef.get().await().toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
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
                docRef.get().await().toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

            // Sinkronkan entri direktori publik agar akun dapat dicari oleh pengguna lain
            val effectiveName = savedProfile?.name?.ifBlank { safeName } ?: safeName
            val effectiveUsername = savedProfile?.username?.ifBlank { safeUsername } ?: safeUsername
            val effectivePhone = savedProfile?.phone?.ifBlank { safePhone } ?: safePhone
            val effectiveBio = savedProfile?.bio?.ifBlank { safeBio } ?: safeBio
            val dirRef = db.collection("directory").document(uid)
            val dirPayload = mapOf(
                "userId" to uid,
                "name" to effectiveName.take(80),
                "nameLower" to effectiveName.lowercase().take(80),
                "username" to effectiveUsername.lowercase().take(50),
                "phoneNormalized" to SearchUtils.normalizePhoneDigits(effectivePhone).take(20),
                "phoneMasked" to maskPhone(effectivePhone).take(30),
                "bio" to effectiveBio.take(200),
                "avatarColor" to "#108B78",
                "online" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            dirRef.set(dirPayload, SetOptions.merge()).await()

            Result.success(savedProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadUserProfile(): Result<FirestoreUserProfile?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val profile = snapshot.toObject(
                FirestoreUserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateFullUserProfile(
        name: String,
        username: String,
        email: String,
        phone: String,
        bio: String,
        avatarUri: String,
        avatarColorIndex: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val safeName = name.trim().ifBlank { "Pengguna CuitCuit" }.take(80)
            val safeUsername = username.trim().ifBlank { SearchUtils.toUsernameSlug(safeName) }.take(50)
            val safeEmail = email.trim().take(120)
            val safePhone = phone.trim().take(40)
            val safeBio = bio.trim().ifBlank { "Halo! Saya menggunakan CuitCuit." }.take(200)

            val updates = mapOf(
                "name" to safeName,
                "username" to safeUsername,
                "email" to safeEmail,
                "phone" to safePhone,
                "bio" to safeBio,
                "avatarUri" to avatarUri,
                "avatarColorIndex" to avatarColorIndex.toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(updates, SetOptions.merge()).await()

            val dirRef = db.collection("directory").document(uid)
            val dirPayload = mapOf(
                "userId" to uid,
                "name" to safeName.take(80),
                "nameLower" to safeName.lowercase().take(80),
                "username" to safeUsername.lowercase().take(50),
                "phoneNormalized" to SearchUtils.normalizePhoneDigits(safePhone).take(20),
                "phoneMasked" to maskPhone(safePhone).take(30),
                "bio" to safeBio.take(200),
                "avatarColor" to "#108B78",
                "online" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            dirRef.set(dirPayload, SetOptions.merge()).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun searchDirectoryAccounts(query: String): Result<List<FirestoreDirectoryEntry>> {
        val path = "directory"
        return try {
            val myUid = requireUserId()
            val trimmed = query.trim()
            val snapshot = db.collection("directory").limit(80).get().await()
            val all = snapshot.toObjects(
                FirestoreDirectoryEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { it.userId.isNotBlank() && it.userId != myUid }

            val matched = if (trimmed.isBlank()) {
                all.sortedBy { it.nameLower }
            } else {
                val normQueryDigits = SearchUtils.normalizePhoneDigits(trimmed)
                val cleanUser = trimmed.removePrefix("@").lowercase()
                all.filter { entry ->
                    entry.name.contains(trimmed, ignoreCase = true) ||
                        entry.nameLower.contains(trimmed.lowercase()) ||
                        SearchUtils.matchesUsername(entry.username, cleanUser) ||
                        entry.bio.contains(trimmed, ignoreCase = true) ||
                        (normQueryDigits.length >= 4 && entry.phoneNormalized.contains(normQueryDigits))
                }.sortedBy { it.nameLower }
            }
            Result.success(matched)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun getDirectorySnapshot(): Result<List<FirestoreDirectoryEntry>> {
        return searchDirectoryAccounts("")
    }

    suspend fun findPeerUidByPhone(rawPhone: String): String? {
        val norm = SearchUtils.normalizePhoneDigits(rawPhone)
        if (norm.length < 6) return null
        return runCatching {
            val myUid = requireUserId()
            val snap = db.collection("directory")
                .whereEqualTo("phoneNormalized", norm)
                .limit(5)
                .get()
                .await()
            snap.toObjects(FirestoreDirectoryEntry::class.java)
                .firstOrNull { it.userId.isNotBlank() && it.userId != myUid }
                ?.userId
        }.getOrNull()
    }

    suspend fun linkDirectoryAccountAsContact(entry: FirestoreDirectoryEntry): Result<ContactEntity> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/contacts"
        return try {
            val uid = requireUserId()
            val peerUid = entry.userId
            val contactId = sanitizeId(peerUid)
            val docRef = db.collection("users").document(uid).collection("contacts").document(contactId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "peerUid" to peerUid,
                "name" to entry.name.take(80),
                "phone" to entry.phoneMasked.ifBlank { entry.phoneNormalized }.take(40),
                "about" to entry.bio.ifBlank { "@${entry.username}" }.take(200),
                "avatarColor" to entry.avatarColor.ifBlank { "#108B78" }.take(20),
                "online" to entry.online,
                "lastSeen" to if (entry.online) "Online" else "Baru saja",
                "publicKeyFingerprint" to CryptoUtils.generateFingerprint(peerUid).take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "peerUid" to peerUid,
                        "name" to entry.name.take(80),
                        "about" to entry.bio.ifBlank { "@${entry.username}" }.take(200),
                        "online" to entry.online,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(payload).await()
            }
            peerUidCache[contactId] = peerUid
            Result.success(
                ContactEntity(
                    id = contactId,
                    name = entry.name,
                    phone = entry.phoneMasked.ifBlank { entry.phoneNormalized },
                    about = entry.bio.ifBlank { "@${entry.username}" },
                    avatarColor = entry.avatarColor.ifBlank { "#108B78" },
                    isOnline = entry.online,
                    lastSeen = if (entry.online) "Online" else "Baru saja",
                    publicKeyFingerprint = CryptoUtils.generateFingerprint(peerUid).take(100)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeContacts(): Flow<List<ContactEntity>> = flow {
        val uid = requireUserId()
        val contactsPath = "users/$uid/contacts"

        val savedContactsFlow = db.collection("users").document(uid).collection("contacts")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreContact::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { c ->
                    if (c.peerUid.isNotBlank()) {
                        peerUidCache[c.id] = c.peerUid
                    }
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
                    handleFirestoreError(exceptionToLog, OperationType.LIST, contactsPath)
                }
                throw error
            }

        // Sertakan percakapan masuk agar pesan dari akun baru langsung muncul di tab Chat penerima
        val conversationsFlow = db.collection("conversations")
            .whereArrayContains("participants", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreConversation::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

        emitAll(
            combine(savedContactsFlow, conversationsFlow) { saved, conversations ->
                val byId = saved.associateBy { it.id }.toMutableMap()
                val knownPeerUids = peerUidCache.values.toMutableSet()

                conversations.forEach { conv ->
                    val otherUid = conv.participants.firstOrNull { it != uid } ?: return@forEach
                    val existingKey = byId.keys.firstOrNull { peerUidCache[it] == otherUid }
                    if (existingKey != null) {
                        val existing = byId[existingKey]!!
                        if (conv.lastMessagePreview.isNotBlank()) {
                            byId[existingKey] = existing.copy(about = conv.lastMessagePreview)
                        }
                    } else if (!knownPeerUids.contains(otherUid)) {
                        peerUidCache[otherUid] = otherUid
                        knownPeerUids.add(otherUid)
                        val senderDisplay = if (conv.lastSenderId != uid && conv.lastSenderName.isNotBlank()) {
                            conv.lastSenderName
                        } else {
                            "Akun CuitCuit"
                        }
                        byId[otherUid] = ContactEntity(
                            id = otherUid,
                            name = senderDisplay,
                            phone = "",
                            about = conv.lastMessagePreview.ifBlank { "Obrolan terhubung" },
                            avatarColor = "#108B78",
                            isOnline = true,
                            lastSeen = "Online",
                            publicKeyFingerprint = CryptoUtils.generateFingerprint(otherUid).take(100)
                        )
                    }
                }
                byId.values.toList()
            }
        )
    }

    suspend fun resolvePeerUidForContact(contact: ContactEntity): String? {
        peerUidCache[contact.id]?.takeIf { it.isNotBlank() }?.let { return it }
        // Cek apakah ID kontak sendiri ada di direktori publik
        val myUid = requireUserId()
        if (contact.id.isNotBlank() && contact.id != myUid && !contact.id.startsWith("contact_")) {
            val dirDoc = runCatching {
                db.collection("directory").document(contact.id).get().await()
            }.getOrNull()
            if (dirDoc != null && dirDoc.exists()) {
                peerUidCache[contact.id] = contact.id
                return contact.id
            }
        }
        // Cek berdasarkan nomor HP
        val found = findPeerUidByPhone(contact.phone)
        if (found != null) {
            peerUidCache[contact.id] = found
            // Simpan tautan peerUid pada kontak milik pengguna
            runCatching {
                db.collection("users").document(myUid).collection("contacts").document(contact.id)
                    .update(mapOf("peerUid" to found, "updatedAt" to FieldValue.serverTimestamp()))
                    .await()
            }
        }
        return found
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeMessagesForChat(contact: ContactEntity): Flow<List<ChatMessageItem>> = flow {
        val uid = requireUserId()
        val resolvedPeer = resolvePeerUidForContact(contact)

        if (resolvedPeer != null) {
            val convId = conversationIdFor(uid, resolvedPeer)
            val path = "conversations/$convId/messages"
            val convExistsFlow = db.collection("conversations")
                .whereArrayContains("participants", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.any { it.id == convId && !it.metadata.hasPendingWrites() }
                }
                .distinctUntilChanged()

            emitAll(
                convExistsFlow.flatMapLatest { exists ->
                    if (!exists) {
                        flowOf(emptyList())
                    } else {
                        db.collection("conversations").document(convId).collection("messages")
                            .snapshots()
                            .map { snapshot ->
                                snapshot.toObjects(
                                    FirestoreSharedMessage::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                ).sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                                    .mapIndexed { idx, m ->
                                        val decrypted = CryptoUtils.decryptMessage(m.ciphertext)
                                        val senderKey = if (m.senderId == uid) "me" else m.senderId
                                        val entity = MessageEntity(
                                            id = m.id.hashCode().toLong().let { if (it == 0L) idx.toLong() + 1L else it },
                                            chatId = contact.id,
                                            senderId = senderKey,
                                            ciphertext = m.ciphertext,
                                            plaintextPreview = decrypted,
                                            timestamp = m.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                                            status = m.status
                                        )
                                        ChatMessageItem(
                                            entity = entity,
                                            msgType = m.msgType,
                                            mediaName = m.mediaName,
                                            mediaSize = m.mediaSize,
                                            mediaMime = m.mediaMime,
                                            mediaBase64 = m.mediaBase64,
                                            giftCoins = m.giftCoins,
                                            deliveryStatus = m.status
                                        )
                                    }
                            }
                    }
                }.catch { error ->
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
        } else {
            val safeChatId = sanitizeId(contact.id)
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
                                val entity = MessageEntity(
                                    id = m.id.hashCode().toLong().let { if (it == 0L) idx.toLong() + 1L else it },
                                    chatId = m.chatId,
                                    senderId = m.senderId,
                                    ciphertext = m.ciphertext,
                                    plaintextPreview = decrypted,
                                    timestamp = m.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                                    status = m.status
                                )
                                ChatMessageItem(entity = entity, deliveryStatus = "local_only")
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

    fun observeIncomingCallSignals(): Flow<List<FirestoreCallSignal>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("callSignals")
                .whereArrayContains("participants", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreCallSignal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.calleeId == uid && it.status == "ringing" }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    fun observeCallSignal(callId: String): Flow<FirestoreCallSignal?> = flow {
        val safeCallId = sanitizeId(callId)
        emitAll(
            db.collection("callSignals").document(safeCallId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            FirestoreCallSignal::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(null)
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
            val matchedPeerUid = findPeerUidByPhone(safePhone).orEmpty()
            val contactId = if (matchedPeerUid.isNotBlank()) sanitizeId(matchedPeerUid) else sanitizeId("contact_${System.currentTimeMillis()}")
            val docRef = db.collection("users").document(uid).collection("contacts").document(contactId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "peerUid" to matchedPeerUid,
                "name" to safeName,
                "phone" to safePhone,
                "about" to safeAbout,
                "avatarColor" to "#25D366",
                "online" to true,
                "lastSeen" to if (matchedPeerUid.isNotBlank()) "Terhubung ke CuitCuit" else "Belum terdaftar",
                "publicKeyFingerprint" to CryptoUtils.generateFingerprint(contactId).take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            if (matchedPeerUid.isNotBlank()) {
                peerUidCache[contactId] = matchedPeerUid
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendRichMessage(
        contact: ContactEntity,
        payload: SharedMessagePayload,
        senderDisplayName: String
    ): Result<SendMessageResult> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = payload.text.trim()
            require(cleanText.isNotEmpty()) { "Pesan tidak boleh kosong." }
            val ciphertext = CryptoUtils.encryptMessage(cleanText)
            require(ciphertext.length <= 10000) { "Pesan terlalu panjang untuk dienkripsi." }

            val peerUid = resolvePeerUidForContact(contact)
            val safeSenderName = senderDisplayName.trim().ifBlank { "Pengguna CuitCuit" }.take(80)

            if (payload.msgType == "gift" && payload.giftCoins > 0L) {
                val senderDocRef = db.collection("users").document(uid)
                val senderSnap = senderDocRef.get().await()
                val currentCoinBalance = senderSnap.getLong("coinBalance") ?: 0L
                if (currentCoinBalance < payload.giftCoins) {
                    return Result.failure(Exception("Saldo koin tidak mencukupi untuk mengirim gift (${payload.giftCoins} Koin). Saldo Anda: $currentCoinBalance Koin."))
                }
                val newSenderCoins = currentCoinBalance - payload.giftCoins
                senderDocRef.update("coinBalance", newSenderCoins).await()

                if (peerUid != null) {
                    val recipientDocRef = db.collection("users").document(peerUid)
                    val recipientSnap = recipientDocRef.get().await()
                    val recipientCoins = recipientSnap.getLong("coinBalance") ?: 0L
                    val newRecipientCoins = recipientCoins + payload.giftCoins
                    recipientDocRef.update("coinBalance", newRecipientCoins).await()
                }
            }

            if (peerUid != null) {
                val convId = conversationIdFor(uid, peerUid)
                val convRef = db.collection("conversations").document(convId)
                val preview = when (payload.msgType) {
                    "gift" -> "🎁 ${payload.mediaName} (${payload.giftCoins} Koin)"
                    "file" -> "📎 ${payload.mediaName.ifBlank { "File" }}"
                    "voice" -> "🎤 Pesan Suara ${payload.mediaSize}"
                    else -> cleanText
                }.take(300)

                val participants = listOf(uid, peerUid).sorted()
                val convData = mapOf(
                    "participants" to participants,
                    "lastMessagePreview" to preview,
                    "lastSenderId" to uid,
                    "lastSenderName" to safeSenderName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docPath = convRef.path
                // Buat / perbarui dokumen percakapan TERLEBIH DAHULU agar rule get() mengenali peserta
                convRef.set(convData, SetOptions.merge()).await()

                val msgId = sanitizeId("msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}")
                val msgRef = convRef.collection("messages").document(msgId)
                docPath = msgRef.path
                val msgData = mapOf(
                    "conversationId" to convId,
                    "senderId" to uid,
                    "senderName" to safeSenderName,
                    "recipientId" to peerUid,
                    "msgType" to payload.msgType.take(20),
                    "ciphertext" to ciphertext,
                    "mediaName" to payload.mediaName.take(160),
                    "mediaSize" to payload.mediaSize.take(40),
                    "mediaMime" to payload.mediaMime.take(100),
                    "mediaBase64" to payload.mediaBase64.take(450000),
                    "giftCoins" to payload.giftCoins.coerceAtLeast(0L),
                    "status" to "delivered",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                msgRef.set(msgData).await()
                Result.success(SendMessageResult(deliveredRemotely = true, peerUid = peerUid))
            } else {
                // Nomor tujuan belum terdaftar di direktori CuitCuit
                val safeChatId = sanitizeId(contact.id)
                val messageId = sanitizeId("msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}")
                val docRef = db.collection("users").document(uid).collection("messages").document(messageId)
                docPath = docRef.path
                val localData = mapOf(
                    "userId" to uid,
                    "chatId" to safeChatId,
                    "senderId" to "me",
                    "ciphertext" to ciphertext,
                    "status" to "sent",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(localData).await()
                Result.success(
                    SendMessageResult(
                        deliveredRemotely = false,
                        peerUid = "",
                        note = "Akun tujuan belum ditemukan di CuitCuit. Pesan disimpan di akun Anda — cari akun tujuan via tombol Cari."
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun startCallSignal(
        contact: ContactEntity,
        isVideo: Boolean,
        callerName: String
    ): Result<ActiveCallSession> {
        var docPath = "callSignals"
        return try {
            val uid = requireUserId()
            val peerUid = resolvePeerUidForContact(contact)
            val safeCallerName = callerName.trim().ifBlank { "Pengguna CuitCuit" }.take(80)
            val callId = sanitizeId("call_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}")

            // Catat log panggilan pada akun pengirim
            val callRef = db.collection("users").document(uid).collection("calls").document(callId)
            callRef.set(
                mapOf(
                    "userId" to uid,
                    "contactId" to sanitizeId(contact.id),
                    "contactName" to contact.name.take(80),
                    "callType" to "outgoing",
                    "video" to isVideo,
                    "duration" to "00:00",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (peerUid != null) {
                val sigRef = db.collection("callSignals").document(callId)
                docPath = sigRef.path
                sigRef.set(
                    mapOf(
                        "callerId" to uid,
                        "callerName" to safeCallerName,
                        "calleeId" to peerUid,
                        "calleeName" to contact.name.take(80),
                        "participants" to listOf(uid, peerUid).sorted(),
                        "video" to isVideo,
                        "status" to "ringing",
                        "duration" to "00:00",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(
                    ActiveCallSession(
                        callId = callId,
                        contact = contact,
                        isVideo = isVideo,
                        isIncoming = false,
                        signalStatus = "ringing",
                        isRealRemote = true
                    )
                )
            } else {
                Result.success(
                    ActiveCallSession(
                        callId = callId,
                        contact = contact,
                        isVideo = isVideo,
                        isIncoming = false,
                        signalStatus = "local_only",
                        isRealRemote = false
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCallSignalStatus(callId: String, status: String, duration: String = "00:00"): Result<Unit> {
        val safeCallId = sanitizeId(callId)
        val docRef = db.collection("callSignals").document(safeCallId)
        return try {
            docRef.update(
                mapOf(
                    "status" to status,
                    "duration" to duration.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val uid = auth.currentUser?.uid
            if (uid != null && duration != "00:00") {
                runCatching {
                    db.collection("users").document(uid).collection("calls").document(safeCallId)
                        .update(mapOf("duration" to duration.take(20)))
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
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

    suspend fun clearChat(contact: ContactEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val peerUid = resolvePeerUidForContact(contact)
            if (peerUid != null) {
                val convId = conversationIdFor(uid, peerUid)
                val convSnap = db.collection("conversations")
                    .whereArrayContains("participants", uid)
                    .get()
                    .await()
                if (convSnap.documents.any { it.id == convId }) {
                    val colRef = db.collection("conversations").document(convId).collection("messages")
                    path = colRef.path
                    val snapshot = colRef.get().await()
                    if (!snapshot.isEmpty) {
                        val batch = db.batch()
                        snapshot.documents.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
            } else {
                val safeChatId = sanitizeId(contact.id)
                val colRef = db.collection("users").document(uid).collection("messages")
                path = colRef.path
                val snapshot = colRef.whereEqualTo("chatId", safeChatId).get().await()
                if (!snapshot.isEmpty) {
                    val batch = db.batch()
                    snapshot.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWalletDataToDb(
        coinBalance: Int,
        rupiahBalance: Long,
        commissionBalance: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mapOf(
                "coinBalance" to coinBalance.toLong(),
                "rupiahBalance" to rupiahBalance,
                "commissionBalance" to commissionBalance,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(updates, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadWalletDataFromDb(): Result<Map<String, Any>> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val data = snapshot.data.orEmpty()
            Result.success(data)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTransactionsToDb(transactions: List<CoinTransaction>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wallet_transactions"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("wallet_transactions")
            path = colRef.path
            val batch = db.batch()
            transactions.forEach { tx ->
                val ref = if (tx.id.isNotBlank()) colRef.document(tx.id) else colRef.document()
                val payload = mapOf(
                    "title" to tx.title,
                    "amount" to tx.amount.toLong(),
                    "dateLabel" to tx.dateLabel,
                    "bank" to tx.bank,
                    "category" to tx.category,
                    "currency" to tx.currency,
                    "status" to tx.status,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, payload, SetOptions.merge())
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun loadTransactionsFromDb(): Result<List<CoinTransaction>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wallet_transactions"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("wallet_transactions")
            path = colRef.path
            val snapshot = colRef.get().await()
            val list = snapshot.documents.map { doc ->
                CoinTransaction(
                    id = doc.id,
                    title = doc.getString("title").orEmpty(),
                    amount = doc.getLong("amount")?.toInt() ?: 0,
                    dateLabel = doc.getString("dateLabel").orEmpty(),
                    bank = doc.getString("bank").orEmpty(),
                    category = doc.getString("category").orEmpty(),
                    currency = doc.getString("currency").orEmpty(),
                    status = doc.getString("status").orEmpty()
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveCommissionsToDb(commissions: List<CommissionRecord>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wallet_commissions"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("wallet_commissions")
            path = colRef.path
            val batch = db.batch()
            commissions.forEach { c ->
                val ref = if (c.id.isNotBlank()) colRef.document(c.id) else colRef.document()
                val payload = mapOf(
                    "source" to c.source,
                    "amountRupiah" to c.amountRupiah,
                    "dateLabel" to c.dateLabel,
                    "claimed" to c.claimed,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, payload, SetOptions.merge())
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun loadCommissionsFromDb(): Result<List<CommissionRecord>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wallet_commissions"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("wallet_commissions")
            path = colRef.path
            val snapshot = colRef.get().await()
            val list = snapshot.documents.map { doc ->
                CommissionRecord(
                    id = doc.id,
                    source = doc.getString("source").orEmpty(),
                    amountRupiah = doc.getLong("amountRupiah") ?: 0L,
                    dateLabel = doc.getString("dateLabel").orEmpty(),
                    claimed = doc.getBoolean("claimed") ?: false
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveSavedAccountsToDb(accounts: List<SavedBankAccount>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wallet_accounts"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("wallet_accounts")
            path = colRef.path
            val batch = db.batch()
            accounts.forEach { a ->
                val ref = if (a.id.isNotBlank()) colRef.document(a.id) else colRef.document()
                val payload = mapOf(
                    "bankName" to a.bankName,
                    "accountNumber" to a.accountNumber,
                    "holderName" to a.holderName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, payload, SetOptions.merge())
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun loadSavedAccountsFromDb(): Result<List<SavedBankAccount>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wallet_accounts"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("wallet_accounts")
            path = colRef.path
            val snapshot = colRef.get().await()
            val list = snapshot.documents.map { doc ->
                SavedBankAccount(
                    id = doc.id,
                    bankName = doc.getString("bankName").orEmpty(),
                    accountNumber = doc.getString("accountNumber").orEmpty(),
                    holderName = doc.getString("holderName").orEmpty()
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdsToDb(ads: List<AdCampaign>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ads_campaigns"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("ads_campaigns")
            path = colRef.path
            val batch = db.batch()
            ads.forEach { ad ->
                val ref = if (ad.id.isNotBlank()) colRef.document(ad.id) else colRef.document()
                val payload = mapOf(
                    "title" to ad.title,
                    "type" to ad.type,
                    "target" to ad.target,
                    "isActive" to ad.isActive,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, payload, SetOptions.merge())
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun loadAdsFromDb(): Result<List<AdCampaign>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ads_campaigns"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("ads_campaigns")
            path = colRef.path
            val snapshot = colRef.get().await()
            val list = snapshot.documents.map { doc ->
                AdCampaign(
                    id = doc.id,
                    title = doc.getString("title").orEmpty(),
                    type = doc.getString("type").orEmpty(),
                    target = doc.getString("target").orEmpty(),
                    isActive = doc.getBoolean("isActive") ?: true
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
