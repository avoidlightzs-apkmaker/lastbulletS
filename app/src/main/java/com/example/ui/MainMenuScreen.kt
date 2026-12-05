package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameProgressEntity
import com.example.game.story.StoryCatalog
import com.example.ui.theme.AmberBrass
import com.example.ui.theme.AshGray
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.CloakCyan
import com.example.ui.theme.CrimsonRage
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RuinBorder
import com.example.ui.theme.RuinSurface
import com.example.ui.theme.RuinSurfaceElevated

import androidx.compose.material.icons.filled.Lan
import com.example.ui.theme.SurvivalOlive

@Composable
fun MainMenuScreen(
    progress: GameProgressEntity,
    onStartChapter: (Int) -> Unit,
    onStartEndless: () -> Unit,
    onOpenSafehouse: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedChapter by remember(progress.currentChapter) {
        mutableIntStateOf(progress.currentChapter.coerceIn(1, 5))
    }
    val chapter = StoryCatalog.chapter(selectedChapter)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        ObsidianBg.copy(alpha = 0.88f),
                        ObsidianBg.copy(alpha = 0.72f),
                        ObsidianBg.copy(alpha = 0.92f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Hero Column: Mehmet portrait + Story Chapter Card
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Title Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.dp, AmberBrass, RoundedCornerShape(10.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mehmet_face),
                            contentDescription = "Mehmet survivor portrait with glasses",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.7f))
                                .padding(vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "MEHMET",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberBrass,
                                fontSize = 9.sp
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "LAST SHELL",
                            style = MaterialTheme.typography.displayMedium,
                            color = BoneWhite
                        )
                        Text(
                            text = stringResource(id = R.string.game_subtitle),
                            style = MaterialTheme.typography.labelLarge,
                            color = CrimsonRage
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Chapter Selector Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StoryCatalog.chapters.forEach { ch ->
                        val unlocked = ch.number <= progress.highestChapterUnlocked
                        val selected = ch.number == selectedChapter
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("chapter_chip_${ch.number}")
                                .clickable(enabled = unlocked) { selectedChapter = ch.number },
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                selected -> AmberBrass.copy(alpha = 0.22f)
                                unlocked -> RuinSurfaceElevated.copy(alpha = 0.85f)
                                else -> RuinSurface.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                1.5.dp,
                                if (selected) AmberBrass else RuinBorder
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (unlocked) {
                                    Text(
                                        text = "CH 0${ch.number}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) AmberBrass else BoneWhite
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Chapter locked",
                                        tint = AshGray.copy(alpha = 0.5f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Active Chapter Briefing Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = RuinSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, RuinBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = chapter.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberBrass
                        )
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = BoneWhite
                        )
                        Text(
                            text = chapter.objective(progress.subtitleLanguage),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshGray,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatPill("CASH", "$${progress.cashMoney}", SurvivalOlive)
                            StatPill("TARIK KILLS", "${progress.totalTarikKills}", CrimsonRage)
                            StatPill("SCRAP", "${progress.scrap}", AmberBrass)
                            StatPill("TECH", "${progress.techParts}", CloakCyan)
                            StatPill("MAG-7 LV", "${progress.mag7DamageLevel}", BoneWhite)
                        }
                    }
                }
            }

            // Right Action Column
            Column(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CloakCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CloakCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = CloakCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "10s CLOAK READY",
                                style = MaterialTheme.typography.labelSmall,
                                color = CloakCyan
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_button")
                            .clip(CircleShape)
                            .background(RuinSurfaceElevated)
                            .border(1.dp, RuinBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Tactical Settings",
                            tint = BoneWhite
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onStartChapter(selectedChapter) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("deploy_chapter_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberBrass,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedChapter == 1 && progress.totalTarikKills == 0)
                                "PLAY CHAPTER 1" else "DEPLOY CHAPTER $selectedChapter",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    OutlinedButton(
                        onClick = onStartEndless,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("endless_mode_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, CrimsonRage),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CrimsonRage.copy(alpha = 0.14f),
                            contentColor = BoneWhite
                        )
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = CrimsonRage)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ENDLESS SIEGE (BEST: WAVE ${progress.bestEndlessWave})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenSafehouse,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("safehouse_menu_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, RuinBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = RuinSurfaceElevated.copy(alpha = 0.9f),
                                contentColor = BoneWhite
                            )
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = null, tint = AmberBrass, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ARMORY",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenMultiplayer,
                            modifier = Modifier
                                .weight(1.1f)
                                .height(48.dp)
                                .testTag("multiplayer_menu_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, CloakCyan),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CloakCyan.copy(alpha = 0.14f),
                                contentColor = CloakCyan
                            )
                        ) {
                            Icon(Icons.Filled.Lan, contentDescription = null, tint = CloakCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "4P CO-OP (IP)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Bottom tip
                Text(
                    text = "∞ STAMINA • FORTNITE/RUST BUILD • SAFE ZONE QUESTS • 4P IP CO-OP • KBM & PAD",
                    style = MaterialTheme.typography.labelSmall,
                    color = AshGray.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, accent: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = AshGray, fontSize = 9.sp)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = accent)
    }
}
