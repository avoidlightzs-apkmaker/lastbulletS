package com.example.data

import com.example.game.model.QuestCatalog
import com.example.game.model.QuestId
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class BaseStructure(
    val title: String,
    val description: String,
    val maxLevel: Int
) {
    BARRICADE(
        title = "Steel Barricades",
        description = "Reinforced perimeter walls around Safehouse. Reduces damage taken near base by 12% per level.",
        maxLevel = 5
    ),
    WORKBENCH(
        title = "Gunsmith Workbench",
        description = "Unlocks higher weapon upgrade tiers & boosts ammo crafted from scrap.",
        maxLevel = 5
    ),
    TURRET(
        title = "Auto-Sentry Turret",
        description = "3D automated turret mounted at Safehouse that fires on approaching Tarık.",
        maxLevel = 5
    ),
    GENERATOR(
        title = "Solar & Med-Bay",
        description = "Powers Safehouse floodlights, heals HP inside base, and speeds 10s Cloak recharge.",
        maxLevel = 5
    )
}

class GameRepository(private val dao: GameProgressDao) {

    val progressFlow: Flow<GameProgressEntity> = dao.observeProgress().map { entity ->
        entity ?: GameProgressEntity()
    }

    suspend fun ensureInitialized(): GameProgressEntity {
        val existing = dao.getProgressOnce()
        if (existing != null) return existing
        val initial = GameProgressEntity()
        dao.upsert(initial)
        return initial
    }

    suspend fun getSnapshot(): GameProgressEntity = ensureInitialized()

    suspend fun flushRunLoot(
        scrapEarned: Int,
        techEarned: Int,
        cashEarned: Int,
        killsEarned: Int,
        headshotsEarned: Int,
        scavengesEarned: Int,
        buildsEarned: Int,
        stealthKillsEarned: Int,
        remainingMedkits: Int,
        remainingGrenades: Int,
        mag7Ammo: Int,
        pistolAmmo: Int,
        rifleAmmo: Int,
        sniperAmmo: Int
    ): GameProgressEntity {
        val current = ensureInitialized()
        val updated = current.copy(
            cashMoney = current.cashMoney + cashEarned,
            scrap = current.scrap + scrapEarned,
            techParts = current.techParts + techEarned,
            medkits = remainingMedkits.coerceAtLeast(0),
            grenades = remainingGrenades.coerceAtLeast(0),
            mag7ReserveShells = mag7Ammo.coerceAtLeast(0),
            pistolReserveAmmo = pistolAmmo.coerceAtLeast(0),
            rifleReserveAmmo = rifleAmmo.coerceAtLeast(0),
            sniperReserveAmmo = sniperAmmo.coerceAtLeast(0),
            questKillsProgress = current.questKillsProgress + killsEarned,
            questHeadshotsProgress = current.questHeadshotsProgress + headshotsEarned,
            questScavengeProgress = current.questScavengeProgress + scavengesEarned,
            questBuildProgress = current.questBuildProgress + buildsEarned,
            questStealthKillsProgress = current.questStealthKillsProgress + stealthKillsEarned
        )
        dao.upsert(updated)
        return updated
    }

    suspend fun saveRunOutcome(
        chapterNumber: Int,
        victory: Boolean,
        isEndless: Boolean,
        endlessWaveReached: Int,
        killsEarned: Int,
        headshotsEarned: Int,
        scrapEarned: Int,
        techEarned: Int,
        cashEarned: Int,
        scavengesEarned: Int,
        buildsEarned: Int,
        stealthKillsEarned: Int,
        remainingMedkits: Int,
        remainingGrenades: Int,
        mag7Ammo: Int,
        pistolAmmo: Int,
        rifleAmmo: Int,
        sniperAmmo: Int
    ) {
        val current = ensureInitialized()
        val nextChapter = if (victory && !isEndless) {
            (chapterNumber + 1).coerceAtMost(5)
        } else {
            current.currentChapter
        }
        val highestUnlocked = if (victory && !isEndless) {
            maxOf(current.highestChapterUnlocked, nextChapter)
        } else {
            current.highestChapterUnlocked
        }
        val campaignDone = current.campaignCompleted || (victory && !isEndless && chapterNumber >= 5)

        dao.upsert(
            current.copy(
                currentChapter = nextChapter,
                highestChapterUnlocked = highestUnlocked,
                campaignCompleted = campaignDone,
                bestEndlessWave = maxOf(current.bestEndlessWave, endlessWaveReached),
                totalTarikKills = current.totalTarikKills + killsEarned,
                totalHeadshots = current.totalHeadshots + headshotsEarned,
                cashMoney = current.cashMoney + cashEarned,
                scrap = current.scrap + scrapEarned,
                techParts = current.techParts + techEarned,
                medkits = remainingMedkits.coerceAtLeast(0),
                grenades = remainingGrenades.coerceAtLeast(1),
                mag7ReserveShells = mag7Ammo.coerceAtLeast(8),
                pistolReserveAmmo = pistolAmmo.coerceAtLeast(if (current.pistolUnlocked) 16 else 0),
                rifleReserveAmmo = rifleAmmo.coerceAtLeast(if (current.rifleUnlocked) 30 else 0),
                sniperReserveAmmo = sniperAmmo.coerceAtLeast(if (current.sniperUnlocked) 5 else 0),
                questKillsProgress = current.questKillsProgress + killsEarned,
                questHeadshotsProgress = current.questHeadshotsProgress + headshotsEarned,
                questScavengeProgress = current.questScavengeProgress + scavengesEarned,
                questBuildProgress = current.questBuildProgress + buildsEarned,
                questStealthKillsProgress = current.questStealthKillsProgress + stealthKillsEarned
            )
        )
    }

    suspend fun claimQuest(questId: QuestId): Boolean {
        val current = ensureInitialized()
        val quest = QuestCatalog.buildQuests(current).firstOrNull { it.id == questId } ?: return false
        if (!quest.isReadyToClaim) return false
        val updated = when (questId) {
            QuestId.SLAY_TARIK -> current.copy(
                questKillsProgress = (current.questKillsProgress - quest.targetCount).coerceAtLeast(0),
                questTierKills = current.questTierKills + 1
            )
            QuestId.HEADHUNTER -> current.copy(
                questHeadshotsProgress = (current.questHeadshotsProgress - quest.targetCount).coerceAtLeast(0),
                questTierHeadshots = current.questTierHeadshots + 1
            )
            QuestId.SCAVENGER -> current.copy(
                questScavengeProgress = (current.questScavengeProgress - quest.targetCount).coerceAtLeast(0),
                questTierScavenge = current.questTierScavenge + 1
            )
            QuestId.FORTIFY_BUILDER -> current.copy(
                questBuildProgress = (current.questBuildProgress - quest.targetCount).coerceAtLeast(0),
                questTierBuild = current.questTierBuild + 1
            )
            QuestId.GHOST_AMBUSHER -> current.copy(
                questStealthKillsProgress = (current.questStealthKillsProgress - quest.targetCount).coerceAtLeast(0),
                questTierStealth = current.questTierStealth + 1
            )
        }.copy(
            cashMoney = current.cashMoney + quest.cashReward,
            scrap = current.scrap + quest.scrapReward,
            techParts = current.techParts + quest.techReward
        )
        dao.upsert(updated)
        return true
    }

    suspend fun buyBlackMarketItem(itemId: String): Boolean {
        val current = ensureInitialized()
        val item = QuestCatalog.shopItems.firstOrNull { it.id == itemId } ?: return false
        if (current.cashMoney < item.cashCost) return false
        val updated = when (itemId) {
            "MAG7_PACK" -> current.copy(mag7ReserveShells = current.mag7ReserveShells + 16)
            "ALL_AMMO" -> current.copy(
                mag7ReserveShells = current.mag7ReserveShells + 14,
                pistolReserveAmmo = if (current.pistolUnlocked) current.pistolReserveAmmo + 24 else current.pistolReserveAmmo,
                rifleReserveAmmo = if (current.rifleUnlocked) current.rifleReserveAmmo + 45 else current.rifleReserveAmmo,
                sniperReserveAmmo = if (current.sniperUnlocked) current.sniperReserveAmmo + 8 else current.sniperReserveAmmo
            )
            "MEDKIT_BUNDLE" -> current.copy(medkits = (current.medkits + 2).coerceAtMost(9))
            "GRENADE_PACK" -> current.copy(grenades = (current.grenades + 3).coerceAtMost(9))
            "SCRAP_CRATE" -> current.copy(scrap = current.scrap + 100, techParts = current.techParts + 18)
            else -> return false
        }.copy(cashMoney = current.cashMoney - item.cashCost)
        dao.upsert(updated)
        return true
    }

    suspend fun unlockWeapon(type: WeaponType): Boolean {
        val current = ensureInitialized()
        if (WeaponCatalog.isUnlocked(type, current)) return false
        if (current.scrap < type.unlockScrapCost || current.techParts < type.unlockTechCost) return false
        val updated = when (type) {
            WeaponType.MAG7 -> current
            WeaponType.PISTOL -> current.copy(
                pistolUnlocked = true,
                pistolReserveAmmo = current.pistolReserveAmmo + 36
            )
            WeaponType.RIFLE -> current.copy(
                rifleUnlocked = true,
                rifleReserveAmmo = current.rifleReserveAmmo + 60
            )
            WeaponType.SNIPER -> current.copy(
                sniperUnlocked = true,
                sniperReserveAmmo = current.sniperReserveAmmo + 12
            )
        }.copy(
            scrap = current.scrap - type.unlockScrapCost,
            techParts = current.techParts - type.unlockTechCost
        )
        dao.upsert(updated)
        return true
    }

    suspend fun upgradeMag7(part: String): Boolean {
        val current = ensureInitialized()
        val level = when (part) {
            "DAMAGE" -> current.mag7DamageLevel
            "MAG" -> current.mag7MagLevel
            "CHOKE" -> current.mag7ChokeLevel
            else -> return false
        }
        val maxAllowed = (current.workbenchLevel + 1).coerceAtMost(5)
        if (level >= 5 || level >= maxAllowed) return false
        val (scrapCost, techCost) = WeaponCatalog.upgradeCost(level)
        if (current.scrap < scrapCost || current.techParts < techCost) return false
        val updated = when (part) {
            "DAMAGE" -> current.copy(mag7DamageLevel = level + 1)
            "MAG" -> current.copy(mag7MagLevel = level + 1)
            "CHOKE" -> current.copy(mag7ChokeLevel = level + 1)
            else -> current
        }.copy(
            scrap = current.scrap - scrapCost,
            techParts = current.techParts - techCost
        )
        dao.upsert(updated)
        return true
    }

    suspend fun upgradeSecondaryWeapon(type: WeaponType): Boolean {
        val current = ensureInitialized()
        if (!WeaponCatalog.isUnlocked(type, current)) return false
        val level = when (type) {
            WeaponType.PISTOL -> current.pistolLevel
            WeaponType.RIFLE -> current.rifleLevel
            WeaponType.SNIPER -> current.sniperLevel
            WeaponType.MAG7 -> return false
        }
        val maxAllowed = (current.workbenchLevel + 1).coerceAtMost(5)
        if (level >= 5 || level >= maxAllowed) return false
        val (scrapCost, techCost) = WeaponCatalog.upgradeCost(level)
        if (current.scrap < scrapCost || current.techParts < techCost) return false
        val updated = when (type) {
            WeaponType.PISTOL -> current.copy(pistolLevel = level + 1)
            WeaponType.RIFLE -> current.copy(rifleLevel = level + 1)
            WeaponType.SNIPER -> current.copy(sniperLevel = level + 1)
            WeaponType.MAG7 -> current
        }.copy(
            scrap = current.scrap - scrapCost,
            techParts = current.techParts - techCost
        )
        dao.upsert(updated)
        return true
    }

    suspend fun upgradeBaseStructure(structure: BaseStructure): Boolean {
        val current = ensureInitialized()
        val level = when (structure) {
            BaseStructure.BARRICADE -> current.barricadeLevel
            BaseStructure.WORKBENCH -> current.workbenchLevel
            BaseStructure.TURRET -> current.turretLevel
            BaseStructure.GENERATOR -> current.generatorLevel
        }
        if (level >= structure.maxLevel) return false
        val (scrapCost, techCost) = baseUpgradeCost(structure, level)
        if (current.scrap < scrapCost || current.techParts < techCost) return false
        val updated = when (structure) {
            BaseStructure.BARRICADE -> current.copy(barricadeLevel = level + 1)
            BaseStructure.WORKBENCH -> current.copy(workbenchLevel = level + 1)
            BaseStructure.TURRET -> current.copy(turretLevel = level + 1)
            BaseStructure.GENERATOR -> current.copy(generatorLevel = level + 1)
        }.copy(
            scrap = current.scrap - scrapCost,
            techParts = current.techParts - techCost
        )
        dao.upsert(updated)
        return true
    }

    fun baseUpgradeCost(structure: BaseStructure, currentLevel: Int): Pair<Int, Int> {
        val baseScrap = when (structure) {
            BaseStructure.BARRICADE -> 50
            BaseStructure.WORKBENCH -> 65
            BaseStructure.TURRET -> 80
            BaseStructure.GENERATOR -> 60
        }
        val scrap = baseScrap + currentLevel * 45
        val tech = 4 + currentLevel * 7
        return scrap to tech
    }

    suspend fun craftAmmo(type: WeaponType): Boolean {
        val current = ensureInitialized()
        if (!WeaponCatalog.isUnlocked(type, current)) return false
        val scrapCost = 25
        if (current.scrap < scrapCost) return false
        val bonus = current.workbenchLevel * 2
        val updated = when (type) {
            WeaponType.MAG7 -> current.copy(mag7ReserveShells = current.mag7ReserveShells + 10 + bonus)
            WeaponType.PISTOL -> current.copy(pistolReserveAmmo = current.pistolReserveAmmo + 20 + bonus)
            WeaponType.RIFLE -> current.copy(rifleReserveAmmo = current.rifleReserveAmmo + 35 + bonus * 2)
            WeaponType.SNIPER -> current.copy(sniperReserveAmmo = current.sniperReserveAmmo + 6 + bonus / 2)
        }.copy(scrap = current.scrap - scrapCost)
        dao.upsert(updated)
        return true
    }

    suspend fun craftMedkit(): Boolean {
        val current = ensureInitialized()
        if (current.scrap < 30 || current.techParts < 4) return false
        dao.upsert(
            current.copy(
                scrap = current.scrap - 30,
                techParts = current.techParts - 4,
                medkits = (current.medkits + 1).coerceAtMost(9)
            )
        )
        return true
    }

    suspend fun craftGrenades(): Boolean {
        val current = ensureInitialized()
        if (current.scrap < 35 || current.techParts < 4 || current.grenades >= 9) return false
        dao.upsert(
            current.copy(
                scrap = current.scrap - 35,
                techParts = current.techParts - 4,
                grenades = (current.grenades + 2).coerceAtMost(9)
            )
        )
        return true
    }

    suspend fun selectChapter(chapter: Int) {
        val current = ensureInitialized()
        dao.upsert(current.copy(currentChapter = chapter.coerceIn(1, current.highestChapterUnlocked)))
    }

    suspend fun saveServerEndpoint(ip: String, port: Int, playerName: String) {
        val current = ensureInitialized()
        dao.upsert(current.copy(lastServerIp = ip, lastServerPort = port, playerName = playerName))
    }

    suspend fun saveCustomFace(base64: String) {
        val current = ensureInitialized()
        dao.upsert(current.copy(customFaceBase64 = base64))
    }

    suspend fun updateAllSettings(transform: (GameProgressEntity) -> GameProgressEntity) {
        val current = ensureInitialized()
        dao.upsert(transform(current))
    }

    suspend fun resetCampaign() {
        val current = ensureInitialized()
        dao.upsert(
            current.copy(
                currentChapter = 1,
                highestChapterUnlocked = 1,
                campaignCompleted = false,
                bestEndlessWave = 0,
                totalTarikKills = 0,
                totalHeadshots = 0,
                cashMoney = 250,
                scrap = 180,
                techParts = 25,
                medkits = 3,
                grenades = 3,
                mag7ReserveShells = 40,
                pistolReserveAmmo = 48,
                rifleReserveAmmo = 90,
                sniperReserveAmmo = 12,
                mag7DamageLevel = 1,
                mag7MagLevel = 1,
                mag7ChokeLevel = 1,
                pistolUnlocked = false,
                pistolLevel = 1,
                rifleUnlocked = false,
                rifleLevel = 1,
                sniperUnlocked = false,
                sniperLevel = 1,
                barricadeLevel = 1,
                workbenchLevel = 1,
                turretLevel = 0,
                generatorLevel = 1,
                questKillsProgress = 0,
                questHeadshotsProgress = 0,
                questScavengeProgress = 0,
                questBuildProgress = 0,
                questStealthKillsProgress = 0,
                questTierKills = 0,
                questTierHeadshots = 0,
                questTierScavenge = 0,
                questTierBuild = 0,
                questTierStealth = 0
            )
        )
    }
}
