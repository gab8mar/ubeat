package com.ubeat.app

import com.ubeat.app.model.EditorMode
import com.ubeat.app.model.InstrumentCategory
import com.ubeat.app.model.defaultTimelineTracks
import org.junit.Assert.assertEquals
import org.junit.Test

class UbeatModelsTest {

    @Test
    fun instrumentCategoriesContainAllTenExpectedInstruments() {
        assertEquals(10, InstrumentCategory.entries.size)
        assertEquals(
            listOf("Drums", "Claps", "Snare", "Hi-Hat", "Bajo", "Piano", "Violín", "Synth", "Voces", "SFX"),
            InstrumentCategory.entries.map { it.displayName }
        )
    }

    @Test
    fun fromIdResolvesKnownInstrumentsAndFallsBackSafelyToDrums() {
        assertEquals(InstrumentCategory.PIANO, InstrumentCategory.fromId("piano"))
        assertEquals(InstrumentCategory.VIOLIN, InstrumentCategory.fromId("VIOLIN"))
        assertEquals(InstrumentCategory.DRUMS, InstrumentCategory.fromId(null))
        assertEquals(InstrumentCategory.DRUMS, InstrumentCategory.fromId("desconocido"))
    }

    @Test
    fun defaultEditorModesMatchInstrumentFamilies() {
        assertEquals(EditorMode.STEP_SEQUENCER, InstrumentCategory.DRUMS.defaultEditorMode)
        assertEquals(EditorMode.STEP_SEQUENCER, InstrumentCategory.CLAPS.defaultEditorMode)
        assertEquals(EditorMode.PIANO_ROLL, InstrumentCategory.PIANO.defaultEditorMode)
        assertEquals(EditorMode.PIANO_ROLL, InstrumentCategory.VIOLIN.defaultEditorMode)
    }

    @Test
    fun defaultTimelineTracksContainSevenOrderedTracks() {
        val tracks = defaultTimelineTracks()
        assertEquals(7, tracks.size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), tracks.map { it.number })
        assertEquals(InstrumentCategory.DRUMS, tracks.first().instrument)
        assertEquals(InstrumentCategory.SFX, tracks.last().instrument)
    }
}
