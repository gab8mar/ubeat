package com.ubeat.app.audio

class NativeAudioEngine {

    private val libraryLoaded: Boolean = try {
        System.loadLibrary("ubeat_audio")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    fun isLibraryAvailable(): Boolean = libraryLoaded

    fun start(): Boolean = if (libraryLoaded) nativeStart() else false

    fun stop() {
        if (libraryLoaded) nativeStop()
    }

    fun setMaxPolyphony(polyphony: Int) {
        if (libraryLoaded) nativeSetMaxPolyphony(polyphony)
    }

    fun loadSample(sampleId: Int, pcmData: FloatArray, sampleRate: Int, rootMidi: Int) {
        if (libraryLoaded && pcmData.isNotEmpty()) {
            nativeLoadSample(sampleId, pcmData, sampleRate, rootMidi)
        }
    }

    fun noteOn(sampleId: Int, midiNote: Int, velocity: Float, pan: Float = 0f) {
        if (libraryLoaded) {
            nativeNoteOn(sampleId, midiNote, velocity, pan)
        }
    }

    fun noteOff(sampleId: Int, midiNote: Int) {
        if (libraryLoaded) {
            nativeNoteOff(sampleId, midiNote)
        }
    }

    fun stopAll() {
        if (libraryLoaded) nativeStopAll()
    }

    fun getSampleRate(): Int = if (libraryLoaded) nativeGetSampleRate() else 44100

    fun getBackendName(): String = if (libraryLoaded) nativeGetBackendName() else "JVM"

    fun getActiveVoices(): Int = if (libraryLoaded) nativeGetActiveVoices() else 0

    fun processVoice(pcmData: FloatArray, sampleRate: Int, presetId: Int, bpm: Float): FloatArray {
        if (!libraryLoaded || pcmData.isEmpty()) return pcmData
        return nativeProcessVoice(pcmData, sampleRate, presetId, bpm) ?: pcmData
    }

    private external fun nativeStart(): Boolean
    private external fun nativeStop()
    private external fun nativeSetMaxPolyphony(polyphony: Int)
    private external fun nativeLoadSample(sampleId: Int, pcmData: FloatArray, sampleRate: Int, rootMidi: Int)
    private external fun nativeNoteOn(sampleId: Int, midiNote: Int, velocity: Float, pan: Float)
    private external fun nativeNoteOff(sampleId: Int, midiNote: Int)
    private external fun nativeStopAll()
    private external fun nativeGetSampleRate(): Int
    private external fun nativeGetBackendName(): String
    private external fun nativeGetActiveVoices(): Int
    private external fun nativeProcessVoice(
        inputPcm: FloatArray,
        sampleRate: Int,
        presetId: Int,
        bpm: Float
    ): FloatArray?
}
