package com.example.utils

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import java.io.File

data class PickedAttachment(
    val name: String,
    val sizeLabel: String,
    val mimeType: String,
    val base64Data: String,
    val includedInline: Boolean
)

object MediaAttachmentUtils {
    // Firestore document limit is 1 MiB; keep inline base64 safely <= 380k chars (~285 KB binary)
    private const val MAX_INLINE_BYTES = 280 * 1024

    fun readPickedFile(context: Context, uri: Uri): PickedAttachment {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
        var name = uri.lastPathSegment?.substringAfterLast("/") ?: "lampiran"
        var byteSize = -1L

        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) byteSize = cursor.getLong(sizeIdx)
                }
            }
        }

        val bytes = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_INLINE_BYTES) {
                        return@use null
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull()

        val actualSize = if (byteSize >= 0L) byteSize else (bytes?.size?.toLong() ?: 0L)
        val sizeLabel = formatBytes(actualSize)
        val base64 = if (bytes != null && bytes.isNotEmpty() && bytes.size <= MAX_INLINE_BYTES) {
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } else {
            ""
        }

        return PickedAttachment(
            name = name.take(150),
            sizeLabel = sizeLabel,
            mimeType = mime.take(90),
            base64Data = base64,
            includedInline = base64.isNotEmpty()
        )
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes <= 0L -> "File"
            bytes < 1024L -> "${bytes} B"
            bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
            else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun saveBase64ToCache(context: Context, fileName: String, base64Data: String): File? {
        if (base64Data.isBlank()) return null
        return runCatching {
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").take(100).ifBlank { "file_bin" }
            val outFile = File(context.cacheDir, "received_$safeName")
            val decoded = Base64.decode(base64Data, Base64.NO_WRAP)
            outFile.writeBytes(decoded)
            outFile
        }.getOrNull()
    }
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun start(): Boolean {
        stopAndDiscard()
        return runCatching {
            val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(16000)
            mr.setAudioEncodingBitRate(24000) // ~3KB/sec so 60s fits well inside Firestore inline cap
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            outputFile = file
            true
        }.getOrElse {
            stopAndDiscard()
            false
        }
    }

    fun stopAndEncode(): PickedAttachment? {
        val file = outputFile
        val mr = recorder
        recorder = null
        outputFile = null
        return runCatching {
            mr?.stop()
            mr?.release()
            if (file == null || !file.exists() || file.length() == 0L) return@runCatching null
            val bytes = file.readBytes()
            val encoded = if (bytes.size <= 280 * 1024) {
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } else {
                ""
            }
            PickedAttachment(
                name = file.name,
                sizeLabel = MediaAttachmentUtils.formatBytes(bytes.size.toLong()),
                mimeType = "audio/mp4",
                base64Data = encoded,
                includedInline = encoded.isNotEmpty()
            )
        }.getOrElse {
            runCatching { mr?.release() }
            null
        }
    }

    fun stopAndDiscard() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        outputFile?.delete()
        outputFile = null
    }
}

class VoiceNotePlayer(private val context: Context) {
    private var player: MediaPlayer? = null

    fun playBase64(fileName: String, base64Data: String, onComplete: () -> Unit, onError: (String) -> Unit) {
        stop()
        val file = MediaAttachmentUtils.saveBase64ToCache(context, fileName.ifBlank { "voice.m4a" }, base64Data)
        if (file == null) {
            onError("Data audio pesan suara tidak tersedia.")
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onError("Gagal memutar pesan suara.")
                    true
                }
                prepare()
                start()
            }
            player = mp
        }.onFailure {
            stop()
            onError("Gagal memutar pesan suara.")
        }
    }

    fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }
}
