package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallEntity
import com.example.data.ContactEntity
import com.example.data.FirestoreChatRepository
import com.example.data.MessageEntity
import com.example.data.StatusEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    private val repository: FirestoreChatRepository,
    private val userDisplayName: String,
    private val userEmail: String,
    private val userPhone: String = "",
    private val userBio: String = "",
    private val isNewRegistration: Boolean = false
) : ViewModel() {

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = userDisplayName,
                email = userEmail,
                phone = userPhone,
                bio = userBio,
                updateIfExists = isNewRegistration
            ).onFailure {
                _syncError.value = it.localizedMessage ?: "Gagal menyinkronkan profil akun."
            }
        }
    }

    val contacts: StateFlow<List<ContactEntity>> = repository.observeContacts()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _syncError.value = (firestoreError ?: error).message ?: "Gagal memuat kontak."
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val statuses: StateFlow<List<StatusEntity>> = repository.observeStatuses()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _syncError.value = (firestoreError ?: error).message ?: "Gagal memuat status."
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val calls: StateFlow<List<CallEntity>> = repository.observeCalls()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _syncError.value = (firestoreError ?: error).message ?: "Gagal memuat panggilan."
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    val messages: StateFlow<List<MessageEntity>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId != null) {
                repository.observeMessagesForChat(chatId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        _syncError.value = (firestoreError ?: error).message ?: "Gagal memuat pesan."
                        emit(emptyList())
                    }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _showRawCiphertext = MutableStateFlow(false)
    val showRawCiphertext: StateFlow<Boolean> = _showRawCiphertext.asStateFlow()

    private val _activeCallContact = MutableStateFlow<ContactEntity?>(null)
    val activeCallContact: StateFlow<ContactEntity?> = _activeCallContact.asStateFlow()

    fun clearSyncError() {
        _syncError.value = null
    }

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
                .onFailure { _syncError.value = it.localizedMessage ?: "Gagal mengirim pesan." }
        }
    }

    fun addContact(name: String, phone: String, about: String) {
        viewModelScope.launch {
            repository.addContact(name, phone, about)
                .onFailure { _syncError.value = it.localizedMessage ?: "Gagal menambahkan kontak." }
        }
    }

    fun postStatus(text: String) {
        viewModelScope.launch {
            repository.postStatus(userDisplayName.ifBlank { "Saya" }, text)
                .onFailure { _syncError.value = it.localizedMessage ?: "Gagal mengunggah status." }
        }
    }

    fun startCall(contact: ContactEntity, isVideo: Boolean) {
        _activeCallContact.value = contact
        viewModelScope.launch {
            repository.logCall(contact.id, contact.name, isVideo)
                .onFailure { _syncError.value = it.localizedMessage ?: "Gagal mencatat panggilan." }
        }
    }

    fun endCall() {
        _activeCallContact.value = null
    }

    fun clearChat(chatId: String) {
        viewModelScope.launch {
            repository.clearChat(chatId)
                .onFailure { _syncError.value = it.localizedMessage ?: "Gagal membersihkan obrolan." }
        }
    }
}
