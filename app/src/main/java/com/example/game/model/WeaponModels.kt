package com.example.game.model

import com.example.data.GameProgressEntity

enum class WeaponType(
    val displayName: String,
    val subtitle: String,
    val unlockScrapCost: Int,
    val unlockTechCost: Int
) {
    MAG7(
        displayName = "MAG-7",
        subtitle = "12-GAUGE TACTICAL PUMP",
        unlockScrapCost = 0,
        unlockTechCost = 0
    ),
    PISTOL(
        displayName = "P226 TACTICAL",
        subtitle = "9MM SEMI-AUTO SIDEARM",
        unlockScrapCost = 85,
        unlockTechCost = 10
    ),
    RIFLE(
        displayName = "M4A1 SURVIVOR",
        subtitle = "5.56MM CARBINE RIFLE",
        unlockScrapCost = 165,
        unlockTechCost = 22
    ),
    SNIPER(
        displayName = "M24 MARKSMAN",
        subtitle = "7.62MM BOLT-ACTION",
        unlockScrapCost = 240,
        unlockTechCost = 35
    )
}

data class WeaponStats(
    val type: WeaponType,
    val damagePerHit: Float,
    val pellets: Int,
    val fireIntervalSec: Float,
    val reloadDurationSec: Float,
    val magCapacity: Int,
    val hipSpreadRad: Float,
    val adsSpreadRad: Float,
    val recoilPitchDeg: Float,
    val recoilYawDeg: Float,
    val rangeMeters: Float,
    val isFullAuto: Boolean,
    val knockbackForce: Float
)

object WeaponCatalog {
    fun statsFor(type: WeaponType, progress: GameProgressEntity): WeaponStats {
        return when (type) {
            WeaponType.MAG7 -> {
                val dmgLvl = progress.mag7DamageLevel.coerceIn(1, 5)
                val magLvl = progress.mag7MagLevel.coerceIn(1, 5)
                val chokeLvl = progress.mag7ChokeLevel.coerceIn(1, 5)
                WeaponStats(
                    type = WeaponType.MAG7,
                    damagePerHit = 24f + (dmgLvl - 1) * 7f,
                    pellets = 7 + (dmgLvl - 1),
                    fireIntervalSec = 0.68f - (chokeLvl - 1) * 0.05f,
                    reloadDurationSec = 1.65f - (magLvl - 1) * 0.10f,
                    magCapacity = 5 + (magLvl - 1) * 2,
                    hipSpreadRad = 0.095f - (chokeLvl - 1) * 0.011f,
                    adsSpreadRad = 0.052f - (chokeLvl - 1) * 0.007f,
                    recoilPitchDeg = 5.4f - (chokeLvl - 1) * 0.45f,
                    recoilYawDeg = 1.8f - (chokeLvl - 1) * 0.2f,
                    rangeMeters = 22f + (chokeLvl - 1) * 2.5f,
                    isFullAuto = false,
                    knockbackForce = 4.6f + (dmgLvl - 1) * 0.6f
                )
            }
            WeaponType.PISTOL -> {
                val lvl = progress.pistolLevel.coerceIn(1, 5)
                WeaponStats(
                    type = WeaponType.PISTOL,
                    damagePerHit = 36f + (lvl - 1) * 9f,
                    pellets = 1,
                    fireIntervalSec = 0.22f,
                    reloadDurationSec = 1.15f,
                    magCapacity = 12 + (lvl - 1) * 2,
                    hipSpreadRad = 0.032f,
                    adsSpreadRad = 0.007f,
                    recoilPitchDeg = 2.1f - (lvl - 1) * 0.15f,
                    recoilYawDeg = 0.75f,
                    rangeMeters = 45f,
                    isFullAuto = false,
                    knockbackForce = 1.4f
                )
            }
            WeaponType.RIFLE -> {
                val lvl = progress.rifleLevel.coerceIn(1, 5)
                WeaponStats(
                    type = WeaponType.RIFLE,
                    damagePerHit = 29f + (lvl - 1) * 6.5f,
                    pellets = 1,
                    fireIntervalSec = 0.115f,
                    reloadDurationSec = 1.75f,
                    magCapacity = 28 + (lvl - 1) * 4,
                    hipSpreadRad = 0.048f,
                    adsSpreadRad = 0.009f,
                    recoilPitchDeg = 1.65f - (lvl - 1) * 0.12f,
                    recoilYawDeg = 0.95f,
                    rangeMeters = 65f,
                    isFullAuto = true,
                    knockbackForce = 1.1f
                )
            }
            WeaponType.SNIPER -> {
                val lvl = progress.sniperLevel.coerceIn(1, 5)
                WeaponStats(
                    type = WeaponType.SNIPER,
                    damagePerHit = 160f + (lvl - 1) * 40f,
                    pellets = 1,
                    fireIntervalSec = 1.05f,
                    reloadDurationSec = 2.1f,
                    magCapacity = 5 + (lvl - 1),
                    hipSpreadRad = 0.08f,
                    adsSpreadRad = 0.0015f,
                    recoilPitchDeg = 6.8f - (lvl - 1) * 0.4f,
                    recoilYawDeg = 1.2f,
                    rangeMeters = 110f,
                    isFullAuto = false,
                    knockbackForce = 5.5f
                )
            }
        }
    }

    fun isUnlocked(type: WeaponType, progress: GameProgressEntity): Boolean = when (type) {
        WeaponType.MAG7 -> true
        WeaponType.PISTOL -> progress.pistolUnlocked
        WeaponType.RIFLE -> progress.rifleUnlocked
        WeaponType.SNIPER -> progress.sniperUnlocked
    }

    fun reserveAmmo(type: WeaponType, progress: GameProgressEntity): Int = when (type) {
        WeaponType.MAG7 -> progress.mag7ReserveShells
        WeaponType.PISTOL -> progress.pistolReserveAmmo
        WeaponType.RIFLE -> progress.rifleReserveAmmo
        WeaponType.SNIPER -> progress.sniperReserveAmmo
    }

    fun upgradeCost(currentLevel: Int): Pair<Int, Int> {
        val scrap = 55 + currentLevel * 45
        val tech = 5 + currentLevel * 6
        return scrap to tech
    }
}
