package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_progress")
data class GameProgressEntity(
    @PrimaryKey val id: Int = 1,
    val playerName: String = "Mehmet",
    val customFaceBase64: String = "",
    val selectedClothingSkin: String = "MEHMET_CLASSIC",
    val selectedGunSkin: String = "FACTORY_STEEL",
    val voicePersona: Int = 0,
    val currentChapter: Int = 1,
    val highestChapterUnlocked: Int = 1,
    val campaignCompleted: Boolean = false,
    val bestEndlessWave: Int = 0,
    val totalTarikKills: Int = 0,
    val totalHeadshots: Int = 0,
    val cashMoney: Int = 250,
    val scrap: Int = 180,
    val techParts: Int = 25,
    val medkits: Int = 3,
    val grenades: Int = 3,
    val mag7ReserveShells: Int = 40,
    val pistolReserveAmmo: Int = 48,
    val rifleReserveAmmo: Int = 90,
    val sniperReserveAmmo: Int = 12,
    val mag7DamageLevel: Int = 1,
    val mag7MagLevel: Int = 1,
    val mag7ChokeLevel: Int = 1,
    val pistolUnlocked: Boolean = false,
    val pistolLevel: Int = 1,
    val rifleUnlocked: Boolean = false,
    val rifleLevel: Int = 1,
    val sniperUnlocked: Boolean = false,
    val sniperLevel: Int = 1,
    val barricadeLevel: Int = 1,
    val workbenchLevel: Int = 1,
    val turretLevel: Int = 0,
    val generatorLevel: Int = 1,

    // Controls & Input Settings
    val lookSensitivity: Float = 1.0f,
    val adsSensitivityMultiplier: Float = 0.65f,
    val invertYAxis: Boolean = false,
    val controllerDeadzone: Float = 0.14f,
    val keyboardMouseEnabled: Boolean = true,
    val controllerEnabled: Boolean = true,
    val autoFireEnabled: Boolean = false,

    // Audio Settings
    val masterVolume: Float = 1.0f,
    val sfxVolume: Float = 0.9f,
    val ambientVolume: Float = 0.5f,
    val calloutsEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val ambientEnabled: Boolean = true,

    // Video & Graphics Settings
    val graphicsQuality: Int = 2, // 0=Low, 1=Med, 2=High, 3=Ultra
    val fpsLock: Int = 60, // 30, 60, 90, 120, 0=Unlimited
    val fovDegrees: Float = 68f,
    val resolutionScale: Float = 1.0f,
    val cameraShakeEnabled: Boolean = true,
    val showFpsCounter: Boolean = true,

    // Subtitles Settings
    val subtitlesEnabled: Boolean = true,
    val subtitleSoundCaptions: Boolean = true,
    val subtitleLanguage: String = "EN", // "EN" or "TR"
    val subtitleSizeScale: Float = 1.0f,

    // Multiplayer IP Memory
    val lastServerIp: String = "127.0.0.1",
    val lastServerPort: Int = 7777,

    // Safe Zone Quests Progress
    val questKillsProgress: Int = 0,
    val questHeadshotsProgress: Int = 0,
    val questScavengeProgress: Int = 0,
    val questBuildProgress: Int = 0,
    val questStealthKillsProgress: Int = 0,
    val questTierKills: Int = 0,
    val questTierHeadshots: Int = 0,
    val questTierScavenge: Int = 0,
    val questTierBuild: Int = 0,
    val questTierStealth: Int = 0
)
