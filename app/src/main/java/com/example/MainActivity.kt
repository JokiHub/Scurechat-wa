package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.example.utils.SoundAndNotificationManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SoundAndNotificationManager.ensureChannels(this)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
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

            val activePreset = remember(themePresetId) { SettingsPrefs.getPreset(themePresetId) }
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            SecureChatTheme(darkTheme = darkTheme, themePreset = activePreset) {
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
                        val unreadCounts by viewModel.unreadCounts.collectAsStateWithLifecycle()
                        val statuses by viewModel.statuses.collectAsStateWithLifecycle()
                        val calls by viewModel.calls.collectAsStateWithLifecycle()
                        val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
                        val messages by viewModel.messages.collectAsStateWithLifecycle()
                        val showRawCiphertext by viewModel.showRawCiphertext.collectAsStateWithLifecycle()
                        val activeCallContact by viewModel.activeCallContact.collectAsStateWithLifecycle()
                        val activeCallIsVideo by viewModel.activeCallIsVideo.collectAsStateWithLifecycle()

                        val activeContact = contacts.find { it.id == selectedChatId }

                        when {
                            activeCallContact != null -> {
                                CallScreen(
                                    contact = activeCallContact!!,
                                    isVideoCall = activeCallIsVideo,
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
                                    unreadCounts = unreadCounts,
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
                                    onLogout = {
                                        isLoggedIn = false
                                        isUnlocked = false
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
