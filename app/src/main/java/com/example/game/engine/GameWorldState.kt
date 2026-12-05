package com.example.game.engine

import com.example.data.GameProgressEntity
import com.example.game.audio.SoundEngine
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponStats
import com.example.game.model.WeaponType
import com.example.game.net.MultiplayerManager
import com.example.game.net.RemotePlayerState
import com.example.game.story.CalloutCatalog
import com.example.game.story.CalloutKind
import com.example.game.story.CutsceneCameraPreset
import com.example.game.story.StoryCatalog
import com.example.game.story.SubtitleEntry
import com.example.game.story.TarikVariant
import com.example.game.story.VoicePersona
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class AabbObstacle(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val height: Float,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val isBuilding: Boolean = false
)

enum class BuildPieceType(val label: String, val scrapCost: Int) {
    WALL("WALL", 12),
    RAMP("RAMP", 12),
    FLOOR("FLOOR", 10),
    SPIKE_BARRICADE("SPIKE", 16)
}

data class BuiltStructure(
    val id: Int,
    val type: BuildPieceType,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    var hp: Float = 240f,
    val maxHp: Float = 240f
)

data class QuestGiverNpc(
    val id: Int,
    val name: String,
    val zoneLabel: String,
    val x: Float,
    val z: Float,
    val yawDeg: Float
)

enum class CrateKind(val label: String) {
    AMMO("12G / AMMO"),
    SCRAP("SCRAP METAL"),
    TECH("TECH PARTS"),
    MEDKIT("MEDKIT"),
    CASH("CASH STASH")
}

data class SupplyCrate(
    val id: Int,
    val x: Float,
    val z: Float,
    val kind: CrateKind,
    var collected: Boolean = false,
    val bobOffset: Float = Random.nextFloat() * 6.28f
)

data class TarikZombie(
    val id: Int,
    val variant: TarikVariant,
    var x: Float,
    var z: Float,
    var yaw: Float,
    var hp: Float,
    val maxHp: Float,
    val hasBadClothes: Boolean = Random.nextFloat() < 0.72f,
    val clothesSeed: Int = Random.nextInt(1000),
    var walkPhase: Float = Random.nextFloat() * 6.28f,
    var hitFlashTimer: Float = 0f,
    var attackCooldown: Float = 0f,
    var isAwareOfPlayer: Boolean = true,
    var wanderAngle: Float = Random.nextFloat() * 6.28f,
    var wanderTimer: Float = 0f,
    var knockbackVx: Float = 0f,
    var knockbackVz: Float = 0f,
    var deadTimer: Float = -1f
)

data class TracerBeam(
    val x1: Float,
    val y1: Float,
    val z1: Float,
    val x2: Float,
    val y2: Float,
    val z2: Float,
    var life: Float,
    val maxLife: Float,
    val isTurret: Boolean = false
)

data class Particle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

data class ActiveGrenade(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var fuseSec: Float = 1.6f,
    var spin: Float = 0f,
    val isRemote: Boolean = false
)

data class ProjectedTarikLabel(
    val id: Int,
    val name: String,
    val normX: Float,
    val normY: Float,
    val hpFraction: Float,
    val confused: Boolean,
    val distance: Float,
    val isNpc: Boolean = false
)

data class KillfeedEntry(
    val id: Long,
    val text: String,
    val isHeadshot: Boolean,
    val isTurret: Boolean = false
)

data class MinimapBlip(
    val dx: Float,
    val dz: Float,
    val isAlert: Boolean,
    val isCrate: Boolean = false,
    val isNpc: Boolean = false,
    val isAlly: Boolean = false
)

data class HudSnapshot(
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val activeWeapon: WeaponType = WeaponType.MAG7,
    val magAmmo: Int = 5,
    val maxMagAmmo: Int = 5,
    val reserveAmmo: Int = 40,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isAds: Boolean = false,
    val isCrouching: Boolean = false,
    val isBuildMode: Boolean = false,
    val selectedBuildPiece: BuildPieceType = BuildPieceType.WALL,
    val isInvisible: Boolean = false,
    val cloakRemainingSec: Float = 0f,
    val cloakCooldownSec: Float = 0f,
    val cloakMaxCooldownSec: Float = 22f,
    val crosshairSpreadPx: Float = 14f,
    val hitmarkerTimer: Float = 0f,
    val hitmarkerHeadshot: Boolean = false,
    val hurtFlashTimer: Float = 0f,
    val scrapAvailable: Int = 180,
    val techEarned: Int = 0,
    val cashAvailable: Int = 250,
    val medkits: Int = 3,
    val grenades: Int = 3,
    val meleeCooldownSec: Float = 0f,
    val coopPlayerCount: Int = 1,
    val kills: Int = 0,
    val killStreak: Int = 0,
    val headshots: Int = 0,
    val remainingTarik: Int = 0,
    val currentWave: Int = 1,
    val currentFps: Int = 60,
    val isNearCrate: SupplyCrate? = null,
    val isNearSafehouse: Boolean = false,
    val nearQuestGiver: QuestGiverNpc? = null,
    val bannerMessage: String? = null,
    val killfeed: List<KillfeedEntry> = emptyList(),
    val subtitles: List<SubtitleEntry> = emptyList(),
    val tarikLabels: List<ProjectedTarikLabel> = emptyList(),
    val minimapBlips: List<MinimapBlip> = emptyList(),
    val playerYawRad: Float = 0f,
    val playerX: Float = 0f,
    val playerZ: Float = 19f,
    val unlockedWeapons: List<WeaponType> = listOf(WeaponType.MAG7),
    val ammoMap: Map<WeaponType, Pair<Int, Int>> = emptyMap(),
    val waveCompleted: Boolean = false,
    val playerDead: Boolean = false
)

class GameSimulation {

    val arenaHalfSize = 44f
    val safehouseX = 0f
    val safehouseZ = 22f
    val northSafeX = 0f
    val northSafeZ = -34f
    val safehouseRadius = 7.5f

    // Player state (Infinite Stamina + Jump + Ramp Elevation!)
    var playerX = 0f
    var playerY = 1.65f
    var playerFeetY = 0f
    var playerVy = 0f
    var isGrounded = true
    var playerZ = 19f
    var playerYaw = 0f
    var playerPitch = 0f
    var walkBobPhase = 0f
    var health = 100f
    var maxHealth = 100f
    var isCrouching = false
    var isAds = false
    var isSprinting = false

    // Fortnite/Rust Build Mode
    @Volatile var isBuildMode = false
    @Volatile var selectedBuildPiece = BuildPieceType.WALL

    // Input state from HUD / Keyboard / Mouse / Controller
    @Volatile var moveInputX = 0f
    @Volatile var moveInputY = 0f
    @Volatile var rightStickX = 0f
    @Volatile var rightStickY = 0f
    @Volatile var isFiringHeld = false
    @Volatile var autoFireEnabled = false
    @Volatile var lookSensitivity = 1.0f
    @Volatile var adsSensitivityMult = 0.65f
    @Volatile var invertYAxis = false
    @Volatile var cameraShakeEnabled = true

    // Recoil & weapon animation state
    var recoilPitchOffset = 0f
    var recoilYawOffset = 0f
    var gunKickback = 0f
    var gunMuzzleFlashTimer = 0f
    var pumpAnimTimer = 0f
    var screenShake = 0f
    var fireCooldown = 0f
    var reloadTimer = 0f
    var reloadTotalDuration = 1.5f
    var isReloading = false
    private var pendingPumpSoundTimer = -1f
    var meleeCooldown = 0f
    var meleeAnimTimer = 0f
    var grenades = 3
    var coopPlayerCount = 1
    private var stepSoundAccum = 0f
    private var zStepTimer = 1.2f
    private var wasGrounded = true

    // 10-second Invisibility Cloak
    var cloakActiveTimer = 0f
    var cloakCooldownTimer = 0f
    var cloakMaxCooldown = 22f
    val isInvisible: Boolean get() = cloakActiveTimer > 0f

    // Weapons & Inventory
    var progress: GameProgressEntity = GameProgressEntity()
        private set
    var activeWeapon: WeaponType = WeaponType.MAG7
    private val magCounts = mutableMapOf<WeaponType, Int>()
    private val reserveCounts = mutableMapOf<WeaponType, Int>()
    var medkits = 3

    // Progression counters for current run
    var runKills = 0
    private var flushedKills = 0
    var killStreak = 0
    private var streakResetTimer = 0f
    var runHeadshots = 0
    private var flushedHeadshots = 0
    var runScrap = 0
    var runTech = 0
    var runCash = 0
    var runScavenges = 0
    var runBuilds = 0
    var runStealthKills = 0
    var currentWave = 1
    var isEndlessMode = false
    var activeChapter = 1
    var waveCompleted = false
    var playerDead = false

    // Feedback & Subtitles
    var hitmarkerTimer = 0f
    var hitmarkerHeadshot = false
    var hurtFlashTimer = 0f
    var bannerMessage: String? = null
    private var bannerTimer = 0f
    private var turretCooldown = 0f
    var turretYaw = 0f
    private var groanTimer = 2.5f
    @Volatile var currentFps = 60

    // World objects
    val obstacles = mutableListOf<AabbObstacle>()
    val builtStructures = mutableListOf<BuiltStructure>()
    val questGivers = listOf(
        QuestGiverNpc(1, "EMRE", "SOUTH SAFEHOUSE", 2.8f, 20.5f, 180f),
        QuestGiverNpc(2, "EMRE", "NORTH OUTPOST", -2.5f, -34.0f, 0f)
    )
    val barrels = mutableListOf<Pair<Float, Float>>()
    val streetLamps = mutableListOf<Pair<Float, Float>>()
    val crates = mutableListOf<SupplyCrate>()
    val zombies = mutableListOf<TarikZombie>()
    val tracers = mutableListOf<TracerBeam>()
    val particles = mutableListOf<Particle>()
    val activeGrenades = mutableListOf<ActiveGrenade>()
    val killfeed = mutableListOf<KillfeedEntry>()
    val subtitles = mutableListOf<SubtitleEntry>()
    val projectedLabels = mutableListOf<ProjectedTarikLabel>()

    // Cutscene & Pause mode
    @Volatile var isPaused = false
    @Volatile var isCutsceneMode = false
    @Volatile var cutscenePreset = CutsceneCameraPreset.MEHMET_CLOSEUP
    @Volatile var cutsceneTime = 0f

    private var spawnQueue = mutableListOf<TarikVariant>()
    private var spawnTimer = 0f
    private var nextId = 1
    private var killfeedId = 1L
    private var subtitleId = 1L
    private val pendingActions = ConcurrentLinkedQueue<() -> Unit>()

    var soundEngine: SoundEngine? = null
    var multiplayerManager: MultiplayerManager? = null
    var dawnGlow = 0.08f
        private set

    init {
        buildCityGeometry()
    }

    fun postAction(action: () -> Unit) {
        pendingActions.add(action)
    }

    data class RunAmmoLoot(
        val scrap: Int,
        val tech: Int,
        val cash: Int,
        val kills: Int,
        val headshots: Int,
        val scavenges: Int,
        val builds: Int,
        val stealthKills: Int,
        val medkits: Int,
        val grenades: Int,
        val mag7Total: Int,
        val pistolTotal: Int,
        val rifleTotal: Int,
        val sniperTotal: Int
    )

    fun extractAndResetRunLoot(): RunAmmoLoot {
        val deltaKills = (runKills - flushedKills).coerceAtLeast(0)
        val deltaHeadshots = (runHeadshots - flushedHeadshots).coerceAtLeast(0)
        flushedKills = runKills
        flushedHeadshots = runHeadshots
        val result = RunAmmoLoot(
            scrap = runScrap,
            tech = runTech,
            cash = runCash,
            kills = deltaKills,
            headshots = deltaHeadshots,
            scavenges = runScavenges,
            builds = runBuilds,
            stealthKills = runStealthKills,
            medkits = medkits,
            grenades = grenades,
            mag7Total = (magCounts[WeaponType.MAG7] ?: 0) + (reserveCounts[WeaponType.MAG7] ?: 0),
            pistolTotal = (magCounts[WeaponType.PISTOL] ?: 0) + (reserveCounts[WeaponType.PISTOL] ?: 0),
            rifleTotal = (magCounts[WeaponType.RIFLE] ?: 0) + (reserveCounts[WeaponType.RIFLE] ?: 0),
            sniperTotal = (magCounts[WeaponType.SNIPER] ?: 0) + (reserveCounts[WeaponType.SNIPER] ?: 0)
        )
        runScrap = 0
        runTech = 0
        runCash = 0
        runScavenges = 0
        runBuilds = 0
        runStealthKills = 0
        return result
    }

    fun refreshProgress(updated: GameProgressEntity) {
        postAction {
            progress = updated
            maxHealth = 100f + (updated.barricadeLevel - 1) * 10f
            health = min(maxHealth, health)
            medkits = updated.medkits
            grenades = updated.grenades
            cloakMaxCooldown = (22f - (updated.generatorLevel - 1) * 2.2f).coerceAtLeast(12f)
            autoFireEnabled = updated.autoFireEnabled
            lookSensitivity = updated.lookSensitivity
            adsSensitivityMult = updated.adsSensitivityMultiplier
            invertYAxis = updated.invertYAxis
            cameraShakeEnabled = updated.cameraShakeEnabled
            reserveCounts[WeaponType.MAG7] = (updated.mag7ReserveShells - (magCounts[WeaponType.MAG7] ?: 0)).coerceAtLeast(0)
            reserveCounts[WeaponType.PISTOL] = (updated.pistolReserveAmmo - (magCounts[WeaponType.PISTOL] ?: 0)).coerceAtLeast(0)
            reserveCounts[WeaponType.RIFLE] = (updated.rifleReserveAmmo - (magCounts[WeaponType.RIFLE] ?: 0)).coerceAtLeast(0)
            reserveCounts[WeaponType.SNIPER] = (updated.sniperReserveAmmo - (magCounts[WeaponType.SNIPER] ?: 0)).coerceAtLeast(0)
        }
    }

    private fun buildCityGeometry() {
        obstacles.clear()
        barrels.clear()
        streetLamps.clear()

        val wallColorR = 0.16f
        val wallColorG = 0.17f
        val wallColorB = 0.21f
        obstacles += AabbObstacle(-48f, -44f, -48f, 48f, 22f, wallColorR, wallColorG, wallColorB, true)
        obstacles += AabbObstacle(44f, 48f, -48f, 48f, 22f, wallColorR, wallColorG, wallColorB, true)
        obstacles += AabbObstacle(-48f, 48f, -48f, -44f, 22f, wallColorR, wallColorG, wallColorB, true)
        obstacles += AabbObstacle(-48f, 48f, 44f, 48f, 22f, wallColorR, wallColorG, wallColorB, true)

        obstacles += AabbObstacle(-28f, -14f, -28f, -12f, 16f, 0.19f, 0.20f, 0.24f, true)
        obstacles += AabbObstacle(14f, 28f, -28f, -12f, 19f, 0.17f, 0.19f, 0.23f, true)
        obstacles += AabbObstacle(-30f, -16f, 4f, 18f, 14f, 0.20f, 0.18f, 0.20f, true)
        obstacles += AabbObstacle(16f, 30f, 4f, 18f, 17f, 0.18f, 0.20f, 0.25f, true)

        obstacles += AabbObstacle(-7f, -3.5f, -10f, -8f, 1.35f, 0.35f, 0.16f, 0.14f, false)
        obstacles += AabbObstacle(4.5f, 8.5f, -4f, -2f, 1.45f, 0.20f, 0.27f, 0.32f, false)
        obstacles += AabbObstacle(-5f, 5f, -22f, -20.5f, 1.15f, 0.36f, 0.36f, 0.38f, false)
        obstacles += AabbObstacle(-10f, -8f, 10f, 14f, 1.8f, 0.26f, 0.28f, 0.26f, false)

        barrels += -8.5f to -14f
        barrels += 9.5f to -6f
        barrels += -11f to 8f
        barrels += 10f to 15f
        barrels += -4f to 26f
        barrels += 4f to 26f
        barrels += -4f to -36f
        barrels += 4f to -36f

        streetLamps += -9f to -24f
        streetLamps += 9f to -12f
        streetLamps += -9f to 0f
        streetLamps += 9f to 12f
        streetLamps += 0f to 25f
        streetLamps += 0f to -35f
    }

    fun startMission(
        entity: GameProgressEntity,
        chapterNumber: Int,
        endless: Boolean,
        playerCount: Int = 1
    ) {
        progress = entity
        activeChapter = chapterNumber
        isEndlessMode = endless
        coopPlayerCount = playerCount.coerceIn(1, 4)
        currentWave = 1
        waveCompleted = false
        playerDead = false
        isBuildMode = false

        playerX = 0f
        playerFeetY = 0f
        playerVy = 0f
        isGrounded = true
        wasGrounded = true
        playerY = 1.65f
        playerZ = 19f
        playerYaw = 0f
        playerPitch = 0f
        isCrouching = false
        isAds = false
        maxHealth = 100f + (entity.barricadeLevel - 1) * 10f
        health = maxHealth

        recoilPitchOffset = 0f
        recoilYawOffset = 0f
        gunKickback = 0f
        gunMuzzleFlashTimer = 0f
        pumpAnimTimer = 0f
        screenShake = 0f
        fireCooldown = 0f
        meleeCooldown = 0f
        meleeAnimTimer = 0f
        stepSoundAccum = 0f
        isReloading = false
        reloadTimer = 0f
        cloakActiveTimer = 0f
        cloakCooldownTimer = 0f
        cloakMaxCooldown = (22f - (entity.generatorLevel - 1) * 2.2f).coerceAtLeast(12f)

        runKills = 0
        flushedKills = 0
        killStreak = 0
        streakResetTimer = 0f
        runHeadshots = 0
        flushedHeadshots = 0
        runScrap = 0
        runTech = 0
        runCash = 0
        runScavenges = 0
        runBuilds = 0
        runStealthKills = 0
        medkits = entity.medkits
        grenades = entity.grenades.coerceAtLeast(3)
        autoFireEnabled = entity.autoFireEnabled
        lookSensitivity = entity.lookSensitivity
        adsSensitivityMult = entity.adsSensitivityMultiplier
        invertYAxis = entity.invertYAxis
        cameraShakeEnabled = entity.cameraShakeEnabled

        activeWeapon = WeaponType.MAG7
        for (w in WeaponType.entries) {
            val stats = WeaponCatalog.statsFor(w, entity)
            val totalReserve = WeaponCatalog.reserveAmmo(w, entity)
            val mag = min(stats.magCapacity, totalReserve)
            magCounts[w] = if (w == WeaponType.MAG7 && mag == 0) 5 else mag
            reserveCounts[w] = (totalReserve - (magCounts[w] ?: 0)).coerceAtLeast(0)
        }

        zombies.clear()
        tracers.clear()
        particles.clear()
        activeGrenades.clear()
        killfeed.clear()
        subtitles.clear()
        builtStructures.clear()
        crates.clear()

        spawnSupplyCrates()
        val coopTag = if (coopPlayerCount > 1) " [${coopPlayerCount}P CO-OP]" else ""
        if (endless) {
            dawnGlow = 0.14f
            queueEndlessWave(1)
            showBanner("ENDLESS SIEGE$coopTag — WAVE 1")
        } else {
            val chapter = StoryCatalog.chapter(chapterNumber)
            dawnGlow = chapter.dawnGlow
            queueChapterHorde(chapterNumber)
            showBanner("CHAPTER ${chapter.number}: ${chapter.title}$coopTag")
        }
    }

    private fun spawnSupplyCrates() {
        val spots = listOf(
            -20f to -34f, 20f to -34f,
            -35f to -6f, 35f to -6f,
            -6f to -30f, 8f to -18f,
            -24f to 24f, 24f to 24f,
            0f to -39f, -12f to -2f
        )
        val kinds = listOf(
            CrateKind.AMMO, CrateKind.SCRAP, CrateKind.TECH, CrateKind.CASH,
            CrateKind.AMMO, CrateKind.SCRAP, CrateKind.MEDKIT, CrateKind.CASH,
            CrateKind.SCRAP, CrateKind.MEDKIT
        )
        spots.forEachIndexed { idx, (x, z) ->
            crates += SupplyCrate(id = nextId++, x = x, z = z, kind = kinds[idx % kinds.size])
        }
    }

    private fun queueChapterHorde(chapterNum: Int) {
        val chapter = StoryCatalog.chapter(chapterNum)
        val scale = StoryCatalog.scaleFactorForPlayers(coopPlayerCount)
        val list = mutableListOf<TarikVariant>()
        repeat((chapter.shamblerCount * scale).toInt()) { list += TarikVariant.SHAMBLER }
        repeat((chapter.runnerCount * scale).toInt()) { list += TarikVariant.RUNNER }
        repeat((chapter.armoredCount * scale).toInt()) { list += TarikVariant.ARMORED }
        repeat((chapter.bruteCount * scale).toInt()) { list += TarikVariant.BRUTE }
        list.shuffle()
        spawnQueue = list
        spawnTimer = if (coopPlayerCount > 1) 0.55f else 0.8f
    }

    private fun queueEndlessWave(wave: Int) {
        val scale = StoryCatalog.scaleFactorForPlayers(coopPlayerCount)
        val list = mutableListOf<TarikVariant>()
        val shamblers = ((6 + wave * 2) * scale).toInt()
        val runners = ((2 + wave * 2) * scale).toInt()
        val armored = if (wave >= 2) (wave * scale).toInt() else 0
        val brutes = if (wave >= 3) (((wave - 1) / 2) * scale).toInt().coerceAtLeast(1) else 0
        repeat(shamblers) { list += TarikVariant.SHAMBLER }
        repeat(runners) { list += TarikVariant.RUNNER }
        repeat(armored) { list += TarikVariant.ARMORED }
        repeat(brutes) { list += TarikVariant.BRUTE }
        list.shuffle()
        spawnQueue = list
        spawnTimer = if (coopPlayerCount > 1) 0.5f else 0.7f
    }

    fun update(dtRaw: Float) {
        while (true) {
            val action = pendingActions.poll() ?: break
            action()
        }
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        if (isPaused) return
        if (isCutsceneMode) {
            cutsceneTime += dt
            return
        }
        if (playerDead || waveCompleted) return

        // Update timers
        hitmarkerTimer = max(0f, hitmarkerTimer - dt)
        hurtFlashTimer = max(0f, hurtFlashTimer - dt)
        gunMuzzleFlashTimer = max(0f, gunMuzzleFlashTimer - dt)
        pumpAnimTimer = max(0f, pumpAnimTimer - dt)
        screenShake = max(0f, screenShake - dt * 3.5f)
        fireCooldown = max(0f, fireCooldown - dt)
        meleeCooldown = max(0f, meleeCooldown - dt)
        meleeAnimTimer = max(0f, meleeAnimTimer - dt)
        if (streakResetTimer > 0f) {
            streakResetTimer -= dt
            if (streakResetTimer <= 0f) killStreak = 0
        }
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerMessage = null
        }

        // Subtitle expiration
        val sIter = subtitles.iterator()
        while (sIter.hasNext()) {
            val s = sIter.next()
            s.remainingSec -= dt
            if (s.remainingSec <= 0f) sIter.remove()
        }

        if (pendingPumpSoundTimer > 0f) {
            pendingPumpSoundTimer -= dt
            if (pendingPumpSoundTimer <= 0f) {
                soundEngine?.play("pump", 0.72f)
                emitSoundSubtitle("pump-action rack", "pompalı kurma sesi")
            }
        }

        // Cloak countdown (10 seconds active invisibility!)
        if (cloakActiveTimer > 0f) {
            cloakActiveTimer = max(0f, cloakActiveTimer - dt)
            if (cloakActiveTimer == 0f) {
                showBanner("CLOAK EXPIRED — TARIK CAN SEE YOU!")
            }
        } else if (cloakCooldownTimer > 0f) {
            cloakCooldownTimer = max(0f, cloakCooldownTimer - dt)
        }

        // Smooth recoil recovery
        recoilPitchOffset *= (1f - min(1f, dt * 8.5f))
        recoilYawOffset *= (1f - min(1f, dt * 8.5f))
        gunKickback *= (1f - min(1f, dt * 11f))

        // Controller right-stick continuous look
        if (abs(rightStickX) > 0.05f || abs(rightStickY) > 0.05f) {
            val speed = 2.4f * lookSensitivity * (if (isAds) adsSensitivityMult else 1f)
            playerYaw -= rightStickX * speed * dt
            val ySign = if (invertYAxis) 1f else -1f
            playerPitch = (playerPitch + rightStickY * speed * ySign * dt).coerceIn(-1.15f, 1.15f)
        }

        if (isReloading) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) {
                finishReload()
            }
        }

        updatePlayerMovement(dt)

        // Passive Generator heal near either Safe Zone
        if (isInsideAnySafeZone(playerX, playerZ) && health < maxHealth) {
            val healRate = 2.2f + progress.generatorLevel * 1.2f
            health = min(maxHealth, health + healRate * dt)
        }

        for (c in crates) {
            if (!c.collected && hypot(playerX - c.x, playerZ - c.z) < 1.9f) {
                collectCrate(c)
            }
        }

        // Firing or Building
        val shouldAutoFire = autoFireEnabled && !isBuildMode && !isInvisible && isCrosshairOnTarik()
        if ((isFiringHeld || shouldAutoFire) && fireCooldown <= 0f && !isReloading) {
            if (isBuildMode) {
                placeCurrentBuildPiece()
                isFiringHeld = false
                fireCooldown = 0.25f
            } else {
                val stats = activeStats()
                if (stats.isFullAuto || isFiringHeld || shouldAutoFire) {
                    fireWeapon()
                    if (!stats.isFullAuto) {
                        isFiringHeld = false
                    }
                }
            }
        }

        updateSpawner(dt)
        updateZombies(dt)
        updateTurret(dt)
        updateGrenades(dt)
        updateEffects(dt)

        if (spawnQueue.isEmpty() && zombies.none { it.deadTimer < 0f }) {
            if (isEndlessMode) {
                currentWave++
                runScrap += 35 + currentWave * 10
                runTech += 5 + currentWave * 2
                runCash += 75 + currentWave * 20
                spawnSupplyCrates()
                queueEndlessWave(currentWave)
                showBanner("WAVE ${currentWave - 1} CRUSHED! WAVE $currentWave INCOMING!")
            } else {
                waveCompleted = true
                val chapter = StoryCatalog.chapter(activeChapter)
                runScrap += chapter.rewardScrap
                runTech += chapter.rewardTech
                runCash += chapter.rewardCash
                showBanner("SECTOR CLEARED!")
            }
        }
    }

    private fun updatePlayerMovement(dt: Float) {
        val len = hypot(moveInputX, moveInputY)
        if (len > 0.05f) {
            val nx = moveInputX / max(1f, len)
            val ny = moveInputY / max(1f, len)
            // Infinite Stamina — Sprint freely whenever pushed past 0.82!
            isSprinting = len > 0.82f && !isAds && !isCrouching
            val baseSpeed = when {
                isCrouching -> 3.6f
                isAds -> 4.0f
                isSprinting -> 7.6f
                else -> 5.5f
            }
            val sinY = sin(playerYaw)
            val cosY = cos(playerYaw)
            val vx = (nx * cosY - ny * sinY) * baseSpeed
            val vz = (-nx * sinY - ny * cosY) * baseSpeed

            moveWithCollisions(vx * dt, vz * dt)
            walkBobPhase += dt * (if (isSprinting) 13.5f else 9f)
            if (isGrounded) {
                stepSoundAccum += dt
                val stepInterval = if (isSprinting) 0.28f else if (isCrouching) 0.54f else 0.42f
                if (stepSoundAccum >= stepInterval) {
                    stepSoundAccum = 0f
                    soundEngine?.play("step", if (isSprinting) 0.55f else 0.38f, 0.92f + Random.nextFloat() * 0.16f)
                    if (isSprinting) {
                        emitSoundSubtitle("heavy sprinting footsteps", "hızlı koşu adımları")
                    }
                }
            }
        } else {
            isSprinting = false
            stepSoundAccum = 0.22f
            walkBobPhase += dt * 1.5f
        }

        // Gravity & Jump + Fortnite/Rust Ramp/Floor Elevation
        val floorSupportY = computeSupportHeight(playerX, playerZ)
        if (!isGrounded || playerFeetY > floorSupportY + 0.02f || playerVy > 0f) {
            playerVy -= 20f * dt
            playerFeetY += playerVy * dt
            if (playerFeetY <= floorSupportY) {
                playerFeetY = floorSupportY
                playerVy = 0f
                if (!wasGrounded) {
                    soundEngine?.play("land", 0.68f)
                    emitSoundSubtitle("heavy boot landing", "sert yere iniş sesi")
                }
                isGrounded = true
            }
        } else {
            playerFeetY = floorSupportY
        }
        wasGrounded = isGrounded

        val eyeOffset = if (isCrouching) 1.08f else 1.65f
        playerY += ((playerFeetY + eyeOffset) - playerY) * min(1f, dt * 14f)
    }

    private fun computeSupportHeight(x: Float, z: Float): Float {
        var bestY = 0f
        for (b in builtStructures) {
            if (b.type == BuildPieceType.FLOOR) {
                if (abs(x - b.x) <= 1.65f && abs(z - b.z) <= 1.65f && playerFeetY >= b.y - 0.8f) {
                    bestY = max(bestY, b.y)
                }
            } else if (b.type == BuildPieceType.RAMP) {
                if (abs(x - b.x) <= 1.65f && abs(z - b.z) <= 1.65f) {
                    val rad = Math.toRadians(b.yawDeg.toDouble()).toFloat()
                    // Local forward coordinate along ramp (-1.5 to +1.5)
                    val localZ = (x - b.x) * sin(rad) + (z - b.z) * cos(rad)
                    val t = ((-localZ + 1.5f) / 3.0f).coerceIn(0f, 1f)
                    val rampY = b.y + t * 2.8f
                    if (playerFeetY >= rampY - 1.1f) {
                        bestY = max(bestY, rampY)
                    }
                }
            }
        }
        return bestY
    }

    fun triggerJump() {
        if (isGrounded) {
            playerVy = 7.8f
            isGrounded = false
            wasGrounded = false
            soundEngine?.play("jump", 0.65f)
            emitSoundSubtitle("boot jump", "zıplama sesi")
        }
    }

    private fun moveWithCollisions(dx: Float, dz: Float) {
        val r = 0.52f
        val newX = (playerX + dx).coerceIn(-arenaHalfSize + r, arenaHalfSize - r)
        if (!collidesObstacle(newX, playerZ, r, isPlayer = true)) {
            playerX = newX
        }
        val newZ = (playerZ + dz).coerceIn(-arenaHalfSize + r, arenaHalfSize - r)
        if (!collidesObstacle(playerX, newZ, r, isPlayer = true)) {
            playerZ = newZ
        }
    }

    private fun collidesObstacle(x: Float, z: Float, radius: Float, isPlayer: Boolean): Boolean {
        for (o in obstacles) {
            if (x + radius > o.minX && x - radius < o.maxX &&
                z + radius > o.minZ && z - radius < o.maxZ
            ) {
                return true
            }
        }
        for (b in builtStructures) {
            if (b.type == BuildPieceType.WALL || b.type == BuildPieceType.SPIKE_BARRICADE) {
                if (isPlayer && playerFeetY >= b.y + 2.4f) continue
                val rad = Math.toRadians(b.yawDeg.toDouble()).toFloat()
                val halfW = if (abs(sin(rad)) > 0.7f) 0.25f else 1.55f
                val halfD = if (abs(sin(rad)) > 0.7f) 1.55f else 0.25f
                if (x + radius > b.x - halfW && x - radius < b.x + halfW &&
                    z + radius > b.z - halfD && z - radius < b.z + halfD
                ) {
                    return true
                }
            }
        }
        return false
    }

    fun computeBuildPreviewPose(): Triple<Float, Float, Float> {
        val rawX = playerX - sin(playerYaw) * 3.1f
        val rawZ = playerZ - cos(playerYaw) * 3.1f
        val gx = round(rawX / 3f) * 3f
        val gz = round(rawZ / 3f) * 3f
        val snappedYaw = round(Math.toDegrees(playerYaw.toDouble()).toFloat() / 90f) * 90f
        return Triple(gx.coerceIn(-40f, 40f), gz.coerceIn(-40f, 40f), snappedYaw)
    }

    fun toggleBuildMode() {
        isBuildMode = !isBuildMode
    }

    fun selectBuildPiece(piece: BuildPieceType) {
        selectedBuildPiece = piece
        isBuildMode = true
    }

    fun placeCurrentBuildPiece() {
        val totalScrap = progress.scrap + runScrap
        val cost = selectedBuildPiece.scrapCost
        if (totalScrap < cost) {
            showBanner("NEED $cost SCRAP TO BUILD ${selectedBuildPiece.label}")
            return
        }
        if (runScrap >= cost) {
            runScrap -= cost
        } else {
            val rem = cost - runScrap
            runScrap = 0
            progress = progress.copy(scrap = (progress.scrap - rem).coerceAtLeast(0))
        }

        val (gx, gz, gyaw) = computeBuildPreviewPose()
        val baseY = if (selectedBuildPiece == BuildPieceType.FLOOR) {
            max(2.8f, round(playerFeetY / 2.8f) * 2.8f + 2.8f)
        } else {
            round(playerFeetY / 2.8f) * 2.8f
        }
        placeStructureInternal(selectedBuildPiece, gx, baseY, gz, gyaw, fromRemote = false)
        multiplayerManager?.broadcastBuild(selectedBuildPiece, gx, baseY, gz, gyaw)
    }

    fun placeStructureInternal(
        type: BuildPieceType,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        fromRemote: Boolean
    ) {
        builtStructures += BuiltStructure(
            id = nextId++,
            type = type,
            x = x,
            y = y,
            z = z,
            yawDeg = yawDeg
        )
        if (!fromRemote) {
            runBuilds++
            soundEngine?.play("build", 0.9f)
            emitSoundSubtitle("timber & steel snap", "ahşap ve çelik inşa sesi")
            triggerCallout(CalloutKind.BUILD)
        }
    }

    fun applyLookDelta(dxPixels: Float, dyPixels: Float) {
        val adsScale = if (isAds) adsSensitivityMult else 1.0f
        val sens = 0.0036f * lookSensitivity * adsScale
        val ySign = if (invertYAxis) 1f else -1f
        playerYaw -= dxPixels * sens
        playerPitch = (playerPitch + dyPixels * sens * ySign).coerceIn(-1.15f, 1.15f)
    }

    fun activeStats(): WeaponStats = WeaponCatalog.statsFor(activeWeapon, progress)

    fun triggerFirePress() {
        isFiringHeld = true
        if (isBuildMode) {
            if (fireCooldown <= 0f) {
                placeCurrentBuildPiece()
                fireCooldown = 0.25f
            }
            return
        }
        if (fireCooldown <= 0f && !isReloading) {
            fireWeapon()
        }
    }

    fun triggerFireRelease() {
        isFiringHeld = false
    }

    fun switchWeapon(type: WeaponType) {
        if (!WeaponCatalog.isUnlocked(type, progress) || type == activeWeapon) return
        isBuildMode = false
        activeWeapon = type
        isReloading = false
        reloadTimer = 0f
        fireCooldown = 0.22f
        soundEngine?.play("reload", 0.55f, 1.2f)
    }

    fun startReload() {
        if (isReloading) return
        val stats = activeStats()
        val curMag = magCounts[activeWeapon] ?: 0
        val reserve = reserveCounts[activeWeapon] ?: 0
        if (curMag >= stats.magCapacity || reserve <= 0) return
        isReloading = true
        reloadTotalDuration = stats.reloadDurationSec
        reloadTimer = stats.reloadDurationSec
        soundEngine?.play("reload", 0.85f)
        soundEngine?.playPersonaVocal("shout", progress.voicePersona, 0.72f)
        emitSoundSubtitle("weapon reload clack", "silah şarjör sesi")
        triggerCallout(CalloutKind.RELOAD)
    }

    private fun finishReload() {
        isReloading = false
        reloadTimer = 0f
        val stats = activeStats()
        val curMag = magCounts[activeWeapon] ?: 0
        val reserve = reserveCounts[activeWeapon] ?: 0
        val needed = stats.magCapacity - curMag
        val loaded = min(needed, reserve)
        magCounts[activeWeapon] = curMag + loaded
        reserveCounts[activeWeapon] = reserve - loaded
    }

    fun activateInvisibilityCloak() {
        if (cloakActiveTimer > 0f || cloakCooldownTimer > 0f) return
        cloakActiveTimer = 10.0f
        cloakCooldownTimer = cloakMaxCooldown
        soundEngine?.play("cloak", 0.95f)
        emitSoundSubtitle("stealth cloak shimmer", "görünmezlik pelerini sesi")
        triggerCallout(CalloutKind.CLOAK)
        showBanner("PHANTOM CLOAK ACTIVE — INVISIBLE FOR 10s")
        for (z in zombies) {
            z.isAwareOfPlayer = false
            z.wanderTimer = 0f
        }
    }

    fun triggerMelee() {
        if (meleeCooldown > 0f) return
        meleeCooldown = 0.5f
        meleeAnimTimer = 0.28f
        soundEngine?.play("melee", 0.88f, 0.95f + Random.nextFloat() * 0.1f)
        emitSoundSubtitle("heavy rifle-butt melee swing", "sert dipçik darbesi")

        val fwdX = -sin(playerYaw)
        val fwdZ = -cos(playerYaw)
        var hitAny = false
        for (z in zombies.toList()) {
            if (z.deadTimer >= 0f) continue
            val dx = z.x - playerX
            val dz = z.z - playerZ
            val dist = hypot(dx, dz)
            if (dist <= 2.85f) {
                val nx = if (dist > 0.01f) dx / dist else fwdX
                val nz = if (dist > 0.01f) dz / dist else fwdZ
                val dot = nx * fwdX + nz * fwdZ
                if (dot > 0.35f || dist < 1.35f) {
                    hitAny = true
                    val dmg = 85f
                    applyDamageToTarik(z, dmg, fwdX * 9.5f, fwdZ * 9.5f, false, z.x, 1.35f, z.z)
                    multiplayerManager?.broadcastZombieHit(z.id, dmg)
                }
            }
        }
        if (hitAny) {
            hitmarkerTimer = 0.16f
            hitmarkerHeadshot = false
            soundEngine?.play("meleehit", 0.95f)
            if (cameraShakeEnabled) screenShake = max(screenShake, 0.2f)
        }
    }

    fun throwGrenade() {
        if (grenades <= 0) {
            showBanner("OUT OF FRAG GRENADES!")
            return
        }
        grenades--
        val cosP = cos(playerPitch)
        val dx = -sin(playerYaw) * cosP
        val dy = sin(playerPitch)
        val dz = -cos(playerYaw) * cosP

        val sx = playerX + dx * 0.65f
        val sy = playerY - 0.15f
        val sz = playerZ + dz * 0.65f
        val vx = dx * 13.5f
        val vy = dy * 11.5f + 5.2f
        val vz = dz * 13.5f

        activeGrenades += ActiveGrenade(id = nextId++, x = sx, y = sy, z = sz, vx = vx, vy = vy, vz = vz, fuseSec = 1.6f, isRemote = false)
        soundEngine?.play("nade_throw", 0.9f)
        emitSoundSubtitle("grenade pin pull & throw", "el bombası pimi çekildi")
        multiplayerManager?.broadcastGrenade(sx, sy, sz, vx, vy, vz)
    }

    fun spawnRemoteGrenade(x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float) {
        activeGrenades += ActiveGrenade(id = nextId++, x = x, y = y, z = z, vx = vx, vy = vy, vz = vz, fuseSec = 1.6f, isRemote = true)
        soundEngine?.play("nade_throw", 0.7f)
    }

    private fun updateGrenades(dt: Float) {
        val iter = activeGrenades.iterator()
        while (iter.hasNext()) {
            val g = iter.next()
            g.fuseSec -= dt
            g.spin += dt * 420f
            g.vy -= 18f * dt
            val nx = (g.x + g.vx * dt).coerceIn(-arenaHalfSize + 0.3f, arenaHalfSize - 0.3f)
            val nz = (g.z + g.vz * dt).coerceIn(-arenaHalfSize + 0.3f, arenaHalfSize - 0.3f)
            if (collidesObstacle(nx, g.z, 0.25f, false)) {
                g.vx = -g.vx * 0.45f
            } else {
                g.x = nx
            }
            if (collidesObstacle(g.x, nz, 0.25f, false)) {
                g.vz = -g.vz * 0.45f
            } else {
                g.z = nz
            }
            g.y += g.vy * dt
            if (g.y <= 0.14f) {
                g.y = 0.14f
                g.vy = abs(g.vy) * 0.38f
                g.vx *= 0.72f
                g.vz *= 0.72f
            }
            if (g.fuseSec <= 0f) {
                explodeGrenade(g)
                iter.remove()
            }
        }
    }

    private fun explodeGrenade(g: ActiveGrenade) {
        soundEngine?.play("explosion", 1.0f, 0.95f + Random.nextFloat() * 0.1f)
        emitSoundSubtitle("frag grenade explosion!", "el bombası patlaması!")
        if (cameraShakeEnabled) {
            val distToPlayer = hypot(g.x - playerX, g.z - playerZ)
            if (distToPlayer < 18f) screenShake = max(screenShake, 0.48f)
        }
        val explosionCount = when (progress.graphicsQuality) {
            0 -> 10
            1 -> 18
            else -> 32
        }
        repeat(explosionCount) {
            val ang = Random.nextFloat() * (2f * PI.toFloat())
            val spd = 3f + Random.nextFloat() * 9f
            particles += Particle(
                x = g.x, y = g.y + 0.25f, z = g.z,
                vx = cos(ang) * spd,
                vy = 3.5f + Random.nextFloat() * 7.5f,
                vz = sin(ang) * spd,
                life = 0.55f, maxLife = 0.55f,
                size = 0.14f + Random.nextFloat() * 0.16f,
                r = 1.0f, g = 0.42f + Random.nextFloat() * 0.4f, b = 0.08f
            )
        }
        if (!g.isRemote) {
            var hitAny = false
            val radius = 7.0f
            for (z in zombies.toList()) {
                if (z.deadTimer >= 0f) continue
                val dist = hypot(z.x - g.x, z.z - g.z)
                if (dist <= radius) {
                    hitAny = true
                    val factor = (1f - (dist / radius) * 0.65f).coerceIn(0.35f, 1f)
                    val dmg = 230f * factor
                    val ix = if (dist > 0.05f) ((z.x - g.x) / dist) * 14f * factor else 6f
                    val iz = if (dist > 0.05f) ((z.z - g.z) / dist) * 14f * factor else 6f
                    applyDamageToTarik(z, dmg, ix, iz, false, z.x, 1.2f, z.z)
                    multiplayerManager?.broadcastZombieHit(z.id, dmg)
                }
            }
            if (hitAny) {
                hitmarkerTimer = 0.22f
                hitmarkerHeadshot = false
            }
        }
    }

    fun useMedkit() {
        if (medkits <= 0 || health >= maxHealth) return
        medkits--
        health = min(maxHealth, health + 48f)
        soundEngine?.play("pickup", 0.85f, 1.15f)
        emitSoundSubtitle("medkit bandage wrap", "ilk yardım sargısı sesi")
        showBanner("MEDKIT APPLIED (+48 HP)")
    }

    fun scavengeNearestCrate() {
        val nearest = nearestCrate() ?: return
        collectCrate(nearest)
    }

    private fun nearestCrate(): SupplyCrate? {
        return crates.firstOrNull { !it.collected && hypot(playerX - it.x, playerZ - it.z) < 3.4f }
    }

    private fun nearestQuestGiver(): QuestGiverNpc? {
        return questGivers.firstOrNull { hypot(playerX - it.x, playerZ - it.z) < 3.6f }
    }

    private fun isInsideAnySafeZone(x: Float, z: Float): Boolean {
        return hypot(x - safehouseX, z - safehouseZ) < safehouseRadius ||
            hypot(x - northSafeX, z - northSafeZ) < 6.0f
    }

    private fun collectCrate(crate: SupplyCrate) {
        crate.collected = true
        runScavenges++
        soundEngine?.play("pickup", 0.85f)
        emitSoundSubtitle("supply crate latch", "ikmal sandığı açılma sesi")
        triggerCallout(CalloutKind.SCAVENGE)
        when (crate.kind) {
            CrateKind.AMMO -> {
                reserveCounts[WeaponType.MAG7] = (reserveCounts[WeaponType.MAG7] ?: 0) + 10
                if (progress.pistolUnlocked) reserveCounts[WeaponType.PISTOL] = (reserveCounts[WeaponType.PISTOL] ?: 0) + 16
                if (progress.rifleUnlocked) reserveCounts[WeaponType.RIFLE] = (reserveCounts[WeaponType.RIFLE] ?: 0) + 28
                if (progress.sniperUnlocked) reserveCounts[WeaponType.SNIPER] = (reserveCounts[WeaponType.SNIPER] ?: 0) + 5
                grenades = (grenades + 1).coerceAtMost(9)
                showBanner("SCAVENGED AMMO CACHE (+10 SHELLS, +1 NADE)")
            }
            CrateKind.SCRAP -> {
                val amt = 28 + Random.nextInt(18)
                runScrap += amt
                showBanner("SCAVENGED +$amt SCRAP METAL")
            }
            CrateKind.TECH -> {
                val amt = 6 + Random.nextInt(5)
                runTech += amt
                showBanner("SCAVENGED +$amt TECH PARTS")
            }
            CrateKind.MEDKIT -> {
                medkits = (medkits + 1).coerceAtMost(9)
                grenades = (grenades + 1).coerceAtMost(9)
                showBanner("SCAVENGED +1 MEDKIT & +1 FRAG GRENADE")
            }
            CrateKind.CASH -> {
                val amt = 45 + Random.nextInt(35)
                runCash += amt
                showBanner("SCAVENGED +$$amt CASH!")
            }
        }
    }

    private fun fireWeapon() {
        val curMag = magCounts[activeWeapon] ?: 0
        if (curMag <= 0) {
            soundEngine?.play("empty", 0.8f)
            emitSoundSubtitle("empty magazine click", "boş şarjör tıkırtısı")
            fireCooldown = 0.25f
            startReload()
            return
        }

        val stats = activeStats()
        magCounts[activeWeapon] = curMag - 1
        fireCooldown = stats.fireIntervalSec
        gunMuzzleFlashTimer = 0.08f
        gunKickback = if (activeWeapon == WeaponType.MAG7) 0.16f else 0.09f
        if (cameraShakeEnabled) {
            screenShake = if (activeWeapon == WeaponType.MAG7 || activeWeapon == WeaponType.SNIPER) 0.25f else 0.10f
        }

        when (activeWeapon) {
            WeaponType.MAG7 -> {
                soundEngine?.play("mag7", 1.0f, Random.nextFloat() * 0.08f + 0.96f)
                emitSoundSubtitle("MAG-7 thunderous shotgun blast", "MAG-7 pompalı tüfek patlaması")
                pumpAnimTimer = 0.42f
                pendingPumpSoundTimer = 0.20f
            }
            WeaponType.PISTOL -> {
                soundEngine?.play("pistol", 0.88f, Random.nextFloat() * 0.08f + 0.96f)
                emitSoundSubtitle("P226 pistol shot", "P226 tabanca sesi")
            }
            WeaponType.RIFLE -> {
                soundEngine?.play("rifle", 0.88f, Random.nextFloat() * 0.08f + 0.96f)
                emitSoundSubtitle("M4A1 rifle burst", "M4A1 tüfek atışı")
            }
            WeaponType.SNIPER -> {
                soundEngine?.play("sniper", 1.0f, Random.nextFloat() * 0.06f + 0.97f)
                emitSoundSubtitle("M24 sniper rifle crack", "M24 keskin nişancı atışı")
            }
        }

        val pitchKickRad = Math.toRadians(stats.recoilPitchDeg.toDouble()).toFloat() * (if (isAds) 0.72f else 1f)
        val yawKickRad = Math.toRadians(((Random.nextFloat() - 0.5f) * 2f * stats.recoilYawDeg).toDouble()).toFloat()
        recoilPitchOffset += pitchKickRad * 0.55f
        recoilYawOffset += yawKickRad * 0.55f
        playerPitch = (playerPitch + pitchKickRad * 0.45f).coerceIn(-1.15f, 1.15f)
        playerYaw += yawKickRad * 0.45f

        val spread = if (isAds) stats.adsSpreadRad else stats.hipSpreadRad
        val muzzleOriginX = playerX
        val muzzleOriginY = playerY - 0.12f
        val muzzleOriginZ = playerZ

        var anyHit = false
        var anyHeadshot = false

        val totalYaw = playerYaw + recoilYawOffset
        val totalPitch = playerPitch + recoilPitchOffset

        for (p in 0 until stats.pellets) {
            val sy = totalYaw + (Random.nextFloat() - 0.5f) * 2f * spread
            val sp = totalPitch + (Random.nextFloat() - 0.5f) * 2f * spread

            val cosP = cos(sp)
            val dx = -sin(sy) * cosP
            val dy = sin(sp)
            val dz = -cos(sy) * cosP

            val wallDist = raycastObstacles(muzzleOriginX, muzzleOriginY, muzzleOriginZ, dx, dy, dz, stats.rangeMeters)
            var bestT = wallDist
            var hitZombie: TarikZombie? = null
            var isHeadshot = false

            for (z in zombies) {
                if (z.deadTimer >= 0f) continue
                val scale = z.variant.scale
                val bodyRadius = 0.46f * scale
                val headRadius = 0.27f * scale
                val bodyHeight = 1.48f * scale
                val headCenterY = 1.66f * scale

                val headHitT = raySphereIntersect(
                    muzzleOriginX, muzzleOriginY, muzzleOriginZ, dx, dy, dz,
                    z.x, headCenterY, z.z, headRadius
                )
                if (headHitT != null && headHitT < bestT) {
                    bestT = headHitT
                    hitZombie = z
                    isHeadshot = true
                }

                val bodyHitT = rayCylinderIntersect(
                    muzzleOriginX, muzzleOriginY, muzzleOriginZ, dx, dy, dz,
                    z.x, z.z, 0f, bodyHeight, bodyRadius
                )
                if (bodyHitT != null && bodyHitT < bestT) {
                    bestT = bodyHitT
                    hitZombie = z
                    isHeadshot = false
                }
            }

            val endX = muzzleOriginX + dx * bestT
            val endY = muzzleOriginY + dy * bestT
            val endZ = muzzleOriginZ + dz * bestT
            val sx = muzzleOriginX + cos(totalYaw) * 0.22f
            val syPos = muzzleOriginY - 0.05f
            val sz = muzzleOriginZ - sin(totalYaw) * 0.22f
            tracers += TracerBeam(sx, syPos, sz, endX, endY, endZ, life = 0.08f, maxLife = 0.08f)
            if (p == 0) {
                multiplayerManager?.broadcastTracer(sx, syPos, sz, endX, endY, endZ)
            }

            if (hitZombie != null) {
                anyHit = true
                if (isHeadshot) anyHeadshot = true
                val falloff = (1f - (bestT / (stats.rangeMeters * 1.4f))).coerceIn(0.45f, 1f)
                val dmg = stats.damagePerHit * falloff * (if (isHeadshot) 1.9f else 1.0f)
                applyDamageToTarik(hitZombie, dmg, dx * stats.knockbackForce, dz * stats.knockbackForce, isHeadshot, endX, endY, endZ)
                multiplayerManager?.broadcastZombieHit(hitZombie.id, dmg)
            } else if (bestT < stats.rangeMeters) {
                spawnImpactSparks(endX, endY, endZ, 0.95f, 0.78f, 0.35f, 3)
            }
        }

        if (anyHit) {
            hitmarkerTimer = 0.16f
            hitmarkerHeadshot = anyHeadshot
            soundEngine?.play(if (anyHeadshot) "headshot" else "hit", 0.85f)
        }

        if ((magCounts[activeWeapon] ?: 0) == 0 && (reserveCounts[activeWeapon] ?: 0) > 0) {
            startReload()
        }
    }

    fun applyRemoteZombieDamage(zombieId: Int, dmg: Float) {
        val z = zombies.firstOrNull { it.id == zombieId && it.deadTimer < 0f } ?: return
        applyDamageToTarik(z, dmg, 0f, 0f, false, z.x, 1.2f, z.z, fromTurret = false)
    }

    private fun applyDamageToTarik(
        z: TarikZombie,
        dmg: Float,
        impulseX: Float,
        impulseZ: Float,
        isHeadshot: Boolean,
        hitX: Float,
        hitY: Float,
        hitZ: Float,
        fromTurret: Boolean = false
    ) {
        if (z.deadTimer >= 0f) return
        z.hp -= dmg
        z.hitFlashTimer = 0.12f
        z.knockbackVx += impulseX
        z.knockbackVz += impulseZ
        spawnImpactSparks(hitX, hitY, hitZ, 0.82f, 0.08f, 0.08f, if (isHeadshot) 8 else 4)

        if (z.hp <= 0f) {
            z.hp = 0f
            z.deadTimer = 0f
            runKills++
            killStreak++
            streakResetTimer = 7.0f
            if (isInvisible) runStealthKills++
            if (isHeadshot) runHeadshots++
            runScrap += z.variant.scrapReward
            runCash += z.variant.cashReward
            if (Random.nextFloat() < 0.28f) runTech += 2

            // Deep manly laughing & death thud sound!
            soundEngine?.play("zdeath", 0.72f, 0.9f + Random.nextFloat() * 0.2f)
            val laughRate = (0.92f + (killStreak * 0.04f)).coerceAtMost(1.22f)
            soundEngine?.playPersonaVocal("laugh", progress.voicePersona, 0.92f, laughRate)
            emitSoundSubtitle("manic laughter & zombie collapse", "delice kahkaha ve zombi düşüşü")
            if (fromTurret) {
                triggerCallout(CalloutKind.TURRET_KILL)
            } else if (isHeadshot) {
                triggerCallout(CalloutKind.HEADSHOT_LAUGH)
            } else {
                triggerCallout(CalloutKind.KILL_LAUGH)
            }

            val weaponTag = if (fromTurret) "TURRET" else activeWeapon.displayName
            val msg = if (isHeadshot) "HEADSHOT [$weaponTag] ${z.variant.displayTitle}" else "${progress.playerName} [$weaponTag] ${z.variant.displayTitle}"
            killfeed.add(0, KillfeedEntry(killfeedId++, msg, isHeadshot, fromTurret))
            if (killfeed.size > 4) killfeed.removeAt(killfeed.lastIndex)

            if (z.variant == TarikVariant.BRUTE || z.variant == TarikVariant.ARMORED) {
                crates += SupplyCrate(
                    id = nextId++,
                    x = z.x,
                    z = z.z,
                    kind = if (Random.nextBoolean()) CrateKind.CASH else CrateKind.TECH
                )
            }
        }
    }

    private fun spawnImpactSparks(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        val maxParticles = when (progress.graphicsQuality) {
            0 -> 1
            1 -> (count / 2).coerceAtLeast(1)
            else -> count
        }
        repeat(maxParticles) {
            particles += Particle(
                x = x, y = y, z = z,
                vx = (Random.nextFloat() - 0.5f) * 3.8f,
                vy = Random.nextFloat() * 3.2f + 0.5f,
                vz = (Random.nextFloat() - 0.5f) * 3.8f,
                life = 0.35f, maxLife = 0.35f,
                size = 0.08f + Random.nextFloat() * 0.06f,
                r = r, g = g, b = b
            )
        }
    }

    private fun updateSpawner(dt: Float) {
        val activeAlive = zombies.count { it.deadTimer < 0f }
        if (spawnQueue.isEmpty() || activeAlive >= 10) return
        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            val variant = spawnQueue.removeAt(0)
            val spawnPoints = listOf(
                -36f to -36f, 22f to -38f, 36f to -36f,
                -36f to -6f, 36f to -6f, -34f to 26f, 34f to 26f
            )
            val (sx, sz) = spawnPoints[Random.nextInt(spawnPoints.size)]
            val jx = sx + (Random.nextFloat() - 0.5f) * 3f
            val jz = sz + (Random.nextFloat() - 0.5f) * 3f
            val waveScale = if (isEndlessMode) 1f + (currentWave - 1) * 0.14f else 1f
            val hp = variant.maxHp * waveScale
            zombies += TarikZombie(
                id = nextId++,
                variant = variant,
                x = jx,
                z = jz,
                yaw = atan2(playerX - jx, playerZ - jz),
                hp = hp,
                maxHp = hp
            )
            spawnTimer = if (isEndlessMode) max(0.6f, 1.5f - currentWave * 0.08f) else 1.25f
        }
    }

    private fun updateZombies(dt: Float) {
        groanTimer -= dt
        if (groanTimer <= 0f && zombies.any { it.deadTimer < 0f }) {
            soundEngine?.play("groan", 0.55f, 0.85f + Random.nextFloat() * 0.3f)
            emitSoundSubtitle("Tarık zombie groan", "Tarık zombi hırıltısı")
            groanTimer = 3.6f + Random.nextFloat() * 2.5f
        }

        zStepTimer -= dt
        if (zStepTimer <= 0f) {
            val anyNear = zombies.any { it.deadTimer < 0f && hypot(it.x - playerX, it.z - playerZ) < 14f }
            if (anyNear) {
                soundEngine?.play("zstep", 0.45f, 0.85f + Random.nextFloat() * 0.3f)
            }
            zStepTimer = 0.52f
        }

        val iter = zombies.iterator()
        while (iter.hasNext()) {
            val z = iter.next()
            if (z.deadTimer >= 0f) {
                z.deadTimer += dt
                if (z.deadTimer > 1.3f) iter.remove()
                continue
            }

            z.hitFlashTimer = max(0f, z.hitFlashTimer - dt)
            z.attackCooldown = max(0f, z.attackCooldown - dt)

            if (hypot(z.knockbackVx, z.knockbackVz) > 0.05f) {
                val kx = z.x + z.knockbackVx * dt
                val kz = z.z + z.knockbackVz * dt
                if (!collidesObstacle(kx, z.z, 0.45f, false)) z.x = kx.coerceIn(-arenaHalfSize, arenaHalfSize)
                if (!collidesObstacle(z.x, kz, 0.45f, false)) z.z = kz.coerceIn(-arenaHalfSize, arenaHalfSize)
                z.knockbackVx *= (1f - min(1f, dt * 8f))
                z.knockbackVz *= (1f - min(1f, dt * 8f))
            }

            // Spike Barricade damage when Tarik touches player-built SPIKE_BARRICADE
            for (b in builtStructures) {
                if (b.type == BuildPieceType.SPIKE_BARRICADE && hypot(z.x - b.x, z.z - b.z) < 1.9f) {
                    applyDamageToTarik(z, 25f * dt, 0f, 0f, false, z.x, 0.8f, z.z)
                }
            }

            if (isInvisible) {
                z.isAwareOfPlayer = false
                z.wanderTimer -= dt
                if (z.wanderTimer <= 0f) {
                    z.wanderAngle = Random.nextFloat() * (2f * PI.toFloat())
                    z.wanderTimer = 1.4f + Random.nextFloat() * 1.2f
                }
                val wx = sin(z.wanderAngle) * z.variant.speed * 0.35f * dt
                val wz = cos(z.wanderAngle) * z.variant.speed * 0.35f * dt
                val nx = (z.x + wx).coerceIn(-arenaHalfSize, arenaHalfSize)
                val nz = (z.z + wz).coerceIn(-arenaHalfSize, arenaHalfSize)
                if (!collidesObstacle(nx, z.z, 0.45f, false)) z.x = nx
                if (!collidesObstacle(z.x, nz, 0.45f, false)) z.z = nz
                z.yaw = z.wanderAngle
                z.walkPhase += dt * 3.5f
            } else {
                z.isAwareOfPlayer = true
                val dx = playerX - z.x
                val dz = playerZ - z.z
                val dist = hypot(dx, dz)
                z.yaw = atan2(dx, dz)

                if (dist > 1.55f || playerFeetY > 2.0f) {
                    val speed = z.variant.speed
                    val stepX = (dx / max(0.01f, dist)) * speed * dt
                    val stepZ = (dz / max(0.01f, dist)) * speed * dt
                    val tryX = (z.x + stepX).coerceIn(-arenaHalfSize, arenaHalfSize)
                    val tryZ = (z.z + stepZ).coerceIn(-arenaHalfSize, arenaHalfSize)
                    if (!collidesObstacle(tryX, z.z, 0.45f, false)) z.x = tryX
                    if (!collidesObstacle(z.x, tryZ, 0.45f, false)) z.z = tryZ
                    z.walkPhase += dt * speed * 3.1f
                } else if (z.attackCooldown <= 0f) {
                    val baseReduction = if (isInsideAnySafeZone(playerX, playerZ)) {
                        (1f - progress.barricadeLevel * 0.12f).coerceAtLeast(0.4f)
                    } else 1f
                    val dmg = z.variant.damage * baseReduction
                    health = max(0f, health - dmg)
                    hurtFlashTimer = 0.35f
                    if (cameraShakeEnabled) screenShake = 0.32f
                    z.attackCooldown = 1.05f
                    soundEngine?.playPersonaVocal("hurt", progress.voicePersona, 0.9f)
                    emitSoundSubtitle("heavy flesh blow", "sert darbe sesi")
                    triggerCallout(CalloutKind.HURT)
                    if (health <= 0f) {
                        playerDead = true
                    }
                }
            }
        }
    }

    private fun updateTurret(dt: Float) {
        val lvl = progress.turretLevel
        if (lvl <= 0) return
        turretCooldown = max(0f, turretCooldown - dt)
        val turretX = safehouseX - 4.5f
        val turretZ = safehouseZ - 4.5f
        val range = 18f + lvl * 2.5f

        val target = zombies
            .filter { it.deadTimer < 0f && hypot(it.x - turretX, it.z - turretZ) <= range }
            .minByOrNull { hypot(it.x - turretX, it.z - turretZ) }
        if (target != null) {
            turretYaw = atan2(target.x - turretX, target.z - turretZ)
            if (turretCooldown <= 0f) {
                turretCooldown = (0.55f - lvl * 0.06f).coerceAtLeast(0.22f)
                soundEngine?.play("turret", 0.55f)
                emitSoundSubtitle("sentry turret burst", "otomatik taret ateşi")
                tracers += TracerBeam(
                    x1 = turretX, y1 = 1.85f, z1 = turretZ,
                    x2 = target.x, y2 = 1.25f * target.variant.scale, z2 = target.z,
                    life = 0.09f, maxLife = 0.09f, isTurret = true
                )
                applyDamageToTarik(
                    target, 20f + lvl * 7f, 0f, 0f,
                    isHeadshot = false,
                    hitX = target.x, hitY = 1.2f, hitZ = target.z,
                    fromTurret = true
                )
            }
        }
    }

    private fun updateEffects(dt: Float) {
        val tIter = tracers.iterator()
        while (tIter.hasNext()) {
            val t = tIter.next()
            t.life -= dt
            if (t.life <= 0f) tIter.remove()
        }

        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.life -= dt
            if (p.life <= 0f) {
                pIter.remove()
                continue
            }
            p.vy -= 9.5f * dt
            p.x += p.vx * dt
            p.y = max(0.05f, p.y + p.vy * dt)
            p.z += p.vz * dt
        }
    }

    fun emitSoundSubtitle(en: String, tr: String) {
        if (!progress.subtitlesEnabled || !progress.subtitleSoundCaptions) return
        addSubtitle(isSoundEffect = true, speaker = "", en = en, tr = tr, duration = 2.0f)
    }

    fun emitSpeechSubtitle(speaker: String, en: String, tr: String) {
        if (!progress.subtitlesEnabled) return
        addSubtitle(isSoundEffect = false, speaker = speaker, en = en, tr = tr, duration = 3.2f)
    }

    private fun triggerCallout(kind: CalloutKind) {
        val persona = VoicePersona.fromId(progress.voicePersona)
        val speaker = progress.playerName.ifBlank { "MEHMET" }.uppercase()
        val (en, tr) = CalloutCatalog.pick(kind, killStreak, persona.id)
        emitSpeechSubtitle(speaker, en, tr)
        val spoken = if (progress.subtitleLanguage == "TR") tr else en
        soundEngine?.speakCallout(spoken, progress.subtitleLanguage, persona.pitch, persona.speechRate, persona.id)
        multiplayerManager?.broadcastCallout(speaker, en, tr, persona.id)
    }

    fun handleRemoteCallout(speaker: String, en: String, tr: String, personaId: Int) {
        emitSpeechSubtitle(speaker, en, tr)
        val persona = VoicePersona.fromId(personaId)
        val spoken = if (progress.subtitleLanguage == "TR") tr else en
        soundEngine?.speakCallout(spoken, progress.subtitleLanguage, persona.pitch, persona.speechRate, persona.id)
    }

    private fun addSubtitle(
        isSoundEffect: Boolean,
        speaker: String,
        en: String,
        tr: String,
        duration: Float
    ) {
        // Avoid crowding: keep max 3 subtitle lines
        if (subtitles.any { it.isSoundEffect == isSoundEffect && it.textEn == en && it.remainingSec > 1.2f }) return
        subtitles.add(SubtitleEntry(subtitleId++, isSoundEffect, speaker, en, tr, duration))
        while (subtitles.size > 3) {
            subtitles.removeAt(0)
        }
    }

    private fun isCrosshairOnTarik(): Boolean {
        val totalYaw = playerYaw + recoilYawOffset
        val totalPitch = playerPitch + recoilPitchOffset
        val cosP = cos(totalPitch)
        val dx = -sin(totalYaw) * cosP
        val dy = sin(totalPitch)
        val dz = -cos(totalYaw) * cosP
        val stats = activeStats()
        for (z in zombies) {
            if (z.deadTimer >= 0f) continue
            val t = rayCylinderIntersect(
                playerX, playerY - 0.1f, playerZ, dx, dy, dz,
                z.x, z.z, 0f, 1.85f * z.variant.scale, 0.55f * z.variant.scale
            )
            if (t != null && t <= stats.rangeMeters) return true
        }
        return false
    }

    private fun raycastObstacles(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float
    ): Float {
        var best = maxDist
        for (o in obstacles) {
            val t = rayAabbIntersect(ox, oy, oz, dx, dy, dz, o.minX, 0f, o.minZ, o.maxX, o.height, o.maxZ)
            if (t != null && t in 0.05f..best) best = t
        }
        for (b in builtStructures) {
            if (b.type == BuildPieceType.WALL || b.type == BuildPieceType.SPIKE_BARRICADE) {
                val rad = Math.toRadians(b.yawDeg.toDouble()).toFloat()
                val hw = if (abs(sin(rad)) > 0.7f) 0.25f else 1.5f
                val hd = if (abs(sin(rad)) > 0.7f) 1.5f else 0.25f
                val t = rayAabbIntersect(ox, oy, oz, dx, dy, dz, b.x - hw, b.y, b.z - hd, b.x + hw, b.y + 2.8f, b.z + hd)
                if (t != null && t in 0.05f..best) best = t
            }
        }
        if (dy < -0.001f) {
            val groundT = -oy / dy
            if (groundT in 0.05f..best) best = groundT
        }
        return best
    }

    private fun rayAabbIntersect(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float
    ): Float? {
        var tMin = 0f
        var tMax = 1000f
        fun axis(o: Float, d: Float, mn: Float, mx: Float): Boolean {
            if (abs(d) < 1e-6f) return o in mn..mx
            var t1 = (mn - o) / d
            var t2 = (mx - o) / d
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            return tMin <= tMax
        }
        if (!axis(ox, dx, minX, maxX)) return null
        if (!axis(oy, dy, minY, maxY)) return null
        if (!axis(oz, dz, minZ, maxZ)) return null
        return if (tMin >= 0f) tMin else null
    }

    private fun raySphereIntersect(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, cy: Float, cz: Float,
        radius: Float
    ): Float? {
        val fx = ox - cx; val fy = oy - cy; val fz = oz - cz
        val b = fx * dx + fy * dy + fz * dz
        val c = fx * fx + fy * fy + fz * fz - radius * radius
        val disc = b * b - c
        if (disc < 0f) return null
        val t = -b - sqrt(disc)
        return if (t > 0.05f) t else null
    }

    private fun rayCylinderIntersect(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, cz: Float,
        minY: Float, maxY: Float,
        radius: Float
    ): Float? {
        val a = dx * dx + dz * dz
        if (a < 1e-6f) return null
        val fx = ox - cx; val fz = oz - cz
        val b = fx * dx + fz * dz
        val c = fx * fx + fz * fz - radius * radius
        val disc = b * b - a * c
        if (disc < 0f) return null
        val t = (-b - sqrt(disc)) / a
        if (t < 0.05f) return null
        val hitY = oy + dy * t
        return if (hitY in minY..maxY) t else null
    }

    fun showBanner(msg: String) {
        bannerMessage = msg
        bannerTimer = 3.0f
    }

    fun toLocalNetworkState(): RemotePlayerState {
        return RemotePlayerState(
            id = multiplayerManager?.localPlayerId ?: "local",
            name = progress.playerName,
            x = playerX,
            y = playerY,
            z = playerZ,
            yaw = playerYaw,
            weaponName = activeWeapon.displayName,
            isInvisible = isInvisible,
            clothingSkin = progress.selectedClothingSkin,
            gunSkin = progress.selectedGunSkin,
            voicePersona = progress.voicePersona
        )
    }

    fun snapshot(): HudSnapshot {
        val stats = activeStats()
        val unlocked = WeaponType.entries.filter { WeaponCatalog.isUnlocked(it, progress) }
        val ammoMap = unlocked.associateWith { (magCounts[it] ?: 0) to (reserveCounts[it] ?: 0) }
        val blips = mutableListOf<MinimapBlip>()
        for (z in zombies) {
            if (z.deadTimer >= 0f) continue
            blips += MinimapBlip(z.x - playerX, z.z - playerZ, isAlert = z.isAwareOfPlayer)
        }
        for (c in crates) {
            if (!c.collected) blips += MinimapBlip(c.x - playerX, c.z - playerZ, isAlert = false, isCrate = true)
        }
        for (npc in questGivers) {
            blips += MinimapBlip(npc.x - playerX, npc.z - playerZ, isAlert = false, isNpc = true)
        }
        multiplayerManager?.remotePlayers?.values?.forEach { rp ->
            blips += MinimapBlip(rp.x - playerX, rp.z - playerZ, isAlert = false, isAlly = true)
        }
        val spreadPx = (if (isAds) 7f else 15f) + (recoilPitchOffset * 160f)
        return HudSnapshot(
            health = health,
            maxHealth = maxHealth,
            activeWeapon = activeWeapon,
            magAmmo = magCounts[activeWeapon] ?: 0,
            maxMagAmmo = stats.magCapacity,
            reserveAmmo = reserveCounts[activeWeapon] ?: 0,
            isReloading = isReloading,
            reloadProgress = if (reloadTotalDuration > 0f) 1f - (reloadTimer / reloadTotalDuration) else 0f,
            isAds = isAds,
            isCrouching = isCrouching,
            isBuildMode = isBuildMode,
            selectedBuildPiece = selectedBuildPiece,
            isInvisible = isInvisible,
            cloakRemainingSec = cloakActiveTimer,
            cloakCooldownSec = cloakCooldownTimer,
            cloakMaxCooldownSec = cloakMaxCooldown,
            crosshairSpreadPx = spreadPx,
            hitmarkerTimer = hitmarkerTimer,
            hitmarkerHeadshot = hitmarkerHeadshot,
            hurtFlashTimer = hurtFlashTimer,
            scrapAvailable = progress.scrap + runScrap,
            techEarned = runTech,
            cashAvailable = progress.cashMoney + runCash,
            medkits = medkits,
            grenades = grenades,
            meleeCooldownSec = meleeCooldown,
            coopPlayerCount = coopPlayerCount,
            kills = runKills,
            killStreak = killStreak,
            headshots = runHeadshots,
            remainingTarik = spawnQueue.size + zombies.count { it.deadTimer < 0f },
            currentWave = currentWave,
            currentFps = currentFps,
            isNearCrate = nearestCrate(),
            isNearSafehouse = isInsideAnySafeZone(playerX, playerZ),
            nearQuestGiver = nearestQuestGiver(),
            bannerMessage = bannerMessage,
            killfeed = killfeed.toList(),
            subtitles = subtitles.toList(),
            tarikLabels = projectedLabels.toList(),
            minimapBlips = blips,
            playerYawRad = playerYaw,
            playerX = playerX,
            playerZ = playerZ,
            unlockedWeapons = unlocked,
            ammoMap = ammoMap,
            waveCompleted = waveCompleted,
            playerDead = playerDead
        )
    }
}
