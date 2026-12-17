package com.ubeat.app

import com.ubeat.app.audio.LoopSequencer
import com.ubeat.app.model.MusicalScale
import com.ubeat.app.model.isBlackKey
import com.ubeat.app.model.midiNoteName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicalScaleTest {

    @Test
    fun cMajorContainsNaturalsAndExcludesAccidentals() {
        assertTrue(MusicalScale.C_MAJOR.containsMidi(60)) // C4
        assertTrue(MusicalScale.C_MAJOR.containsMidi(64)) // E4
        assertTrue(MusicalScale.C_MAJOR.containsMidi(67)) // G4
        assertFalse(MusicalScale.C_MAJOR.containsMidi(61)) // C#4
        assertFalse(MusicalScale.C_MAJOR.containsMidi(66)) // F#4
    }

    @Test
    fun noneScaleAllowsAllChromaticNotes() {
        for (midi in 36..72) {
            assertTrue(MusicalScale.NONE.containsMidi(midi))
        }
    }

    @Test
    fun pentatonicMinorMatchesExpectedDegrees() {
        assertTrue(MusicalScale.PENTATONIC_MINOR.containsMidi(60)) // C
        assertTrue(MusicalScale.PENTATONIC_MINOR.containsMidi(63)) // D#
        assertTrue(MusicalScale.PENTATONIC_MINOR.containsMidi(65)) // F
        assertTrue(MusicalScale.PENTATONIC_MINOR.containsMidi(67)) // G
        assertTrue(MusicalScale.PENTATONIC_MINOR.containsMidi(70)) // A#
        assertFalse(MusicalScale.PENTATONIC_MINOR.containsMidi(62)) // D
    }

    @Test
    fun midiHelpersAndStepDurationAreAccurate() {
        assertEquals("C4", midiNoteName(60))
        assertEquals("C#4", midiNoteName(61))
        assertFalse(isBlackKey(60))
        assertTrue(isBlackKey(61))
        assertEquals(125_000_000L, LoopSequencer.stepDurationNanos(120))
    }
}
