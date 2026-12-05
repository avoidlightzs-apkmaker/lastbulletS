package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BaseStructure
import com.example.data.GameProgressEntity
import com.example.game.model.ClothingSkin
import com.example.game.model.GunSkin
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponType
import com.example.game.story.VoicePersona
import com.example.ui.theme.AmberBrass
import com.example.ui.theme.AshGray
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.CloakCyan
import com.example.ui.theme.CrimsonRage
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RuinBorder
import com.example.ui.theme.RuinSurface
import com.example.ui.theme.RuinSurfaceElevated
import com.example.ui.theme.SurvivalOlive

@Composable
fun SafehouseOverlay(
    progress: GameProgressEntity,
    onUnlockWeapon: (WeaponType) -> Unit,
    onUpgradeMag7: (String) -> Unit,
    onUpgradeSecondary: (WeaponType) -> Unit,
    onUpgradeStructure: (BaseStructure) -> Unit,
    onCraftAmmo: (WeaponType) -> Unit,
    onCraftMedkit: () -> Unit,
    onCraftGrenades: () -> Unit,
    onSelectClothingSkin: (String) -> Unit,
    onSelectGunSkin: (String) -> Unit,
    onSelectVoicePersona: (Int) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Gunsmith, 1 = Base & Craft, 2 = Skins (All Unlocked)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.94f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = AmberBrass)
                    Column {
                        Text("MEHMET'S SAFEHOUSE", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                        Text(
                            "WORKBENCH LV ${progress.workbenchLevel} • MAX WEAPON TIER ${(progress.workbenchLevel + 1).coerceAtMost(5)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberBrass
                        )
                    }
                }

                // Tab Pills + Resources
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TabPill("GUNSMITH", selectedTab == 0, "tab_gunsmith") { selectedTab = 0 }
                    TabPill("BASE & CRAFT", selectedTab == 1, "tab_base") { selectedTab = 1 }
                    TabPill("SKINS", selectedTab == 2, "tab_skins") { selectedTab = 2 }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RuinSurfaceElevated,
                        border = BorderStroke(1.dp, RuinBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("SCRAP: ${progress.scrap}", style = MaterialTheme.typography.labelLarge, color = AmberBrass)
                            Text("TECH: ${progress.techParts}", style = MaterialTheme.typography.labelLarge, color = CloakCyan)
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(48.dp).testTag("close_safehouse_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Safehouse", tint = BoneWhite)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedTab) {
                0 -> GunsmithContent(
                    progress = progress,
                    onUnlockWeapon = onUnlockWeapon,
                    onUpgradeMag7 = onUpgradeMag7,
                    onUpgradeSecondary = onUpgradeSecondary
                )
                1 -> BaseAndCraftContent(
                    progress = progress,
                    onUpgradeStructure = onUpgradeStructure,
                    onCraftAmmo = onCraftAmmo,
                    onCraftMedkit = onCraftMedkit,
                    onCraftGrenades = onCraftGrenades
                )
                else -> SkinsArmoryContent(
                    progress = progress,
                    onSelectClothingSkin = onSelectClothingSkin,
                    onSelectGunSkin = onSelectGunSkin,
                    onSelectVoicePersona = onSelectVoicePersona
                )
            }
        }
    }
}

@Composable
private fun TabPill(title: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .height(44.dp)
            .testTag(tag)
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (selected) AmberBrass else RuinSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) AmberBrass else RuinBorder)
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ObsidianBg else BoneWhite
            )
        }
    }
}

@Composable
private fun GunsmithContent(
    progress: GameProgressEntity,
    onUnlockWeapon: (WeaponType) -> Unit,
    onUpgradeMag7: (String) -> Unit,
    onUpgradeSecondary: (WeaponType) -> Unit
) {
    val maxAllowed = (progress.workbenchLevel + 1).coerceAtMost(5)
    val mag7Stats = WeaponCatalog.statsFor(WeaponType.MAG7, progress)

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left Column: Signature MAG-7 Modular Upgrades
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(12.dp),
            color = RuinSurface,
            border = BorderStroke(1.5.dp, AmberBrass.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("MAG-7 TACTICAL SHOTGUN", style = MaterialTheme.typography.headlineMedium, color = AmberBrass)
                Text(
                    "DMG ${mag7Stats.damagePerHit.toInt()}x${mag7Stats.pellets} • MAG ${mag7Stats.magCapacity} • RECOIL ${mag7Stats.recoilPitchDeg}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = AshGray
                )

                Mag7PartCard(
                    title = "HEAVY BARREL (DAMAGE & PELLETS)",
                    level = progress.mag7DamageLevel,
                    maxAllowed = maxAllowed,
                    progress = progress,
                    tag = "upgrade_mag7_damage",
                    onUpgrade = { onUpgradeMag7("DAMAGE") }
                )
                Mag7PartCard(
                    title = "EXTENDED BOX MAG (CAPACITY)",
                    level = progress.mag7MagLevel,
                    maxAllowed = maxAllowed,
                    progress = progress,
                    tag = "upgrade_mag7_mag",
                    onUpgrade = { onUpgradeMag7("MAG") }
                )
                Mag7PartCard(
                    title = "TACTICAL CHOKE (SPREAD & RECOIL)",
                    level = progress.mag7ChokeLevel,
                    maxAllowed = maxAllowed,
                    progress = progress,
                    tag = "upgrade_mag7_choke",
                    onUpgrade = { onUpgradeMag7("CHOKE") }
                )
            }
        }

        // Right Column: Additional Unlockable Weapons
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(12.dp),
            color = RuinSurface,
            border = BorderStroke(1.dp, RuinBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("EXPAND ARSENAL", style = MaterialTheme.typography.headlineMedium, color = BoneWhite)
                listOf(WeaponType.PISTOL, WeaponType.RIFLE, WeaponType.SNIPER).forEach { w ->
                    val unlocked = WeaponCatalog.isUnlocked(w, progress)
                    val level = when (w) {
                        WeaponType.PISTOL -> progress.pistolLevel
                        WeaponType.RIFLE -> progress.rifleLevel
                        WeaponType.SNIPER -> progress.sniperLevel
                        else -> 1
                    }
                    val stats = WeaponCatalog.statsFor(w, progress)
                    val (upScrap, upTech) = WeaponCatalog.upgradeCost(level)
                    val canAffordUnlock = progress.scrap >= w.unlockScrapCost && progress.techParts >= w.unlockTechCost
                    val canUpgrade = unlocked && level < 5 && level < maxAllowed && progress.scrap >= upScrap && progress.techParts >= upTech

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RuinSurfaceElevated,
                        border = BorderStroke(1.dp, if (unlocked) SurvivalOlive.copy(alpha = 0.6f) else RuinBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${w.displayName} ${if (unlocked) "(LV $level)" else ""}", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                Text(w.subtitle, style = MaterialTheme.typography.labelSmall, color = AshGray)
                                Text("DMG ${stats.damagePerHit.toInt()} • MAG ${stats.magCapacity}", style = MaterialTheme.typography.labelSmall, color = AmberBrass)
                            }
                            if (!unlocked) {
                                Button(
                                    onClick = { onUnlockWeapon(w) },
                                    enabled = canAffordUnlock,
                                    modifier = Modifier.height(48.dp).testTag("unlock_${w.name}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberBrass, contentColor = ObsidianBg)
                                ) {
                                    Text("UNLOCK\n${w.unlockScrapCost}S / ${w.unlockTechCost}T", style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                Button(
                                    onClick = { onUpgradeSecondary(w) },
                                    enabled = canUpgrade,
                                    modifier = Modifier.height(48.dp).testTag("upgrade_${w.name}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SurvivalOlive, contentColor = BoneWhite)
                                ) {
                                    Text(
                                        if (level >= 5) "MAX" else if (level >= maxAllowed) "NEED BENCH" else "UPGRADE\n${upScrap}S / ${upTech}T",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Mag7PartCard(
    title: String,
    level: Int,
    maxAllowed: Int,
    progress: GameProgressEntity,
    tag: String,
    onUpgrade: () -> Unit
) {
    val (scrapCost, techCost) = WeaponCatalog.upgradeCost(level)
    val canUpgrade = level < 5 && level < maxAllowed && progress.scrap >= scrapCost && progress.techParts >= techCost

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = RuinSurfaceElevated,
        border = BorderStroke(1.dp, RuinBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { level / 5f },
                    modifier = Modifier.fillMaxWidth(0.85f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = AmberBrass,
                    trackColor = ObsidianBg
                )
                Text("LEVEL $level / 5", style = MaterialTheme.typography.labelSmall, color = AshGray)
            }
            Button(
                onClick = onUpgrade,
                enabled = canUpgrade,
                modifier = Modifier.height(48.dp).testTag(tag),
                colors = ButtonDefaults.buttonColors(containerColor = AmberBrass, contentColor = ObsidianBg)
            ) {
                Text(
                    text = when {
                        level >= 5 -> "MAX"
                        level >= maxAllowed -> "BENCH LV${level}"
                        else -> "${scrapCost}S / ${techCost}T"
                    },
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun BaseAndCraftContent(
    progress: GameProgressEntity,
    onUpgradeStructure: (BaseStructure) -> Unit,
    onCraftAmmo: (WeaponType) -> Unit,
    onCraftMedkit: () -> Unit,
    onCraftGrenades: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left: Base Fortifications
        Surface(
            modifier = Modifier.weight(1.2f).fillMaxHeight(),
            shape = RoundedCornerShape(12.dp),
            color = RuinSurface,
            border = BorderStroke(1.dp, RuinBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("BASE FORTIFICATIONS (3D WORLD)", style = MaterialTheme.typography.headlineMedium, color = AmberBrass)
                BaseStructure.entries.forEach { structure ->
                    val level = when (structure) {
                        BaseStructure.BARRICADE -> progress.barricadeLevel
                        BaseStructure.WORKBENCH -> progress.workbenchLevel
                        BaseStructure.TURRET -> progress.turretLevel
                        BaseStructure.GENERATOR -> progress.generatorLevel
                    }
                    val baseScrap = when (structure) {
                        BaseStructure.BARRICADE -> 50
                        BaseStructure.WORKBENCH -> 65
                        BaseStructure.TURRET -> 80
                        BaseStructure.GENERATOR -> 60
                    }
                    val scrapCost = baseScrap + level * 45
                    val techCost = 4 + level * 7
                    val canBuild = level < structure.maxLevel && progress.scrap >= scrapCost && progress.techParts >= techCost

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RuinSurfaceElevated,
                        border = BorderStroke(1.dp, RuinBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Security, contentDescription = null, tint = SurvivalOlive, modifier = Modifier.size(16.dp))
                                    Text("${structure.title} (LV $level/${structure.maxLevel})", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                }
                                Text(structure.description, style = MaterialTheme.typography.bodyMedium, color = AshGray)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onUpgradeStructure(structure) },
                                enabled = canBuild,
                                modifier = Modifier.height(48.dp).testTag("build_${structure.name}"),
                                colors = ButtonDefaults.buttonColors(containerColor = SurvivalOlive, contentColor = BoneWhite)
                            ) {
                                Text(
                                    text = if (level >= structure.maxLevel) "MAX" else if (level == 0) "BUILD\n${scrapCost}S/${techCost}T" else "UPGRADE\n${scrapCost}S/${techCost}T",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }

        // Right: Supply Crafting
        Surface(
            modifier = Modifier.weight(0.8f).fillMaxHeight(),
            shape = RoundedCornerShape(12.dp),
            color = RuinSurface,
            border = BorderStroke(1.dp, RuinBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("WORKBENCH CRAFTING", style = MaterialTheme.typography.headlineMedium, color = CloakCyan)

                // Craft Medkit
                Button(
                    onClick = onCraftMedkit,
                    enabled = progress.scrap >= 30 && progress.techParts >= 4 && progress.medkits < 9,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("craft_medkit"),
                    colors = ButtonDefaults.buttonColors(containerColor = SurvivalOlive, contentColor = BoneWhite)
                ) {
                    Text("CRAFT MEDKIT (HAVE ${progress.medkits}) • 30S / 4T", style = MaterialTheme.typography.labelLarge)
                }

                // Craft Frag Grenades
                Button(
                    onClick = onCraftGrenades,
                    enabled = progress.scrap >= 35 && progress.techParts >= 4 && progress.grenades < 9,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("craft_grenades"),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRage, contentColor = BoneWhite)
                ) {
                    Text("CRAFT +2 GRENADES (HAVE ${progress.grenades}) • 35S / 4T", style = MaterialTheme.typography.labelSmall)
                }

                WeaponType.entries.filter { WeaponCatalog.isUnlocked(it, progress) }.forEach { w ->
                    val reserve = WeaponCatalog.reserveAmmo(w, progress)
                    Button(
                        onClick = { onCraftAmmo(w) },
                        enabled = progress.scrap >= 25,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("craft_ammo_${w.name}"),
                        colors = ButtonDefaults.buttonColors(containerColor = RuinSurfaceElevated, contentColor = AmberBrass),
                        border = BorderStroke(1.dp, AmberBrass.copy(alpha = 0.6f))
                    ) {
                        Text("CRAFT ${w.displayName} AMMO ($reserve) • 25 SCRAP", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun SkinsArmoryContent(
    progress: GameProgressEntity,
    onSelectClothingSkin: (String) -> Unit,
    onSelectGunSkin: (String) -> Unit,
    onSelectVoicePersona: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: All 10 Clothing Skins (Unlocked)
        Surface(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = RoundedCornerShape(12.dp),
            color = RuinSurface,
            border = BorderStroke(1.dp, AmberBrass.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("OUTFITS (${ClothingSkin.entries.size} ALL UNLOCKED)", style = MaterialTheme.typography.headlineMedium, color = AmberBrass)
                ClothingSkin.entries.forEach { skin ->
                    val equipped = progress.selectedClothingSkin == skin.name
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clothing_skin_${skin.name}")
                            .clickable { onSelectClothingSkin(skin.name) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (equipped) AmberBrass.copy(alpha = 0.18f) else RuinSurfaceElevated,
                        border = BorderStroke(1.5.dp, if (equipped) AmberBrass else RuinBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(modifier = Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(Color(skin.jacketR, skin.jacketG, skin.jacketB)))
                                Box(modifier = Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(Color(skin.accentR, skin.accentG, skin.accentB)))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(skin.displayName, style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                Text(skin.subtitle, style = MaterialTheme.typography.labelSmall, color = AshGray)
                            }
                            Text(
                                text = if (equipped) "EQUIPPED" else "EQUIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (equipped) AmberBrass else CloakCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Middle/Right: All 11 Gun Skins + 4 Voice Personas
        Surface(
            modifier = Modifier.weight(1.1f).fillMaxHeight(),
            shape = RoundedCornerShape(12.dp),
            color = RuinSurface,
            border = BorderStroke(1.dp, CloakCyan.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("GUN FINISHES (${GunSkin.entries.size} ALL UNLOCKED)", style = MaterialTheme.typography.headlineMedium, color = CloakCyan)
                GunSkin.entries.forEach { gSkin ->
                    val equipped = progress.selectedGunSkin == gSkin.name
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gun_skin_${gSkin.name}")
                            .clickable { onSelectGunSkin(gSkin.name) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (equipped) CloakCyan.copy(alpha = 0.18f) else RuinSurfaceElevated,
                        border = BorderStroke(1.5.dp, if (equipped) CloakCyan else RuinBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(modifier = Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(Color(gSkin.bodyR, gSkin.bodyG, gSkin.bodyB)))
                                Box(modifier = Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(Color(gSkin.accentR, gSkin.accentG, gSkin.accentB)))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(gSkin.displayName, style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                Text(gSkin.subtitle, style = MaterialTheme.typography.labelSmall, color = AshGray)
                            }
                            Text(
                                text = if (equipped) "EQUIPPED" else "EQUIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (equipped) CloakCyan else AmberBrass,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text("VOICE & SPEECH STYLE", style = MaterialTheme.typography.headlineMedium, color = SurvivalOlive)
                VoicePersona.entries.forEach { vp ->
                    val active = progress.voicePersona == vp.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("voice_persona_${vp.id}")
                            .clickable { onSelectVoicePersona(vp.id) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) SurvivalOlive.copy(alpha = 0.25f) else RuinSurfaceElevated,
                        border = BorderStroke(1.dp, if (active) SurvivalOlive else RuinBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(vp.label, style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                            Text(if (active) "ACTIVE" else "SELECT", style = MaterialTheme.typography.labelSmall, color = if (active) SurvivalOlive else AshGray)
                        }
                    }
                }
            }
        }
    }
}
