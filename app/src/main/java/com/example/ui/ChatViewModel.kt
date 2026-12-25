package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CallEntity
import com.example.data.ChatRepository
import com.example.data.ContactEntity
import com.example.data.MessageEntity
import com.example.data.StatusEntity
import com.example.utils.SoundAndNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ChatRepository
    private val readPrefs = application.getSharedPreferences("cuitcuit_read_state", Context.MODE_PRIVATE)
    private val _openedChatIds = MutableStateFlow(
        readPrefs.getStringSet("opened_chat_ids", emptySet())?.toSet() ?: emptySet()
    )

    init {
        val db = AppDatabase.getDatabase(application)
        repository = ChatRepository(db.chatDao())
        viewModelScope.launch {
            repository.initializeDefaultDataIfEmpty()
        }
    }

    val contacts: StateFlow<List<ContactEntity>> = repository.allContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadCounts: StateFlow<Map<String, Int>> = combine(
        repository.allContacts,
        repository.allMessages,
        _openedChatIds
    ) { allContacts, allMessages, openedIds ->
        val incomingUnreadByChat = allMessages
            .filter { it.senderId != "me" && it.status != "read" }
            .groupingBy { it.chatId }
            .eachCount()

        buildMap {
            allContacts.forEach { contact ->
                val incomingUnread = incomingUnreadByChat[contact.id] ?: 0
                val count = when {
                    incomingUnread > 0 -> incomingUnread
                    contact.id !in openedIds -> 1
                    else -> 0
                }
                if (count > 0) {
                    put(contact.id, count)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val statuses: StateFlow<List<StatusEntity>> = repository.allStatuses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calls: StateFlow<List<CallEntity>> = repository.allCalls
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    val messages: StateFlow<List<MessageEntity>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId != null) {
                repository.getMessagesForChat(chatId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _showRawCiphertext = MutableStateFlow(false)
    val showRawCiphertext: StateFlow<Boolean> = _showRawCiphertext.asStateFlow()

    private val _activeCallContact = MutableStateFlow<ContactEntity?>(null)
    val activeCallContact: StateFlow<ContactEntity?> = _activeCallContact.asStateFlow()

    private val _activeCallIsVideo = MutableStateFlow(false)
    val activeCallIsVideo: StateFlow<Boolean> = _activeCallIsVideo.asStateFlow()

    fun selectChat(contactId: String?) {
        _selectedChatId.value = contactId
        if (contactId != null) {
            val updated = _openedChatIds.value + contactId
            _openedChatIds.value = updated
            readPrefs.edit().putStringSet("opened_chat_ids", updated).apply()
            viewModelScope.launch {
                repository.markIncomingMessagesAsRead(contactId)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleRawCiphertext() {
        _showRawCiphertext.value = !_showRawCiphertext.value
    }

    fun sendMessage(text: String) {
        val chatId = _selectedChatId.value ?: return
        if (text.isBlank()) return
        val app = getApplication<Application>()
        val targetName = contacts.value.find { it.id == chatId }?.name ?: "Obrolan"
        viewModelScope.launch {
            repository.sendMessage(chatId, text, app)
            if (text.contains("Mengirim gift", ignoreCase = true)) {
                SoundAndNotificationManager.playGiftSound(app)
                SoundAndNotificationManager.showGiftNotification(app, targetName, text)
            } else {
                SoundAndNotificationManager.playMessageSentSound(app)
                SoundAndNotificationManager.showMessageNotification(app, targetName, text)
            }
        }
    }

    fun addContact(name: String, phone: String, about: String) {
        viewModelScope.launch {
            repository.addContact(name, phone, about)
        }
    }

    fun postStatus(text: String) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            repository.postStatus("Saya", text)
            SoundAndNotificationManager.playMessageSentSound(app)
            SoundAndNotificationManager.showStatusNotification(app, "Saya", text)
        }
    }

    fun startCall(contact: ContactEntity, isVideo: Boolean) {
        _activeCallIsVideo.value = isVideo
        _activeCallContact.value = contact
        viewModelScope.launch {
            repository.logCall(contact.id, contact.name, isVideo)
        }
    }

    fun endCall() {
        val app = getApplication<Application>()
        SoundAndNotificationManager.stopCallAudio()
        SoundAndNotificationManager.cancelIncomingCallNotification(app)
        SoundAndNotificationManager.playCallEndSound(app)
        _activeCallContact.value = null
        _activeCallIsVideo.value = false
    }

    fun clearChat(chatId: String) {
        viewModelScope.launch {
            repository.clearChat(chatId)
        }
    }
}
