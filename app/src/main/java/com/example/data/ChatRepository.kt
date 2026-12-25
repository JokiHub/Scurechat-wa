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
        // Mode akun riil: tidak menyuntikkan kontak, pesan, status, atau panggilan dummy.
        // Seluruh data berasal dari akun pengguna yang terdaftar atau kontak yang ditambahkan secara manual / tersinkron dari backend.
        return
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
