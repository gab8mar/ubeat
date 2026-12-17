package com.ubeat.app.data

import com.ubeat.app.model.PianoNote

object LoopCodec {

    fun encodeActiveSteps(stepsByLane: Map<Int, Set<Int>>): String {
        if (stepsByLane.isEmpty()) return ""
        return stepsByLane.entries
            .filter { it.value.isNotEmpty() }
            .sortedBy { it.key }
            .joinToString(";") { (lane, steps) ->
                val sortedSteps = steps.sorted().joinToString(",")
                "$lane:$sortedSteps"
            }
    }

    fun decodeActiveSteps(encoded: String): Map<Int, Set<Int>> {
        if (encoded.isBlank()) return emptyMap()
        val result = LinkedHashMap<Int, Set<Int>>()
        encoded.split(";").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val lane = parts[0].toIntOrNull()
                if (lane != null) {
                    val steps = parts[1]
                        .split(",")
                        .mapNotNull { it.toIntOrNull() }
                        .filter { it in 0..31 }
                        .toSet()
                    if (steps.isNotEmpty()) {
                        result[lane] = steps
                    }
                }
            }
        }
        return result
    }

    fun encodePianoNotes(notes: List<PianoNote>): String {
        if (notes.isEmpty()) return ""
        return notes.joinToString(";") { note ->
            "${note.id},${note.midiNote},${note.startStep},${note.durationSteps},${note.velocity}"
        }
    }

    fun decodePianoNotes(encoded: String): List<PianoNote> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split(";").mapNotNull { token ->
            val parts = token.split(",")
            if (parts.size >= 4) {
                val id = parts[0].toLongOrNull() ?: return@mapNotNull null
                val midi = parts[1].toIntOrNull() ?: return@mapNotNull null
                val start = parts[2].toIntOrNull() ?: return@mapNotNull null
                val dur = parts[3].toIntOrNull() ?: 1
                val vel = parts.getOrNull(4)?.toFloatOrNull() ?: 0.9f
                PianoNote(
                    id = id,
                    midiNote = midi.coerceIn(24, 108),
                    startStep = start.coerceIn(0, 31),
                    durationSteps = dur.coerceIn(1, 8),
                    velocity = vel.coerceIn(0f, 1f)
                )
            } else {
                null
            }
        }
    }

    fun encodeBlocks(blocks: List<IntRange>): String {
        if (blocks.isEmpty()) return ""
        return blocks.joinToString(";") { "${it.first}-${it.last}" }
    }

    fun decodeBlocks(encoded: String): List<IntRange> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split(";").mapNotNull { token ->
            val parts = token.split("-")
            if (parts.size == 2) {
                val start = parts[0].toIntOrNull() ?: return@mapNotNull null
                val end = parts[1].toIntOrNull() ?: return@mapNotNull null
                if (start <= end) start..end else end..start
            } else {
                null
            }
        }
    }
}
