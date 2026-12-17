package com.ubeat.app.export

import com.ubeat.app.audio.AudioController
import com.ubeat.app.audio.DecodedAudio
import com.ubeat.app.audio.SoundSlot
import com.ubeat.app.model.InstrumentCategory
import com.ubeat.app.model.InstrumentLoop
import com.ubeat.app.model.STEPS_PER_BAR
import com.ubeat.app.model.TIMELINE_BARS
import com.ubeat.app.model.TimelineTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class OfflineMixdownEngine(
    private val audioController: AudioController
) {
    private data class ScheduledEvent(
        val startFrame: Long,
        val sample: DecodedAudio,
        val rateRatio: Double,
        val gain: Float
    )

    private class ActiveRenderVoice(
        val event: ScheduledEvent,
        var phase: Double = 0.0
    )

    suspend fun renderToMp3(
        outputFile: File,
        bpm: Int,
        bitrateKbps: Int,
        tracks: List<TimelineTrack>,
        loopsByInstrument: Map<InstrumentCategory, InstrumentLoop>,
        onProgress: (Float) -> Unit
    ): Boolean = withContext(Dispatchers.Default) {
        val sampleRate = 44100
        val safeBpm = bpm.coerceIn(60, 200)
        val stepSeconds = (60.0 / safeBpm) / 4.0
        val framesPerStep = stepSeconds * sampleRate

        val hasSolo = tracks.any { it.isSolo }
        val audibleTracks = tracks.filter { !it.isMuted && (!hasSolo || it.isSolo) }
        val maxActiveBar = audibleTracks
            .flatMap { it.blocks }
            .maxOfOrNull { it.last }
            ?.coerceIn(0, TIMELINE_BARS - 1) ?: 3
        val totalBars = max(4, maxActiveBar + 1)
        val totalSteps = totalBars * STEPS_PER_BAR
        val tailFrames = sampleRate // 1 segundo de cola limpia
        val totalFrames = (totalSteps * framesPerStep).toLong() + tailFrames

        val events = ArrayList<ScheduledEvent>()
        for (bar in 0 until totalBars) {
            for (stepInBar in 0 until STEPS_PER_BAR) {
                val globalStep = bar * STEPS_PER_BAR + stepInBar
                val startFrame = (globalStep * framesPerStep).toLong()

                audibleTracks.forEach { track ->
                    if (track.blocks.any { bar in it }) {
                        val loop = loopsByInstrument[track.instrument] ?: return@forEach
                        val loopStep = stepInBar % loop.stepCount.coerceAtLeast(16)
                        collectLoopEvents(
                            loop = loop,
                            step = loopStep,
                            startFrame = startFrame,
                            outputRate = sampleRate,
                            outEvents = events
                        )
                    }
                }
            }
        }
        events.sortBy { it.startFrame }

        val handle = audioController.engine.mp3Open(
            outputPath = outputFile.absolutePath,
            sampleRate = sampleRate,
            bitrateKbps = bitrateKbps
        )
        if (handle == 0L) {
            return@withContext false
        }

        val blockSize = 4096
        val leftBuf = FloatArray(blockSize)
        val rightBuf = FloatArray(blockSize)
        val activeVoices = ArrayList<ActiveRenderVoice>(32)
        var eventCursor = 0
        var frameCursor = 0L

        try {
            while (frameCursor < totalFrames) {
                val currentBlock = min(blockSize.toLong(), totalFrames - frameCursor).toInt()
                val blockEnd = frameCursor + currentBlock

                while (eventCursor < events.size && events[eventCursor].startFrame < blockEnd) {
                    activeVoices.add(ActiveRenderVoice(events[eventCursor]))
                    eventCursor++
                }

                leftBuf.fill(0f, 0, currentBlock)
                rightBuf.fill(0f, 0, currentBlock)

                val iterator = activeVoices.iterator()
                while (iterator.hasNext()) {
                    val voice = iterator.next()
                    val pcm = voice.event.sample.samples
                    val maxIdx = pcm.size - 1
                    if (maxIdx < 1) {
                        iterator.remove()
                        continue
                    }

                    val localStart = max(0L, voice.event.startFrame - frameCursor).toInt()
                    var finished = false
                    for (i in localStart until currentBlock) {
                        val idx = voice.phase.toInt()
                        if (idx >= maxIdx) {
                            finished = true
                            break
                        }
                        val frac = (voice.phase - idx).toFloat()
                        val s = (pcm[idx] + (pcm[idx + 1] - pcm[idx]) * frac) * voice.event.gain
                        leftBuf[i] += s
                        rightBuf[i] += s
                        voice.phase += voice.event.rateRatio
                    }
                    if (finished) {
                        iterator.remove()
                    }
                }

                for (i in 0 until currentBlock) {
                    val lx = leftBuf[i] * 0.9f
                    val rx = rightBuf[i] * 0.9f
                    leftBuf[i] = lx / (1.0f + abs(lx))
                    rightBuf[i] = rx / (1.0f + abs(rx))
                }

                val written = audioController.engine.mp3Write(handle, leftBuf, rightBuf, currentBlock)
                if (written < 0) {
                    audioController.engine.mp3Close(handle)
                    return@withContext false
                }

                frameCursor += currentBlock
                onProgress((frameCursor.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f))
            }

            audioController.engine.mp3Close(handle)
        } catch (_: Throwable) {
            audioController.engine.mp3Close(handle)
            false
        }
    }

    private fun collectLoopEvents(
        loop: InstrumentLoop,
        step: Int,
        startFrame: Long,
        outputRate: Int,
        outEvents: MutableList<ScheduledEvent>
    ) {
        val category = loop.instrument
        val vol = loop.volume

        loop.activeSteps.forEach { (lane, steps) ->
            if (step in steps) {
                val slot = SoundSlot.resolve(category, lane)
                val sample = audioController.getSample(slot.id) ?: return@forEach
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
                    else -> slot.rootMidi
                }
                val pitchRatio = 2.0.pow((midi - slot.rootMidi) / 12.0)
                val rateRatio = pitchRatio * (sample.sampleRate.toDouble() / outputRate.toDouble())
                val gain = (if (lane == 2) vol * 0.72f else vol) * 0.85f
                outEvents.add(ScheduledEvent(startFrame, sample, rateRatio, gain))
            }
        }

        loop.pianoNotes.forEach { note ->
            if (note.startStep == step) {
                val slot = SoundSlot.resolve(category, 0)
                val sample = audioController.getSample(slot.id) ?: return@forEach
                val pitchRatio = 2.0.pow((note.midiNote - slot.rootMidi) / 12.0)
                val rateRatio = pitchRatio * (sample.sampleRate.toDouble() / outputRate.toDouble())
                val gain = (vol * note.velocity).coerceIn(0f, 1f) * 0.85f
                outEvents.add(ScheduledEvent(startFrame, sample, rateRatio, gain))
            }
        }
    }
}
