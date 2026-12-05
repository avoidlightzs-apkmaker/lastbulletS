package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.BaseStructure
import com.example.data.GameProgressEntity
import com.example.data.GameRepository
import com.example.game.audio.SoundEngine
import com.example.game.engine.GameSimulation
import com.example.game.engine.HudSnapshot
import com.example.game.engine.TracerBeam
import com.example.game.model.QuestId
import com.example.game.model.WeaponType
import com.example.game.net.MultiplayerManager
import com.example.game.net.MultiplayerMode
import com.example.game.net.MultiplayerUiState
import com.example.game.story.CutsceneBeat
import com.example.game.story.CutsceneCameraPreset
import com.example.game.story.StoryCatalog
import com.example.game.story.VoicePersona
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GameScreenState {
    data object MainMenu : GameScreenState
    data class Cutscene(
        val chapterNumber: Int,
        val isOutro: Boolean,
        val beats: List<CutsceneBeat>,
        val beatIndex: Int = 0
    ) : GameScreenState
    data class Playing(
        val chapterNumber: Int,
        val isEndless: Boolean
    ) : GameScreenState
    data class MissionOutcome(
        val victory: Boolean,
        val chapterNumber: Int,
        val isEndless: Boolean,
        val kills: Int,
        val headshots: Int,
        val scrapEarned: Int,
        val techEarned: Int,
        val cashEarned: Int,
        val waveReached: Int
    ) : GameScreenState
}

class GameViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val repository = GameRepository(AppDatabase.getInstance(application).gameProgressDao())
    val soundEngine = SoundEngine(application)
    val multiplayerManager = MultiplayerManager()
    val simulation = GameSimulation().apply {
        soundEngine = this@GameViewModel.soundEngine
        multiplayerManager = this@GameViewModel.multiplayerManager
    }

    val progress: StateFlow<GameProgressEntity> = repository.progressFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GameProgressEntity()
    )

    val multiplayerState: StateFlow<MultiplayerUiState> = multiplayerManager.uiState

    private val _hudSnapshot = MutableStateFlow(HudSnapshot())
    val hudSnapshot: StateFlow<HudSnapshot> = _hudSnapshot.asStateFlow()

    private val _screenState = MutableStateFlow<GameScreenState>(GameScreenState.MainMenu)
    val screenState: StateFlow<GameScreenState> = _screenState.asStateFlow()

    private val _showSafehouseModal = MutableStateFlow(false)
    val showSafehouseModal: StateFlow<Boolean> = _showSafehouseModal.asStateFlow()

    private val _showSettingsModal = MutableStateFlow(false)
    val showSettingsModal: StateFlow<Boolean> = _showSettingsModal.asStateFlow()

    private val _showPauseModal = MutableStateFlow(false)
    val showPauseModal: StateFlow<Boolean> = _showPauseModal.asStateFlow()

    private val _showQuestModal = MutableStateFlow(false)
    val showQuestModal: StateFlow<Boolean> = _showQuestModal.asStateFlow()

    private val _showMultiplayerModal = MutableStateFlow(false)
    val showMultiplayerModal: StateFlow<Boolean> = _showMultiplayerModal.asStateFlow()

    private var outcomeHandled = false

    init {
        multiplayerManager.localStateProvider = { simulation.toLocalNetworkState() }
        multiplayerManager.onRemoteBuildReceived = { type, x, y, z, yaw ->
            simulation.postAction {
                simulation.placeStructureInternal(type, x, y, z, yaw, fromRemote = true)
            }
        }
        multiplayerManager.onRemoteTracerReceived = { x1, y1, z1, x2, y2, z2 ->
            simulation.postAction {
                simulation.tracers += TracerBeam(x1, y1, z1, x2, y2, z2, life = 0.09f, maxLife = 0.09f)
            }
        }
        multiplayerManager.onRemoteCalloutReceived = { speaker, en, tr, personaId ->
            simulation.postAction {
                simulation.handleRemoteCallout(speaker, en, tr, personaId)
            }
        }
        multiplayerManager.onRemoteZombieDamageReceived = { zId, dmg ->
            simulation.postAction {
                simulation.applyRemoteZombieDamage(zId, dmg)
            }
        }
        multiplayerManager.onRemoteGrenadeReceived = { x, y, z, vx, vy, vz ->
            simulation.postAction {
                simulation.spawnRemoteGrenade(x, y, z, vx, vy, vz)
            }
        }
        multiplayerManager.onRemoteMissionStartReceived = { ch, endless, count ->
            if (endless) {
                startEndlessMode(broadcastIfHost = false, forcedPlayerCount = count)
            } else {
                startChapter(ch, broadcastIfHost = false, forcedPlayerCount = count)
            }
        }

        viewModelScope.launch {
            val initProgress = repository.ensureInitialized()
            applyAudioSettings(initProgress)
            multiplayerManager.setLocalFaceBase64(initProgress.customFaceBase64)
            simulation.startMission(initProgress, initProgress.currentChapter, endless = false)
            simulation.isCutsceneMode = true
        }
    }

    private fun applyAudioSettings(p: GameProgressEntity) {
        soundEngine.masterVolume = p.masterVolume
        soundEngine.sfxVolume = p.sfxVolume
        soundEngine.ambientVolume = p.ambientVolume
        soundEngine.calloutsEnabled = p.calloutsEnabled
        soundEngine.sfxEnabled = p.sfxEnabled
        soundEngine.ambientEnabled = p.ambientEnabled
    }

    fun onHudFrame(snapshot: HudSnapshot) {
        _hudSnapshot.value = snapshot
        val current = _screenState.value
        if (current is GameScreenState.Playing && !outcomeHandled) {
            if (snapshot.playerDead) {
                outcomeHandled = true
                handleMissionEnded(victory = false, current.chapterNumber, current.isEndless, snapshot)
            } else if (snapshot.waveCompleted && !current.isEndless) {
                outcomeHandled = true
                handleMissionEnded(victory = true, current.chapterNumber, false, snapshot)
            }
        }
    }

    fun startChapter(
        chapterNumber: Int,
        broadcastIfHost: Boolean = true,
        forcedPlayerCount: Int? = null
    ) {
        viewModelScope.launch {
            val latest = repository.getSnapshot()
            repository.selectChapter(chapterNumber)
            val mp = multiplayerManager.uiState.value
            val playerCount = forcedPlayerCount ?: if (mp.mode != MultiplayerMode.OFFLINE) mp.connectedPlayers.coerceIn(1, 4) else 1
            val beats = StoryCatalog.beatsForPlayerCount(chapterNumber, isOutro = false, playerCount = playerCount)
            outcomeHandled = false
            closeAllModals()
            if (broadcastIfHost && mp.mode == MultiplayerMode.HOST) {
                multiplayerManager.broadcastMissionStart(chapterNumber, endless = false, playerCount = playerCount)
            }
            simulation.postAction {
                simulation.startMission(latest, chapterNumber, endless = false, playerCount = playerCount)
                simulation.isCutsceneMode = true
                simulation.cutscenePreset = beats.first().cameraPreset
                simulation.cutsceneTime = 0f
            }
            _screenState.value = GameScreenState.Cutscene(
                chapterNumber = chapterNumber,
                isOutro = false,
                beats = beats,
                beatIndex = 0
            )
            speakCutsceneBeat(beats.first(), latest.subtitleLanguage)
        }
    }

    fun startEndlessMode(
        broadcastIfHost: Boolean = true,
        forcedPlayerCount: Int? = null
    ) {
        viewModelScope.launch {
            val latest = repository.getSnapshot()
            val mp = multiplayerManager.uiState.value
            val playerCount = forcedPlayerCount ?: if (mp.mode != MultiplayerMode.OFFLINE) mp.connectedPlayers.coerceIn(1, 4) else 1
            outcomeHandled = false
            closeAllModals()
            if (broadcastIfHost && mp.mode == MultiplayerMode.HOST) {
                multiplayerManager.broadcastMissionStart(latest.currentChapter, endless = true, playerCount = playerCount)
            }
            simulation.postAction {
                simulation.startMission(latest, latest.currentChapter, endless = true, playerCount = playerCount)
                simulation.isCutsceneMode = false
            }
            _screenState.value = GameScreenState.Playing(latest.currentChapter, isEndless = true)
        }
    }

    fun advanceCutscene() {
        val state = _screenState.value as? GameScreenState.Cutscene ?: return
        val nextIndex = state.beatIndex + 1
        if (nextIndex < state.beats.size) {
            val nextBeat = state.beats[nextIndex]
            simulation.postAction {
                simulation.cutscenePreset = nextBeat.cameraPreset
                simulation.cutsceneTime = 0f
            }
            _screenState.value = state.copy(beatIndex = nextIndex)
            speakCutsceneBeat(nextBeat, simulation.progress.subtitleLanguage)
        } else {
            finishCutscene(state)
        }
    }

    private fun speakCutsceneBeat(beat: CutsceneBeat, lang: String) {
        val text = beat.text(lang)
        val personaId = VoicePersona.personaIdForSpeaker(beat.speaker)
        if (personaId == VoicePersona.EMRE_VOICE_ID) {
            soundEngine.speakCallout(text, lang, VoicePersona.EMRE_PITCH, VoicePersona.EMRE_RATE, personaId)
        } else {
            val persona = VoicePersona.fromId(personaId)
            soundEngine.speakCallout(text, lang, persona.pitch, persona.speechRate, persona.id)
        }
    }

    fun skipCutscene() {
        val state = _screenState.value as? GameScreenState.Cutscene ?: return
        finishCutscene(state)
    }

    private fun finishCutscene(state: GameScreenState.Cutscene) {
        if (!state.isOutro) {
            simulation.postAction { simulation.isCutsceneMode = false }
            _screenState.value = GameScreenState.Playing(state.chapterNumber, isEndless = false)
        } else {
            val snap = _hudSnapshot.value
            _screenState.value = GameScreenState.MissionOutcome(
                victory = true,
                chapterNumber = state.chapterNumber,
                isEndless = false,
                kills = snap.kills,
                headshots = snap.headshots,
                scrapEarned = snap.scrapAvailable,
                techEarned = snap.techEarned,
                cashEarned = snap.cashAvailable,
                waveReached = snap.currentWave
            )
        }
    }

    private fun handleMissionEnded(
        victory: Boolean,
        chapterNumber: Int,
        isEndless: Boolean,
        snap: HudSnapshot
    ) {
        viewModelScope.launch {
            val loot = simulation.extractAndResetRunLoot()
            val totalMag7 = (snap.ammoMap[WeaponType.MAG7]?.let { it.first + it.second }) ?: loot.mag7Total
            val totalPistol = (snap.ammoMap[WeaponType.PISTOL]?.let { it.first + it.second }) ?: loot.pistolTotal
            val totalRifle = (snap.ammoMap[WeaponType.RIFLE]?.let { it.first + it.second }) ?: loot.rifleTotal
            val totalSniper = (snap.ammoMap[WeaponType.SNIPER]?.let { it.first + it.second }) ?: loot.sniperTotal

            repository.saveRunOutcome(
                chapterNumber = chapterNumber,
                victory = victory,
                isEndless = isEndless,
                endlessWaveReached = if (isEndless) snap.currentWave else 0,
                killsEarned = loot.kills,
                headshotsEarned = loot.headshots,
                scrapEarned = loot.scrap,
                techEarned = loot.tech,
                cashEarned = loot.cash,
                scavengesEarned = loot.scavenges,
                buildsEarned = loot.builds,
                stealthKillsEarned = loot.stealthKills,
                remainingMedkits = loot.medkits,
                remainingGrenades = loot.grenades,
                mag7Ammo = totalMag7,
                pistolAmmo = totalPistol,
                rifleAmmo = totalRifle,
                sniperAmmo = totalSniper
            )

            if (victory && !isEndless) {
                val beats = StoryCatalog.beatsForPlayerCount(chapterNumber, isOutro = true, playerCount = simulation.coopPlayerCount)
                simulation.postAction {
                    simulation.isCutsceneMode = true
                    simulation.cutscenePreset = beats.first().cameraPreset
                    simulation.cutsceneTime = 0f
                }
                _screenState.value = GameScreenState.Cutscene(
                    chapterNumber = chapterNumber,
                    isOutro = true,
                    beats = beats,
                    beatIndex = 0
                )
                speakCutsceneBeat(beats.first(), simulation.progress.subtitleLanguage)
            } else {
                _screenState.value = GameScreenState.MissionOutcome(
                    victory = victory,
                    chapterNumber = chapterNumber,
                    isEndless = isEndless,
                    kills = snap.kills,
                    headshots = snap.headshots,
                    scrapEarned = loot.scrap,
                    techEarned = loot.tech,
                    cashEarned = loot.cash,
                    waveReached = snap.currentWave
                )
            }
        }
    }

    private fun syncPausedState() {
        simulation.isPaused = _showSafehouseModal.value ||
            _showSettingsModal.value ||
            _showPauseModal.value ||
            _showQuestModal.value ||
            _showMultiplayerModal.value
    }

    private fun closeAllModals() {
        _showSafehouseModal.value = false
        _showSettingsModal.value = false
        _showPauseModal.value = false
        _showQuestModal.value = false
        _showMultiplayerModal.value = false
        syncPausedState()
    }

    private suspend fun flushRunLootIfPlaying() {
        if (_screenState.value is GameScreenState.Playing) {
            val loot = simulation.extractAndResetRunLoot()
            val updated = repository.flushRunLoot(
                scrapEarned = loot.scrap,
                techEarned = loot.tech,
                cashEarned = loot.cash,
                killsEarned = loot.kills,
                headshotsEarned = loot.headshots,
                scavengesEarned = loot.scavenges,
                buildsEarned = loot.builds,
                stealthKillsEarned = loot.stealthKills,
                remainingMedkits = loot.medkits,
                remainingGrenades = loot.grenades,
                mag7Ammo = loot.mag7Total,
                pistolAmmo = loot.pistolTotal,
                rifleAmmo = loot.rifleTotal,
                sniperAmmo = loot.sniperTotal
            )
            simulation.refreshProgress(updated)
        }
    }

    fun openSafehouse() {
        viewModelScope.launch {
            flushRunLootIfPlaying()
            _showSafehouseModal.value = true
            syncPausedState()
        }
    }

    fun closeSafehouse() {
        _showSafehouseModal.value = false
        syncPausedState()
    }

    fun openQuestGiver() {
        viewModelScope.launch {
            flushRunLootIfPlaying()
            val latest = repository.getSnapshot()
            simulation.refreshProgress(latest)
            _showQuestModal.value = true
            syncPausedState()
            val lang = latest.subtitleLanguage
            val line = if (lang == "TR") {
                "Emre burada. İşi bitir, nakdini kap dostum."
            } else {
                "Emre here. Get the Tarik kills done, collect your cash."
            }
            soundEngine.speakCallout(
                line,
                lang,
                VoicePersona.EMRE_PITCH,
                VoicePersona.EMRE_RATE,
                VoicePersona.EMRE_VOICE_ID
            )
        }
    }

    fun closeQuestGiver() {
        _showQuestModal.value = false
        syncPausedState()
    }

    fun openMultiplayer() {
        _showMultiplayerModal.value = true
        syncPausedState()
    }

    fun closeMultiplayer() {
        _showMultiplayerModal.value = false
        syncPausedState()
    }

    fun openSettings() {
        _showSettingsModal.value = true
        syncPausedState()
    }

    fun closeSettings() {
        _showSettingsModal.value = false
        syncPausedState()
    }

    fun togglePause(show: Boolean) {
        _showPauseModal.value = show
        syncPausedState()
    }

    fun returnToMainMenu() {
        closeAllModals()
        simulation.postAction {
            simulation.isCutsceneMode = true
            simulation.cutscenePreset = CutsceneCameraPreset.MEHMET_CLOSEUP
        }
        _screenState.value = GameScreenState.MainMenu
    }

    fun claimQuest(questId: QuestId) {
        viewModelScope.launch {
            if (repository.claimQuest(questId)) {
                soundEngine.play("pickup", 0.95f, 1.1f)
                simulation.refreshProgress(repository.getSnapshot())
            }
        }
    }

    fun buyBlackMarketItem(itemId: String) {
        viewModelScope.launch {
            if (repository.buyBlackMarketItem(itemId)) {
                soundEngine.play("pickup", 0.9f)
                simulation.refreshProgress(repository.getSnapshot())
            }
        }
    }

    fun hostCoopServer(port: Int, playerName: String) {
        viewModelScope.launch {
            repository.saveServerEndpoint(multiplayerManager.resolveLocalIpv4(), port, playerName)
            multiplayerManager.hostServer(port, playerName)
        }
    }

    fun joinCoopServer(ip: String, port: Int, playerName: String) {
        viewModelScope.launch {
            repository.saveServerEndpoint(ip, port, playerName)
            multiplayerManager.connectToServer(ip, port, playerName)
        }
    }

    fun disconnectCoop() {
        multiplayerManager.disconnect()
    }

    fun updateCustomFace(base64: String) {
        viewModelScope.launch {
            repository.saveCustomFace(base64)
            multiplayerManager.setLocalFaceBase64(base64)
            simulation.refreshProgress(repository.getSnapshot())
        }
    }

    fun unlockWeapon(type: WeaponType) {
        viewModelScope.launch {
            if (repository.unlockWeapon(type)) {
                soundEngine.play("build", 0.9f)
                simulation.refreshProgress(repository.getSnapshot())
            }
        }
    }

    fun upgradeMag7(part: String) {
        viewModelScope.launch {
            if (repository.upgradeMag7(part)) {
                soundEngine.play("build", 0.9f)
                simulation.refreshProgress(repository.getSnapshot())
            }
        }
    }

    fun upgradeSecondaryWeapon(type: WeaponType) {
        viewModelScope.launch {
            if (repository.upgradeSecondaryWeapon(type)) {
                soundEngine.play("build", 0.9f)
                simulation.refreshProgress(repository.getSnapshot())
            }
        }
    }

    fun upgradeBaseStructure(structure: BaseStructure) {
        viewModelScope.launch {
            if (repository.upgradeBaseStructure(structure)) {
                soundEngine.play("build", 0.95f)
                simulation.refreshProgress(repository.getSnapshot())
            }
        }
    }

    fun craftAmmo(type: WeaponType) {
        viewModelScope.launch {
            if (repository.craftAmmo(type)) {
                soundEngine.play("pickup", 0.85f)
                simulation.refreshProgress(repository.getSnapshot())
            }
        }
    }

    fun craftMedkit() {
        viewModelScope.launch {
            if (repository.craftMedkit()) {
                soundEngine.play("pickup", 0.85f)
                simulation.refreshProgress(repository.getSnapshot())
            }
        }
    }

    fun craftGrenades() {
        viewModelScope.launch {
            if (repository.craftGrenades()) {
                soundEngine.play("pickup", 0.85f, 1.1f)
                simulation.refreshProgress(repository.getSnapshot())
            }
        }
    }

    fun selectClothingSkin(skinName: String) {
        updateAllSettings { it.copy(selectedClothingSkin = skinName) }
    }

    fun selectGunSkin(skinName: String) {
        updateAllSettings { it.copy(selectedGunSkin = skinName) }
    }

    fun selectVoicePersona(personaId: Int) {
        updateAllSettings { it.copy(voicePersona = personaId) }
        val persona = VoicePersona.fromId(personaId)
        val lang = simulation.progress.subtitleLanguage
        val sample = if (lang == "TR") {
            "MAG-7 hazır. Sürü gelsin bakalım!"
        } else {
            "MAG-7 loaded. Bring on the Tarik horde!"
        }
        soundEngine.playPersonaVocal("shout", persona.id, 0.72f)
        soundEngine.speakCallout(sample, lang, persona.pitch, persona.speechRate, persona.id)
    }

    fun updateAllSettings(transform: (GameProgressEntity) -> GameProgressEntity) {
        viewModelScope.launch {
            repository.updateAllSettings(transform)
            val updated = repository.getSnapshot()
            applyAudioSettings(updated)
            simulation.refreshProgress(updated)
        }
    }

    fun resetCampaign() {
        viewModelScope.launch {
            repository.resetCampaign()
            simulation.refreshProgress(repository.getSnapshot())
        }
    }

    override fun onCleared() {
        super.onCleared()
        multiplayerManager.disconnect()
        soundEngine.release()
    }
}
