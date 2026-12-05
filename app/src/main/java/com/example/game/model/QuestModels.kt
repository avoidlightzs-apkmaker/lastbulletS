package com.example.game.model

import com.example.data.GameProgressEntity

enum class QuestId {
    SLAY_TARIK,
    HEADHUNTER,
    SCAVENGER,
    FORTIFY_BUILDER,
    GHOST_AMBUSHER
}

data class SafeZoneQuest(
    val id: QuestId,
    val titleEn: String,
    val titleTr: String,
    val descEn: String,
    val descTr: String,
    val currentProgress: Int,
    val targetCount: Int,
    val cashReward: Int,
    val scrapReward: Int,
    val techReward: Int
) {
    val isReadyToClaim: Boolean get() = currentProgress >= targetCount
    fun title(lang: String) = if (lang == "TR") titleTr else titleEn
    fun description(lang: String) = if (lang == "TR") descTr else descEn
}

data class BlackMarketItem(
    val id: String,
    val titleEn: String,
    val titleTr: String,
    val descEn: String,
    val descTr: String,
    val cashCost: Int
) {
    fun title(lang: String) = if (lang == "TR") titleTr else titleEn
    fun description(lang: String) = if (lang == "TR") descTr else descEn
}

object QuestCatalog {
    fun buildQuests(p: GameProgressEntity): List<SafeZoneQuest> = listOf(
        SafeZoneQuest(
            id = QuestId.SLAY_TARIK,
            titleEn = "CLEANSE THE STREETS (TIERS ${p.questTierKills + 1})",
            titleTr = "SOKAKLARI TEMİZLE (SEVİYE ${p.questTierKills + 1})",
            descEn = "Eliminate Tarık zombies in the city.",
            descTr = "Şehirdeki Tarık zombilerini yok et.",
            currentProgress = p.questKillsProgress,
            targetCount = 8 + p.questTierKills * 6,
            cashReward = 140 + p.questTierKills * 45,
            scrapReward = 55 + p.questTierKills * 15,
            techReward = 6 + p.questTierKills * 2
        ),
        SafeZoneQuest(
            id = QuestId.HEADHUNTER,
            titleEn = "CRACKED LENS PRECISION",
            titleTr = "KIRIK GÖZLÜK İSABETİ",
            descEn = "Score headshots on Tarık zombies.",
            descTr = "Tarık zombilerine kafadan vuruş yap.",
            currentProgress = p.questHeadshotsProgress,
            targetCount = 3 + p.questTierHeadshots * 3,
            cashReward = 175 + p.questTierHeadshots * 55,
            scrapReward = 45,
            techReward = 12 + p.questTierHeadshots * 3
        ),
        SafeZoneQuest(
            id = QuestId.SCAVENGER,
            titleEn = "SUPPLY RUNNER",
            titleTr = "MALZEME TOPLAYICI",
            descEn = "Scavenge supply crates across the ruined blocks.",
            descTr = "Harabe sokaklardaki ikmal sandıklarını yağmala.",
            currentProgress = p.questScavengeProgress,
            targetCount = 3 + p.questTierScavenge * 2,
            cashReward = 125 + p.questTierScavenge * 40,
            scrapReward = 70,
            techReward = 8
        ),
        SafeZoneQuest(
            id = QuestId.FORTIFY_BUILDER,
            titleEn = "CONSTRUCT & CONQUER",
            titleTr = "İNŞA ET VE HÜKMET",
            descEn = "Build walls, ramps, or floors in combat.",
            descTr = "Çatışmada duvar, rampa veya zemin inşa et.",
            currentProgress = p.questBuildProgress,
            targetCount = 3 + p.questTierBuild * 3,
            cashReward = 135 + p.questTierBuild * 40,
            scrapReward = 65,
            techReward = 10
        ),
        SafeZoneQuest(
            id = QuestId.GHOST_AMBUSHER,
            titleEn = "PHANTOM SLAUGHTER",
            titleTr = "HAYALET KATLİAMI",
            descEn = "Kill Tarık zombies while your 10s Cloak is active.",
            descTr = "10 saniyelik görünmezlik aktifken Tarık öldür.",
            currentProgress = p.questStealthKillsProgress,
            targetCount = 2 + p.questTierStealth * 2,
            cashReward = 200 + p.questTierStealth * 65,
            scrapReward = 60,
            techReward = 18
        )
    )

    val shopItems = listOf(
        BlackMarketItem(
            id = "MAG7_PACK",
            titleEn = "12-GAUGE SHELL CASE (+16)",
            titleTr = "12 KALİBRE FİŞEK KUTUSU (+16)",
            descEn = "Fresh brass shells for your MAG-7.",
            descTr = "MAG-7 pompalın için taze 12G fişek.",
            cashCost = 75
        ),
        BlackMarketItem(
            id = "ALL_AMMO",
            titleEn = "TACTICAL AMMO CRATE",
            titleTr = "TAKTİK MÜHİMMAT SANDIĞI",
            descEn = "Refills reserve ammo for all unlocked guns.",
            descTr = "Açık tüm silahların yedek mermisini doldurur.",
            cashCost = 140
        ),
        BlackMarketItem(
            id = "MEDKIT_BUNDLE",
            titleEn = "TRAUMA MEDKITS (+2)",
            titleTr = "TRAVMA İLK YARDIM (+2)",
            descEn = "Emergency field healing kits.",
            descTr = "Acil durum saha ilk yardım çantaları.",
            cashCost = 90
        ),
        BlackMarketItem(
            id = "GRENADE_PACK",
            titleEn = "FRAG GRENADES (+3)",
            titleTr = "PARÇA TESİRLİ EL BOMBASI (+3)",
            descEn = "High-explosive AoE nades to clear Tarık mobs.",
            descTr = "Tarık gruplarını dağıtan patlayıcı el bombaları.",
            cashCost = 80
        ),
        BlackMarketItem(
            id = "SCRAP_CRATE",
            titleEn = "SALVAGED STEEL & TECH",
            titleTr = "HURDA ÇELİK VE TEKNOLOJİ",
            descEn = "+100 Scrap Metal & +18 Tech Parts.",
            descTr = "+100 Hurda Metal ve +18 Teknoloji Parçası.",
            cashCost = 130
        )
    )
}
