package com.ubeat.app.audio

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object EmbeddedSoundPack {

    private const val ASSET_DIR = "soundpack"

    fun computeAdaptivePolyphony(context: Context): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return 24
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
        return when {
            am.isLowRamDevice || totalGb <= 2.2 -> 16
            totalGb <= 3.2 -> 24
            totalGb <= 4.2 -> 32
            else -> 64
        }
    }

    suspend fun loadIntoEngine(
        context: Context,
        engine: NativeAudioEngine
    ): Map<Int, DecodedAudio> = withContext(Dispatchers.IO) {
        val loaded = LinkedHashMap<Int, DecodedAudio>()
        for (slot in SoundSlot.entries) {
            runCatching {
                context.assets.open("$ASSET_DIR/${slot.assetFileName}").use { stream ->
                    val bytes = stream.readBytes()
                    WavParser.parseWav(bytes)?.let { decoded ->
                        engine.loadSample(
                            sampleId = slot.id,
                            pcmData = decoded.samples,
                            sampleRate = decoded.sampleRate,
                            rootMidi = slot.rootMidi
                        )
                        loaded[slot.id] = decoded
                    }
                }
            }
        }
        loaded
    }
}
