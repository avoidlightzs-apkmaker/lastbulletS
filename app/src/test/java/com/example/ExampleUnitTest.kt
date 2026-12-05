package com.example

import com.example.data.GameProgressEntity
import com.example.game.engine.BuildPieceType
import com.example.game.engine.GameSimulation
import com.example.game.engine.TarikZombie
import com.example.game.model.ClothingSkin
import com.example.game.model.GunSkin
import com.example.game.model.QuestCatalog
import com.example.game.model.SkinCatalog
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponType
import com.example.game.net.MultiplayerManager
import com.example.game.story.CalloutCatalog
import com.example.game.story.CalloutKind
import com.example.game.story.StoryCatalog
import com.example.game.story.SubtitleEntry
import com.example.game.story.TarikVariant
import com.example.game.story.VoicePersona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun mag7_upgrades_scale_damage_capacity_and_recoil() {
        val base = GameProgressEntity()
        val upgraded = base.copy(mag7DamageLevel = 5, mag7MagLevel = 5, mag7ChokeLevel = 5)
        val baseStats = WeaponCatalog.statsFor(WeaponType.MAG7, base)
        val upStats = WeaponCatalog.statsFor(WeaponType.MAG7, upgraded)

        assertTrue(upStats.damagePerHit > baseStats.damagePerHit)
        assertTrue(upStats.pellets > baseStats.pellets)
        assertTrue(upStats.magCapacity > baseStats.magCapacity)
        assertTrue(upStats.recoilPitchDeg < baseStats.recoilPitchDeg)
        assertTrue(upStats.hipSpreadRad < baseStats.hipSpreadRad)
    }

    @Test
    fun ten_second_cloak_hides_mehmet_from_tarik_horde() {
        val sim = GameSimulation()
        sim.startMission(GameProgressEntity(), chapterNumber = 1, endless = false)
        val tarik = TarikZombie(
            id = 999,
            variant = TarikVariant.SHAMBLER,
            x = sim.playerX,
            z = sim.playerZ - 1.0f,
            yaw = 0f,
            hp = 90f,
            maxHp = 90f
        )
        sim.zombies.add(tarik)

        sim.activateInvisibilityCloak()
        assertTrue(sim.isInvisible)
        assertEquals(10.0f, sim.cloakActiveTimer, 0.01f)

        val startHp = sim.health
        repeat(100) { sim.update(0.05f) } // 5 seconds elapsed
        assertTrue(sim.isInvisible)
        assertFalse(tarik.isAwareOfPlayer)
        assertEquals(startHp, sim.health, 0.01f)

        repeat(110) { sim.update(0.05f) } // > 10 seconds elapsed
        assertFalse(sim.isInvisible)
    }

    @Test
    fun story_chapters_include_cutscenes_and_tarik_waves() {
        assertEquals(5, StoryCatalog.chapters.size)
        for (ch in StoryCatalog.chapters) {
            assertTrue(ch.introBeats.isNotEmpty())
            assertTrue(ch.outroBeats.isNotEmpty())
            assertTrue(ch.shamblerCount + ch.runnerCount + ch.armoredCount + ch.bruteCount > 0)
            assertTrue(ch.objective("EN").isNotBlank())
            assertTrue(ch.objective("TR").isNotBlank())
        }
    }

    @Test
    fun subtitles_format_sounds_in_double_asterisks_and_speech_normally_in_en_and_tr() {
        val soundSub = SubtitleEntry(
            id = 1L,
            isSoundEffect = true,
            speaker = "",
            textEn = "MAG-7 shotgun blast",
            textTr = "MAG-7 pompalı tüfek patlaması",
            remainingSec = 2f
        )
        val speechSub = SubtitleEntry(
            id = 2L,
            isSoundEffect = false,
            speaker = "MEHMET",
            textEn = "RELOADING! HOLD ON!",
            textTr = "ŞARJÖR DEĞİŞTİRİYORUM! BEKLEYİN!",
            remainingSec = 3f
        )

        assertEquals("(**MAG-7 shotgun blast**)", soundSub.formatted("EN"))
        assertEquals("(**MAG-7 pompalı tüfek patlaması**)", soundSub.formatted("TR"))
        assertEquals("MEHMET: RELOADING! HOLD ON!", speechSub.formatted("EN"))
        assertEquals("MEHMET: ŞARJÖR DEĞİŞTİRİYORUM! BEKLEYİN!", speechSub.formatted("TR"))
    }

    @Test
    fun fortnite_rust_building_places_walls_and_ramps_using_scrap() {
        val sim = GameSimulation()
        sim.startMission(GameProgressEntity(scrap = 100), chapterNumber = 1, endless = false)
        sim.selectBuildPiece(BuildPieceType.RAMP)
        sim.placeCurrentBuildPiece()

        assertEquals(1, sim.builtStructures.size)
        assertEquals(BuildPieceType.RAMP, sim.builtStructures.first().type)
        assertEquals(100 - BuildPieceType.RAMP.scrapCost, sim.progress.scrap)
        assertEquals(1, sim.runBuilds)
    }

    @Test
    fun multiplayer_enforces_4_player_max_cap_and_safe_zone_quests_exist() {
        val mgr = MultiplayerManager()
        assertEquals(4, mgr.maxPlayers)
        mgr.setLocalFaceBase64("ZmFrZWZhY2U=")
        mgr.faceBase64ById["peer1"] = "cGVlcmZhY2U="
        assertEquals("cGVlcmZhY2U=", mgr.faceBase64ById["peer1"])

        val sim = GameSimulation()
        assertEquals(2, sim.questGivers.size)
        val quests = QuestCatalog.buildQuests(GameProgressEntity(questKillsProgress = 25))
        assertTrue(quests.isNotEmpty())
        assertTrue(quests.first().isReadyToClaim)
    }

    @Test
    fun all_clothing_and_gun_skins_are_unlocked_and_distinct() {
        assertTrue(ClothingSkin.entries.size >= 10)
        assertTrue(GunSkin.entries.size >= 11)
        assertEquals(ClothingSkin.ROYAL_GOLD, SkinCatalog.clothing("ROYAL_GOLD"))
        assertEquals(GunSkin.CYBER_NEON, SkinCatalog.gun("CYBER_NEON"))
    }

    @Test
    fun online_campaign_scales_with_player_count_and_voice_personas_differ() {
        assertEquals(4, VoicePersona.entries.size)
        val pitches = VoicePersona.entries.map { it.pitch }
        assertTrue(pitches.all { it < 0.90f })
        assertEquals(4, pitches.toSet().size)
        assertEquals(VoicePersona.MEHMET_BOSS.id, VoicePersona.personaIdForSpeaker("MEHMET"))
        assertEquals(VoicePersona.BERK_PYRO.id, VoicePersona.personaIdForSpeaker("BERK (2P CO-OP)"))
        assertEquals(VoicePersona.ARDA_SNIPER.id, VoicePersona.personaIdForSpeaker("ARDA (3P CO-OP)"))
        assertEquals(VoicePersona.DENIZ_BERSERKER.id, VoicePersona.personaIdForSpeaker("DENIZ (4P FULL SQUAD)"))
        assertEquals(VoicePersona.EMRE_VOICE_ID, VoicePersona.personaIdForSpeaker("EMRE"))

        val p0 = CalloutCatalog.pick(CalloutKind.CLOAK, 0, 0).first
        val p1 = CalloutCatalog.pick(CalloutKind.CLOAK, 0, 1).first
        val p2 = CalloutCatalog.pick(CalloutKind.CLOAK, 0, 2).first
        val p3 = CalloutCatalog.pick(CalloutKind.CLOAK, 0, 3).first
        assertEquals(4, setOf(p0, p1, p2, p3).size)
        assertNotEquals(p0, p1)

        assertTrue(StoryCatalog.scaleFactorForPlayers(4) > StoryCatalog.scaleFactorForPlayers(1))
        val soloBeats = StoryCatalog.beatsForPlayerCount(1, isOutro = false, playerCount = 1)
        val squadBeats = StoryCatalog.beatsForPlayerCount(1, isOutro = false, playerCount = 4)
        assertTrue(squadBeats.size > soloBeats.size)

        val simSolo = GameSimulation()
        simSolo.startMission(GameProgressEntity(), chapterNumber = 1, endless = false, playerCount = 1)
        val soloRemaining = simSolo.snapshot().remainingTarik

        val simQuad = GameSimulation()
        simQuad.startMission(GameProgressEntity(), chapterNumber = 1, endless = false, playerCount = 4)
        val quadRemaining = simQuad.snapshot().remainingTarik
        assertTrue(quadRemaining > soloRemaining * 2)
    }

    @Test
    fun melee_and_frag_grenades_damage_nearby_tarik_zombies() {
        val sim = GameSimulation()
        sim.startMission(GameProgressEntity(), chapterNumber = 1, endless = false)
        sim.obstacles.clear()
        val zMelee = TarikZombie(
            id = 701,
            variant = TarikVariant.ARMORED,
            x = sim.playerX,
            z = sim.playerZ - 1.8f,
            yaw = 0f,
            hp = 250f,
            maxHp = 250f
        )
        val zGrenade = TarikZombie(
            id = 702,
            variant = TarikVariant.ARMORED,
            x = sim.playerX,
            z = sim.playerZ - 15.5f,
            yaw = 0f,
            hp = 250f,
            maxHp = 250f
        )
        sim.zombies.add(zMelee)
        sim.zombies.add(zGrenade)

        val beforeMeleeHp = zMelee.hp
        sim.triggerMelee()
        assertTrue(zMelee.hp < beforeMeleeHp)

        val beforeNadeCount = sim.grenades
        sim.throwGrenade()
        assertEquals(beforeNadeCount - 1, sim.grenades)
        assertEquals(1, sim.activeGrenades.size)

        // Advance simulation until grenade fuse (1.6s) detonates
        val beforeNadeHp = zGrenade.hp
        repeat(45) { sim.update(0.05f) }
        assertTrue(sim.activeGrenades.isEmpty())
        assertTrue(zGrenade.hp < beforeNadeHp)
    }
}
