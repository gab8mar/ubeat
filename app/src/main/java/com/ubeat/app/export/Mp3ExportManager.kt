package com.ubeat.app.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ExportUtils {
    val SUPPORTED_BITRATES = listOf(128, 192, 320)

    fun sanitizeFileName(rawName: String): String {
        val withoutExt = rawName.trim().replace(Regex("\\.mp3$", RegexOption.IGNORE_CASE), "")
        val cleaned = withoutExt
            .replace(Regex("[^a-zA-Z0-9áéíóúÁÉÍÓÚñÑ _-]"), "")
            .replace(Regex("\\s+"), "_")
            .trim('_')
        val base = cleaned.ifBlank { "ubeat_mix" }
        return "$base.mp3"
    }

    fun normalizeBitrate(bitrateKbps: Int): Int {
        return if (bitrateKbps in SUPPORTED_BITRATES) bitrateKbps else 192
    }
}

data class ExportedMp3Result(
    val shareableCacheFile: File,
    val publicDisplayPath: String
)

class Mp3ExportManager(private val context: Context) {

    fun prepareCacheOutputFile(rawName: String): File {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        return File(exportsDir, ExportUtils.sanitizeFileName(rawName))
    }

    suspend fun saveToMusicFolder(cacheMp3File: File): String = withContext(Dispatchers.IO) {
        val fileName = cacheMp3File.name
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/ubeat")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(cacheMp3File).use { input -> input.copyTo(out) }
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                return@withContext "Music/ubeat/$fileName"
            }
        } else {
            @Suppress("DEPRECATION")
            val publicMusic = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            val targetDir = File(publicMusic, "ubeat")
            val copied = runCatching {
                targetDir.mkdirs()
                val outFile = File(targetDir, fileName)
                FileInputStream(cacheMp3File).use { input ->
                    FileOutputStream(outFile).use { out -> input.copyTo(out) }
                }
                "Music/ubeat/$fileName"
            }.getOrNull()
            if (copied != null) return@withContext copied
        }

        val appMusic = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir,
            "ubeat"
        ).apply { mkdirs() }
        val fallbackFile = File(appMusic, fileName)
        FileInputStream(cacheMp3File).use { input ->
            FileOutputStream(fallbackFile).use { out -> input.copyTo(out) }
        }
        fallbackFile.absolutePath
    }

    fun shareViaWhatsApp(mp3File: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            mp3File
        )
        val whatsAppIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Escucha el beat que hice con ubeat")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage("com.whatsapp")
        }
        val canOpenWhatsApp = whatsAppIntent.resolveActivity(context.packageManager) != null
        if (canOpenWhatsApp) {
            context.startActivity(whatsAppIntent)
        } else {
            val generic = Intent(Intent.ACTION_SEND).apply {
                type = "audio/mpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(generic, "Compartir beat MP3").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
