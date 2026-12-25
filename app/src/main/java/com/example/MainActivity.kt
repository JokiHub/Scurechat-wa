package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.ChatViewModel
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.MainChatScreen
import com.example.ui.theme.SecureChatTheme
import com.example.utils.AppThemeMode
import com.example.utils.SettingsPrefs
import com.example.utils.SoundAndNotificationManager
import com.example.utils.signOutGoogle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch(Dispatchers.IO) {
            SoundAndNotificationManager.ensureChannels(applicationContext)
        }
        setContent {
            val context = LocalContext.current
            val app = application
            val scope = rememberCoroutineScope()
            val credentialManager = remember { CredentialManager.create(context) }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }

            val firestoreDb = remember {
                FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            }
            val repository = remember(firestoreDb) {
                FirestoreChatRepository(firestoreDb)
            }

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            var pendingDisplayName by remember { mutableStateOf<String?>(null) }
            var pendingBio by remember { mutableStateOf<String?>(null) }

            DisposableEffect(Unit) {
                val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    currentUser = firebaseAuth.currentUser
                }
                Firebase.auth.addAuthStateListener(authListener)
                onDispose { Firebase.auth.removeAuthStateListener(authListener) }
            }

            var currentSettings by remember { mutableStateOf(SettingsPrefs.loadSettings(context)) }
            var themeMode by remember { mutableStateOf(currentSettings.themeMode) }
            var themePresetId by remember { mutableStateOf(currentSettings.themePresetId) }

            val needsAppLock = (currentSettings.pinEnabled && currentSettings.pinOnOpen) ||
                (currentSettings.biometricEnabled && currentSettings.biometricOnOpen)
            var isUnlocked by remember { mutableStateOf(!needsAppLock) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        val latest = SettingsPrefs.loadSettings(context)
                        currentSettings = latest
                        val lockEnabled = (latest.pinEnabled && latest.pinOnOpen) ||
                            (latest.biometricEnabled && latest.biometricOnOpen)
                        if (lockEnabled) {
                            isUnlocked = false
                        }
                    } else if (event == Lifecycle.Event.ON_RESUME) {
                        currentSettings = SettingsPrefs.loadSettings(context)
                        themeMode = currentSettings.themeMode
                        themePresetId = currentSettings.themePresetId
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val activePreset = remember(themePresetId) { SettingsPrefs.getPreset(themePresetId) }
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            SecureChatTheme(darkTheme = darkTheme, themePreset = activePreset) {
                val user = currentUser
                val uid = user?.uid
                when {
                    user == null || uid.isNullOrBlank() -> {
                        AuthScreen(
                            onAuthenticated = { displayName, bio, _ ->
                                pendingDisplayName = displayName
                                pendingBio = bio
                                currentUser = Firebase.auth.currentUser
                                val latest = SettingsPrefs.loadSettings(context)
                                currentSettings = latest
                                isUnlocked = !((latest.pinEnabled && latest.pinOnOpen) ||
                                    (latest.biometricEnabled && latest.biometricOnOpen))
                            }
                        )
                    }
                    !isUnlocked && ((currentSettings.pinEnabled && currentSettings.pinOnOpen) ||
                        (currentSettings.biometricEnabled && currentSettings.biometricOnOpen)) -> {
                        AppLockScreen(
                            settings = currentSettings,
                            onUnlocked = { isUnlocked = true }
                        )
                    }
                    else -> {
                        key(uid) {
                            val chatViewModel: ChatViewModel = viewModel(
                                key = uid,
                                factory = viewModelFactory {
                                    addInitializer(ChatViewModel::class) {
                                        ChatViewModel(app, repository, uid)
                                    }
                                }
                            )

                            LaunchedEffect(uid) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    delay(500L)
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            }

                            LaunchedEffect(uid, pendingDisplayName, pendingBio) {
                                val effectiveName = pendingDisplayName?.takeIf { it.isNotBlank() }
                                    ?: user.displayName.orEmpty()
                                val effectiveEmail = user.email.orEmpty()
                                val effectivePhone = user.phoneNumber.orEmpty()
                                val effectiveBio = pendingBio.orEmpty()
                                chatViewModel.syncUserProfile(
                                    displayName = effectiveName,
                                    email = effectiveEmail,
                                    phone = effectivePhone,
                                    bio = effectiveBio,
                                    updateIfExists = !pendingDisplayName.isNullOrBlank() || !pendingBio.isNullOrBlank()
                                )
                                pendingDisplayName = null
                                pendingBio = null
                            }

                            val uiError by chatViewModel.uiError.collectAsStateWithLifecycle()
                            LaunchedEffect(uiError) {
                                uiError?.let { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    chatViewModel.clearError()
                                }
                            }

                            val contacts by chatViewModel.contacts.collectAsStateWithLifecycle()
                            val unreadCounts by chatViewModel.unreadCounts.collectAsStateWithLifecycle()
                            val statuses by chatViewModel.statuses.collectAsStateWithLifecycle()
                            val calls by chatViewModel.calls.collectAsStateWithLifecycle()
                            val selectedChatId by chatViewModel.selectedChatId.collectAsStateWithLifecycle()
                            val activeContactOverride by chatViewModel.activeContactOverride.collectAsStateWithLifecycle()
                            val messages by chatViewModel.messages.collectAsStateWithLifecycle()
                            val showRawCiphertext by chatViewModel.showRawCiphertext.collectAsStateWithLifecycle()
                            val directoryResults by chatViewModel.directoryResults.collectAsStateWithLifecycle()
                            val directoryAll by chatViewModel.directoryAll.collectAsStateWithLifecycle()
                            val isSearchingDirectory by chatViewModel.isSearchingDirectory.collectAsStateWithLifecycle()
                            val activeCallSession by chatViewModel.activeCallSession.collectAsStateWithLifecycle()

                            val activeContact = activeContactOverride?.takeIf { it.id == selectedChatId }
                                ?: contacts.find { it.id == selectedChatId }

                            when {
                                activeCallSession != null -> {
                                    val session = activeCallSession!!
                                    CallScreen(
                                        contact = session.contact,
                                        initialIncoming = session.isIncoming,
                                        isVideoCall = session.isVideo,
                                        signalStatus = session.signalStatus,
                                        isRealRemote = session.isRealRemote,
                                        onAcceptCall = { chatViewModel.acceptIncomingCall() },
                                        onDeclineCall = { chatViewModel.declineIncomingCall() },
                                        onEndCall = { duration -> chatViewModel.endCall(duration) }
                                    )
                                }
                                selectedChatId != null && activeContact != null -> {
                                    ChatDetailScreen(
                                        contact = activeContact,
                                        messages = messages,
                                        showRawCiphertext = showRawCiphertext,
                                        onBack = { chatViewModel.selectChat(null) },
                                        onSendRichMessage = { payload -> chatViewModel.sendRichMessage(payload) },
                                        onToggleCiphertext = { chatViewModel.toggleRawCiphertext() },
                                        onStartCall = { isVideo -> chatViewModel.startCall(activeContact, isVideo) },
                                        onClearChat = { chatViewModel.clearChat(activeContact.id) }
                                    )
                                }
                                else -> {
                                    MainChatScreen(
                                        contacts = contacts,
                                        unreadCounts = unreadCounts,
                                        directoryResults = directoryResults,
                                        directoryAll = directoryAll,
                                        isSearchingDirectory = isSearchingDirectory,
                                        onSearchDirectory = { q -> chatViewModel.searchDirectoryAccounts(q) },
                                        onSelectDirectoryEntry = { entry -> chatViewModel.openChatWithDirectoryEntry(entry) },
                                        statuses = statuses,
                                        calls = calls,
                                        onContactClick = { contact -> chatViewModel.selectChat(contact.id) },
                                        onAddContact = { name, phone, about -> chatViewModel.addContact(name, phone, about) },
                                        onPostStatus = { text -> chatViewModel.postStatus(text) },
                                        onCallClick = { contactId, _, isVideo ->
                                            val contact = contacts.find { it.id == contactId }
                                            if (contact != null) {
                                                chatViewModel.startCall(contact, isVideo)
                                            }
                                        },
                                        onThemePresetChange = { newPresetId ->
                                            themePresetId = newPresetId
                                        },
                                        onLogout = {
                                            signOutGoogle(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = {
                                                    currentUser = null
                                                    isUnlocked = false
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
