package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
<<<<<<< HEAD
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
=======
import androidx.credentials.CredentialManager
>>>>>>> 500611f5adfee9923b645afd83e89a64b3136b6b
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreChatRepository
import com.example.ui.ChatViewModel
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.MainChatScreen
import com.example.ui.theme.SecureChatTheme
import com.example.utils.AppThemeMode
import com.example.utils.CuitCuitFeatureStore
import com.example.utils.SettingsPrefs
import com.example.utils.signOutGoogle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
<<<<<<< HEAD
            var currentSettings by remember { mutableStateOf(SettingsPrefs.loadSettings(context)) }
            var themeMode by remember { mutableStateOf(currentSettings.themeMode) }
            var themePresetId by remember { mutableStateOf(currentSettings.themePresetId) }
            var isLoggedIn by remember { mutableStateOf(CuitCuitFeatureStore.isLoggedIn(context)) }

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

=======
            val scope = rememberCoroutineScope()
            val credentialManager = remember { CredentialManager.create(context) }

            val initialSettings = remember { SettingsPrefs.loadSettings(context) }
            var themeMode by remember { mutableStateOf(initialSettings.themeMode) }
            var themePresetId by remember { mutableStateOf(initialSettings.themePresetId) }
>>>>>>> 500611f5adfee9923b645afd83e89a64b3136b6b
            val activePreset = remember(themePresetId) { SettingsPrefs.getPreset(themePresetId) }
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            var pendingRegName by remember { mutableStateOf<String?>(null) }
            var pendingRegBio by remember { mutableStateOf<String?>(null) }
            var pendingIsRegister by remember { mutableStateOf(false) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            SecureChatTheme(darkTheme = darkTheme, themePreset = activePreset) {
<<<<<<< HEAD
                when {
                    !isLoggedIn -> {
                        AuthScreen(
                            onAuthenticated = {
                                isLoggedIn = true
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
                        val viewModel: ChatViewModel = viewModel()
                        val contacts by viewModel.contacts.collectAsStateWithLifecycle()
                        val statuses by viewModel.statuses.collectAsStateWithLifecycle()
                        val calls by viewModel.calls.collectAsStateWithLifecycle()
                        val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
                        val messages by viewModel.messages.collectAsStateWithLifecycle()
                        val showRawCiphertext by viewModel.showRawCiphertext.collectAsStateWithLifecycle()
                        val activeCallContact by viewModel.activeCallContact.collectAsStateWithLifecycle()

                        val activeContact = contacts.find { it.id == selectedChatId }

=======
                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        onAuthenticated = { regName, regBio, isRegister ->
                            pendingRegName = regName
                            pendingRegBio = regBio
                            pendingIsRegister = isRegister
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                } else {
                    val uid = user.uid
                    val email = user.email.orEmpty()
                    val phoneNumber = user.phoneNumber.orEmpty()
                    val isGoogleUser = user.providerData.any { it.providerId == "google.com" }
                    val displayName = pendingRegName
                        ?.takeIf { it.isNotBlank() }
                        ?: user.displayName?.takeIf { it.isNotBlank() }
                        ?: email.substringBefore("@").takeIf { it.isNotBlank() }
                        ?: phoneNumber.takeIf { it.isNotBlank() }
                        ?: "Pengguna CuitCuit"
                    val bioText = pendingRegBio.orEmpty()
                    val isNewRegistration = pendingIsRegister

                    LaunchedEffect(uid) {
                        val profile = SettingsPrefs.loadProfile(context)
                        val slug = displayName.lowercase()
                            .replace(Regex("[^a-z0-9]+"), "-")
                            .trim('-')
                            .ifBlank { "pengguna" }
                        SettingsPrefs.saveProfile(
                            context,
                            profile.copy(
                                name = displayName,
                                username = slug,
                                email = email.ifBlank { profile.email },
                                phone = phoneNumber.ifBlank { profile.phone },
                                bio = bioText.ifBlank { profile.bio }
                            )
                        )
                        val settings = SettingsPrefs.loadSettings(context)
                        if (isGoogleUser) {
                            SettingsPrefs.saveSettings(
                                context,
                                settings.copy(
                                    googleLinked = true,
                                    googleAccountEmail = email
                                )
                            )
                        }
                        val methodLabel = if (isGoogleUser) "Google" else "Nomor HP"
                        val identifier = if (isGoogleUser) email else phoneNumber
                        CuitCuitFeatureStore.setAuthSession(context, true, methodLabel, identifier)
                    }

                    key(uid) {
                        val viewModel: ChatViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                addInitializer(ChatViewModel::class) {
                                    val db = FirebaseFirestore.getInstance(
                                        context.applicationContext.getString(R.string.firestore_database_id)
                                    )
                                    ChatViewModel(
                                        repository = FirestoreChatRepository(db),
                                        userDisplayName = displayName,
                                        userEmail = email,
                                        userPhone = phoneNumber,
                                        userBio = bioText,
                                        isNewRegistration = isNewRegistration
                                    )
                                }
                            }
                        )

                        val contacts by viewModel.contacts.collectAsStateWithLifecycle()
                        val statuses by viewModel.statuses.collectAsStateWithLifecycle()
                        val calls by viewModel.calls.collectAsStateWithLifecycle()
                        val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
                        val messages by viewModel.messages.collectAsStateWithLifecycle()
                        val showRawCiphertext by viewModel.showRawCiphertext.collectAsStateWithLifecycle()
                        val activeCallContact by viewModel.activeCallContact.collectAsStateWithLifecycle()
                        val syncError by viewModel.syncError.collectAsStateWithLifecycle()

                        LaunchedEffect(syncError) {
                            val msg = syncError
                            if (!msg.isNullOrBlank()) {
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                viewModel.clearSyncError()
                            }
                        }

                        val activeContact = contacts.find { it.id == selectedChatId }

                        val handleLogout: () -> Unit = {
                            CuitCuitFeatureStore.setAuthSession(context, false)
                            pendingRegName = null
                            pendingRegBio = null
                            pendingIsRegister = false
                            signOutGoogle(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = {
                                    currentUser = null
                                }
                            )
                        }

>>>>>>> 500611f5adfee9923b645afd83e89a64b3136b6b
                        when {
                            activeCallContact != null -> {
                                CallScreen(
                                    contact = activeCallContact!!,
                                    onEndCall = { viewModel.endCall() }
                                )
                            }
                            selectedChatId != null && activeContact != null -> {
                                ChatDetailScreen(
                                    contact = activeContact,
                                    messages = messages,
                                    showRawCiphertext = showRawCiphertext,
                                    onBack = { viewModel.selectChat(null) },
                                    onSendMessage = { text -> viewModel.sendMessage(text) },
                                    onToggleCiphertext = { viewModel.toggleRawCiphertext() },
                                    onStartCall = { isVideo -> viewModel.startCall(activeContact, isVideo) },
                                    onClearChat = { viewModel.clearChat(activeContact.id) }
                                )
                            }
                            else -> {
                                MainChatScreen(
                                    contacts = contacts,
                                    statuses = statuses,
                                    calls = calls,
                                    onContactClick = { contact -> viewModel.selectChat(contact.id) },
                                    onAddContact = { name, phone, about -> viewModel.addContact(name, phone, about) },
                                    onPostStatus = { text -> viewModel.postStatus(text) },
                                    onCallClick = { contactId, _, isVideo ->
                                        val contact = contacts.find { it.id == contactId }
                                        if (contact != null) {
                                            viewModel.startCall(contact, isVideo)
                                        }
                                    },
                                    onThemePresetChange = { newPresetId ->
                                        themePresetId = newPresetId
                                    },
<<<<<<< HEAD
                                    onLogout = {
                                        isLoggedIn = false
                                        isUnlocked = false
                                    }
=======
                                    onLogout = handleLogout
>>>>>>> 500611f5adfee9923b645afd83e89a64b3136b6b
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
