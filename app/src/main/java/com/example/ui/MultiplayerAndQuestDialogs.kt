package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.GameProgressEntity
import com.example.game.model.AvatarBitmapUtil
import com.example.game.model.QuestCatalog
import com.example.game.model.QuestId
import com.example.game.net.MultiplayerMode
import com.example.game.net.MultiplayerUiState
import com.example.game.story.StoryCatalog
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MultiplayerOverlay(
    progress: GameProgressEntity,
    mpState: MultiplayerUiState,
    localPlayerId: String,
    faceBase64ById: Map<String, String>,
    onUpdateCustomFace: (String) -> Unit,
    onSelectVoicePersona: (Int) -> Unit,
    onHostServer: (Int, String) -> Unit,
    onJoinServer: (String, Int, String) -> Unit,
    onDisconnect: () -> Unit,
    onDeployChapter: (Int) -> Unit,
    onDeployEndless: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var playerName by remember(progress.playerName) { mutableStateOf(progress.playerName) }
    var ipInput by remember(progress.lastServerIp) { mutableStateOf(progress.lastServerIp) }
    var portInput by remember(progress.lastServerPort) { mutableStateOf(progress.lastServerPort.toString()) }
    var selectedCoopChapter by remember(progress.currentChapter) { mutableIntStateOf(progress.currentChapter) }
    var cameraNotice by remember { mutableStateOf<String?>(null) }

    val customFaceBitmap = remember(progress.customFaceBase64) {
        AvatarBitmapUtil.decodeBase64ToBitmap(progress.customFaceBase64)?.asImageBitmap()
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            cameraNotice = null
            scope.launch {
                val b64 = withContext(Dispatchers.Default) {
                    AvatarBitmapUtil.encodeCenterCropJpegBase64(bitmap)
                }
                onUpdateCustomFace(b64)
            }
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraNotice = null
            cameraLauncher.launch(null)
        } else {
            cameraNotice = "Camera permission denied — use CHOOSE PHOTO instead."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            cameraNotice = null
            scope.launch {
                val b64 = withContext(Dispatchers.IO) {
                    AvatarBitmapUtil.decodeUriToBase64(context, uri)
                }
                if (b64 != null) {
                    onUpdateCustomFace(b64)
                } else {
                    cameraNotice = "Could not load selected image."
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.94f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lan, contentDescription = null, tint = CloakCyan)
                    Column {
                        Text("4-PLAYER CO-OP SERVERS & IP", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                        Text(mpState.statusMessage, style = MaterialTheme.typography.labelSmall, color = CloakCyan)
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp).testTag("close_mp_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Multiplayer", tint = BoneWhite)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left: Host 4-Player Server
                Surface(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(12.dp),
                    color = RuinSurface,
                    border = BorderStroke(1.dp, RuinBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("HOST 4-PLAYER SERVER", style = MaterialTheme.typography.headlineMedium, color = AmberBrass)
                        OutlinedTextField(
                            value = playerName,
                            onValueChange = { playerName = it.take(14) },
                            label = { Text("Survivor Callsign") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RuinSurfaceElevated,
                            border = BorderStroke(1.dp, CloakCyan.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("YOUR SERVER IP ADDRESS", style = MaterialTheme.typography.labelSmall, color = AshGray)
                                Text("${mpState.localIp}:${portInput.toIntOrNull() ?: 7777}", style = MaterialTheme.typography.titleLarge, color = CloakCyan)
                                Text("Share this IP & Port with up to 3 teammates (4 Players Max).", style = MaterialTheme.typography.bodyMedium, color = AshGray)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onHostServer(portInput.toIntOrNull() ?: 7777, playerName.ifBlank { "Mehmet" }) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("host_server_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = AmberBrass, contentColor = ObsidianBg)
                            ) {
                                Text("START 4P HOST", style = MaterialTheme.typography.labelLarge)
                            }
                            if (mpState.mode != MultiplayerMode.OFFLINE) {
                                OutlinedButton(
                                    onClick = onDisconnect,
                                    modifier = Modifier.height(48.dp),
                                    border = BorderStroke(1.dp, CrimsonRage)
                                ) {
                                    Text("STOP", color = CrimsonRage)
                                }
                            }
                        }

                        // Custom 3D Face Avatar (Camera or Picture Picker)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RuinSurfaceElevated,
                            border = BorderStroke(1.dp, AmberBrass.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("YOUR 3D MULTIPLAYER FACE", style = MaterialTheme.typography.labelLarge, color = AmberBrass)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(2.dp, CloakCyan, RoundedCornerShape(10.dp))
                                    ) {
                                        if (customFaceBitmap != null) {
                                            Image(
                                                bitmap = customFaceBitmap,
                                                contentDescription = "Your custom multiplayer face",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Image(
                                                painter = painterResource(id = R.drawable.mehmet_face),
                                                contentDescription = "Default Mehmet face",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(
                                                onClick = {
                                                    val granted = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.CAMERA
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (granted) {
                                                        cameraLauncher.launch(null)
                                                    } else {
                                                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("camera_face_button"),
                                                colors = ButtonDefaults.buttonColors(containerColor = CloakCyan, contentColor = ObsidianBg)
                                            ) {
                                                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("CAMERA", style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    photoPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("gallery_face_button"),
                                                border = BorderStroke(1.dp, AmberBrass)
                                            ) {
                                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = AmberBrass, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("PHOTO", style = MaterialTheme.typography.labelSmall, color = AmberBrass)
                                            }
                                        }
                                        if (progress.customFaceBase64.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { onUpdateCustomFace("") },
                                                modifier = Modifier.fillMaxWidth().height(40.dp).testTag("reset_face_button"),
                                                border = BorderStroke(1.dp, RuinBorder)
                                            ) {
                                                Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = AshGray, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("USE DEFAULT FACE", style = MaterialTheme.typography.labelSmall, color = AshGray)
                                            }
                                        }
                                    }
                                }
                                if (cameraNotice != null) {
                                    Text(cameraNotice!!, style = MaterialTheme.typography.labelSmall, color = CrimsonRage)
                                }
                            }
                        }

                        // Unique Player Speech Persona
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RuinSurfaceElevated,
                            border = BorderStroke(1.dp, SurvivalOlive.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("YOUR SPEECH PERSONA (ONLINE CALLOUTS)", style = MaterialTheme.typography.labelLarge, color = SurvivalOlive)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    VoicePersona.entries.forEach { vp ->
                                        val selected = progress.voicePersona == vp.id
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("mp_persona_${vp.id}")
                                                .clickable { onSelectVoicePersona(vp.id) },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (selected) SurvivalOlive else RuinSurface,
                                            border = BorderStroke(1.dp, if (selected) BoneWhite else RuinBorder)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                                Text(
                                                    text = vp.label.substringBefore(" "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BoneWhite,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Connected Squad List (X / 4) with live custom face thumbnails
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RuinSurfaceElevated
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Groups, contentDescription = null, tint = SurvivalOlive, modifier = Modifier.size(18.dp))
                                    Text("SQUAD LOBBY (${mpState.connectedPlayers} / 4)", style = MaterialTheme.typography.labelLarge, color = SurvivalOlive)
                                }
                                mpState.peerNames.forEachIndexed { idx, name ->
                                    val pid = mpState.peerIds.getOrNull(idx)
                                    val faceBmp = remember(pid, progress.customFaceBase64, faceBase64ById[pid]) {
                                        val b64 = if (pid == localPlayerId) progress.customFaceBase64 else faceBase64ById[pid]
                                        if (!b64.isNullOrBlank()) AvatarBitmapUtil.decodeBase64ToBitmap(b64)?.asImageBitmap() else null
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .border(1.dp, CloakCyan, CircleShape)
                                        ) {
                                            if (faceBmp != null) {
                                                Image(
                                                    bitmap = faceBmp,
                                                    contentDescription = "$name face",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Image(
                                                    painter = painterResource(id = R.drawable.mehmet_face),
                                                    contentDescription = "$name default face",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Text(name, style = MaterialTheme.typography.bodyMedium, color = BoneWhite)
                                    }
                                }
                            }
                        }
                    }
                }

                // Right: Join Server by IP & Port
                Surface(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(12.dp),
                    color = RuinSurface,
                    border = BorderStroke(1.dp, RuinBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("JOIN SERVER BY IP", style = MaterialTheme.typography.headlineMedium, color = CloakCyan)
                        OutlinedTextField(
                            value = ipInput,
                            onValueChange = { ipInput = it.trim() },
                            label = { Text("Server IP Address (e.g. 192.168.1.42)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("server_ip_input")
                        )
                        OutlinedTextField(
                            value = portInput,
                            onValueChange = { portInput = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text("Server Port (Default 7777)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("server_port_input")
                        )
                        if (mpState.errorMessage != null) {
                            Text(mpState.errorMessage, style = MaterialTheme.typography.bodyMedium, color = CrimsonRage)
                        }
                        Button(
                            onClick = { onJoinServer(ipInput.ifBlank { "127.0.0.1" }, portInput.toIntOrNull() ?: 7777, playerName.ifBlank { "Mehmet" }) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("join_server_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CloakCyan, contentColor = ObsidianBg)
                        ) {
                            Text("CONNECT TO SERVER IP", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = onDeployChapter.let { cb -> { cb(selectedCoopChapter) } },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("deploy_coop_chapter_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberBrass, contentColor = ObsidianBg)
                        ) {
                            val playersNow = mpState.connectedPlayers.coerceIn(1, 4)
                            val scale = StoryCatalog.scaleFactorForPlayers(playersNow)
                            Text("PLAY CO-OP CH $selectedCoopChapter (${playersNow}P • ${"%.2f".format(scale)}x HORDE)", style = MaterialTheme.typography.labelLarge)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..5).forEach { ch ->
                                val active = selectedCoopChapter == ch
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("mp_chapter_$ch")
                                        .clickable { selectedCoopChapter = ch },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (active) AmberBrass.copy(alpha = 0.25f) else RuinSurfaceElevated,
                                    border = BorderStroke(1.dp, if (active) AmberBrass else RuinBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("CH$ch", style = MaterialTheme.typography.labelSmall, color = if (active) AmberBrass else BoneWhite)
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = onDeployEndless,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("deploy_coop_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SurvivalOlive, contentColor = BoneWhite)
                        ) {
                            Text("ENTER 4-PLAYER ENDLESS SIEGE", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuestGiverOverlay(
    progress: GameProgressEntity,
    onClaimQuest: (QuestId) -> Unit,
    onBuyItem: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val lang = progress.subtitleLanguage
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Quests, 1 = Cash Shop
    val quests = remember(progress) { QuestCatalog.buildQuests(progress) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.94f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.quest_giver_face),
                        contentDescription = "Emre Safe Zone Quest Giver",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.dp, SurvivalOlive, RoundedCornerShape(10.dp))
                    )
                    Column {
                        Text(
                            text = if (lang == "TR") "EMRE — GÜVENLİ BÖLGE GÖREVCİSİ" else "EMRE — SAFE ZONE QUEST TRADER",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SurvivalOlive
                        )
                        Text(
                            text = if (lang == "TR") "\"Tarık'ları avla, paranı ve cephaneni al Mehmet!\"" else "\"Drop those Tarık clones, get paid, and gear up, Mehmet!\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshGray
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(8.dp), color = RuinSurfaceElevated, border = BorderStroke(1.dp, SurvivalOlive)) {
                        Text(
                            text = "$${progress.cashMoney} CASH",
                            style = MaterialTheme.typography.labelLarge,
                            color = SurvivalOlive,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier.height(42.dp).clickable { selectedTab = 0 },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedTab == 0) AmberBrass else RuinSurfaceElevated
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(if (lang == "TR") "GÖREVLER" else "QUESTS", style = MaterialTheme.typography.labelLarge, color = if (selectedTab == 0) ObsidianBg else BoneWhite)
                        }
                    }
                    Surface(
                        modifier = Modifier.height(42.dp).clickable { selectedTab = 1 },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedTab == 1) SurvivalOlive else RuinSurfaceElevated
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(if (lang == "TR") "PAZAR ($)" else "SHOP ($)", style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp).testTag("close_quest_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Quests", tint = BoneWhite)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    quests.forEach { q ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RuinSurface,
                            border = BorderStroke(1.dp, if (q.isReadyToClaim) SurvivalOlive else RuinBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(q.title(lang), style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                    Text(q.description(lang), style = MaterialTheme.typography.bodyMedium, color = AshGray)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (q.currentProgress.toFloat() / q.targetCount.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth(0.85f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = if (q.isReadyToClaim) SurvivalOlive else AmberBrass,
                                        trackColor = ObsidianBg
                                    )
                                    Text(
                                        text = "${q.currentProgress}/${q.targetCount}  •  REWARD: $${q.cashReward} + ${q.scrapReward}S + ${q.techReward}T",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SurvivalOlive
                                    )
                                }
                                Button(
                                    onClick = { onClaimQuest(q.id) },
                                    enabled = q.isReadyToClaim,
                                    modifier = Modifier.height(48.dp).testTag("claim_${q.id.name}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SurvivalOlive, contentColor = BoneWhite)
                                ) {
                                    Text(if (q.isReadyToClaim) (if (lang == "TR") "ÖDÜLÜ AL" else "CLAIM") else "IN PROGRESS")
                                }
                            }
                        }
                    }
                } else {
                    QuestCatalog.shopItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RuinSurface,
                            border = BorderStroke(1.dp, RuinBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = SurvivalOlive)
                                    Column {
                                        Text(item.title(lang), style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                        Text(item.description(lang), style = MaterialTheme.typography.bodyMedium, color = AshGray)
                                    }
                                }
                                Button(
                                    onClick = { onBuyItem(item.id) },
                                    enabled = progress.cashMoney >= item.cashCost,
                                    modifier = Modifier.height(48.dp).testTag("buy_${item.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberBrass, contentColor = ObsidianBg)
                                ) {
                                    Text("$${item.cashCost}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
