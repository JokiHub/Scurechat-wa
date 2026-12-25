package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: String,
    val senderId: String, // "me" or contactId
    val ciphertext: String, // End-to-end encrypted payload stored locally
    val plaintextPreview: String, // Decrypted text for display
    val timestamp: Long,
    val status: String // "sent", "delivered", "read"
)
