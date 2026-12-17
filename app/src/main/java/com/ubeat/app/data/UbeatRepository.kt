package com.ubeat.app.data

import com.ubeat.app.data.dao.UbeatDao
import com.ubeat.app.data.entity.DownloadedPackEntity
import com.ubeat.app.data.entity.ProjectEntity
import com.ubeat.app.data.entity.TrackEntity
import com.ubeat.app.model.EditorMode
import com.ubeat.app.model.InstrumentCategory
import com.ubeat.app.model.InstrumentLoop
import com.ubeat.app.model.MusicalScale
import com.ubeat.app.model.TimelineTrack
import com.ubeat.app.model.defaultLoopsByInstrument
import com.ubeat.app.model.defaultTimelineTracks
import kotlinx.coroutines.flow.Flow

data class LoadedProject(
    val project: ProjectEntity,
    val tracks: List<TimelineTrack>,
    val loops: Map<InstrumentCategory, InstrumentLoop>
)

class UbeatRepository(private val dao: UbeatDao) {

    fun observeRecentProjects(): Flow<List<ProjectEntity>> = dao.observeProjects()

    fun observeDownloadedPacks(): Flow<List<DownloadedPackEntity>> = dao.observeDownloadedPacks()

    suspend fun upsertDownloadedPack(pack: DownloadedPackEntity) {
        dao.upsertDownloadedPack(pack)
    }

    suspend fun deleteDownloadedPack(packId: String) {
        dao.deleteDownloadedPack(packId)
    }

    suspend fun loadOrCreateInitialProject(): LoadedProject {
        val latest = dao.getLatestProject()
        if (latest != null) {
            loadProject(latest.id)?.let { return it }
        }
        return createNewProject("Mi Primer Beat")
    }

    suspend fun createNewProject(name: String): LoadedProject {
        val now = System.currentTimeMillis()
        val projectId = dao.insertProject(
            ProjectEntity(
                name = name.ifBlank { "Nuevo Beat" },
                bpm = 120,
                selectedScaleName = MusicalScale.C_MAJOR.name,
                updatedAtMillis = now
            )
        )
        val defaultTracks = defaultTimelineTracks()
        val defaultLoops = defaultLoopsByInstrument()
        val entities = buildTrackEntities(projectId, defaultTracks, defaultLoops)
        dao.replaceTracksForProject(projectId, entities)

        val project = dao.getProjectById(projectId) ?: ProjectEntity(
            id = projectId,
            name = name,
            bpm = 120,
            selectedScaleName = MusicalScale.C_MAJOR.name,
            updatedAtMillis = now
        )
        return LoadedProject(
            project = project,
            tracks = defaultTracks,
            loops = defaultLoops
        )
    }

    suspend fun loadProject(projectId: Long): LoadedProject? {
        val project = dao.getProjectById(projectId) ?: return null
        val trackEntities = dao.getTracksForProject(projectId)
        val loops = defaultLoopsByInstrument().toMutableMap()
        val tracks = ArrayList<TimelineTrack>()

        for (entity in trackEntities) {
            val category = InstrumentCategory.fromId(entity.instrumentId)
            val mode = EditorMode.entries.firstOrNull { it.name == entity.editorModeName }
                ?: category.defaultEditorMode
            val activeSteps = LoopCodec.decodeActiveSteps(entity.activeStepsData)
            val pianoNotes = LoopCodec.decodePianoNotes(entity.pianoNotesData)
            val blocks = LoopCodec.decodeBlocks(entity.blocksData)

            loops[category] = InstrumentLoop(
                instrument = category,
                editorMode = mode,
                stepCount = if (entity.stepCount >= 32) 32 else 16,
                volume = entity.volume.coerceIn(0f, 1f),
                activeSteps = activeSteps,
                pianoNotes = pianoNotes
            )

            if (entity.trackNumber <= 7 || blocks.isNotEmpty() || activeSteps.isNotEmpty() || pianoNotes.isNotEmpty()) {
                tracks.add(
                    TimelineTrack(
                        number = entity.trackNumber,
                        instrument = category,
                        roleLabel = entity.roleLabel,
                        blocks = blocks,
                        isMuted = entity.isMuted,
                        isSolo = entity.isSolo,
                        vocalFilePath = entity.vocalFilePath,
                        vocalPreset = entity.vocalPreset
                    )
                )
            }
        }

        val resolvedTracks = if (tracks.isEmpty()) defaultTimelineTracks() else tracks.sortedBy { it.number }
        return LoadedProject(
            project = project,
            tracks = resolvedTracks,
            loops = loops
        )
    }

    suspend fun saveProjectState(
        projectId: Long,
        name: String,
        bpm: Int,
        scale: MusicalScale,
        tracks: List<TimelineTrack>,
        loops: Map<InstrumentCategory, InstrumentLoop>
    ) {
        if (projectId <= 0L) return
        val updated = ProjectEntity(
            id = projectId,
            name = name.ifBlank { "Mi Beat" },
            bpm = bpm.coerceIn(60, 200),
            selectedScaleName = scale.name,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.updateProject(updated)
        val entities = buildTrackEntities(projectId, tracks, loops)
        dao.replaceTracksForProject(projectId, entities)
    }

    suspend fun deleteProject(projectId: Long) {
        dao.deleteProjectById(projectId)
    }

    private fun buildTrackEntities(
        projectId: Long,
        tracks: List<TimelineTrack>,
        loops: Map<InstrumentCategory, InstrumentLoop>
    ): List<TrackEntity> {
        val byInstrument = tracks.associateBy { it.instrument }
        val result = ArrayList<TrackEntity>()
        var nextNumber = (tracks.maxOfOrNull { it.number } ?: 0) + 1

        tracks.forEach { track ->
            val loop = loops[track.instrument] ?: InstrumentLoop(track.instrument)
            result.add(toTrackEntity(projectId, track, loop))
        }

        InstrumentCategory.entries.forEach { category ->
            if (category !in byInstrument) {
                val loop = loops[category] ?: InstrumentLoop(category)
                if (loop.hasContent()) {
                    val extraTrack = TimelineTrack(
                        number = nextNumber++,
                        instrument = category,
                        roleLabel = category.subtitle,
                        blocks = listOf(0..3)
                    )
                    result.add(toTrackEntity(projectId, extraTrack, loop))
                }
            }
        }
        return result
    }

    private fun toTrackEntity(
        projectId: Long,
        track: TimelineTrack,
        loop: InstrumentLoop
    ): TrackEntity = TrackEntity(
        projectId = projectId,
        trackNumber = track.number,
        instrumentId = track.instrument.id,
        roleLabel = track.roleLabel,
        editorModeName = loop.editorMode.name,
        stepCount = loop.stepCount,
        volume = loop.volume,
        isMuted = track.isMuted,
        isSolo = track.isSolo,
        activeStepsData = LoopCodec.encodeActiveSteps(loop.activeSteps),
        pianoNotesData = LoopCodec.encodePianoNotes(loop.pianoNotes),
        blocksData = LoopCodec.encodeBlocks(track.blocks),
        vocalFilePath = track.vocalFilePath,
        vocalPreset = track.vocalPreset
    )
}
