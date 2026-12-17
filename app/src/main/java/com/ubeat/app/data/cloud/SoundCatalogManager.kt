package com.ubeat.app.data.cloud

import android.content.Context
import com.ubeat.app.audio.AudioController
import com.ubeat.app.audio.SoundSlot
import com.ubeat.app.audio.WavParser
import com.ubeat.app.data.UbeatRepository
import com.ubeat.app.data.entity.DownloadedPackEntity
import com.ubeat.app.model.InstrumentCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class CatalogPackItem(
    val id: String,
    val name: String,
    val categoryId: String,
    val version: String,
    val fileName: String,
    val rootMidi: Int,
    val sizeBytes: Long,
    val sha256: String,
    val url: String
)

class SoundCatalogManager(
    private val context: Context,
    private val repository: UbeatRepository,
    private val audioController: AudioController
) {
    private val packsDir: File
        get() = File(context.cacheDir, "soundpacks").apply { mkdirs() }

    suspend fun fetchCatalog(): List<CatalogPackItem> = withContext(Dispatchers.IO) {
        val remoteJson = runCatching { downloadText(DEFAULT_CATALOG_URL) }.getOrNull()
        val jsonText = if (!remoteJson.isNullOrBlank()) {
            remoteJson
        } else {
            context.assets.open("catalog_fallback.json").bufferedReader().use { it.readText() }
        }
        parseCatalogJson(jsonText)
    }

    suspend fun downloadAndApplyPack(item: CatalogPackItem): Result<DownloadedPackEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = downloadBytes(item.url)
                if (!ChecksumUtils.verifySha256(bytes, item.sha256)) {
                    throw IllegalStateException("La verificación SHA-256 falló para ${item.name}.")
                }
                val targetFile = File(packsDir, item.fileName)
                FileOutputStream(targetFile).use { it.write(bytes) }

                val decoded = WavParser.parseAudio(bytes, item.fileName)
                    ?: throw IllegalStateException("Formato de audio inválido en ${item.fileName}.")

                val category = InstrumentCategory.fromId(item.categoryId)
                val slot = SoundSlot.resolve(category)
                audioController.updateSample(slot.id, decoded, item.rootMidi)

                val entity = DownloadedPackEntity(
                    id = item.id,
                    name = item.name,
                    categoryId = item.categoryId,
                    version = item.version,
                    sha256 = item.sha256,
                    localPath = targetFile.absolutePath,
                    sizeBytes = bytes.size.toLong()
                )
                repository.upsertDownloadedPack(entity)
                entity
            }
        }

    suspend fun applyCachedPack(entity: DownloadedPackEntity): Boolean = withContext(Dispatchers.IO) {
        val file = File(entity.localPath)
        if (!file.exists()) return@withContext false
        val bytes = file.readBytes()
        if (!ChecksumUtils.verifySha256(bytes, entity.sha256)) return@withContext false
        val decoded = WavParser.parseAudio(bytes, file.name) ?: return@withContext false
        val category = InstrumentCategory.fromId(entity.categoryId)
        val slot = SoundSlot.resolve(category)
        audioController.updateSample(slot.id, decoded, slot.rootMidi)
        true
    }

    suspend fun deletePack(entity: DownloadedPackEntity) = withContext(Dispatchers.IO) {
        runCatching { File(entity.localPath).delete() }
        repository.deleteDownloadedPack(entity.id)

        // Restore embedded default sample for this category
        val category = InstrumentCategory.fromId(entity.categoryId)
        val slot = SoundSlot.resolve(category)
        runCatching {
            context.assets.open("soundpack/${slot.assetFileName}").use { stream ->
                WavParser.parseWav(stream.readBytes())?.let { decoded ->
                    audioController.updateSample(slot.id, decoded, slot.rootMidi)
                }
            }
        }
    }

    private fun parseCatalogJson(text: String): List<CatalogPackItem> {
        val root = JSONObject(text)
        val array = root.optJSONArray("packs") ?: return emptyList()
        val list = ArrayList<CatalogPackItem>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            list.add(
                CatalogPackItem(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    categoryId = obj.optString("categoryId", "drums"),
                    version = obj.optString("version", "1.0.0"),
                    fileName = obj.optString("fileName"),
                    rootMidi = obj.optInt("rootMidi", 60),
                    sizeBytes = obj.optLong("sizeBytes", 0L),
                    sha256 = obj.optString("sha256"),
                    url = obj.optString("url")
                )
            )
        }
        return list
    }

    private fun downloadText(urlString: String): String {
        return downloadBytes(urlString).toString(Charsets.UTF_8)
    }

    private fun downloadBytes(urlString: String): ByteArray {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 15000
            instanceFollowRedirects = true
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code al descargar recurso.")
            }
            return conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val DEFAULT_CATALOG_URL =
            "https://github.com/gab8mar/ubeat/releases/latest/download/catalog.json"
    }
}
