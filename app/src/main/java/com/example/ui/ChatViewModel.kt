package com.example.ui

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveCallSession
import com.example.data.CallEntity
import com.example.data.ChatMessageItem
import com.example.data.ContactEntity
import com.example.data.FirestoreChatRepository
import com.example.data.FirestoreDirectoryEntry
import com.example.data.SharedMessagePayload
import com.example.data.StatusEntity
import com.example.utils.SettingsPrefs
import com.example.utils.SoundAndNotificationManager
import com.example.utils.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    private val app: Application,
    private val repository: FirestoreChatRepository,
    private val userId: String
) : ViewModel() {

    private val readPrefs = app.getSharedPreferences("cuitcuit_read_state_$userId", Context.MODE_PRIVATE)
    private val _openedChatIds = MutableStateFlow(
        readPrefs.getStringSet("opened_chat_ids", emptySet())?.toSet() ?: emptySet()
    )

    private val _uiError = MutableStateFlow<String?>(null)
    val uiError: StateFlow<String?> = _uiError.asStateFlow()

    val contacts: StateFlow<List<ContactEntity>> = repository.observeContacts()
        .catch { e ->
            if (e is CancellationException) throw e
            _uiError.value = e.localizedMessage ?: "Gagal memuat kontak dari Firestore."
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadCounts: StateFlow<Map<String, Int>> = combine(
        contacts,
        _openedChatIds
    ) { allContacts, openedIds ->
        buildMap {
            allContacts.forEach { contact ->
                if (contact.id !in openedIds && contact.about.isNotBlank() && !contact.about.startsWith("Available")) {
                    put(contact.id, 1)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val statuses: StateFlow<List<StatusEntity>> = repository.observeStatuses()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calls: StateFlow<List<CallEntity>> = repository.observeCalls()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    private val _activeContactOverride = MutableStateFlow<ContactEntity?>(null)
    val activeContactOverride: StateFlow<ContactEntity?> = _activeContactOverride.asStateFlow()

    val messages: StateFlow<List<ChatMessageItem>> = combine(
        _selectedChatId,
        contacts,
        _activeContactOverride
    ) { chatId, contactList, overrideContact ->
        if (chatId == null) null
        else overrideContact?.takeIf { it.id == chatId } ?: contactList.find { it.id == chatId }
    }.flatMapLatest { targetContact ->
        if (targetContact != null) {
            repository.observeMessagesForChat(targetContact)
                .catch { e ->
                    if (e is CancellationException) throw e
                    _uiError.value = e.localizedMessage ?: "Gagal memuat pesan."
                    emit(emptyList())
                }
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showRawCiphertext = MutableStateFlow(false)
    val showRawCiphertext: StateFlow<Boolean> = _showRawCiphertext.asStateFlow()

    // Pencarian akun direktori CuitCuit terdaftar di Firestore
    private val _directoryAll = MutableStateFlow<List<FirestoreDirectoryEntry>>(emptyList())
    val directoryAll: StateFlow<List<FirestoreDirectoryEntry>> = _directoryAll.asStateFlow()

    private val _directoryResults = MutableStateFlow<List<FirestoreDirectoryEntry>>(emptyList())
    val directoryResults: StateFlow<List<FirestoreDirectoryEntry>> = _directoryResults.asStateFlow()

    private val _isSearchingDirectory = MutableStateFlow(false)
    val isSearchingDirectory: StateFlow<Boolean> = _isSearchingDirectory.asStateFlow()

    private var directorySearchJob: Job? = null

    // Panggilan suara & video real-time via /callSignals
    private val _activeCallSession = MutableStateFlow<ActiveCallSession?>(null)
    val activeCallSession: StateFlow<ActiveCallSession?> = _activeCallSession.asStateFlow()

    private var activeSignalListenerJob: Job? = null
    private var lastHandledIncomingCallId: String? = null
    private var lastNotifiedMessageId: String? = null

    init {
        refreshDirectorySnapshot()
        observeIncomingCalls()
        observeIncomingMessageAlerts()
    }

    private fun observeIncomingMessageAlerts() {
        viewModelScope.launch {
            messages.collect { list ->
                val latest = list.lastOrNull() ?: return@collect
                val msgKey = "${latest.entity.chatId}_${latest.entity.id}_${latest.entity.timestamp}"
                if (lastNotifiedMessageId != null && msgKey != lastNotifiedMessageId && latest.entity.senderId != "me") {
                    val senderName = contacts.value.find { it.id == latest.entity.chatId }?.name
                        ?: _activeContactOverride.value?.name
                        ?: "Obrolan"
                    if (latest.msgType == "gift") {
                        SoundAndNotificationManager.playGiftSound(app)
                        SoundAndNotificationManager.showGiftNotification(app, senderName, latest.entity.plaintextPreview)
                    } else {
                        SoundAndNotificationManager.playMessageReceivedSound(app)
                        SoundAndNotificationManager.showMessageNotification(app, senderName, latest.entity.plaintextPreview)
                    }
                }
                lastNotifiedMessageId = msgKey
            }
        }
    }

    private fun observeIncomingCalls() {
        viewModelScope.launch {
            repository.observeIncomingCallSignals()
                .catch { e -> if (e is CancellationException) throw e }
                .collect { incomingList ->
                    val current = _activeCallSession.value
                    val newest = incomingList.firstOrNull() ?: return@collect
                    if (current == null && newest.id != lastHandledIncomingCallId) {
                        lastHandledIncomingCallId = newest.id
                        val callerContact = contacts.value.find { it.id == newest.callerId }
                            ?: ContactEntity(
                                id = newest.callerId,
                                name = newest.callerName.ifBlank { "Penelepon CuitCuit" },
                                phone = "",
                                about = "Panggilan masuk CuitCuit",
                                avatarColor = "#108B78",
                                isOnline = true,
                                lastSeen = "Online",
                                publicKeyFingerprint = ""
                            )
                        val session = ActiveCallSession(
                            callId = newest.id,
                            contact = callerContact,
                            isVideo = newest.video,
                            isIncoming = true,
                            signalStatus = newest.status,
                            isRealRemote = true
                        )
                        _activeCallSession.value = session
                        SoundAndNotificationManager.showIncomingCallNotification(
                            context = app,
                            callerName = callerContact.name,
                            isVideo = newest.video
                        )
                        attachCallSignalListener(newest.id)
                    }
                }
        }
    }

    private fun attachCallSignalListener(callId: String) {
        activeSignalListenerJob?.cancel()
        activeSignalListenerJob = viewModelScope.launch {
            repository.observeCallSignal(callId)
                .catch { e -> if (e is CancellationException) throw e }
                .collect { signal ->
                    val current = _activeCallSession.value ?: return@collect
                    if (current.callId != callId || signal == null) return@collect
                    _activeCallSession.value = current.copy(signalStatus = signal.status)
                    if (signal.status in listOf("ended", "declined", "missed")) {
                        SoundAndNotificationManager.stopCallAudio()
                        SoundAndNotificationManager.cancelIncomingCallNotification(app)
                        val label = when (signal.status) {
                            "declined" -> "Panggilan ditolak"
                            "missed" -> "Panggilan tidak terjawab"
                            else -> "Panggilan berakhir"
                        }
                        Toast.makeText(app, label, Toast.LENGTH_SHORT).show()
                        activeSignalListenerJob?.cancel()
                        _activeCallSession.value = null
                    }
                }
        }
    }

    fun clearError() {
        _uiError.value = null
    }

    fun syncUserProfile(
        displayName: String,
        email: String,
        phone: String,
        bio: String,
        updateIfExists: Boolean
    ) {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = displayName,
                email = email,
                phone = phone,
                bio = bio,
                updateIfExists = updateIfExists
            )
                .onSuccess { refreshDirectorySnapshot() }
                .onFailure { e -> _uiError.value = e.localizedMessage }
        }
    }

    fun updateUserProfile(profile: UserProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateFullUserProfile(
                name = profile.name,
                username = profile.username,
                email = profile.email,
                phone = profile.phone,
                bio = profile.bio,
                avatarUri = profile.avatarUri ?: "",
                avatarColorIndex = profile.avatarColorIndex
            )
                .onSuccess {
                    SettingsPrefs.saveProfile(app, profile)
                    refreshDirectorySnapshot()
                    onSuccess()
                }
                .onFailure { e ->
                    _uiError.value = e.localizedMessage ?: "Gagal menyimpan profil ke database."
                }
        }
    }

    fun refreshDirectorySnapshot() {
        viewModelScope.launch {
            repository.getDirectorySnapshot()
                .onSuccess { list -> _directoryAll.value = list }
        }
    }

    fun searchDirectoryAccounts(query: String) {
        directorySearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _isSearchingDirectory.value = false
            _directoryResults.value = emptyList()
            return
        }
        directorySearchJob = viewModelScope.launch {
            _isSearchingDirectory.value = true
            repository.searchDirectoryAccounts(trimmed)
                .onSuccess { list -> _directoryResults.value = list }
                .onFailure { e -> _uiError.value = e.localizedMessage ?: "Gagal mencari akun." }
            _isSearchingDirectory.value = false
        }
    }

    fun openChatWithDirectoryEntry(entry: FirestoreDirectoryEntry) {
        viewModelScope.launch {
            repository.linkDirectoryAccountAsContact(entry)
                .onSuccess { contact ->
                    _activeContactOverride.value = contact
                    selectChat(contact.id)
                }
                .onFailure { e ->
                    _uiError.value = e.localizedMessage ?: "Gagal membuka obrolan."
                }
        }
    }

    fun startCallWithDirectoryEntry(entry: FirestoreDirectoryEntry, isVideo: Boolean) {
        viewModelScope.launch {
            repository.linkDirectoryAccountAsContact(entry)
                .onSuccess { contact ->
                    _activeContactOverride.value = contact
                    startCall(contact, isVideo)
                }
                .onFailure { e ->
                    _uiError.value = e.localizedMessage ?: "Gagal memulai panggilan."
                }
        }
    }

    fun selectChat(contactId: String?) {
        _selectedChatId.value = contactId
        if (contactId != null) {
            val updated = _openedChatIds.value + contactId
            _openedChatIds.value = updated
            readPrefs.edit().putStringSet("opened_chat_ids", updated).apply()
        } else {
            _activeContactOverride.value = null
            lastNotifiedMessageId = null
        }
    }

    fun toggleRawCiphertext() {
        _showRawCiphertext.value = !_showRawCiphertext.value
    }

    fun sendMessage(text: String) {
        sendRichMessage(SharedMessagePayload(msgType = "text", text = text))
    }

    fun sendRichMessage(payload: SharedMessagePayload) {
        val chatId = _selectedChatId.value ?: return
        val contact = _activeContactOverride.value?.takeIf { it.id == chatId }
            ?: contacts.value.find { it.id == chatId }
            ?: return
        if (payload.text.isBlank()) return
        val senderName = SettingsPrefs.loadProfile(app).name.ifBlank { "Pengguna CuitCuit" }

        viewModelScope.launch {
            repository.sendRichMessage(contact, payload, senderName)
                .onSuccess { result ->
                    if (payload.msgType == "gift") {
                        SoundAndNotificationManager.playGiftSound(app)
                        SoundAndNotificationManager.showGiftNotification(app, contact.name, payload.text)
                    } else {
                        SoundAndNotificationManager.playMessageSentSound(app)
                    }
                    if (!result.deliveredRemotely && !result.note.isNullOrBlank()) {
                        Toast.makeText(app, result.note, Toast.LENGTH_LONG).show()
                    }
                }
                .onFailure { e ->
                    _uiError.value = e.localizedMessage ?: "Gagal mengirim pesan."
                    Toast.makeText(app, e.localizedMessage ?: "Gagal mengirim pesan.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    fun addContact(name: String, phone: String, about: String) {
        viewModelScope.launch {
            repository.addContact(name, phone, about)
                .onSuccess {
                    refreshDirectorySnapshot()
                    Toast.makeText(app, "Kontak $name disimpan", Toast.LENGTH_SHORT).show()
                }
                .onFailure { e -> _uiError.value = e.localizedMessage ?: "Gagal menambah kontak." }
        }
    }

    fun postStatus(text: String) {
        val authorName = SettingsPrefs.loadProfile(app).name.ifBlank { "Saya" }
        viewModelScope.launch {
            repository.postStatus(authorName, text)
                .onSuccess {
                    SoundAndNotificationManager.playMessageSentSound(app)
                    SoundAndNotificationManager.showStatusNotification(app, authorName, text)
                }
                .onFailure { e -> _uiError.value = e.localizedMessage ?: "Gagal mengunggah status." }
        }
    }

    fun startCall(contact: ContactEntity, isVideo: Boolean) {
        val callerName = SettingsPrefs.loadProfile(app).name.ifBlank { "Pengguna CuitCuit" }
        viewModelScope.launch {
            repository.startCallSignal(contact, isVideo, callerName)
                .onSuccess { session ->
                    _activeCallSession.value = session
                    if (session.isRealRemote) {
                        attachCallSignalListener(session.callId)
                    } else {
                        Toast.makeText(
                            app,
                            "Akun tujuan belum terhubung ke direktori CuitCuit (panggilan lokal).",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                .onFailure { e ->
                    _uiError.value = e.localizedMessage ?: "Gagal memulai panggilan."
                }
        }
    }

    fun acceptIncomingCall() {
        val session = _activeCallSession.value ?: return
        SoundAndNotificationManager.stopCallAudio()
        SoundAndNotificationManager.cancelIncomingCallNotification(app)
        SoundAndNotificationManager.playCallConnectedSound(app)
        _activeCallSession.value = session.copy(signalStatus = "accepted")
        if (session.isRealRemote) {
            viewModelScope.launch {
                repository.updateCallSignalStatus(session.callId, "accepted")
            }
        }
    }

    fun declineIncomingCall() {
        val session = _activeCallSession.value ?: return
        SoundAndNotificationManager.stopCallAudio()
        SoundAndNotificationManager.cancelIncomingCallNotification(app)
        activeSignalListenerJob?.cancel()
        _activeCallSession.value = null
        if (session.isRealRemote) {
            viewModelScope.launch {
                repository.updateCallSignalStatus(session.callId, "declined")
            }
        }
    }

    fun endCall(duration: String = "00:00") {
        val session = _activeCallSession.value
        SoundAndNotificationManager.stopCallAudio()
        SoundAndNotificationManager.cancelIncomingCallNotification(app)
        SoundAndNotificationManager.playCallEndSound(app)
        activeSignalListenerJob?.cancel()
        _activeCallSession.value = null
        if (session != null && session.isRealRemote) {
            viewModelScope.launch {
                repository.updateCallSignalStatus(session.callId, "ended", duration)
            }
        }
    }

    fun clearChat(chatId: String) {
        val contact = _activeContactOverride.value?.takeIf { it.id == chatId }
            ?: contacts.value.find { it.id == chatId }
            ?: return
        viewModelScope.launch {
            repository.clearChat(contact)
                .onFailure { e -> _uiError.value = e.localizedMessage ?: "Gagal membersihkan chat." }
        }
    }
}
