package com.ubeat.app

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ubeat.app.audio.AudioController
import com.ubeat.app.audio.DecodedAudio
import com.ubeat.app.audio.LoopSequencer
import com.ubeat.app.audio.PlaybackSource
import com.ubeat.app.audio.SoundSlot
import com.ubeat.app.audio.VoiceRecorder
import com.ubeat.app.audio.WavParser
import com.ubeat.app.data.LoadedProject
import com.ubeat.app.data.UbeatDatabase
import com.ubeat.app.data.UbeatRepository
import com.ubeat.app.data.cloud.CatalogPackItem
import com.ubeat.app.data.cloud.SoundCatalogManager
import com.ubeat.app.data.entity.DownloadedPackEntity
import com.ubeat.app.data.entity.ProjectEntity
import com.ubeat.app.export.ExportUtils
import com.ubeat.app.export.ExportedMp3Result
import com.ubeat.app.export.Mp3ExportManager
import com.ubeat.app.export.OfflineMixdownEngine
import com.ubeat.app.model.EditorMode
import com.ubeat.app.model.InstrumentCategory
import com.ubeat.app.model.InstrumentLoop
import com.ubeat.app.model.MusicalScale
import com.ubeat.app.model.PianoNote
import com.ubeat.app.model.STEPS_PER_BAR
import com.ubeat.app.model.TIMELINE_BARS
import com.ubeat.app.model.TimelineTrack
import com.ubeat.app.model.VocalPreset
import com.ubeat.app.model.defaultLoopsByInstrument
import com.ubeat.app.model.defaultTimelineTracks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicLong

data class UbeatUiState(
    val projectId: Long = 0L,
    val projectName: String = "Mi Primer Beat",
    val selectedInstrument: InstrumentCategory = InstrumentCategory.DRUMS,
    val editorMode: EditorMode = EditorMode.STEP_SEQUENCER,
    val bpm: Int = 120,
    val selectedScale: MusicalScale = MusicalScale.C_MAJOR,
    val noteDurationSteps: Int = 1,
    val loopsByInstrument: Map<InstrumentCategory, InstrumentLoop> = defaultLoopsByInstrument(),
    val timelineTracks: List<TimelineTrack> = defaultTimelineTracks(),
    val isProjectLoaded: Boolean = false,
    val activeVocalPreset: VocalPreset = VocalPreset.NONE,
    val vocalFilePath: String? = null,
    val voiceStatusMessage: String? = null,
    val catalogItems: List<CatalogPackItem> = emptyList(),
    val isLoadingCatalog: Boolean = false,
    val downloadingPackId: String? = null,
    val cloudStatusMessage: String? = null,
    val isExportingMp3: Boolean = false,
    val exportProgress: Float = 0f,
    val exportedMp3: ExportedMp3Result? = null,
    val exportError: String? = null
) {
    val currentLoop: InstrumentLoop
        get() = loopsByInstrument[selectedInstrument] ?: InstrumentLoop(selectedInstrument)
}

class UbeatViewModel(
    private val appContext: Context,
    val repository: UbeatRepository,
    val audioController: AudioController
) : ViewModel() {

    private val sequencer = LoopSequencer()
    private val voiceRecorder = VoiceRecorder()
    private val catalogManager = SoundCatalogManager(appContext, repository, audioController)
    private val mixdownEngine = OfflineMixdownEngine(audioController)
    private val exportManager = Mp3ExportManager(appContext)
    private val noteIdGenerator = AtomicLong(1000L)
    private var autosaveJob: Job? = null
    private var rawVocalAudio: DecodedAudio? = null

    private val _uiState = MutableStateFlow(UbeatUiState())
    val uiState: StateFlow<UbeatUiState> = _uiState.asStateFlow()

    val recentProjects: StateFlow<List<ProjectEntity>> = repository.observeRecentProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val downloadedPacks: StateFlow<List<DownloadedPackEntity>> = repository.observeDownloadedPacks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val isPlaying: StateFlow<Boolean> = sequencer.isPlaying
    val playbackSource: StateFlow<PlaybackSource> = sequencer.playbackSource
    val currentStep: StateFlow<Int> = sequencer.currentStep
    val audioReady: StateFlow<Boolean> = audioController.isReady
    val backendLabel: StateFlow<String> = audioController.backendLabel

    val isRecordingVoice: StateFlow<Boolean> = voiceRecorder.isRecording
    val recordingAmplitude: StateFlow<Float> = voiceRecorder.amplitude
    val recordingSeconds: StateFlow<Int> = voiceRecorder.elapsedSeconds

    init {
        viewModelScope.launch {
            val loaded = repository.loadOrCreateInitialProject()
            applyLoadedProject(loaded)
        }
        refreshSoundCatalog()
    }

    private fun applyLoadedProject(loaded: LoadedProject) {
        stopPlayback()
        val scale = MusicalScale.entries.firstOrNull {
            it.name == loaded.project.selectedScaleName
        } ?: MusicalScale.C_MAJOR
        sequencer.setBpm(loaded.project.bpm)

        val vocalTrack = loaded.tracks.firstOrNull { it.instrument == InstrumentCategory.VOCALS }
        val vocalPreset = VocalPreset.fromName(vocalTrack?.vocalPreset)
        val vocalPath = vocalTrack?.vocalFilePath

        _uiState.update { state ->
            val selected = state.selectedInstrument
            val loop = loaded.loops[selected] ?: InstrumentLoop(selected)
            state.copy(
                projectId = loaded.project.id,
                projectName = loaded.project.name,
                bpm = loaded.project.bpm,
                selectedScale = scale,
                loopsByInstrument = loaded.loops,
                timelineTracks = loaded.tracks,
                editorMode = loop.editorMode,
                isProjectLoaded = true,
                activeVocalPreset = vocalPreset,
                vocalFilePath = vocalPath,
                voiceStatusMessage = null
            )
        }

        if (!vocalPath.isNullOrBlank()) {
            loadVocalFromDisk(vocalPath, vocalPreset, loaded.project.bpm)
        } else {
            rawVocalAudio = null
        }
    }

    private fun loadVocalFromDisk(path: String, preset: VocalPreset, bpm: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(path)
            if (file.exists()) {
                val decoded = WavParser.parseWav(file.readBytes()) ?: return@launch
                rawVocalAudio = decoded
                val processed = applyVocalPresetInternal(decoded, preset, bpm)
                audioController.updateSample(SoundSlot.VOCALS.id, processed, SoundSlot.VOCALS.rootMidi)
            }
        }
    }

    fun createNewProject(name: String) {
        viewModelScope.launch {
            val loaded = repository.createNewProject(name)
            applyLoadedProject(loaded)
        }
    }

    fun openProject(projectId: Long) {
        viewModelScope.launch {
            repository.loadProject(projectId)?.let { applyLoadedProject(it) }
        }
    }

    fun renameCurrentProject(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { it.copy(projectName = trimmed) }
        scheduleAutosave()
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            val deletingCurrent = _uiState.value.projectId == projectId
            repository.deleteProject(projectId)
            if (deletingCurrent) {
                val loaded = repository.loadOrCreateInitialProject()
                applyLoadedProject(loaded)
            }
        }
    }

    fun selectInstrument(category: InstrumentCategory) {
        _uiState.update { state ->
            val loop = state.loopsByInstrument[category] ?: InstrumentLoop(category)
            state.copy(
                selectedInstrument = category,
                editorMode = loop.editorMode
            )
        }
        ensureTrackExistsForInstrument(category)
        audioController.previewInstrument(category)
    }

    fun previewInstrument(category: InstrumentCategory) {
        audioController.previewInstrument(category)
    }

    fun setEditorMode(mode: EditorMode) {
        _uiState.update { state ->
            val current = state.currentLoop.copy(editorMode = mode)
            state.copy(
                editorMode = mode,
                loopsByInstrument = state.loopsByInstrument + (state.selectedInstrument to current)
            )
        }
        scheduleAutosave()
    }

    fun setStepCount(stepCount: Int) {
        val clamped = if (stepCount >= 32) 32 else 16
        updateCurrentLoop { loop -> loop.copy(stepCount = clamped) }
    }

    fun setInstrumentVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        updateCurrentLoop { loop -> loop.copy(volume = clamped) }
    }

    fun toggleStep(lane: Int, step: Int) {
        var activated = false
        updateCurrentLoop { loop ->
            val existing = loop.activeSteps[lane].orEmpty()
            val updatedLane = if (step in existing) {
                existing - step
            } else {
                activated = true
                existing + step
            }
            loop.copy(activeSteps = loop.activeSteps + (lane to updatedLane))
        }
        if (activated) {
            triggerStepNote(
                category = _uiState.value.selectedInstrument,
                lane = lane,
                volume = _uiState.value.currentLoop.volume
            )
        }
    }

    fun togglePianoNote(midiNote: Int, startStep: Int) {
        var added = false
        val duration = _uiState.value.noteDurationSteps
        updateCurrentLoop { loop ->
            val existing = loop.pianoNotes.firstOrNull {
                it.midiNote == midiNote && it.startStep == startStep
            }
            val updatedNotes = if (existing != null) {
                loop.pianoNotes.filterNot { it.id == existing.id }
            } else {
                added = true
                loop.pianoNotes + PianoNote(
                    id = noteIdGenerator.incrementAndGet(),
                    midiNote = midiNote,
                    startStep = startStep,
                    durationSteps = duration
                )
            }
            loop.copy(pianoNotes = updatedNotes)
        }
        if (added) {
            audioController.trigger(
                category = _uiState.value.selectedInstrument,
                midiNote = midiNote,
                velocity = _uiState.value.currentLoop.volume,
                lane = 0
            )
        }
    }

    fun previewMidiNote(midiNote: Int, lane: Int = 0) {
        audioController.trigger(
            category = _uiState.value.selectedInstrument,
            midiNote = midiNote,
            velocity = _uiState.value.currentLoop.volume,
            lane = lane
        )
    }

    fun clearCurrentLoop() {
        updateCurrentLoop { loop ->
            loop.copy(activeSteps = emptyMap(), pianoNotes = emptyList())
        }
    }

    fun setBpm(bpm: Int) {
        val clamped = bpm.coerceIn(LoopSequencer.MIN_BPM, LoopSequencer.MAX_BPM)
        sequencer.setBpm(clamped)
        _uiState.update { it.copy(bpm = clamped) }
        if (_uiState.value.activeVocalPreset == VocalPreset.ECHO_DELAY) {
            rawVocalAudio?.let { raw ->
                viewModelScope.launch {
                    val processed = applyVocalPresetInternal(raw, VocalPreset.ECHO_DELAY, clamped)
                    audioController.updateSample(SoundSlot.VOCALS.id, processed, SoundSlot.VOCALS.rootMidi)
                }
            }
        }
        scheduleAutosave()
    }

    fun selectScale(scale: MusicalScale) {
        _uiState.update { it.copy(selectedScale = scale) }
        scheduleAutosave()
    }

    fun setNoteDurationSteps(steps: Int) {
        _uiState.update { it.copy(noteDurationSteps = steps.coerceIn(1, 4)) }
    }

    // Voice recording + DSP presets
    fun startVoiceRecording() {
        stopPlayback()
        _uiState.update { it.copy(voiceStatusMessage = "Grabando desde micrófono...") }
        voiceRecorder.startRecording(viewModelScope) { err ->
            _uiState.update { it.copy(voiceStatusMessage = err) }
        }
    }

    fun stopVoiceRecording() {
        viewModelScope.launch {
            val result = voiceRecorder.stopRecording(appContext, _uiState.value.projectId)
            if (result == null) {
                _uiState.update { it.copy(voiceStatusMessage = "Grabación muy corta. Intenta de nuevo.") }
                return@launch
            }
            rawVocalAudio = result.decoded
            val preset = _uiState.value.activeVocalPreset
            val processed = applyVocalPresetInternal(result.decoded, preset, _uiState.value.bpm)
            audioController.updateSample(SoundSlot.VOCALS.id, processed, SoundSlot.VOCALS.rootMidi)
            _uiState.update {
                it.copy(
                    vocalFilePath = result.filePath,
                    voiceStatusMessage = "Toma guardada (${preset.label})."
                )
            }
            updateVocalTrackInfo(result.filePath, preset.name)
            audioController.previewInstrument(InstrumentCategory.VOCALS)
        }
    }

    fun selectVocalPreset(preset: VocalPreset) {
        _uiState.update { it.copy(activeVocalPreset = preset) }
        updateVocalTrackInfo(_uiState.value.vocalFilePath, preset.name)

        viewModelScope.launch {
            val source = rawVocalAudio ?: audioController.getSample(SoundSlot.VOCALS.id)?.also {
                rawVocalAudio = it
            } ?: return@launch
            val processed = applyVocalPresetInternal(source, preset, _uiState.value.bpm)
            audioController.updateSample(SoundSlot.VOCALS.id, processed, SoundSlot.VOCALS.rootMidi)
            _uiState.update { it.copy(voiceStatusMessage = "Preset aplicado: ${preset.label}") }
            audioController.previewInstrument(InstrumentCategory.VOCALS)
        }
    }

    fun previewVocalTake() {
        audioController.previewInstrument(InstrumentCategory.VOCALS)
    }

    private suspend fun applyVocalPresetInternal(
        raw: DecodedAudio,
        preset: VocalPreset,
        bpm: Int
    ): DecodedAudio = withContext(Dispatchers.Default) {
        if (preset == VocalPreset.NONE) {
            raw
        } else {
            val outPcm = audioController.engine.processVoice(
                pcmData = raw.samples,
                sampleRate = raw.sampleRate,
                presetId = preset.id,
                bpm = bpm.toFloat()
            )
            DecodedAudio(samples = outPcm, sampleRate = raw.sampleRate)
        }
    }

    // Cloud Sound Catalog
    fun refreshSoundCatalog() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCatalog = true, cloudStatusMessage = null) }
            val items = runCatching { catalogManager.fetchCatalog() }.getOrDefault(emptyList())
            _uiState.update { it.copy(catalogItems = items, isLoadingCatalog = false) }
        }
    }

    fun downloadCatalogPack(item: CatalogPackItem) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadingPackId = item.id,
                    cloudStatusMessage = "Descargando ${item.name}..."
                )
            }
            val result = catalogManager.downloadAndApplyPack(item)
            _uiState.update { state ->
                state.copy(
                    downloadingPackId = null,
                    cloudStatusMessage = result.fold(
                        onSuccess = { "${item.name} descargado y verificado (SHA-256)." },
                        onFailure = { err -> err.message ?: "Error al descargar ${item.name}." }
                    )
                )
            }
        }
    }

    fun applyDownloadedPack(entity: DownloadedPackEntity) {
        viewModelScope.launch {
            val ok = catalogManager.applyCachedPack(entity)
            _uiState.update {
                it.copy(
                    cloudStatusMessage = if (ok) {
                        "Sonido '${entity.name}' activado."
                    } else {
                        "Archivo en caché no encontrado."
                    }
                )
            }
        }
    }

    fun deleteDownloadedPack(entity: DownloadedPackEntity) {
        viewModelScope.launch {
            catalogManager.deletePack(entity)
            _uiState.update {
                it.copy(cloudStatusMessage = "'${entity.name}' eliminado para liberar espacio.")
            }
        }
    }

    fun clearExportStatus() {
        _uiState.update { it.copy(exportProgress = 0f, exportedMp3 = null, exportError = null) }
    }

    fun exportProjectToMp3(rawName: String, bitrateKbps: Int) {
        if (_uiState.value.isExportingMp3) return
        stopPlayback()
        val safeBitrate = ExportUtils.normalizeBitrate(bitrateKbps)
        val cacheFile = exportManager.prepareCacheOutputFile(rawName)
        val snapshot = _uiState.value

        _uiState.update {
            it.copy(
                isExportingMp3 = true,
                exportProgress = 0f,
                exportedMp3 = null,
                exportError = null
            )
        }

        viewModelScope.launch {
            val ok = mixdownEngine.renderToMp3(
                outputFile = cacheFile,
                bpm = snapshot.bpm,
                bitrateKbps = safeBitrate,
                tracks = snapshot.timelineTracks,
                loopsByInstrument = snapshot.loopsByInstrument,
                onProgress = { p ->
                    _uiState.update { it.copy(exportProgress = p) }
                }
            )
            if (!ok || !cacheFile.exists()) {
                _uiState.update {
                    it.copy(
                        isExportingMp3 = false,
                        exportError = "No se pudo codificar el MP3."
                    )
                }
                return@launch
            }
            val displayPath = runCatching {
                exportManager.saveToMusicFolder(cacheFile)
            }.getOrElse {
                cacheFile.absolutePath
            }
            _uiState.update {
                it.copy(
                    isExportingMp3 = false,
                    exportProgress = 1f,
                    exportedMp3 = ExportedMp3Result(cacheFile, displayPath)
                )
            }
        }
    }

    fun shareExportedMp3() {
        val file = _uiState.value.exportedMp3?.shareableCacheFile ?: return
        runCatching { exportManager.shareViaWhatsApp(file) }
    }

    // Timeline actions
    fun toggleTrackMute(trackNumber: Int) {
        updateTrack(trackNumber) { it.copy(isMuted = !it.isMuted) }
    }

    fun toggleTrackSolo(trackNumber: Int) {
        updateTrack(trackNumber) { it.copy(isSolo = !it.isSolo) }
    }

    fun addTimelineBlock(trackNumber: Int, barIndex: Int) {
        val safeBar = barIndex.coerceIn(0, TIMELINE_BARS - 1)
        updateTrack(trackNumber) { track ->
            if (track.blocks.any { safeBar in it }) {
                track
            } else {
                val endBar = if (safeBar + 1 < TIMELINE_BARS && track.blocks.none { (safeBar + 1) in it }) {
                    safeBar + 1
                } else {
                    safeBar
                }
                val updated = (track.blocks + listOf(safeBar..endBar)).sortedBy { it.first }
                track.copy(blocks = updated)
            }
        }
    }

    fun moveTimelineBlock(trackNumber: Int, blockIndex: Int, deltaBars: Int) {
        updateTrack(trackNumber) { track ->
            val block = track.blocks.getOrNull(blockIndex) ?: return@updateTrack track
            val span = block.last - block.first
            val newStart = (block.first + deltaBars).coerceIn(0, TIMELINE_BARS - 1 - span)
            val moved = newStart..(newStart + span)
            val others = track.blocks.filterIndexed { idx, _ -> idx != blockIndex }
            if (others.any { rangesOverlap(it, moved) }) return@updateTrack track
            track.copy(blocks = (others + listOf(moved)).sortedBy { it.first })
        }
    }

    fun duplicateTimelineBlock(trackNumber: Int, blockIndex: Int) {
        updateTrack(trackNumber) { track ->
            val block = track.blocks.getOrNull(blockIndex) ?: return@updateTrack track
            val span = block.last - block.first
            val candidateStart = block.last + 1
            if (candidateStart + span >= TIMELINE_BARS) return@updateTrack track
            val copy = candidateStart..(candidateStart + span)
            if (track.blocks.any { rangesOverlap(it, copy) }) return@updateTrack track
            track.copy(blocks = (track.blocks + listOf(copy)).sortedBy { it.first })
        }
    }

    fun removeTimelineBlock(trackNumber: Int, blockIndex: Int) {
        updateTrack(trackNumber) { track ->
            if (blockIndex !in track.blocks.indices) return@updateTrack track
            track.copy(blocks = track.blocks.filterIndexed { idx, _ -> idx != blockIndex })
        }
    }

    fun toggleEditorPlayStop() {
        if (sequencer.isPlaying.value && sequencer.playbackSource.value == PlaybackSource.LOOP_EDITOR) {
            stopPlayback()
        } else {
            sequencer.setBpm(_uiState.value.bpm)
            sequencer.startLoop(
                scope = viewModelScope,
                stepCountProvider = { _uiState.value.currentLoop.stepCount },
                onStep = { step ->
                    val loop = _uiState.value.currentLoop
                    playLoopAtStep(loop, step)
                }
            )
        }
    }

    fun toggleTimelinePlayStop() {
        if (sequencer.isPlaying.value && sequencer.playbackSource.value == PlaybackSource.TIMELINE) {
            stopPlayback()
        } else {
            sequencer.setBpm(_uiState.value.bpm)
            sequencer.startTimeline(
                scope = viewModelScope,
                totalStepsProvider = { TIMELINE_BARS * STEPS_PER_BAR },
                onStep = { globalStep ->
                    playTimelineAtStep(globalStep)
                }
            )
        }
    }

    fun stopPlayback() {
        sequencer.stop(resetStep = true)
        audioController.stopAll()
    }

    private fun playTimelineAtStep(globalStep: Int) {
        val state = _uiState.value
        val bar = globalStep / STEPS_PER_BAR
        val stepInBar = globalStep % STEPS_PER_BAR
        val tracks = state.timelineTracks
        val hasSolo = tracks.any { it.isSolo }

        tracks.forEach { track ->
            val audible = !track.isMuted && (!hasSolo || track.isSolo)
            if (audible && track.blocks.any { bar in it }) {
                val loop = state.loopsByInstrument[track.instrument] ?: return@forEach
                val loopStep = stepInBar % loop.stepCount.coerceAtLeast(16)
                playLoopAtStep(loop, loopStep)
            }
        }
    }

    private fun playLoopAtStep(loop: InstrumentLoop, step: Int) {
        val category = loop.instrument
        val vol = loop.volume

        loop.activeSteps.forEach { (lane, steps) ->
            if (step in steps) {
                triggerStepNote(category, lane, vol)
            }
        }

        loop.pianoNotes.forEach { note ->
            if (note.startStep == step) {
                audioController.trigger(
                    category = category,
                    midiNote = note.midiNote,
                    velocity = (vol * note.velocity).coerceIn(0f, 1f),
                    lane = 0
                )
            }
        }
    }

    private fun triggerStepNote(category: InstrumentCategory, lane: Int, volume: Float) {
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
            else -> 60
        }
        val vel = if (lane == 2) volume * 0.72f else volume
        audioController.trigger(category = category, midiNote = midi, velocity = vel, lane = lane)
    }

    private fun ensureTrackExistsForInstrument(category: InstrumentCategory) {
        _uiState.update { state ->
            if (state.timelineTracks.any { it.instrument == category } || !state.currentLoop.hasContent()) {
                return@update state
            }
            val nextNum = (state.timelineTracks.maxOfOrNull { it.number } ?: 0) + 1
            val newTrack = TimelineTrack(
                number = nextNum,
                instrument = category,
                roleLabel = category.subtitle,
                blocks = listOf(0..3)
            )
            state.copy(timelineTracks = state.timelineTracks + newTrack)
        }
        scheduleAutosave()
    }

    private fun updateCurrentLoop(transform: (InstrumentLoop) -> InstrumentLoop) {
        _uiState.update { state ->
            val updated = transform(state.currentLoop)
            state.copy(loopsByInstrument = state.loopsByInstrument + (state.selectedInstrument to updated))
        }
        scheduleAutosave()
    }

    private fun updateTrack(trackNumber: Int, transform: (TimelineTrack) -> TimelineTrack) {
        _uiState.update { state ->
            val updated = state.timelineTracks.map { track ->
                if (track.number == trackNumber) transform(track) else track
            }
            state.copy(timelineTracks = updated)
        }
        scheduleAutosave()
    }

    private fun updateVocalTrackInfo(vocalFilePath: String?, vocalPreset: String) {
        _uiState.update { state ->
            val updated = state.timelineTracks.map { track ->
                if (track.instrument == InstrumentCategory.VOCALS) {
                    track.copy(vocalFilePath = vocalFilePath, vocalPreset = vocalPreset)
                } else {
                    track
                }
            }
            state.copy(timelineTracks = updated)
        }
        scheduleAutosave()
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(450L)
            val snapshot = _uiState.value
            if (snapshot.isProjectLoaded && snapshot.projectId > 0L) {
                repository.saveProjectState(
                    projectId = snapshot.projectId,
                    name = snapshot.projectName,
                    bpm = snapshot.bpm,
                    scale = snapshot.selectedScale,
                    tracks = snapshot.timelineTracks,
                    loops = snapshot.loopsByInstrument
                )
            }
        }
    }

    private fun rangesOverlap(a: IntRange, b: IntRange): Boolean {
        return a.first <= b.last && b.first <= a.last
    }

    override fun onCleared() {
        stopPlayback()
        super.onCleared()
    }

    class Factory(
        private val applicationContext: Context,
        private val audioController: AudioController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val dao = UbeatDatabase.getInstance(applicationContext).ubeatDao()
            return UbeatViewModel(
                appContext = applicationContext,
                repository = UbeatRepository(dao),
                audioController = audioController
            ) as T
        }
    }
}
