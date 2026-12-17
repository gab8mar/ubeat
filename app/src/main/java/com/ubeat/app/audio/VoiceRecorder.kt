package com.ubeat.app.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max

data class VocalRecordingResult(
    val filePath: String,
    val decoded: DecodedAudio
)

class VoiceRecorder {

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private val capturedShorts = ArrayList<Short>()

    @SuppressLint("MissingPermission")
    fun startRecording(
        scope: CoroutineScope,
        onError: (String) -> Unit
    ) {
        if (_isRecording.value) return
        val sampleRate = 44100
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            onError("No se pudo inicializar el micrófono.")
            return
        }

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            max(minBuf * 2, 4096)
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            onError("Micrófono no disponible.")
            return
        }

        capturedShorts.clear()
        audioRecord = recorder
        _amplitude.value = 0f
        _elapsedSeconds.value = 0
        _isRecording.value = true

        recordJob = scope.launch(Dispatchers.IO) {
            val buffer = ShortArray(2048)
            val startMs = System.currentTimeMillis()
            try {
                recorder.startRecording()
                while (isActive && _isRecording.value) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var peak = 0
                        synchronized(capturedShorts) {
                            for (i in 0 until read) {
                                val s = buffer[i]
                                capturedShorts.add(s)
                                val a = abs(s.toInt())
                                if (a > peak) peak = a
                            }
                        }
                        _amplitude.value = (peak / 32767.0f).coerceIn(0f, 1f)
                        _elapsedSeconds.value = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                    }
                }
            } catch (_: Throwable) {
                onError("Error al grabar audio.")
            }
        }
    }

    suspend fun stopRecording(context: Context, projectId: Long): VocalRecordingResult? {
        if (!_isRecording.value && audioRecord == null) return null
        _isRecording.value = false
        recordJob?.cancel()
        recordJob = null

        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        _amplitude.value = 0f

        val shortsCopy: ShortArray = synchronized(capturedShorts) {
            capturedShorts.toShortArray()
        }
        if (shortsCopy.size < 4410) return null

        return withContext(Dispatchers.IO) {
            val vocalsDir = File(context.filesDir, "vocals").apply { mkdirs() }
            val wavFile = File(vocalsDir, "project_${projectId}_vocal.wav")
            val wavBytes = encodeMonoWav(shortsCopy, 44100)
            FileOutputStream(wavFile).use { it.write(wavBytes) }

            val floats = FloatArray(shortsCopy.size) { i -> shortsCopy[i] / 32768.0f }
            VocalRecordingResult(
                filePath = wavFile.absolutePath,
                decoded = DecodedAudio(samples = floats, sampleRate = 44100)
            )
        }
    }

    private fun encodeMonoWav(samples: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = samples.size * 2
        val out = ByteArrayOutputStream(44 + dataSize)
        fun ascii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        fun intLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun shortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        ascii("RIFF")
        intLE(36 + dataSize)
        ascii("WAVE")
        ascii("fmt ")
        intLE(16)
        shortLE(1)
        shortLE(1)
        intLE(sampleRate)
        intLE(sampleRate * 2)
        shortLE(2)
        shortLE(16)
        ascii("data")
        intLE(dataSize)
        for (s in samples) {
            shortLE(s.toInt())
        }
        return out.toByteArray()
    }
}
