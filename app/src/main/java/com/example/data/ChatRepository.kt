package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.utils.CryptoUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ChatRepository(private val chatDao: ChatDao) {
    val allContacts: Flow<List<ContactEntity>> = chatDao.getAllContacts()
    val allMessages: Flow<List<MessageEntity>> = chatDao.getAllMessages()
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

    private fun isNetworkAvailable(context: Context?): Boolean {
        if (context == null) return false
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun sendMessage(chatId: String, text: String, context: Context? = null) {
        val ciphertext = CryptoUtils.encryptMessage(text)
        // Offline / belum masuk = "sent" (centang 1 gelap)
        // Online / masuk belum dibuka = "delivered" (centang 2 gelap)
        // Masuk & sudah dibuka = "read" (centang 2 menyala)
        val initialStatus = if (isNetworkAvailable(context)) "delivered" else "sent"
        val message = MessageEntity(
            chatId = chatId,
            senderId = "me",
            ciphertext = ciphertext,
            plaintextPreview = text,
            timestamp = System.currentTimeMillis(),
            status = initialStatus
        )
        chatDao.insertMessage(message)
    }

    suspend fun markIncomingMessagesAsRead(chatId: String) {
        chatDao.markIncomingMessagesAsRead(chatId)
    }

    suspend fun updateMessageStatus(messageId: Long, status: String) {
        chatDao.updateMessageStatus(messageId, status)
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
