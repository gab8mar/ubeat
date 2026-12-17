package com.ubeat.app.audio

import android.content.Context
import com.ubeat.app.model.InstrumentCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class AudioController {

    val engine = NativeAudioEngine()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val loadedSamples = ConcurrentHashMap<Int, DecodedAudio>()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _backendLabel = MutableStateFlow("Oboe")
    val backendLabel: StateFlow<String> = _backendLabel.asStateFlow()

    private val _maxPolyphony = MutableStateFlow(32)
    val maxPolyphony: StateFlow<Int> = _maxPolyphony.asStateFlow()

    @Volatile
    private var basePackLoaded = false

    fun start(context: Context) {
        val appContext = context.applicationContext
        val polyphony = EmbeddedSoundPack.computeAdaptivePolyphony(appContext)
        _maxPolyphony.value = polyphony
        engine.setMaxPolyphony(polyphony)

        val started = engine.start()
        _backendLabel.value = engine.getBackendName()

        if (!basePackLoaded) {
            scope.launch {
                val map = EmbeddedSoundPack.loadIntoEngine(appContext, engine)
                loadedSamples.putAll(map)
                basePackLoaded = map.isNotEmpty()
                _isReady.value = started && basePackLoaded
            }
        } else {
            _isReady.value = started
        }
    }

    fun stop() {
        engine.stopAll()
        engine.stop()
    }

    fun previewInstrument(category: InstrumentCategory) {
        val defaultMidi = if (category == InstrumentCategory.BASS) 36 else 60
        trigger(category = category, midiNote = defaultMidi, velocity = 0.9f, lane = 0)
    }

    fun trigger(
        category: InstrumentCategory,
        midiNote: Int = 60,
        velocity: Float = 0.9f,
        lane: Int = 0,
        pan: Float = 0f
    ) {
        val slot = SoundSlot.resolve(category, lane)
        val effectiveMidi = when (category) {
            InstrumentCategory.DRUMS,
            InstrumentCategory.CLAPS,
            InstrumentCategory.SNARE,
            InstrumentCategory.HI_HAT,
            InstrumentCategory.SFX -> slot.rootMidi
            else -> midiNote
        }
        engine.noteOn(slot.id, effectiveMidi, velocity, pan)
    }

    fun triggerSlot(slotId: Int, midiNote: Int, velocity: Float = 0.9f, pan: Float = 0f) {
        engine.noteOn(slotId, midiNote, velocity, pan)
    }

    fun updateSample(slotId: Int, decoded: DecodedAudio, rootMidi: Int = 60) {
        loadedSamples[slotId] = decoded
        engine.loadSample(slotId, decoded.samples, decoded.sampleRate, rootMidi)
    }

    fun getSample(slotId: Int): DecodedAudio? = loadedSamples[slotId]

    fun stopAll() {
        engine.stopAll()
    }
}
