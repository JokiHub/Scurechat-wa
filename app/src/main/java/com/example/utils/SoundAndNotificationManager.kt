package com.example.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Mengelola seluruh efek suara (chat, gift, panggilan masuk/keluar, akhir panggilan)
 * dan notifikasi Android (baik saat di dalam aplikasi maupun di luar aplikasi).
 */
object SoundAndNotificationManager {
    const val CHANNEL_CHAT = "cuitcuit_chat_channel"
    const val CHANNEL_CALL = "cuitcuit_call_channel"
    const val CHANNEL_ACTIVITY = "cuitcuit_activity_channel"

    private const val NOTIF_ID_CALL = 2001
    private const val NOTIF_ID_CHAT_BASE = 3000
    private const val NOTIF_ID_ACTIVITY_BASE = 4000

    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var activeRingtone: Ringtone? = null

    @Volatile
    private var activeToneGenerator: ToneGenerator? = null

    @Volatile
    private var ringbackJob: Job? = null

    @Volatile
    private var activeVibrator: Vibrator? = null

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val chatSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val chatAudioAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val chatChannel = NotificationChannel(
            CHANNEL_CHAT,
            "Pesan & Obrolan",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi pesan masuk, file, dan pesan suara CuitCuit"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 100, 180)
            setSound(chatSoundUri, chatAudioAttr)
            setShowBadge(true)
        }

        val callSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val callAudioAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val callChannel = NotificationChannel(
            CHANNEL_CALL,
            "Panggilan Suara & Video",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi panggilan suara dan video masuk CuitCuit"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 500, 600, 500)
            setSound(callSoundUri, callAudioAttr)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            setShowBadge(true)
        }

        val activityChannel = NotificationChannel(
            CHANNEL_ACTIVITY,
            "Gift & Status",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifikasi gift, koin, dan pembaruan status CuitCuit"
            enableVibration(true)
            setSound(chatSoundUri, chatAudioAttr)
        }

        manager.createNotificationChannels(listOf(chatChannel, callChannel, activityChannel))
    }

    private fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    private fun createLaunchPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun playToneSafe(toneType: Int, durationMs: Int, volume: Int = 70) {
        audioScope.launch {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, volume)
                tg.startTone(toneType, durationMs)
                delay(durationMs + 80L)
                tg.release()
            }
        }
    }

    fun playMessageSentSound(context: Context) {
        val settings = SettingsPrefs.loadSettings(context)
        if (settings.silentMode) return
        playToneSafe(ToneGenerator.TONE_PROP_ACK, 90, 55)
    }

    fun playMessageReceivedSound(context: Context) {
        val settings = SettingsPrefs.loadSettings(context)
        if (settings.silentMode) return
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context.applicationContext, uri)?.play()
        }.onFailure {
            playToneSafe(ToneGenerator.TONE_PROP_BEEP, 120, 65)
        }
    }

    fun playGiftSound(context: Context) {
        val settings = SettingsPrefs.loadSettings(context)
        if (settings.silentMode) return
        playToneSafe(ToneGenerator.TONE_PROP_BEEP2, 180, 75)
    }

    fun playCallConnectedSound(context: Context) {
        val settings = SettingsPrefs.loadSettings(context)
        if (settings.silentMode) return
        playToneSafe(ToneGenerator.TONE_PROP_ACK, 120, 75)
    }

    fun playCallEndSound(context: Context) {
        val settings = SettingsPrefs.loadSettings(context)
        if (settings.silentMode) return
        playToneSafe(ToneGenerator.TONE_PROP_BEEP, 160, 70)
    }

    fun startIncomingRingtone(context: Context) {
        stopCallAudio()
        val settings = SettingsPrefs.loadSettings(context)
        if (settings.silentMode || !settings.notifyCalls) return

        val appCtx = context.applicationContext
        runCatching {
            val customUri = settings.rbtUri?.takeIf { settings.rbtEnabled && it.isNotBlank() }?.let {
                runCatching { Uri.parse(it) }.getOrNull()
            }
            val uri = customUri
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(appCtx, uri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone?.isLooping = true
            }
            ringtone?.play()
            activeRingtone = ringtone
        }

        runCatching {
            val vibrator = getVibrator(appCtx)
            if (vibrator?.hasVibrator() == true) {
                val pattern = longArrayOf(0, 600, 600)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, 0)
                }
                activeVibrator = vibrator
            }
        }
    }

    fun startOutgoingRingback(context: Context) {
        stopCallAudio()
        val settings = SettingsPrefs.loadSettings(context)
        if (settings.silentMode) return

        ringbackJob = audioScope.launch {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 45)
                activeToneGenerator = tg
                while (isActive) {
                    tg.startTone(ToneGenerator.TONE_SUP_RINGTONE, 900)
                    delay(2800L)
                }
            }
        }
    }

    fun stopCallAudio() {
        runCatching {
            activeRingtone?.stop()
        }
        activeRingtone = null

        ringbackJob?.cancel()
        ringbackJob = null

        runCatching {
            activeToneGenerator?.stopTone()
            activeToneGenerator?.release()
        }
        activeToneGenerator = null

        runCatching {
            activeVibrator?.cancel()
        }
        activeVibrator = null
    }

    fun showMessageNotification(
        context: Context,
        title: String,
        body: String,
        isGroup: Boolean = false
    ) {
        ensureChannels(context)
        val settings = SettingsPrefs.loadSettings(context)
        if (isGroup && !settings.notifyGroupMessages) return
        if (!isGroup && !settings.notifyPrivateMessages) return
        if (!canPostNotifications(context)) return

        val builder = NotificationCompat.Builder(context, CHANNEL_CHAT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(createLaunchPendingIntent(context, NOTIF_ID_CHAT_BASE))

        if (settings.silentMode) {
            builder.setSilent(true)
        } else {
            builder.setDefaults(NotificationCompat.DEFAULT_ALL)
        }

        val notifId = NOTIF_ID_CHAT_BASE + (title.hashCode() and 0x0FFF)
        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }

    fun showGiftNotification(
        context: Context,
        recipientName: String,
        giftSummary: String
    ) {
        ensureChannels(context)
        val settings = SettingsPrefs.loadSettings(context)
        if (!canPostNotifications(context)) return

        val builder = NotificationCompat.Builder(context, CHANNEL_ACTIVITY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Gift ke $recipientName")
            .setContentText(giftSummary)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(createLaunchPendingIntent(context, NOTIF_ID_ACTIVITY_BASE))

        if (settings.silentMode) {
            builder.setSilent(true)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_ACTIVITY_BASE + 1, builder.build())
        }
    }

    fun showStatusNotification(
        context: Context,
        authorName: String,
        statusText: String
    ) {
        ensureChannels(context)
        val settings = SettingsPrefs.loadSettings(context)
        if (!canPostNotifications(context)) return

        val builder = NotificationCompat.Builder(context, CHANNEL_ACTIVITY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Status baru dari $authorName")
            .setContentText(statusText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(createLaunchPendingIntent(context, NOTIF_ID_ACTIVITY_BASE + 2))

        if (settings.silentMode) {
            builder.setSilent(true)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_ACTIVITY_BASE + 2, builder.build())
        }
    }

    fun showIncomingCallNotification(
        context: Context,
        callerName: String,
        isVideo: Boolean
    ) {
        ensureChannels(context)
        val settings = SettingsPrefs.loadSettings(context)
        if (!settings.notifyCalls || !canPostNotifications(context)) return

        val label = if (isVideo) "Panggilan video masuk" else "Panggilan suara masuk"
        val pendingIntent = createLaunchPendingIntent(context, NOTIF_ID_CALL)

        val builder = NotificationCompat.Builder(context, CHANNEL_CALL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(callerName)
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)

        if (settings.silentMode) {
            builder.setSilent(true)
        } else {
            builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_CALL, builder.build())
        }
    }

    fun cancelIncomingCallNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIF_ID_CALL)
        }
    }
}
