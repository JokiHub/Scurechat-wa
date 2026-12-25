package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CallEntity
import com.example.data.ChatRepository
import com.example.data.ContactEntity
import com.example.data.MessageEntity
import com.example.data.StatusEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ChatRepository

    init {
        val db = AppDatabase.getDatabase(application)
        repository = ChatRepository(db.chatDao())
        viewModelScope.launch {
            repository.initializeDefaultDataIfEmpty()
        }
    }

    val contacts: StateFlow<List<ContactEntity>> = repository.allContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    fun selectChat(contactId: String?) {
        _selectedChatId.value = contactId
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
        viewModelScope.launch {
            repository.sendMessage(chatId, text)
        }
    }

    fun addContact(name: String, phone: String, about: String) {
        viewModelScope.launch {
            repository.addContact(name, phone, about)
        }
    }

    fun postStatus(text: String) {
        viewModelScope.launch {
            repository.postStatus("Saya", text)
        }
    }

    fun startCall(contact: ContactEntity, isVideo: Boolean) {
        _activeCallContact.value = contact
        viewModelScope.launch {
            repository.logCall(contact.id, contact.name, isVideo)
        }
    }

    fun endCall() {
        _activeCallContact.value = null
    }

    fun clearChat(chatId: String) {
        viewModelScope.launch {
            repository.clearChat(chatId)
        }
    }
}
