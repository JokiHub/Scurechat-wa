package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val bio: String = "",
    val avatarUri: String = "",
    val avatarColorIndex: Long = 4L,
    val coinBalance: Long = 0L,
    val plan: String = "Gratis",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val nameLower: String = "",
    val username: String = "",
    val phoneNormalized: String = "",
    val phoneMasked: String = "",
    val bio: String = "",
    val avatarColor: String = "#108B78",
    val online: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreContact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerUid: String = "",
    val name: String = "",
    val phone: String = "",
    val about: String = "",
    val avatarColor: String = "#25D366",
    val online: Boolean = true,
    val lastSeen: String = "Online",
    val publicKeyFingerprint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreConversation(
    @DocumentId val id: String = "",
    val participants: List<String> = emptyList(),
    val lastMessagePreview: String = "",
    val lastSenderId: String = "",
    val lastSenderName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreSharedMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val msgType: String = "text", // text | gift | file | voice
    val ciphertext: String = "",
    val mediaName: String = "",
    val mediaSize: String = "",
    val mediaMime: String = "",
    val mediaBase64: String = "",
    val giftCoins: Long = 0L,
    val status: String = "sent",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCallSignal(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val participants: List<String> = emptyList(),
    val video: Boolean = false,
    val status: String = "ringing", // ringing | accepted | declined | ended | missed
    val duration: String = "00:00",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val ciphertext: String = "",
    val status: String = "delivered",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreStatus(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contactId: String = "",
    val contactName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCall(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contactId: String = "",
    val contactName: String = "",
    val callType: String = "outgoing",
    val video: Boolean = false,
    val duration: String = "00:00",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SharedMessagePayload(
    val msgType: String = "text", // text | gift | file | voice
    val text: String = "",
    val mediaName: String = "",
    val mediaSize: String = "",
    val mediaMime: String = "",
    val mediaBase64: String = "",
    val giftCoins: Long = 0L
)

data class ChatMessageItem(
    val entity: MessageEntity,
    val msgType: String = "text",
    val mediaName: String = "",
    val mediaSize: String = "",
    val mediaMime: String = "",
    val mediaBase64: String = "",
    val giftCoins: Long = 0L,
    val deliveryStatus: String = entity.status
)

data class ActiveCallSession(
    val callId: String,
    val contact: ContactEntity,
    val isVideo: Boolean,
    val isIncoming: Boolean,
    val signalStatus: String, // ringing | accepted | declined | ended | missed | local_only
    val isRealRemote: Boolean
)
