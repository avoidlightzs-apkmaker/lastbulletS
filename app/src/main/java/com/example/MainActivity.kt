package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.engine.BuildPieceType
import com.example.game.engine.GlRenderer
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponType
import com.example.ui.CutsceneOverlay
import com.example.ui.GameHudScreen
import com.example.ui.GameScreenState
import com.example.ui.GameViewModel
import com.example.ui.MainMenuScreen
import com.example.ui.MissionOutcomeOverlay
import com.example.ui.MultiplayerOverlay
import com.example.ui.PauseOverlay
import com.example.ui.QuestGiverOverlay
import com.example.ui.SafehouseOverlay
import com.example.ui.SettingsOverlay
import com.example.ui.theme.LastShellTheme
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private val gameViewModel: GameViewModel by viewModels()
    private val heldMoveKeys = mutableSetOf<Int>()
    private var lastMouseX = Float.NaN
    private var lastMouseY = Float.NaN
    private var triggerFireDown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveLandscape()

        setContent {
            LastShellTheme {
                LastShellApp(viewModel = gameViewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureImmersiveLandscape()
        }
    }

    private fun configureImmersiveLandscape() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val screen = gameViewModel.screenState.value
        val prog = gameViewModel.progress.value
        val sim = gameViewModel.simulation

        if (screen !is GameScreenState.Playing || sim.isPaused) {
            return super.dispatchKeyEvent(event)
        }

        val isGamepad = (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (isGamepad && !prog.controllerEnabled) return super.dispatchKeyEvent(event)
        if (!isGamepad && !prog.keyboardMouseEnabled) return super.dispatchKeyEvent(event)

        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_D,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    heldMoveKeys += event.keyCode
                    syncKeyboardMovement()
                    return true
                }
                KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_BUTTON_A -> {
                    sim.postAction { sim.triggerJump() }
                    return true
                }
                KeyEvent.KEYCODE_R, KeyEvent.KEYCODE_BUTTON_X -> {
                    sim.postAction { sim.startReload() }
                    return true
                }
                KeyEvent.KEYCODE_F, KeyEvent.KEYCODE_BUTTON_Y -> {
                    sim.postAction { sim.activateInvisibilityCloak() }
                    return true
                }
                KeyEvent.KEYCODE_B, KeyEvent.KEYCODE_BUTTON_SELECT -> {
                    sim.postAction { sim.toggleBuildMode() }
                    return true
                }
                KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_BUTTON_B -> {
                    sim.postAction { sim.isCrouching = !sim.isCrouching }
                    return true
                }
                KeyEvent.KEYCODE_H, KeyEvent.KEYCODE_Q -> {
                    sim.postAction { sim.useMedkit() }
                    return true
                }
                KeyEvent.KEYCODE_V, KeyEvent.KEYCODE_BUTTON_THUMBR -> {
                    sim.postAction { sim.triggerMelee() }
                    return true
                }
                KeyEvent.KEYCODE_G, KeyEvent.KEYCODE_BUTTON_THUMBL -> {
                    sim.postAction { sim.throwGrenade() }
                    return true
                }
                KeyEvent.KEYCODE_E -> {
                    val snap = gameViewModel.hudSnapshot.value
                    if (snap.nearQuestGiver != null) {
                        gameViewModel.openQuestGiver()
                    } else {
                        sim.postAction { sim.scavengeNearestCrate() }
                    }
                    return true
                }
                KeyEvent.KEYCODE_1 -> {
                    selectSlot(0)
                    return true
                }
                KeyEvent.KEYCODE_2 -> {
                    selectSlot(1)
                    return true
                }
                KeyEvent.KEYCODE_3 -> {
                    selectSlot(2)
                    return true
                }
                KeyEvent.KEYCODE_4 -> {
                    selectSlot(3)
                    return true
                }
                KeyEvent.KEYCODE_BUTTON_R1 -> {
                    cycleSlot(1)
                    return true
                }
                KeyEvent.KEYCODE_BUTTON_L1 -> {
                    cycleSlot(-1)
                    return true
                }
                KeyEvent.KEYCODE_BUTTON_R2 -> {
                    sim.postAction { sim.triggerFirePress() }
                    return true
                }
                KeyEvent.KEYCODE_BUTTON_L2 -> {
                    sim.postAction { sim.isAds = true }
                    return true
                }
            }
        } else if (event.action == KeyEvent.ACTION_UP) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_D,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    heldMoveKeys -= event.keyCode
                    syncKeyboardMovement()
                    return true
                }
                KeyEvent.KEYCODE_BUTTON_R2 -> {
                    sim.postAction { sim.triggerFireRelease() }
                    return true
                }
                KeyEvent.KEYCODE_BUTTON_L2 -> {
                    sim.postAction { sim.isAds = false }
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        val screen = gameViewModel.screenState.value
        val prog = gameViewModel.progress.value
        val sim = gameViewModel.simulation

        if (screen !is GameScreenState.Playing || sim.isPaused) {
            return super.dispatchGenericMotionEvent(ev)
        }

        val isMouse = (ev.source and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE ||
            (ev.source and InputDevice.SOURCE_MOUSE_RELATIVE) == InputDevice.SOURCE_MOUSE_RELATIVE
        if (isMouse && prog.keyboardMouseEnabled) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_HOVER_MOVE, MotionEvent.ACTION_MOVE -> {
                    val relX = ev.getAxisValue(MotionEvent.AXIS_RELATIVE_X)
                    val relY = ev.getAxisValue(MotionEvent.AXIS_RELATIVE_Y)
                    if (relX != 0f || relY != 0f) {
                        sim.applyLookDelta(relX, relY)
                    } else if (!lastMouseX.isNaN()) {
                        sim.applyLookDelta(ev.x - lastMouseX, ev.y - lastMouseY)
                    }
                    lastMouseX = ev.x
                    lastMouseY = ev.y
                    return true
                }
                MotionEvent.ACTION_BUTTON_PRESS -> {
                    if ((ev.buttonState and MotionEvent.BUTTON_PRIMARY) != 0) {
                        sim.postAction { sim.triggerFirePress() }
                    }
                    if ((ev.buttonState and MotionEvent.BUTTON_SECONDARY) != 0) {
                        sim.postAction { sim.isAds = true }
                    }
                    return true
                }
                MotionEvent.ACTION_BUTTON_RELEASE -> {
                    if ((ev.buttonState and MotionEvent.BUTTON_PRIMARY) == 0) {
                        sim.postAction { sim.triggerFireRelease() }
                    }
                    if ((ev.buttonState and MotionEvent.BUTTON_SECONDARY) == 0) {
                        sim.postAction { sim.isAds = false }
                    }
                    return true
                }
            }
        }

        val isJoystick = (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (isJoystick && prog.controllerEnabled && ev.action == MotionEvent.ACTION_MOVE) {
            val dz = prog.controllerDeadzone
            fun dead(v: Float): Float = if (abs(v) < dz) 0f else v

            val lx = dead(ev.getAxisValue(MotionEvent.AXIS_X))
            val ly = -dead(ev.getAxisValue(MotionEvent.AXIS_Y))
            if (heldMoveKeys.isEmpty()) {
                sim.moveInputX = lx.coerceIn(-1f, 1f)
                sim.moveInputY = ly.coerceIn(-1f, 1f)
            }

            sim.rightStickX = dead(ev.getAxisValue(MotionEvent.AXIS_Z)).coerceIn(-1f, 1f)
            sim.rightStickY = dead(ev.getAxisValue(MotionEvent.AXIS_RZ)).coerceIn(-1f, 1f)

            val rt = ev.getAxisValue(MotionEvent.AXIS_RTRIGGER)
            val lt = ev.getAxisValue(MotionEvent.AXIS_LTRIGGER)
            if (rt > 0.35f && !triggerFireDown) {
                triggerFireDown = true
                sim.postAction { sim.triggerFirePress() }
            } else if (rt <= 0.35f && triggerFireDown) {
                triggerFireDown = false
                sim.postAction { sim.triggerFireRelease() }
            }
            sim.postAction { sim.isAds = lt > 0.35f }
            return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    private fun syncKeyboardMovement() {
        var x = 0f
        var y = 0f
        if (KeyEvent.KEYCODE_A in heldMoveKeys || KeyEvent.KEYCODE_DPAD_LEFT in heldMoveKeys) x -= 1f
        if (KeyEvent.KEYCODE_D in heldMoveKeys || KeyEvent.KEYCODE_DPAD_RIGHT in heldMoveKeys) x += 1f
        if (KeyEvent.KEYCODE_W in heldMoveKeys || KeyEvent.KEYCODE_DPAD_UP in heldMoveKeys) y += 1f
        if (KeyEvent.KEYCODE_S in heldMoveKeys || KeyEvent.KEYCODE_DPAD_DOWN in heldMoveKeys) y -= 1f
        gameViewModel.simulation.moveInputX = x
        gameViewModel.simulation.moveInputY = y
    }

    private fun selectSlot(index: Int) {
        val sim = gameViewModel.simulation
        val prog = gameViewModel.progress.value
        sim.postAction {
            if (sim.isBuildMode) {
                BuildPieceType.entries.getOrNull(index)?.let { sim.selectBuildPiece(it) }
            } else {
                val unlocked = WeaponType.entries.filter { WeaponCatalog.isUnlocked(it, prog) }
                unlocked.getOrNull(index)?.let { sim.switchWeapon(it) }
            }
        }
    }

    private fun cycleSlot(dir: Int) {
        val sim = gameViewModel.simulation
        val prog = gameViewModel.progress.value
        sim.postAction {
            if (sim.isBuildMode) {
                val list = BuildPieceType.entries
                val next = ((list.indexOf(sim.selectedBuildPiece) + dir) + list.size) % list.size
                sim.selectBuildPiece(list[next])
            } else {
                val unlocked = WeaponType.entries.filter { WeaponCatalog.isUnlocked(it, prog) }
                if (unlocked.isNotEmpty()) {
                    val idx = unlocked.indexOf(sim.activeWeapon).coerceAtLeast(0)
                    val next = ((idx + dir) + unlocked.size) % unlocked.size
                    sim.switchWeapon(unlocked[next])
                }
            }
        }
    }
}

@Composable
fun LastShellApp(
    viewModel: GameViewModel
) {
    val context = LocalContext.current
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val mpState by viewModel.multiplayerState.collectAsStateWithLifecycle()
    val hud by viewModel.hudSnapshot.collectAsStateWithLifecycle()
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val showSafehouse by viewModel.showSafehouseModal.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettingsModal.collectAsStateWithLifecycle()
    val showPause by viewModel.showPauseModal.collectAsStateWithLifecycle()
    val showQuests by viewModel.showQuestModal.collectAsStateWithLifecycle()
    val showMultiplayer by viewModel.showMultiplayerModal.collectAsStateWithLifecycle()

    val glSurfaceView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            setRenderer(
                GlRenderer(
                    context = context,
                    simulation = viewModel.simulation,
                    onHudFrame = { snap -> viewModel.onHudFrame(snap) }
                )
            )
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    LaunchedEffect(progress.resolutionScale) {
        glSurfaceView.post {
            val w = glSurfaceView.width
            val h = glSurfaceView.height
            if (w > 0 && h > 0) {
                if (progress.resolutionScale >= 0.98f) {
                    glSurfaceView.holder.setSizeFromLayout()
                } else {
                    val s = progress.resolutionScale.coerceIn(0.45f, 1.0f)
                    glSurfaceView.holder.setFixedSize((w * s).toInt().coerceAtLeast(320), (h * s).toInt().coerceAtLeast(180))
                }
            }
        }
    }

    DisposableEffect(glSurfaceView) {
        glSurfaceView.onResume()
        onDispose {
            glSurfaceView.onPause()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { glSurfaceView },
            modifier = Modifier.fillMaxSize()
        )

        when (val s = screenState) {
            is GameScreenState.MainMenu -> {
                MainMenuScreen(
                    progress = progress,
                    onStartChapter = { ch -> viewModel.startChapter(ch) },
                    onStartEndless = { viewModel.startEndlessMode() },
                    onOpenSafehouse = { viewModel.openSafehouse() },
                    onOpenMultiplayer = { viewModel.openMultiplayer() },
                    onOpenSettings = { viewModel.openSettings() }
                )
            }

            is GameScreenState.Cutscene -> {
                CutsceneOverlay(
                    state = s,
                    subtitleLanguage = progress.subtitleLanguage,
                    onAdvance = { viewModel.advanceCutscene() },
                    onSkip = { viewModel.skipCutscene() }
                )
            }

            is GameScreenState.Playing -> {
                GameHudScreen(
                    hud = hud,
                    progress = progress,
                    mpState = mpState,
                    chapterNumber = s.chapterNumber,
                    isEndless = s.isEndless,
                    simulation = viewModel.simulation,
                    onOpenSafehouse = { viewModel.openSafehouse() },
                    onOpenQuests = { viewModel.openQuestGiver() },
                    onPause = { viewModel.togglePause(true) }
                )
            }

            is GameScreenState.MissionOutcome -> {
                MissionOutcomeOverlay(
                    state = s,
                    onRetry = {
                        if (s.isEndless) viewModel.startEndlessMode()
                        else viewModel.startChapter(s.chapterNumber)
                    },
                    onNextChapter = { nextCh -> viewModel.startChapter(nextCh) },
                    onReturnMenu = { viewModel.returnToMainMenu() }
                )
            }
        }

        if (showPause && screenState is GameScreenState.Playing) {
            PauseOverlay(
                onResume = { viewModel.togglePause(false) },
                onOpenSafehouse = {
                    viewModel.togglePause(false)
                    viewModel.openSafehouse()
                },
                onOpenSettings = { viewModel.openSettings() },
                onExitToMenu = { viewModel.returnToMainMenu() }
            )
        }

        if (showSafehouse) {
            SafehouseOverlay(
                progress = progress,
                onUnlockWeapon = { viewModel.unlockWeapon(it) },
                onUpgradeMag7 = { viewModel.upgradeMag7(it) },
                onUpgradeSecondary = { viewModel.upgradeSecondaryWeapon(it) },
                onUpgradeStructure = { viewModel.upgradeBaseStructure(it) },
                onCraftAmmo = { viewModel.craftAmmo(it) },
                onCraftMedkit = { viewModel.craftMedkit() },
                onCraftGrenades = { viewModel.craftGrenades() },
                onSelectClothingSkin = { viewModel.selectClothingSkin(it) },
                onSelectGunSkin = { viewModel.selectGunSkin(it) },
                onSelectVoicePersona = { viewModel.selectVoicePersona(it) },
                onClose = { viewModel.closeSafehouse() }
            )
        }

        if (showQuests) {
            QuestGiverOverlay(
                progress = progress,
                onClaimQuest = { viewModel.claimQuest(it) },
                onBuyItem = { viewModel.buyBlackMarketItem(it) },
                onClose = { viewModel.closeQuestGiver() }
            )
        }

        if (showMultiplayer) {
            MultiplayerOverlay(
                progress = progress,
                mpState = mpState,
                localPlayerId = viewModel.multiplayerManager.localPlayerId,
                faceBase64ById = viewModel.multiplayerManager.faceBase64ById,
                onUpdateCustomFace = { b64 -> viewModel.updateCustomFace(b64) },
                onSelectVoicePersona = { vp -> viewModel.selectVoicePersona(vp) },
                onHostServer = { port, name -> viewModel.hostCoopServer(port, name) },
                onJoinServer = { ip, port, name -> viewModel.joinCoopServer(ip, port, name) },
                onDisconnect = { viewModel.disconnectCoop() },
                onDeployChapter = { ch ->
                    viewModel.closeMultiplayer()
                    viewModel.startChapter(ch)
                },
                onDeployEndless = {
                    viewModel.closeMultiplayer()
                    viewModel.startEndlessMode()
                },
                onClose = { viewModel.closeMultiplayer() }
            )
        }

        if (showSettings) {
            SettingsOverlay(
                progress = progress,
                onUpdateAllSettings = { transform -> viewModel.updateAllSettings(transform) },
                onResetCampaign = { viewModel.resetCampaign() },
                onClose = { viewModel.closeSettings() }
            )
        }
    }
}
