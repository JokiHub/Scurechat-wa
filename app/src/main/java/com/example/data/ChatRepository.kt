package com.example.data

import com.example.utils.CryptoUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ChatRepository(private val chatDao: ChatDao) {
    val allContacts: Flow<List<ContactEntity>> = chatDao.getAllContacts()
    val allStatuses: Flow<List<StatusEntity>> = chatDao.getAllStatuses()
    val allCalls: Flow<List<CallEntity>> = chatDao.getAllCalls()

    fun getMessagesForChat(chatId: String): Flow<List<MessageEntity>> {
        return chatDao.getMessagesForChat(chatId)
    }

    suspend fun initializeDefaultDataIfEmpty() {
        val existing = chatDao.getAllContacts().first()
        if (existing.isEmpty()) {
            val contacts = listOf(
                ContactEntity(
                    id = "contact_1",
                    name = "Budi Santoso",
                    phone = "+62 812-3456-7890",
                    about = "Available 🔒 End-to-End Encrypted",
                    avatarColor = "#25D366",
                    isOnline = true,
                    lastSeen = "Online",
                    publicKeyFingerprint = CryptoUtils.generateFingerprint("contact_1")
                ),
                ContactEntity(
                    id = "contact_2",
                    name = "Siti Rahma",
                    phone = "+62 821-9876-5432",
                    about = "Busy coding Android apps 🚀",
                    avatarColor = "#128C7E",
                    isOnline = false,
                    lastSeen = "Last seen today at 14:20",
                    publicKeyFingerprint = CryptoUtils.generateFingerprint("contact_2")
                ),
                ContactEntity(
                    id = "contact_3",
                    name = "Ahmad Fauzi",
                    phone = "+62 856-1122-3344",
                    about = "Exploring local DB & security 🛡️",
                    avatarColor = "#075E54",
                    isOnline = true,
                    lastSeen = "Online",
                    publicKeyFingerprint = CryptoUtils.generateFingerprint("contact_3")
                ),
                ContactEntity(
                    id = "contact_4",
                    name = "SecureBot AI",
                    phone = "+62 800-SECURE-BOT",
                    about = "Your local assistant with cryptographic E2EE",
                    avatarColor = "#34B7F1",
                    isOnline = true,
                    lastSeen = "Always active",
                    publicKeyFingerprint = CryptoUtils.generateFingerprint("contact_4")
                )
            )

            for (c in contacts) {
                chatDao.insertContact(c)
            }

            // Initial messages
            val now = System.currentTimeMillis()
            val initialMsgs = listOf(
                Triple("contact_1", "contact_1", "Halo! Apakah pesan ini sudah terenkripsi end-to-end di perangkat kita?"),
                Triple("contact_1", "me", "Ya, betul! Semua data tersimpan di database lokal Room dan dienkripsi AES-256."),
                Triple("contact_2", "contact_2", "Hebat sekali, tidak ada data yang dikirim ke server luar."),
                Triple("contact_3", "contact_3", "Kirim file atau gambar juga aman secara lokal."),
                Triple("contact_4", "contact_4", "Selamat datang di SecureChat! Semua komunikasi aman dan privat.")
            )

            for ((chatId, senderId, text) in initialMsgs) {
                val enc = CryptoUtils.encryptMessage(text)
                chatDao.insertMessage(
                    MessageEntity(
                        chatId = chatId,
                        senderId = senderId,
                        ciphertext = enc,
                        plaintextPreview = text,
                        timestamp = now - 3600000,
                        status = "read"
                    )
                )
            }

            // Initial statuses
            chatDao.insertStatus(
                StatusEntity(
                    contactId = "contact_1",
                    contactName = "Budi Santoso",
                    text = "Menikmati kopi pagi ☕",
                    timestamp = now - 1800000
                )
            )
            chatDao.insertStatus(
                StatusEntity(
                    contactId = "contact_2",
                    contactName = "Siti Rahma",
                    text = "Building awesome Jetpack Compose apps ✨",
                    timestamp = now - 7200000
                )
            )

            // Initial calls
            chatDao.insertCall(
                CallEntity(
                    contactId = "contact_1",
                    contactName = "Budi Santoso",
                    callType = "outgoing",
                    isVideo = true,
                    timestamp = now - 86400000,
                    duration = "04:12"
                )
            )
            chatDao.insertCall(
                CallEntity(
                    contactId = "contact_2",
                    contactName = "Siti Rahma",
                    callType = "missed",
                    isVideo = false,
                    timestamp = now - 172800000,
                    duration = "00:00"
                )
            )
        }
    }

    suspend fun sendMessage(chatId: String, text: String) {
        val ciphertext = CryptoUtils.encryptMessage(text)
        val message = MessageEntity(
            chatId = chatId,
            senderId = "me",
            ciphertext = ciphertext,
            plaintextPreview = text,
            timestamp = System.currentTimeMillis(),
            status = "delivered"
        )
        chatDao.insertMessage(message)
    }

    suspend fun addContact(name: String, phone: String, about: String) {
        val id = "contact_" + System.currentTimeMillis()
        val contact = ContactEntity(
            id = id,
            name = name,
            phone = phone,
            about = about.ifEmpty { "Available 🔒 End-to-End Encrypted" },
            avatarColor = "#25D366",
            isOnline = true,
            lastSeen = "Online",
            publicKeyFingerprint = CryptoUtils.generateFingerprint(id)
        )
        chatDao.insertContact(contact)
    }

    suspend fun postStatus(contactName: String, text: String) {
        val status = StatusEntity(
            contactId = "me",
            contactName = contactName,
            text = text,
            timestamp = System.currentTimeMillis()
        )
        chatDao.insertStatus(status)
    }

    suspend fun logCall(contactId: String, contactName: String, isVideo: Boolean) {
        val call = CallEntity(
            contactId = contactId,
            contactName = contactName,
            callType = "outgoing",
            isVideo = isVideo,
            timestamp = System.currentTimeMillis(),
            duration = "01:30"
        )
        chatDao.insertCall(call)
    }

    suspend fun clearChat(chatId: String) {
        chatDao.clearChatMessages(chatId)
    }
}
