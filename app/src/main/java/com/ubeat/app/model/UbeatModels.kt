package com.ubeat.app.model

enum class EditorMode(val label: String) {
    STEP_SEQUENCER("Cuadritos"),
    PIANO_ROLL("Piano Roll")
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

    companion object {
        fun fromId(id: String?): InstrumentCategory {
            if (id.isNullOrBlank()) return DRUMS
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DRUMS
        }
    }
}

data class TimelineTrackPreview(
    val number: Int,
    val instrument: InstrumentCategory,
    val roleLabel: String,
    val blocks: List<IntRange>,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false
)

fun defaultTimelineTracks(): List<TimelineTrackPreview> = listOf(
    TimelineTrackPreview(
        number = 1,
        instrument = InstrumentCategory.DRUMS,
        roleLabel = "Bombo / base rítmica",
        blocks = listOf(0..1, 2..3, 4..5, 6..7)
    ),
    TimelineTrackPreview(
        number = 2,
        instrument = InstrumentCategory.CLAPS,
        roleLabel = "Acentos y palmas",
        blocks = listOf(0..1, 2..3, 4..5, 6..7)
    ),
    TimelineTrackPreview(
        number = 3,
        instrument = InstrumentCategory.SNARE,
        roleLabel = "Caja / redoble",
        blocks = listOf(1..2, 5..6)
    ),
    TimelineTrackPreview(
        number = 4,
        instrument = InstrumentCategory.VIOLIN,
        roleLabel = "Arreglo melódico",
        blocks = listOf(2..5)
    ),
    TimelineTrackPreview(
        number = 5,
        instrument = InstrumentCategory.PIANO,
        roleLabel = "Acordes y armonía",
        blocks = listOf(0..3, 4..7)
    ),
    TimelineTrackPreview(
        number = 6,
        instrument = InstrumentCategory.VOCALS,
        roleLabel = "Tomas vocales",
        blocks = listOf(3..5)
    ),
    TimelineTrackPreview(
        number = 7,
        instrument = InstrumentCategory.SFX,
        roleLabel = "Impactos y risers",
        blocks = listOf(0..0, 4..4)
    )
)
