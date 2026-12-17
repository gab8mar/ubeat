package com.ubeat.app

import com.ubeat.app.data.LoopCodec
import com.ubeat.app.model.PianoNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoopCodecTest {

    @Test
    fun activeStepsRoundTripsCleanly() {
        val original = mapOf(
            0 to setOf(0, 4, 8, 12),
            2 to setOf(1, 3, 15, 31)
        )
        val encoded = LoopCodec.encodeActiveSteps(original)
        val decoded = LoopCodec.decodeActiveSteps(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun pianoNotesRoundTripPreservesAllFields() {
        val notes = listOf(
            PianoNote(id = 10L, midiNote = 60, startStep = 0, durationSteps = 2, velocity = 0.85f),
            PianoNote(id = 11L, midiNote = 67, startStep = 8, durationSteps = 4, velocity = 1.0f)
        )
        val encoded = LoopCodec.encodePianoNotes(notes)
        val decoded = LoopCodec.decodePianoNotes(encoded)
        assertEquals(notes, decoded)
    }

    @Test
    fun timelineBlocksRoundTripAndCorruptInputIsSafe() {
        val blocks = listOf(0..1, 4..7, 12..15)
        val encoded = LoopCodec.encodeBlocks(blocks)
        assertEquals(blocks, LoopCodec.decodeBlocks(encoded))
        assertTrue(LoopCodec.decodeBlocks("").isEmpty())
        assertTrue(LoopCodec.decodeBlocks("invalid;foo-bar").isEmpty())
        assertTrue(LoopCodec.decodePianoNotes("bad").isEmpty())
        assertTrue(LoopCodec.decodeActiveSteps("x:y").isEmpty())
    }
}
