package com.ubeat.app.model

enum class EditorMode(val label: String) {
    STEP_SEQUENCER("Cuadritos"),
    PIANO_ROLL("Piano Roll")
}

enum class VocalPreset(val id: Int, val label: String) {
    NONE(0, "Original"),
    REVERB(1, "Reverb"),
    ECHO_DELAY(2, "Echo / Delay"),
    AUTOTUNE_PITCH(3, "Autotune / Pitch"),
    DEEP_VOICE(4, "Voz Grave"),
    CHIPMUNK(5, "Ardilla"),
    ROBOT_RADIO(6, "Robot / Radio");

    companion object {
        fun fromName(name: String?): VocalPreset {
            if (name.isNullOrBlank()) return NONE
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NONE
        }
    }
}

enum class MusicalScale(
    val displayName: String,
    private val pitchClasses: Set<Int>
) {
    NONE("Libre", (0..11).toSet()),
    C_MAJOR("Do Mayor", setOf(0, 2, 4, 5, 7, 9, 11)),
    A_MINOR("La Menor", setOf(9, 11, 0, 2, 4, 5, 7)),
    PENTATONIC_MAJOR("Pent. Mayor", setOf(0, 2, 4, 7, 9)),
    PENTATONIC_MINOR("Pent. Menor", setOf(0, 3, 5, 7, 10)),
    D_DORIAN("Re Dórico", setOf(2, 4, 5, 7, 9, 11, 0));

    fun containsMidi(midiNote: Int): Boolean {
        val pc = ((midiNote % 12) + 12) % 12
        return pc in pitchClasses
    }
}

data class PianoNote(
    val id: Long,
    val midiNote: Int,
    val startStep: Int,
    val durationSteps: Int = 1,
    val velocity: Float = 0.9f
)

data class InstrumentLoop(
    val instrument: InstrumentCategory,
    val editorMode: EditorMode = instrument.defaultEditorMode,
    val stepCount: Int = 16,
    val volume: Float = 0.85f,
    val activeSteps: Map<Int, Set<Int>> = emptyMap(),
    val pianoNotes: List<PianoNote> = emptyList()
) {
    fun hasContent(): Boolean =
        activeSteps.values.any { it.isNotEmpty() } || pianoNotes.isNotEmpty()
}

enum class InstrumentCategory(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val defaultEditorMode: EditorMode,
    val usesCoralAccent: Boolean
) {
    DRUMS(
        id = "drums",
        displayName = "Drums",
        subtitle = "Bombo y base rítmica",
        defaultEditorMode = EditorMode.STEP_SEQUENCER,
        usesCoralAccent = false
    ),
    CLAPS(
        id = "claps",
        displayName = "Claps",
        subtitle = "Palmas y acentos",
        defaultEditorMode = EditorMode.STEP_SEQUENCER,
        usesCoralAccent = true
    ),
    SNARE(
        id = "snare",
        displayName = "Snare",
        subtitle = "Caja y redobles",
        defaultEditorMode = EditorMode.STEP_SEQUENCER,
        usesCoralAccent = false
    ),
    HI_HAT(
        id = "hi_hat",
        displayName = "Hi-Hat",
        subtitle = "Platillos rápidos",
        defaultEditorMode = EditorMode.STEP_SEQUENCER,
        usesCoralAccent = false
    ),
    BASS(
        id = "bass",
        displayName = "Bajo",
        subtitle = "Graves y groove",
        defaultEditorMode = EditorMode.PIANO_ROLL,
        usesCoralAccent = false
    ),
    PIANO(
        id = "piano",
        displayName = "Piano",
        subtitle = "Acordes y armonía",
        defaultEditorMode = EditorMode.PIANO_ROLL,
        usesCoralAccent = false
    ),
    VIOLIN(
        id = "violin",
        displayName = "Violín",
        subtitle = "Melodía expresiva",
        defaultEditorMode = EditorMode.PIANO_ROLL,
        usesCoralAccent = true
    ),
    SYNTH(
        id = "synth",
        displayName = "Synth",
        subtitle = "Leads y texturas",
        defaultEditorMode = EditorMode.PIANO_ROLL,
        usesCoralAccent = false
    ),
    VOCALS(
        id = "vocals",
        displayName = "Voces",
        subtitle = "Tomas y efectos",
        defaultEditorMode = EditorMode.STEP_SEQUENCER,
        usesCoralAccent = true
    ),
    SFX(
        id = "sfx",
        displayName = "SFX",
        subtitle = "Impactos y risers",
        defaultEditorMode = EditorMode.STEP_SEQUENCER,
        usesCoralAccent = true
    );

    fun stepLaneLabels(): List<String> = when (this) {
        DRUMS -> listOf("Bombo", "Caja", "Hi-Hat", "Tom")
        HI_HAT -> listOf("Cerrado", "Abierto", "Acento", "Redoble")
        SFX -> listOf("Impacto", "Riser", "Suave", "Final")
        VOCALS -> listOf("Toma 1", "Acento", "Eco", "Corte")
        else -> listOf("Fuerte", "Medio", "Suave", "Octava")
    }

    fun pianoRollMidiNotesDescending(): List<Int> = when (this) {
        BASS -> (55 downTo 36).toList() // G3 .. C2
        else -> (72 downTo 53).toList() // C5 .. F3
    }

    companion object {
        fun fromId(id: String?): InstrumentCategory {
            if (id.isNullOrBlank()) return DRUMS
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DRUMS
        }
    }
}

private val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

fun midiNoteName(midiNote: Int): String {
    val pc = ((midiNote % 12) + 12) % 12
    val octave = (midiNote / 12) - 1
    return "${NOTE_NAMES[pc]}$octave"
}

fun isBlackKey(midiNote: Int): Boolean {
    return when (((midiNote % 12) + 12) % 12) {
        1, 3, 6, 8, 10 -> true
        else -> false
    }
}

fun defaultLoopsByInstrument(): Map<InstrumentCategory, InstrumentLoop> {
    val map = LinkedHashMap<InstrumentCategory, InstrumentLoop>()
    for (category in InstrumentCategory.entries) {
        map[category] = when (category) {
            InstrumentCategory.DRUMS -> InstrumentLoop(
                instrument = category,
                activeSteps = mapOf(
                    0 to setOf(0, 4, 8, 12),
                    1 to setOf(4, 12),
                    2 to setOf(0, 2, 4, 6, 8, 10, 12, 14)
                )
            )
            InstrumentCategory.CLAPS -> InstrumentLoop(
                instrument = category,
                activeSteps = mapOf(0 to setOf(4, 12))
            )
            InstrumentCategory.PIANO -> InstrumentLoop(
                instrument = category,
                pianoNotes = listOf(
                    PianoNote(1L, 60, 0, 2),
                    PianoNote(2L, 64, 4, 2),
                    PianoNote(3L, 67, 8, 2),
                    PianoNote(4L, 72, 12, 2)
                )
            )
            else -> InstrumentLoop(instrument = category)
        }
    }
    return map
}

const val TIMELINE_BARS = 16
const val STEPS_PER_BAR = 16

data class TimelineTrack(
    val number: Int,
    val instrument: InstrumentCategory,
    val roleLabel: String,
    val blocks: List<IntRange>,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val vocalFilePath: String? = null,
    val vocalPreset: String = "NONE"
)

fun defaultTimelineTracks(): List<TimelineTrack> = listOf(
    TimelineTrack(
        number = 1,
        instrument = InstrumentCategory.DRUMS,
        roleLabel = "Bombo / base rítmica",
        blocks = listOf(0..1, 2..3, 4..5, 6..7)
    ),
    TimelineTrack(
        number = 2,
        instrument = InstrumentCategory.CLAPS,
        roleLabel = "Acentos y palmas",
        blocks = listOf(0..1, 2..3, 4..5, 6..7)
    ),
    TimelineTrack(
        number = 3,
        instrument = InstrumentCategory.SNARE,
        roleLabel = "Caja / redoble",
        blocks = listOf(1..2, 5..6)
    ),
    TimelineTrack(
        number = 4,
        instrument = InstrumentCategory.VIOLIN,
        roleLabel = "Arreglo melódico",
        blocks = listOf(2..5)
    ),
    TimelineTrack(
        number = 5,
        instrument = InstrumentCategory.PIANO,
        roleLabel = "Acordes y armonía",
        blocks = listOf(0..3, 4..7)
    ),
    TimelineTrack(
        number = 6,
        instrument = InstrumentCategory.VOCALS,
        roleLabel = "Tomas vocales",
        blocks = listOf(3..5)
    ),
    TimelineTrack(
        number = 7,
        instrument = InstrumentCategory.SFX,
        roleLabel = "Impactos y risers",
        blocks = listOf(0..0, 4..4)
    )
)
