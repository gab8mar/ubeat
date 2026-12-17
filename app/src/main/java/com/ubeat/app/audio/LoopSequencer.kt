package com.ubeat.app.audio

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LoopSequencer {

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentStep = MutableStateFlow(-1)
    val currentStep: StateFlow<Int> = _currentStep.asStateFlow()

    private val _bpm = MutableStateFlow(120)
    val bpm: StateFlow<Int> = _bpm.asStateFlow()

    private var playbackJob: Job? = null

    fun setBpm(newBpm: Int) {
        _bpm.value = newBpm.coerceIn(MIN_BPM, MAX_BPM)
    }

    fun startLoop(
        scope: CoroutineScope,
        stepCountProvider: () -> Int,
        onStep: (step: Int) -> Unit
    ) {
        stop(resetStep = false)
        _isPlaying.value = true
        playbackJob = scope.launch(Dispatchers.Default) {
            var step = 0
            var nextStepAtNs = System.nanoTime()
            while (isActive) {
                val totalSteps = stepCountProvider().coerceAtLeast(16)
                val normalizedStep = step % totalSteps
                _currentStep.value = normalizedStep
                onStep(normalizedStep)

                val stepDuration = stepDurationNanos(_bpm.value)
                nextStepAtNs += stepDuration
                val waitNs = nextStepAtNs - System.nanoTime()
                if (waitNs > 1_000_000L) {
                    delay(waitNs / 1_000_000L)
                } else {
                    if (waitNs < -stepDuration * 2) {
                        nextStepAtNs = System.nanoTime()
                    }
                    delay(1L)
                }
                step = (normalizedStep + 1) % totalSteps
            }
        }
    }

    fun stop(resetStep: Boolean = true) {
        playbackJob?.cancel()
        playbackJob = null
        _isPlaying.value = false
        if (resetStep) {
            _currentStep.value = -1
        }
    }

    companion object {
        const val MIN_BPM = 60
        const val MAX_BPM = 200

        fun stepDurationNanos(bpm: Int): Long {
            val safeBpm = bpm.coerceIn(MIN_BPM, MAX_BPM)
            return ((60_000_000_000.0 / safeBpm) / 4.0).toLong()
        }
    }
}
