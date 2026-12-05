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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameProgressEntity
import com.example.game.story.SubtitleEntry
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
fun SettingsOverlay(
    progress: GameProgressEntity,
    onUpdateAllSettings: ((GameProgressEntity) -> GameProgressEntity) -> Unit,
    onResetCampaign: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    var selectedTab by remember { mutableIntStateOf(0) }
    val lang = progress.subtitleLanguage

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.92f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(14.dp),
            color = RuinSurface,
            border = BorderStroke(1.5.dp, RuinBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header + Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (lang == "TR") "AYARLAR" else "TACTICAL SETTINGS",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AmberBrass
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsTabChip(
                            label = if (lang == "TR") "KONTROLLER" else "CONTROLS",
                            icon = Icons.Filled.Gamepad,
                            selected = selectedTab == 0,
                            tag = "settings_tab_controls",
                            onClick = { selectedTab = 0 }
                        )
                        SettingsTabChip(
                            label = if (lang == "TR") "GÖRÜNTÜ & FPS" else "VIDEO & FPS",
                            icon = Icons.Filled.Videocam,
                            selected = selectedTab == 1,
                            tag = "settings_tab_video",
                            onClick = { selectedTab = 1 }
                        )
                        SettingsTabChip(
                            label = if (lang == "TR") "SES" else "AUDIO",
                            icon = Icons.Filled.GraphicEq,
                            selected = selectedTab == 2,
                            tag = "settings_tab_audio",
                            onClick = { selectedTab = 2 }
                        )
                        SettingsTabChip(
                            label = if (lang == "TR") "ALTYAZI" else "SUBTITLES",
                            icon = Icons.Filled.Subtitles,
                            selected = selectedTab == 3,
                            tag = "settings_tab_subtitles",
                            onClick = { selectedTab = 3 }
                        )
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_settings_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Settings", tint = BoneWhite)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Body
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingSliderRow(
                                    title = "LOOK SENSITIVITY",
                                    valueLabel = "${"%.2f".format(progress.lookSensitivity)}x",
                                    value = progress.lookSensitivity,
                                    range = 0.3f..3.0f,
                                    onChange = { v -> onUpdateAllSettings { it.copy(lookSensitivity = v) } }
                                )
                                SettingSliderRow(
                                    title = "ADS / SCOPE SENSITIVITY",
                                    valueLabel = "${"%.2f".format(progress.adsSensitivityMultiplier)}x",
                                    value = progress.adsSensitivityMultiplier,
                                    range = 0.25f..1.4f,
                                    onChange = { v -> onUpdateAllSettings { it.copy(adsSensitivityMultiplier = v) } }
                                )
                                SettingSliderRow(
                                    title = "CONTROLLER STICK DEADZONE",
                                    valueLabel = "${"%.2f".format(progress.controllerDeadzone)}",
                                    value = progress.controllerDeadzone,
                                    range = 0.05f..0.35f,
                                    onChange = { v -> onUpdateAllSettings { it.copy(controllerDeadzone = v) } }
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingToggleRow(
                                    label = "Invert Y-Axis Aim",
                                    checked = progress.invertYAxis,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(invertYAxis = v) } }
                                )
                                SettingToggleRow(
                                    label = "CODM Auto-Fire (Fires when crosshair locks on Tarık)",
                                    checked = progress.autoFireEnabled,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(autoFireEnabled = v) } }
                                )
                                SettingToggleRow(
                                    label = "Mouse & Keyboard Support",
                                    checked = progress.keyboardMouseEnabled,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(keyboardMouseEnabled = v) } }
                                )
                                SettingToggleRow(
                                    label = "Gamepad / Controller Support",
                                    checked = progress.controllerEnabled,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(controllerEnabled = v) } }
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = RuinSurfaceElevated,
                                    border = BorderStroke(1.dp, RuinBorder)
                                ) {
                                    Text(
                                        text = "KBM: WASD Move • Mouse Aim • LMB Fire/Build • RMB ADS • R Reload • F Cloak • B Build • Space Jump • E Scavenge/Emre • 1-4 Weapons\nPAD: L-Stick Move • R-Stick Aim • RT Fire • LT ADS • A Jump • X Reload • Y Cloak • Select Build",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AshGray,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        1 -> {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("SCREEN FPS LOCK", style = MaterialTheme.typography.labelLarge, color = AmberBrass)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(30 to "30", 60 to "60", 90 to "90", 120 to "120", 0 to "UNL").forEach { (fps, label) ->
                                        OptionChip(
                                            label = label,
                                            selected = progress.fpsLock == fps,
                                            accent = AmberBrass,
                                            tag = "fps_chip_$fps",
                                            onClick = { onUpdateAllSettings { it.copy(fpsLock = fps) } }
                                        )
                                    }
                                }

                                Text("GRAPHICS QUALITY", style = MaterialTheme.typography.labelLarge, color = CloakCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "LOW", 1 to "MED", 2 to "HIGH", 3 to "ULTRA").forEach { (q, label) ->
                                        OptionChip(
                                            label = label,
                                            selected = progress.graphicsQuality == q,
                                            accent = CloakCyan,
                                            tag = "gfx_chip_$q",
                                            onClick = { onUpdateAllSettings { it.copy(graphicsQuality = q) } }
                                        )
                                    }
                                }

                                Text("RENDER RESOLUTION SCALE", style = MaterialTheme.typography.labelLarge, color = SurvivalOlive)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0.55f to "55%", 0.75f to "75%", 1.0f to "100%").forEach { (scale, label) ->
                                        OptionChip(
                                            label = label,
                                            selected = kotlin.math.abs(progress.resolutionScale - scale) < 0.05f,
                                            accent = SurvivalOlive,
                                            tag = "res_chip_$label",
                                            onClick = { onUpdateAllSettings { it.copy(resolutionScale = scale) } }
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingSliderRow(
                                    title = "FIELD OF VIEW (FOV)",
                                    valueLabel = "${progress.fovDegrees.toInt()}°",
                                    value = progress.fovDegrees,
                                    range = 55f..95f,
                                    onChange = { v -> onUpdateAllSettings { it.copy(fovDegrees = v) } }
                                )
                                SettingToggleRow(
                                    label = "Realistic Recoil Camera Shake",
                                    checked = progress.cameraShakeEnabled,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(cameraShakeEnabled = v) } }
                                )
                                SettingToggleRow(
                                    label = "Show Live FPS Counter in HUD",
                                    checked = progress.showFpsCounter,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(showFpsCounter = v) } }
                                )
                            }
                        }

                        2 -> {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingSliderRow(
                                    title = "MASTER VOLUME",
                                    valueLabel = "${(progress.masterVolume * 100).toInt()}%",
                                    value = progress.masterVolume,
                                    range = 0f..1f,
                                    onChange = { v -> onUpdateAllSettings { it.copy(masterVolume = v) } }
                                )
                                SettingSliderRow(
                                    title = "GUNSHOT & ZOMBIE SFX VOLUME",
                                    valueLabel = "${(progress.sfxVolume * 100).toInt()}%",
                                    value = progress.sfxVolume,
                                    range = 0f..1f,
                                    onChange = { v -> onUpdateAllSettings { it.copy(sfxVolume = v) } }
                                )
                                SettingSliderRow(
                                    title = "CITY WIND AMBIENCE VOLUME",
                                    valueLabel = "${(progress.ambientVolume * 100).toInt()}%",
                                    value = progress.ambientVolume,
                                    range = 0f..1f,
                                    onChange = { v -> onUpdateAllSettings { it.copy(ambientVolume = v) } }
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingToggleRow(
                                    label = "Weapon & Zombie Sound Effects",
                                    checked = progress.sfxEnabled,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(sfxEnabled = v) } }
                                )
                                SettingToggleRow(
                                    label = "Mehmet Voice Callouts & Manic Laughs",
                                    checked = progress.calloutsEnabled,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(calloutsEnabled = v) } }
                                )
                                SettingToggleRow(
                                    label = "Desolate City Wind Ambience",
                                    checked = progress.ambientEnabled,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(ambientEnabled = v) } }
                                )
                            }
                        }

                        else -> {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingToggleRow(
                                    label = if (lang == "TR") "Altyazılar Açık" else "Subtitles Enabled",
                                    checked = progress.subtitlesEnabled,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(subtitlesEnabled = v) } }
                                )
                                SettingToggleRow(
                                    label = if (lang == "TR") "Ses Efektlerini (**...**) Göster" else "Show Sound Effects as (**sound**)",
                                    checked = progress.subtitleSoundCaptions,
                                    onToggle = { v -> onUpdateAllSettings { it.copy(subtitleSoundCaptions = v) } }
                                )
                                Text("SUBTITLE LANGUAGE / ALTYAZI DİLİ", style = MaterialTheme.typography.labelLarge, color = AmberBrass)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OptionChip(
                                        label = "ENGLISH (EN)",
                                        selected = progress.subtitleLanguage == "EN",
                                        accent = AmberBrass,
                                        tag = "sub_lang_en",
                                        onClick = { onUpdateAllSettings { it.copy(subtitleLanguage = "EN") } }
                                    )
                                    OptionChip(
                                        label = "TÜRKÇE (TR)",
                                        selected = progress.subtitleLanguage == "TR",
                                        accent = AmberBrass,
                                        tag = "sub_lang_tr",
                                        onClick = { onUpdateAllSettings { it.copy(subtitleLanguage = "TR") } }
                                    )
                                }
                                SettingSliderRow(
                                    title = "SUBTITLE TEXT SCALE",
                                    valueLabel = "${"%.2f".format(progress.subtitleSizeScale)}x",
                                    value = progress.subtitleSizeScale,
                                    range = 0.8f..1.4f,
                                    onChange = { v -> onUpdateAllSettings { it.copy(subtitleSizeScale = v) } }
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("LIVE SUBTITLE FORMAT PREVIEW", style = MaterialTheme.typography.labelLarge, color = CloakCyan)
                                val sampleSound = SubtitleEntry(
                                    id = 1,
                                    isSoundEffect = true,
                                    speaker = "",
                                    textEn = "MAG-7 thunderous shotgun blast",
                                    textTr = "MAG-7 pompalı tüfek patlaması",
                                    remainingSec = 2f
                                )
                                val sampleSpeech = SubtitleEntry(
                                    id = 2,
                                    isSoundEffect = false,
                                    speaker = "MEHMET",
                                    textEn = "RELOADING! HOLD ON!",
                                    textTr = "ŞARJÖR DEĞİŞTİRİYORUM! BEKLEYİN!",
                                    remainingSec = 2f
                                )
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Black.copy(alpha = 0.78f),
                                    border = BorderStroke(1.dp, RuinBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = sampleSound.formatted(progress.subtitleLanguage),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AmberBrass,
                                            fontSize = (13f * progress.subtitleSizeScale).sp
                                        )
                                        Text(
                                            text = sampleSpeech.formatted(progress.subtitleLanguage),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = BoneWhite,
                                            fontSize = (14f * progress.subtitleSizeScale).sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onResetCampaign,
                        modifier = Modifier.height(48.dp),
                        border = BorderStroke(1.dp, CrimsonRage),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonRage)
                    ) {
                        Text(if (lang == "TR") "SEFERİ SIFIRLA" else "RESET CAMPAIGN")
                    }
                    Button(
                        onClick = onClose,
                        modifier = Modifier.height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberBrass, contentColor = ObsidianBg)
                    ) {
                        Text(if (lang == "TR") "TAMAM" else "DONE", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(44.dp)
            .testTag(tag)
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (selected) AmberBrass else RuinSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) AmberBrass else RuinBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ObsidianBg else AshGray,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ObsidianBg else BoneWhite
            )
        }
    }
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(44.dp)
            .testTag(tag)
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accent else RuinSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accent else RuinBorder)
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ObsidianBg else BoneWhite,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SettingSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = BoneWhite)
            Text(valueLabel, style = MaterialTheme.typography.labelLarge, color = AmberBrass)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = AmberBrass, activeTrackColor = AmberBrass)
        )
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = BoneWhite, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onOpenSafehouse: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler { onResume() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.82f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.width(360.dp),
            shape = RoundedCornerShape(14.dp),
            color = RuinSurface,
            border = BorderStroke(1.5.dp, AmberBrass.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("MISSION PAUSED", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberBrass, contentColor = ObsidianBg)
                ) {
                    Text("RESUME COMBAT", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenSafehouse,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("SAFEHOUSE & GUNSMITH", style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("SETTINGS", style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                }
                OutlinedButton(
                    onClick = onExitToMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, CrimsonRage)
                ) {
                    Text("ABORT TO MENU", style = MaterialTheme.typography.labelLarge, color = CrimsonRage)
                }
            }
        }
    }
}

@Composable
fun MissionOutcomeOverlay(
    state: GameScreenState.MissionOutcome,
    onRetry: () -> Unit,
    onNextChapter: (Int) -> Unit,
    onReturnMenu: () -> Unit
) {
    BackHandler { onReturnMenu() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.width(500.dp),
            shape = RoundedCornerShape(14.dp),
            color = RuinSurface,
            border = BorderStroke(2.dp, if (state.victory) SurvivalOlive else CrimsonRage)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when {
                        state.victory && state.chapterNumber >= 5 -> "CITY RULED BY MEHMET"
                        state.victory -> stringResource(id = R.string.label_wave_cleared)
                        else -> stringResource(id = R.string.label_you_died)
                    },
                    style = MaterialTheme.typography.displayMedium,
                    color = if (state.victory) SurvivalOlive else CrimsonRage
                )
                Text(
                    text = if (state.isEndless) "ENDLESS WAVE REACHED: ${state.waveReached}"
                    else "CHAPTER ${state.chapterNumber} REPORT",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberBrass
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    OutcomeStat("TARIK SLAIN", "${state.kills}", BoneWhite)
                    OutcomeStat("HEADSHOTS", "${state.headshots}", CrimsonRage)
                    OutcomeStat("CASH", "+$${state.cashEarned}", SurvivalOlive)
                    OutcomeStat("SCRAP", "+${state.scrapEarned}", AmberBrass)
                    OutcomeStat("TECH", "+${state.techEarned}", CloakCyan)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReturnMenu,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("outcome_menu_button")
                    ) {
                        Text(stringResource(id = R.string.btn_return_menu), style = MaterialTheme.typography.labelLarge, color = AshGray)
                    }
                    if (state.victory && !state.isEndless && state.chapterNumber < 5) {
                        Button(
                            onClick = { onNextChapter(state.chapterNumber + 1) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("outcome_next_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberBrass, contentColor = ObsidianBg)
                        ) {
                            Text(stringResource(id = R.string.btn_next_chapter), style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("outcome_retry_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberBrass, contentColor = ObsidianBg)
                        ) {
                            Text(stringResource(id = R.string.btn_retry_chapter), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutcomeStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = AshGray)
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
    }
}
