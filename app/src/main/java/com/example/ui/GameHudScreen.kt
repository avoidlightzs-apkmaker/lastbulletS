package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameProgressEntity
import com.example.game.engine.BuildPieceType
import com.example.game.engine.GameSimulation
import com.example.game.engine.HudSnapshot
import com.example.game.net.MultiplayerMode
import com.example.game.net.MultiplayerUiState
import com.example.game.story.StoryCatalog
import com.example.ui.theme.AmberBrass
import com.example.ui.theme.AshGray
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.CloakCyan
import com.example.ui.theme.CrimsonRage
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RuinBorder
import com.example.ui.theme.RuinSurface
import com.example.ui.theme.SurvivalOlive
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameHudScreen(
    hud: HudSnapshot,
    progress: GameProgressEntity,
    mpState: MultiplayerUiState,
    chapterNumber: Int,
    isEndless: Boolean,
    simulation: GameSimulation,
    onOpenSafehouse: () -> Unit,
    onOpenQuests: () -> Unit,
    onPause: () -> Unit
) {
    BackHandler { onPause() }

    val density = LocalDensity.current
    var joyCenter by remember { mutableStateOf<Offset?>(null) }
    var joyKnob by remember { mutableStateOf(Offset.Zero) }
    var hudSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { hudSize = it }
    ) {
        // 1. Stealth Invisibility / Hurt Screen Vignettes
        if (hud.isInvisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, CloakCyan.copy(alpha = 0.22f)),
                            radius = 900f
                        )
                    )
            )
        }
        if (hud.hurtFlashTimer > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                CrimsonRage.copy(alpha = (hud.hurtFlashTimer * 1.4f).coerceIn(0f, 0.45f))
                            ),
                            radius = 800f
                        )
                    )
            )
        }

        // 2. Projected Overhead "Tarık" / Emre NPC / Co-op Ally Nameplates & HP Bars
        if (hudSize.width > 0 && hudSize.height > 0) {
            val plateWidthDp = 128.dp
            val halfPlateWidthPx = with(density) { (plateWidthDp * 0.5f).toPx() }
            val verticalOffsetPx = with(density) { 28.dp.toPx() }

            for (label in hud.tarikLabels) {
                val centerPxX = label.normX * hudSize.width
                val anchorPxY = label.normY * hudSize.height
                val offsetX = (centerPxX - halfPlateWidthPx).roundToInt()
                val offsetY = (anchorPxY - verticalOffsetPx).roundToInt()
                val badgeColor = when {
                    label.isNpc -> SurvivalOlive
                    label.confused -> CloakCyan
                    else -> CrimsonRage
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .width(plateWidthDp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = if (label.confused) "${label.name} ?" else label.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (label.isNpc) SurvivalOlive else if (label.confused) CloakCyan else BoneWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                    if (!label.isNpc) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(50.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.Black.copy(alpha = 0.75f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(label.hpFraction)
                                    .background(if (label.confused) CloakCyan else CrimsonRage)
                            )
                        }
                    }
                }
            }
        }

        // 3. Multi-touch Left (Movement Joystick) + Right (Free-Look Aiming) Gesture Zones
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        val maxRadiusPx = with(density) { 54.dp.toPx() }
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            joyCenter = down.position
                            joyKnob = Offset.Zero
                            val pointerId = down.id
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                if (change == null || !change.pressed) {
                                    joyCenter = null
                                    joyKnob = Offset.Zero
                                    simulation.moveInputX = 0f
                                    simulation.moveInputY = 0f
                                    break
                                }
                                val delta = change.position - (joyCenter ?: down.position)
                                val dist = hypot(delta.x, delta.y)
                                val clamped = if (dist > maxRadiusPx) {
                                    delta * (maxRadiusPx / dist)
                                } else delta
                                joyKnob = clamped
                                simulation.moveInputX = (clamped.x / maxRadiusPx).coerceIn(-1f, 1f)
                                simulation.moveInputY = (-clamped.y / maxRadiusPx).coerceIn(-1f, 1f)
                                change.consume()
                            }
                        }
                    }
            )

            Box(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var prev = down.position
                            val pointerId = down.id
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                if (change == null || !change.pressed) break
                                val delta = change.position - prev
                                prev = change.position
                                simulation.applyLookDelta(delta.x, delta.y)
                                change.consume()
                            }
                        }
                    }
            )
        }

        // Visual Joystick Ring + Center Crosshair
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = joyCenter ?: Offset(104.dp.toPx(), size.height - 96.dp.toPx())
                val knobPos = center + joyKnob
                drawCircle(
                    color = BoneWhite.copy(alpha = if (joyCenter != null) 0.25f else 0.14f),
                    radius = 52.dp.toPx(),
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = if (hypot(simulation.moveInputX, simulation.moveInputY) > 0.85f) {
                        AmberBrass.copy(alpha = 0.78f)
                    } else {
                        BoneWhite.copy(alpha = if (joyCenter != null) 0.75f else 0.42f)
                    },
                    radius = 22.dp.toPx(),
                    center = knobPos
                )

                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val sp = hud.crosshairSpreadPx
                val tick = 9.dp.toPx()
                val crossColor = when {
                    hud.isBuildMode -> CloakCyan
                    hud.isInvisible -> CloakCyan
                    else -> BoneWhite
                }
                drawLine(crossColor, Offset(cx - sp - tick, cy), Offset(cx - sp, cy), strokeWidth = 2.dp.toPx())
                drawLine(crossColor, Offset(cx + sp, cy), Offset(cx + sp + tick, cy), strokeWidth = 2.dp.toPx())
                drawLine(crossColor, Offset(cx, cy - sp - tick), Offset(cx, cy - sp), strokeWidth = 2.dp.toPx())
                drawLine(crossColor, Offset(cx, cy + sp), Offset(cx, cy + sp + tick), strokeWidth = 2.dp.toPx())
                drawCircle(AmberBrass, radius = 2.dp.toPx(), center = Offset(cx, cy))

                if (hud.hitmarkerTimer > 0f) {
                    val hmColor = if (hud.hitmarkerHeadshot) CrimsonRage else BoneWhite
                    val hmS = 6.dp.toPx()
                    val hmE = 15.dp.toPx()
                    val strokeW = if (hud.hitmarkerHeadshot) 3.dp.toPx() else 2.2.dp.toPx()
                    drawLine(hmColor, Offset(cx - hmE, cy - hmE), Offset(cx - hmS, cy - hmS), strokeWidth = strokeW)
                    drawLine(hmColor, Offset(cx + hmS, cy - hmS), Offset(cx + hmE, cy - hmE), strokeWidth = strokeW)
                    drawLine(hmColor, Offset(cx - hmE, cy + hmE), Offset(cx - hmS, cy + hmS), strokeWidth = strokeW)
                    drawLine(hmColor, Offset(cx + hmS, cy + hmS), Offset(cx + hmE, cy + hmE), strokeWidth = strokeW)
                }

                if (hud.isReloading) {
                    val r = 24.dp.toPx()
                    drawArc(
                        color = AmberBrass,
                        startAngle = -90f,
                        sweepAngle = 360f * hud.reloadProgress.coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2, r * 2),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        // 4. Safe-Area Foreground HUD Widgets
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // TOP-LEFT: Radar Minimap + Mehmet Avatar + HP + Infinite Stamina + Medkit
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                RadarMinimap(hud = hud)

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RuinSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, if (hud.isInvisible) CloakCyan else RuinBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mehmet_face),
                                contentDescription = "Mehmet HUD avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, if (hud.isInvisible) CloakCyan else AmberBrass, CircleShape)
                            )
                            Column(modifier = Modifier.width(126.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("MEHMET", style = MaterialTheme.typography.labelSmall, color = BoneWhite)
                                    Text(
                                        text = "${hud.health.roundToInt()}/${hud.maxHealth.roundToInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hud.health < 35f) CrimsonRage else SurvivalOlive
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                LinearProgressIndicator(
                                    progress = { (hud.health / hud.maxHealth).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = if (hud.health < 35f) CrimsonRage else SurvivalOlive,
                                    trackColor = Color.Black.copy(alpha = 0.6f)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "∞ STAMINA • STREAK x${hud.killStreak}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CloakCyan,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }

                    // Quick Medkit + FPS Counter + Co-op Squad Badges
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("hud_medkit_button")
                                .clickable(enabled = hud.medkits > 0 && hud.health < hud.maxHealth) {
                                    simulation.postAction { simulation.useMedkit() }
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = if (hud.medkits > 0) RuinSurface.copy(alpha = 0.85f) else RuinSurface.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, if (hud.medkits > 0) SurvivalOlive else RuinBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.LocalHospital, contentDescription = "Use Medkit", tint = SurvivalOlive, modifier = Modifier.size(15.dp))
                                Text("MED x${hud.medkits}", style = MaterialTheme.typography.labelSmall, color = BoneWhite)
                            }
                        }

                        if (progress.showFpsCounter) {
                            Surface(
                                modifier = Modifier.height(40.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.68f),
                                border = BorderStroke(1.dp, RuinBorder)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                                    Text("${hud.currentFps} FPS", style = MaterialTheme.typography.labelSmall, color = AmberBrass)
                                }
                            }
                        }

                        if (mpState.mode != MultiplayerMode.OFFLINE) {
                            Surface(
                                modifier = Modifier.height(40.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = CloakCyan.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, CloakCyan)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Groups, contentDescription = null, tint = CloakCyan, modifier = Modifier.size(14.dp))
                                    Text("${mpState.connectedPlayers}/4", style = MaterialTheme.typography.labelSmall, color = CloakCyan)
                                }
                            }
                        }
                    }
                }
            }

            // TOP-CENTER: Wave / Tarik Counter + Cloak / Banner
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RuinSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, RuinBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEndless) "ENDLESS WAVE ${hud.currentWave}" else "CHAPTER $chapterNumber",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberBrass
                        )
                        Text(
                            text = "TARIK LEFT: ${hud.remainingTarik}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrimsonRage
                        )
                        if (hud.coopPlayerCount > 1) {
                            val sc = StoryCatalog.scaleFactorForPlayers(hud.coopPlayerCount)
                            Text(
                                text = "${hud.coopPlayerCount}P ${"%.2f".format(sc)}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = CloakCyan
                            )
                        }
                    }
                }

                if (hud.isInvisible) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CloakCyan.copy(alpha = 0.25f),
                        border = BorderStroke(1.5.dp, CloakCyan)
                    ) {
                        Text(
                            text = "INVISIBLE: ${"%.1f".format(hud.cloakRemainingSec)}s — UNDETECTABLE",
                            style = MaterialTheme.typography.labelLarge,
                            color = CloakCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                } else if (hud.bannerMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, AmberBrass.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = hud.bannerMessage,
                            style = MaterialTheme.typography.labelLarge,
                            color = BoneWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // TOP-RIGHT: Cash / Scrap / Tech + Quests + Base + Pause + Killfeed
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RuinSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, RuinBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("$${hud.cashAvailable}", style = MaterialTheme.typography.labelSmall, color = SurvivalOlive)
                            Text("SCRAP ${hud.scrapAvailable}", style = MaterialTheme.typography.labelSmall, color = AmberBrass)
                            Text("TECH +${hud.techEarned}", style = MaterialTheme.typography.labelSmall, color = CloakCyan)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hud_safehouse_button")
                            .clickable { onOpenSafehouse() },
                        shape = RoundedCornerShape(8.dp),
                        color = if (hud.isNearSafehouse) AmberBrass.copy(alpha = 0.92f) else RuinSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, if (hud.isNearSafehouse) AmberBrass else RuinBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Filled.Build,
                                contentDescription = "Open Safehouse & Gunsmith",
                                tint = if (hud.isNearSafehouse) ObsidianBg else AmberBrass,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "BASE",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hud.isNearSafehouse) ObsidianBg else BoneWhite
                            )
                        }
                    }

                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hud_pause_button")
                            .clip(RoundedCornerShape(8.dp))
                            .background(RuinSurface.copy(alpha = 0.85f))
                            .border(1.dp, RuinBorder, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Filled.Pause, contentDescription = "Pause Game", tint = BoneWhite)
                    }
                }

                hud.killfeed.forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = entry.text,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                entry.isHeadshot -> CrimsonRage
                                entry.isTurret -> CloakCyan
                                else -> BoneWhite
                            },
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // BOTTOM-CENTER: Subtitles (**sound** vs Speech) + Fortnite/Rust Build Bar + Weapon Dock
            Column(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (progress.subtitlesEnabled && hud.subtitles.isNotEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.testTag("hud_subtitles_box")
                    ) {
                        hud.subtitles.forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.78f),
                                border = BorderStroke(
                                    1.dp,
                                    if (entry.isSoundEffect) AmberBrass.copy(alpha = 0.45f) else RuinBorder
                                )
                            ) {
                                Text(
                                    text = entry.formatted(progress.subtitleLanguage),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = if (entry.isSoundEffect) FontStyle.Italic else FontStyle.Normal,
                                    color = if (entry.isSoundEffect) AmberBrass else BoneWhite,
                                    fontSize = (12.5f * progress.subtitleSizeScale).sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                if (hud.isBuildMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BuildPieceType.entries.forEach { piece ->
                            val selected = hud.selectedBuildPiece == piece
                            Surface(
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("build_piece_${piece.name}")
                                    .clickable { simulation.postAction { simulation.selectBuildPiece(piece) } },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) CloakCyan else RuinSurface.copy(alpha = 0.85f),
                                border = BorderStroke(1.5.dp, if (selected) BoneWhite else CloakCyan.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = piece.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ObsidianBg else BoneWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${piece.scrapCost} SCRAP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ObsidianBg else AmberBrass,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Build Mode Toggle Chip
                    Surface(
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("hud_build_toggle_button")
                            .clickable { simulation.postAction { simulation.toggleBuildMode() } },
                        shape = RoundedCornerShape(8.dp),
                        color = if (hud.isBuildMode) CloakCyan.copy(alpha = 0.28f) else RuinSurface.copy(alpha = 0.82f),
                        border = BorderStroke(1.5.dp, if (hud.isBuildMode) CloakCyan else RuinBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Filled.Construction,
                                contentDescription = "Toggle Fortnite/Rust Build Mode",
                                tint = if (hud.isBuildMode) CloakCyan else AmberBrass,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (hud.isBuildMode) "EXIT" else "BUILD",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hud.isBuildMode) CloakCyan else BoneWhite,
                                fontSize = 9.sp
                            )
                        }
                    }

                    hud.unlockedWeapons.forEach { wType ->
                        val selected = !hud.isBuildMode && wType == hud.activeWeapon
                        val ammoPair = hud.ammoMap[wType] ?: (0 to 0)
                        Surface(
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("weapon_slot_${wType.name}")
                                .clickable { simulation.postAction { simulation.switchWeapon(wType) } },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) AmberBrass.copy(alpha = 0.24f) else RuinSurface.copy(alpha = 0.78f),
                            border = BorderStroke(1.5.dp, if (selected) AmberBrass else RuinBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = wType.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) AmberBrass else BoneWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${ammoPair.first}/${ammoPair.second}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ammoPair.first == 0) CrimsonRage else AshGray,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            // RIGHT ACTION CLUSTER (COD Mobile + Jump + Melee + Grenade + Quest Giver + Cloak + Build/Fire)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(width = 310.dp, height = 250.dp)
            ) {
                if (hud.nearQuestGiver != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .height(48.dp)
                            .testTag("hud_quest_giver_button")
                            .clickable { onOpenQuests() },
                        shape = RoundedCornerShape(10.dp),
                        color = SurvivalOlive,
                        border = BorderStroke(1.5.dp, BoneWhite)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Person, contentDescription = "Talk to Emre Quest Giver", tint = BoneWhite, modifier = Modifier.size(18.dp))
                            Text(
                                text = "TALK TO ${hud.nearQuestGiver.name}",
                                style = MaterialTheme.typography.labelLarge,
                                color = BoneWhite
                            )
                        }
                    }
                } else if (hud.isNearCrate != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .height(48.dp)
                            .testTag("hud_scavenge_button")
                            .clickable { simulation.postAction { simulation.scavengeNearestCrate() } },
                        shape = RoundedCornerShape(10.dp),
                        color = AmberBrass,
                        border = BorderStroke(1.5.dp, BoneWhite)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Inventory2, contentDescription = "Scavenge Supply Crate", tint = ObsidianBg, modifier = Modifier.size(18.dp))
                            Text("SCAVENGE ${hud.isNearCrate.kind.label}", style = MaterialTheme.typography.labelLarge, color = ObsidianBg)
                        }
                    }
                }

                // 10s Phantom Cloak Ability Button
                val cloakReady = !hud.isInvisible && hud.cloakCooldownSec <= 0f
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(60.dp)
                        .testTag("hud_cloak_button")
                        .clickable(enabled = cloakReady) {
                            simulation.postAction { simulation.activateInvisibilityCloak() }
                        },
                    shape = CircleShape,
                    color = when {
                        hud.isInvisible -> CloakCyan.copy(alpha = 0.35f)
                        cloakReady -> CloakCyan.copy(alpha = 0.22f)
                        else -> RuinSurface.copy(alpha = 0.72f)
                    },
                    border = BorderStroke(2.dp, if (cloakReady || hud.isInvisible) CloakCyan else RuinBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.VisibilityOff,
                            contentDescription = "Activate 10s Invisibility Cloak",
                            tint = if (cloakReady || hud.isInvisible) CloakCyan else AshGray,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                hud.isInvisible -> "${"%.0f".format(hud.cloakRemainingSec)}s"
                                cloakReady -> "CLOAK"
                                else -> "${"%.0f".format(hud.cloakCooldownSec)}s"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (cloakReady || hud.isInvisible) CloakCyan else AshGray,
                            fontSize = 10.sp
                        )
                    }
                }

                // Grenade ("Nade") Button
                val hasNades = hud.grenades > 0
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-4).dp, y = (-116).dp)
                        .size(50.dp)
                        .testTag("hud_nade_button")
                        .clickable(enabled = hasNades) {
                            simulation.postAction { simulation.throwGrenade() }
                        },
                    shape = CircleShape,
                    color = if (hasNades) AmberBrass.copy(alpha = 0.28f) else RuinSurface.copy(alpha = 0.5f),
                    border = BorderStroke(1.5.dp, if (hasNades) AmberBrass else RuinBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.LocalFireDepartment,
                            contentDescription = "Throw Frag Grenade",
                            tint = if (hasNades) AmberBrass else AshGray,
                            modifier = Modifier.size(17.dp)
                        )
                        Text("NADE ${hud.grenades}", style = MaterialTheme.typography.labelSmall, color = BoneWhite, fontSize = 8.sp)
                    }
                }

                // Melee Attack Button
                val meleeReady = hud.meleeCooldownSec <= 0f
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-64).dp, y = (-116).dp)
                        .size(50.dp)
                        .testTag("hud_melee_button")
                        .clickable(enabled = meleeReady) {
                            simulation.postAction { simulation.triggerMelee() }
                        },
                    shape = CircleShape,
                    color = if (meleeReady) CrimsonRage.copy(alpha = 0.28f) else RuinSurface.copy(alpha = 0.5f),
                    border = BorderStroke(1.5.dp, if (meleeReady) CrimsonRage else RuinBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.SportsMartialArts,
                            contentDescription = "Melee Strike",
                            tint = if (meleeReady) BoneWhite else AshGray,
                            modifier = Modifier.size(17.dp)
                        )
                        Text("MELEE", style = MaterialTheme.typography.labelSmall, color = BoneWhite, fontSize = 8.sp)
                    }
                }

                // Jump Button (for Fortnite Ramps / Platforms!)
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-162).dp, y = (-60).dp)
                        .size(50.dp)
                        .testTag("hud_jump_button")
                        .clickable { simulation.postAction { simulation.triggerJump() } },
                    shape = CircleShape,
                    color = RuinSurface.copy(alpha = 0.8f),
                    border = BorderStroke(1.5.dp, RuinBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Jump", tint = BoneWhite, modifier = Modifier.size(18.dp))
                        Text("JUMP", style = MaterialTheme.typography.labelSmall, color = BoneWhite, fontSize = 8.sp)
                    }
                }

                // ADS (Scope) Button
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-100).dp, y = (-58).dp)
                        .size(54.dp)
                        .testTag("hud_ads_button")
                        .clickable { simulation.postAction { simulation.isAds = !simulation.isAds } },
                    shape = CircleShape,
                    color = if (hud.isAds) AmberBrass.copy(alpha = 0.35f) else RuinSurface.copy(alpha = 0.8f),
                    border = BorderStroke(1.5.dp, if (hud.isAds) AmberBrass else RuinBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Aim Down Sights", tint = if (hud.isAds) AmberBrass else BoneWhite, modifier = Modifier.size(18.dp))
                        Text("ADS", style = MaterialTheme.typography.labelSmall, color = BoneWhite, fontSize = 9.sp)
                    }
                }

                // Reload Button
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-160).dp, y = 0.dp)
                        .size(50.dp)
                        .testTag("hud_reload_button")
                        .clickable { simulation.postAction { simulation.startReload() } },
                    shape = CircleShape,
                    color = RuinSurface.copy(alpha = 0.8f),
                    border = BorderStroke(1.5.dp, RuinBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reload Weapon", tint = AmberBrass, modifier = Modifier.size(18.dp))
                        Text("RLD", style = MaterialTheme.typography.labelSmall, color = BoneWhite, fontSize = 9.sp)
                    }
                }

                // Crouch Button
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-102).dp, y = 0.dp)
                        .size(48.dp)
                        .testTag("hud_crouch_button")
                        .clickable { simulation.postAction { simulation.isCrouching = !simulation.isCrouching } },
                    shape = CircleShape,
                    color = if (hud.isCrouching) AmberBrass.copy(alpha = 0.32f) else RuinSurface.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, if (hud.isCrouching) AmberBrass else RuinBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (hud.isCrouching) "LOW" else "STND",
                            style = MaterialTheme.typography.labelSmall,
                            color = BoneWhite,
                            fontSize = 9.sp
                        )
                    }
                }

                // Large CODM FIRE / BUILD PLACE Button
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(92.dp)
                        .testTag("hud_fire_button")
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (hud.isBuildMode) {
                                    listOf(CloakCyan.copy(alpha = 0.85f), CloakCyan.copy(alpha = 0.45f))
                                } else {
                                    listOf(CrimsonRage.copy(alpha = 0.85f), CrimsonRage.copy(alpha = 0.45f))
                                }
                            )
                        )
                        .border(2.5.dp, if (hud.isBuildMode) BoneWhite else AmberBrass, CircleShape)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                simulation.postAction { simulation.triggerFirePress() }
                                var prev = down.position
                                val pointerId = down.id
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                    if (change == null || !change.pressed) {
                                        simulation.postAction { simulation.triggerFireRelease() }
                                        break
                                    }
                                    val delta = change.position - prev
                                    prev = change.position
                                    simulation.applyLookDelta(delta.x, delta.y)
                                    change.consume()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (hud.isBuildMode) "PLACE" else "FIRE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BoneWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (hud.isBuildMode) hud.selectedBuildPiece.label else "${hud.magAmmo}/${hud.maxMagAmmo}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberBrass,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarMinimap(hud: HudSnapshot) {
    Surface(
        modifier = Modifier.size(84.dp),
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.72f),
        border = BorderStroke(1.5.dp, if (hud.isInvisible) CloakCyan else RuinBorder)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val scale = size.width / 64f
            val cosY = cos(-hud.playerYawRad)
            val sinY = sin(-hud.playerYawRad)

            drawCircle(RuinBorder.copy(alpha = 0.45f), radius = size.width * 0.42f, center = Offset(cx, cy), style = Stroke(1f))
            drawCircle(RuinBorder.copy(alpha = 0.35f), radius = size.width * 0.22f, center = Offset(cx, cy), style = Stroke(1f))

            val baseDx = 0f - hud.playerX
            val baseDz = 22f - hud.playerZ
            val bx = cx + (baseDx * cosY - baseDz * sinY) * scale
            val bz = cy + (baseDx * sinY + baseDz * cosY) * scale
            drawCircle(
                SurvivalOlive,
                radius = 4.dp.toPx(),
                center = Offset(bx.coerceIn(4f, size.width - 4f), bz.coerceIn(4f, size.height - 4f))
            )

            for (b in hud.minimapBlips) {
                val rx = (b.dx * cosY - b.dz * sinY) * scale
                val rz = (b.dx * sinY + b.dz * cosY) * scale
                val px = cx + rx
                val py = cy + rz
                if (px in 3f..(size.width - 3f) && py in 3f..(size.height - 3f)) {
                    val color = when {
                        b.isNpc -> SurvivalOlive
                        b.isAlly -> CloakCyan
                        b.isCrate -> AmberBrass
                        b.isAlert -> CrimsonRage
                        else -> CloakCyan.copy(alpha = 0.65f)
                    }
                    drawCircle(color, radius = if (b.isCrate) 2.5.dp.toPx() else 3.2.dp.toPx(), center = Offset(px, py))
                }
            }

            drawCircle(BoneWhite, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
        }
    }
}
