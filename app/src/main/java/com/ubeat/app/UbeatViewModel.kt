package com.ubeat.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ubeat.app.audio.AudioController
import com.ubeat.app.audio.LoopSequencer
import com.ubeat.app.model.EditorMode
import com.ubeat.app.model.InstrumentCategory
import com.ubeat.app.model.InstrumentLoop
import com.ubeat.app.model.MusicalScale
import com.ubeat.app.model.PianoNote
import com.ubeat.app.model.defaultLoopsByInstrument
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

data class UbeatUiState(
    val selectedInstrument: InstrumentCategory = InstrumentCategory.DRUMS,
    val editorMode: EditorMode = EditorMode.STEP_SEQUENCER,
    val bpm: Int = 120,
    val selectedScale: MusicalScale = MusicalScale.C_MAJOR,
    val noteDurationSteps: Int = 1,
    val loopsByInstrument: Map<InstrumentCategory, InstrumentLoop> = defaultLoopsByInstrument()
) {
    val currentLoop: InstrumentLoop
        get() = loopsByInstrument[selectedInstrument] ?: InstrumentLoop(selectedInstrument)
}

class UbeatViewModel(
    val audioController: AudioController
) : ViewModel() {

    private val sequencer = LoopSequencer()
    private val noteIdGenerator = AtomicLong(1000L)

    private val _uiState = MutableStateFlow(UbeatUiState())
    val uiState: StateFlow<UbeatUiState> = _uiState.asStateFlow()

    val isPlaying: StateFlow<Boolean> = sequencer.isPlaying
    val currentStep: StateFlow<Int> = sequencer.currentStep
    val audioReady: StateFlow<Boolean> = audioController.isReady
    val backendLabel: StateFlow<String> = audioController.backendLabel

    fun selectInstrument(category: InstrumentCategory) {
        _uiState.update { state ->
            val loop = state.loopsByInstrument[category] ?: InstrumentLoop(category)
            state.copy(
                selectedInstrument = category,
                editorMode = loop.editorMode
            )
        }
        audioController.previewInstrument(category)
    }

    fun previewInstrument(category: InstrumentCategory) {
        audioController.previewInstrument(category)
    }

    fun setEditorMode(mode: EditorMode) {
        _uiState.update { state ->
            val current = state.currentLoop.copy(editorMode = mode)
            state.copy(
                editorMode = mode,
                loopsByInstrument = state.loopsByInstrument + (state.selectedInstrument to current)
            )
        }
    }

    fun setStepCount(stepCount: Int) {
        val clamped = if (stepCount >= 32) 32 else 16
        updateCurrentLoop { loop ->
            loop.copy(stepCount = clamped)
        }
    }

    fun setInstrumentVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        updateCurrentLoop { loop -> loop.copy(volume = clamped) }
    }

    fun toggleStep(lane: Int, step: Int) {
        var activated = false
        updateCurrentLoop { loop ->
            val existing = loop.activeSteps[lane].orEmpty()
            val updatedLane = if (step in existing) {
                existing - step
            } else {
                activated = true
                existing + step
            }
            loop.copy(activeSteps = loop.activeSteps + (lane to updatedLane))
        }
        if (activated) {
            triggerStepNote(
                category = _uiState.value.selectedInstrument,
                lane = lane,
                volume = _uiState.value.currentLoop.volume
            )
        }
    }

    fun togglePianoNote(midiNote: Int, startStep: Int) {
        var added = false
        val duration = _uiState.value.noteDurationSteps
        updateCurrentLoop { loop ->
            val existing = loop.pianoNotes.firstOrNull {
                it.midiNote == midiNote && it.startStep == startStep
            }
            val updatedNotes = if (existing != null) {
                loop.pianoNotes.filterNot { it.id == existing.id }
            } else {
                added = true
                loop.pianoNotes + PianoNote(
                    id = noteIdGenerator.incrementAndGet(),
                    midiNote = midiNote,
                    startStep = startStep,
                    durationSteps = duration
                )
            }
            loop.copy(pianoNotes = updatedNotes)
        }
        if (added) {
            audioController.trigger(
                category = _uiState.value.selectedInstrument,
                midiNote = midiNote,
                velocity = _uiState.value.currentLoop.volume,
                lane = 0
            )
        }
    }

    fun previewMidiNote(midiNote: Int, lane: Int = 0) {
        audioController.trigger(
            category = _uiState.value.selectedInstrument,
            midiNote = midiNote,
            velocity = _uiState.value.currentLoop.volume,
            lane = lane
        )
    }

    fun clearCurrentLoop() {
        updateCurrentLoop { loop ->
            loop.copy(activeSteps = emptyMap(), pianoNotes = emptyList())
        }
    }

    fun setBpm(bpm: Int) {
        val clamped = bpm.coerceIn(LoopSequencer.MIN_BPM, LoopSequencer.MAX_BPM)
        sequencer.setBpm(clamped)
        _uiState.update { it.copy(bpm = clamped) }
    }

    fun selectScale(scale: MusicalScale) {
        _uiState.update { it.copy(selectedScale = scale) }
    }

    fun setNoteDurationSteps(steps: Int) {
        val clamped = steps.coerceIn(1, 4)
        _uiState.update { it.copy(noteDurationSteps = clamped) }
    }

    fun togglePlayStop() {
        if (sequencer.isPlaying.value) {
            stopPlayback()
        } else {
            sequencer.setBpm(_uiState.value.bpm)
            sequencer.startLoop(
                scope = viewModelScope,
                stepCountProvider = { _uiState.value.currentLoop.stepCount },
                onStep = { step ->
                    playStepForCurrentLoop(step)
                }
            )
        }
    }

    fun stopPlayback() {
        sequencer.stop(resetStep = true)
        audioController.stopAll()
    }

    private fun playStepForCurrentLoop(step: Int) {
        val loop = _uiState.value.currentLoop
        val category = loop.instrument
        val vol = loop.volume

        loop.activeSteps.forEach { (lane, steps) ->
            if (step in steps) {
                triggerStepNote(category, lane, vol)
            }
        }

        loop.pianoNotes.forEach { note ->
            if (note.startStep == step) {
                audioController.trigger(
                    category = category,
                    midiNote = note.midiNote,
                    velocity = (vol * note.velocity).coerceIn(0f, 1f),
                    lane = 0
                )
            }
        }
    }

    private fun triggerStepNote(category: InstrumentCategory, lane: Int, volume: Float) {
        val midi = when (category) {
            InstrumentCategory.BASS -> when (lane) {
                1 -> 40
                2 -> 43
                3 -> 48
                else -> 36
            }
            InstrumentCategory.PIANO,
            InstrumentCategory.VIOLIN,
            InstrumentCategory.SYNTH -> when (lane) {
                1 -> 64
                2 -> 67
                3 -> 72
                else -> 60
            }
            else -> 60
        }
        val vel = when (lane) {
            2 -> volume * 0.72f
            else -> volume
        }
        audioController.trigger(category = category, midiNote = midi, velocity = vel, lane = lane)
    }

    private fun updateCurrentLoop(transform: (InstrumentLoop) -> InstrumentLoop) {
        _uiState.update { state ->
            val current = state.currentLoop
            val updated = transform(current)
            state.copy(loopsByInstrument = state.loopsByInstrument + (state.selectedInstrument to updated))
        }
    }

    override fun onCleared() {
        stopPlayback()
        super.onCleared()
    }

    class Factory(private val audioController: AudioController) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return UbeatViewModel(audioController) as T
        }
    }
}
