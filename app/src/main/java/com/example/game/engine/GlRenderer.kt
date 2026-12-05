package com.example.game.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.R
import com.example.game.model.AvatarBitmapUtil
import com.example.game.model.SkinCatalog
import com.example.game.model.WeaponType
import com.example.game.story.CutsceneCameraPreset
import com.example.game.story.TarikVariant
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

class GlRenderer(
    private val context: Context,
    private val simulation: GameSimulation,
    private val onHudFrame: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private var program = 0
    private var aPos = 0
    private var aNormal = 0
    private var aUv = 0
    private var uMvp = 0
    private var uModel = 0
    private var uColor = 0
    private var uEmissive = 0
    private var uAlpha = 0
    private var uUseTex = 0
    private var uTex = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uCamPos = 0

    private lateinit var cubeMesh: Mesh
    private lateinit var groundMesh: Mesh

    private var texTarikFace = 0
    private var texMehmetFace = 0
    private var texQuestGiver = 0
    private var texLocalCustomFace = 0
    private var localCustomFaceHash = 0
    private val remoteFaceTextures = mutableMapOf<String, Int>()
    private val remoteFaceHashes = mutableMapOf<String, Int>()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val viewProjMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempVec4 = FloatArray(4)

    private var viewportWidth = 1280
    private var viewportHeight = 720
    private var lastFrameNano = 0L
    private var hudSyncAccum = 0f
    private var fpsFrameCount = 0
    private var fpsTimerAccum = 0f

    private var fogR = 0.06f
    private var fogG = 0.07f
    private var fogB = 0.10f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = createShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPos = GLES20.glGetAttribLocation(program, "aPosition")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aUv = GLES20.glGetAttribLocation(program, "aTexCoord")
        uMvp = GLES20.glGetUniformLocation(program, "uMvpMatrix")
        uModel = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        uUseTex = GLES20.glGetUniformLocation(program, "uUseTexture")
        uTex = GLES20.glGetUniformLocation(program, "uTexture")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uCamPos = GLES20.glGetUniformLocation(program, "uCamPos")

        cubeMesh = MeshBuilder.createUnitCube()
        groundMesh = MeshBuilder.createGroundQuad(110f)

        texTarikFace = loadTexture(R.drawable.tarik_face)
        texMehmetFace = loadTexture(R.drawable.mehmet_face)
        texQuestGiver = loadTexture(R.drawable.quest_giver_face)
        lastFrameNano = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = max(1, width)
        viewportHeight = max(1, height)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val frameStartNano = System.nanoTime()
        val dt = ((frameStartNano - lastFrameNano) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNano = frameStartNano

        fpsFrameCount++
        fpsTimerAccum += dt
        if (fpsTimerAccum >= 0.5f) {
            simulation.currentFps = (fpsFrameCount / fpsTimerAccum).toInt().coerceAtLeast(1)
            fpsFrameCount = 0
            fpsTimerAccum = 0f
        }

        simulation.update(dt)

        val glow = simulation.dawnGlow
        fogR = 0.05f + glow * 0.28f
        fogG = 0.06f + glow * 0.16f
        fogB = 0.09f + glow * 0.08f
        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        val baseFov = simulation.progress.fovDegrees.coerceIn(55f, 95f)
        val fov = if (simulation.isCutsceneMode) 48f else if (simulation.isAds) {
            if (simulation.activeWeapon == WeaponType.SNIPER) 28f else baseFov * 0.7f
        } else baseFov
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.12f, 150f)

        val camPos = setupCamera()
        Matrix.multiplyMM(viewProjMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uFogColor, fogR, fogG, fogB)
        val quality = simulation.progress.graphicsQuality
        val fogDens = when {
            simulation.isInvisible -> 0.028f
            quality == 0 -> 0.028f
            quality == 3 -> 0.017f
            else -> 0.022f
        }
        GLES20.glUniform1f(uFogDensity, fogDens)
        GLES20.glUniform3f(uCamPos, camPos[0], camPos[1], camPos[2])

        renderCityGround()
        renderObstaclesAndCity(quality)
        renderSafehouseAndNorthZone()
        renderBuiltStructures()
        renderQuestGivers()
        renderSupplyCrates()
        renderZombies()
        renderRemotePlayers()
        if (simulation.isCutsceneMode) {
            renderMehmetThirdPerson()
        }
        renderGrenades()
        renderTracersAndParticles()

        hudSyncAccum += dt
        if (hudSyncAccum >= 0.016f) {
            updateProjectedLabels()
        }

        if (!simulation.isCutsceneMode) {
            if (simulation.isBuildMode) {
                renderBuildPreviewGhost()
            } else {
                renderFirstPersonWeapon()
            }
        }

        if (hudSyncAccum >= 0.016f) {
            hudSyncAccum = 0f
            onHudFrame(simulation.snapshot())
        }

        // Enforce Screen FPS Lock setting if configured
        val fpsLock = simulation.progress.fpsLock
        if (fpsLock > 0) {
            val targetFrameNs = 1_000_000_000L / fpsLock
            val elapsedNs = System.nanoTime() - frameStartNano
            val sleepNs = targetFrameNs - elapsedNs
            if (sleepNs > 500_000L) {
                try {
                    Thread.sleep(sleepNs / 1_000_000L, (sleepNs % 1_000_000L).toInt())
                } catch (_: InterruptedException) {
                }
            }
        }
    }

    private fun setupCamera(): FloatArray {
        if (simulation.isCutsceneMode) {
            val t = simulation.cutsceneTime
            return when (simulation.cutscenePreset) {
                CutsceneCameraPreset.MEHMET_CLOSEUP -> {
                    val cx = sin(t * 0.45f) * 1.1f - 0.6f
                    val cy = 1.72f + sin(t * 0.8f) * 0.04f
                    val cz = 14.8f
                    Matrix.setLookAtM(viewMatrix, 0, cx, cy, cz, 0f, 1.58f, 17.5f, 0f, 1f, 0f)
                    floatArrayOf(cx, cy, cz)
                }
                CutsceneCameraPreset.CITY_PAN -> {
                    val cx = sin(t * 0.28f) * 10f
                    val cy = 7.5f
                    val cz = 4f + cos(t * 0.25f) * 6f
                    Matrix.setLookAtM(viewMatrix, 0, cx, cy, cz, 0f, 2f, -14f, 0f, 1f, 0f)
                    floatArrayOf(cx, cy, cz)
                }
                CutsceneCameraPreset.HORDE_APPROACH -> {
                    val cx = sin(t * 0.4f) * 2.2f
                    val cy = 1.9f
                    val cz = -2f + (t * 0.7f % 4f)
                    Matrix.setLookAtM(viewMatrix, 0, cx, cy, cz, 0f, 1.3f, -18f, 0f, 1f, 0f)
                    floatArrayOf(cx, cy, cz)
                }
                CutsceneCameraPreset.SAFEHOUSE_WALL -> {
                    val cx = -7f + sin(t * 0.35f) * 2.5f
                    val cy = 3.6f
                    val cz = 11f
                    Matrix.setLookAtM(viewMatrix, 0, cx, cy, cz, 0f, 1.8f, 22f, 0f, 1f, 0f)
                    floatArrayOf(cx, cy, cz)
                }
                CutsceneCameraPreset.DAWN_SKYLINE -> {
                    val cx = 2.5f
                    val cy = 2.2f
                    val cz = 20f
                    Matrix.setLookAtM(viewMatrix, 0, cx, cy, cz, 0f, 5.5f, -35f, 0f, 1f, 0f)
                    floatArrayOf(cx, cy, cz)
                }
            }
        }

        val bobY = if (hypot(simulation.moveInputX, simulation.moveInputY) > 0.08f && simulation.isGrounded) {
            sin(simulation.walkBobPhase) * 0.045f
        } else 0f
        val shakeX = if (simulation.screenShake > 0f && simulation.cameraShakeEnabled) {
            sin(simulation.walkBobPhase * 17f) * simulation.screenShake * 0.08f
        } else 0f
        val shakeY = if (simulation.screenShake > 0f && simulation.cameraShakeEnabled) {
            cos(simulation.walkBobPhase * 21f) * simulation.screenShake * 0.08f
        } else 0f

        val eyeX = simulation.playerX + shakeX
        val eyeY = simulation.playerY + bobY + shakeY
        val eyeZ = simulation.playerZ

        val totalYaw = simulation.playerYaw + simulation.recoilYawOffset
        val totalPitch = (simulation.playerPitch + simulation.recoilPitchOffset).coerceIn(-1.3f, 1.3f)

        val lookX = eyeX - sin(totalYaw) * cos(totalPitch)
        val lookY = eyeY + sin(totalPitch)
        val lookZ = eyeZ - cos(totalYaw) * cos(totalPitch)

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        return floatArrayOf(eyeX, eyeY, eyeZ)
    }

    private fun renderCityGround() {
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(groundMesh, 0.11f, 0.12f, 0.14f, 0f, 1f, 0)

        drawBox(0f, 0.01f, -6f, 13f, 0.02f, 82f, 0.08f, 0.09f, 0.10f)
        for (z in -38..32 step 6) {
            drawBox(0f, 0.025f, z.toFloat(), 0.25f, 0.02f, 2.4f, 0.65f, 0.52f, 0.14f, emissive = 0.08f)
        }
        drawBox(-7.4f, 0.08f, -6f, 1.8f, 0.16f, 82f, 0.22f, 0.22f, 0.24f)
        drawBox(7.4f, 0.08f, -6f, 1.8f, 0.16f, 82f, 0.22f, 0.22f, 0.24f)
    }

    private fun renderObstaclesAndCity(quality: Int) {
        for (o in simulation.obstacles) {
            val cx = (o.minX + o.maxX) * 0.5f
            val cz = (o.minZ + o.maxZ) * 0.5f
            val sx = o.maxX - o.minX
            val sz = o.maxZ - o.minZ
            drawBox(cx, o.height * 0.5f, cz, sx, o.height, sz, o.colorR, o.colorG, o.colorB)

            if (quality >= 1 && o.isBuilding && o.height > 10f && sx < 25f) {
                for (row in 1..4) {
                    val wy = row * 3.0f
                    val lit = ((cx.toInt() + row) % 3 == 0)
                    val em = if (lit) 0.45f else 0.04f
                    val r = if (lit) 0.85f else 0.08f
                    val g = if (lit) 0.62f else 0.10f
                    val b = if (lit) 0.28f else 0.14f
                    drawBox(cx, wy, o.maxZ + 0.05f, sx * 0.62f, 1.1f, 0.08f, r, g, b, emissive = em)
                    drawBox(cx, wy, o.minZ - 0.05f, sx * 0.62f, 1.1f, 0.08f, r, g, b, emissive = em)
                }
            }
        }

        val flicker = if (quality >= 1) 0.65f + 0.35f * sin(simulation.walkBobPhase * 3.1f + simulation.cutsceneTime * 9f) else 0.8f
        for ((bx, bz) in simulation.barrels) {
            drawBox(bx, 0.55f, bz, 0.65f, 1.1f, 0.65f, 0.32f, 0.16f, 0.10f)
            drawBox(bx, 1.25f, bz, 0.38f, 0.38f * flicker, 0.38f, 1.0f, 0.48f, 0.08f, emissive = 0.95f)
        }

        for ((lx, lz) in simulation.streetLamps) {
            drawBox(lx, 2.8f, lz, 0.18f, 5.6f, 0.18f, 0.25f, 0.27f, 0.30f)
            drawBox(lx, 5.55f, lz, 0.75f, 0.16f, 0.35f, 0.95f, 0.80f, 0.42f, emissive = 0.7f)
        }
    }

    private fun renderSafehouseAndNorthZone() {
        val p = simulation.progress
        val sx = simulation.safehouseX
        val sz = simulation.safehouseZ

        // South Safehouse Safe Zone
        drawBox(sx, 0.03f, sz, 13f, 0.06f, 11f, 0.18f, 0.26f, 0.20f)
        val wallH = 0.9f + p.barricadeLevel * 0.22f
        val barColor = 0.28f + p.barricadeLevel * 0.04f
        drawBox(sx - 4.0f, wallH * 0.5f, sz - 5.2f, 4.2f, wallH, 0.5f, barColor, barColor + 0.03f, barColor + 0.06f)
        drawBox(sx + 4.0f, wallH * 0.5f, sz - 5.2f, 4.2f, wallH, 0.5f, barColor, barColor + 0.03f, barColor + 0.06f)
        drawBox(sx - 6.2f, wallH * 0.5f, sz, 0.5f, wallH, 10.4f, barColor, barColor + 0.03f, barColor + 0.06f)
        drawBox(sx + 6.2f, wallH * 0.5f, sz, 0.5f, wallH, 10.4f, barColor, barColor + 0.03f, barColor + 0.06f)

        // Gunsmith Workbench & Generator
        drawBox(sx + 3.8f, 0.55f, sz + 2.8f, 2.2f, 1.1f, 1.0f, 0.42f, 0.28f, 0.14f)
        drawBox(sx + 3.8f, 1.25f, sz + 2.8f, 0.35f, 0.35f, 0.35f, 0.98f, 0.68f, 0.15f, emissive = 0.85f)
        drawBox(sx - 3.8f, 0.65f, sz + 3.2f, 1.6f, 1.3f, 1.2f, 0.22f, 0.46f, 0.18f)
        drawBox(sx, 3.8f, sz + 4.5f, 0.2f, 7.6f, 0.2f, 0.26f, 0.28f, 0.32f)
        drawBox(sx, 7.4f, sz + 4.2f, 1.4f, 0.35f, 0.4f, 0.98f, 0.94f, 0.72f, emissive = 0.65f + p.generatorLevel * 0.07f)

        if (p.turretLevel >= 1) {
            val tx = sx - 4.5f
            val tz = sz - 4.5f
            drawBox(tx, 0.65f, tz, 0.9f, 1.3f, 0.9f, 0.22f, 0.26f, 0.30f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, tx, 1.55f, tz)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(simulation.turretYaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.55f, 0.45f, 0.9f)
            drawCurrentMatrix(0.75f, 0.55f, 0.15f, 0.15f, 1f, 0)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, tx, 1.55f, tz)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(simulation.turretYaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, 0.65f)
            Matrix.scaleM(modelMatrix, 0, 0.14f, 0.14f, 0.85f)
            drawCurrentMatrix(0.18f, 0.20f, 0.24f, 0f, 1f, 0)
        }

        // North Safe Zone Outpost across the map
        val nx = simulation.northSafeX
        val nz = simulation.northSafeZ
        drawBox(nx, 0.03f, nz, 10f, 0.06f, 9f, 0.16f, 0.28f, 0.22f)
        drawBox(nx - 3.6f, 0.65f, nz + 3.8f, 2.8f, 1.3f, 0.5f, 0.32f, 0.36f, 0.38f)
        drawBox(nx + 3.6f, 0.65f, nz + 3.8f, 2.8f, 1.3f, 0.5f, 0.32f, 0.36f, 0.38f)
        drawBox(nx - 2.5f, 1.9f, nz - 1.5f, 0.35f, 0.35f, 0.35f, 0.25f, 0.92f, 0.55f, emissive = 0.8f)
    }

    private fun renderBuiltStructures() {
        for (b in simulation.builtStructures) {
            drawStructurePiece(b.type, b.x, b.y, b.z, b.yawDeg, alpha = 1f, isPreview = false)
        }
    }

    private fun renderBuildPreviewGhost() {
        val (gx, gz, gyaw) = simulation.computeBuildPreviewPose()
        val baseY = if (simulation.selectedBuildPiece == BuildPieceType.FLOOR) {
            max(2.8f, kotlin.math.round(simulation.playerFeetY / 2.8f) * 2.8f + 2.8f)
        } else {
            kotlin.math.round(simulation.playerFeetY / 2.8f) * 2.8f
        }
        drawStructurePiece(simulation.selectedBuildPiece, gx, baseY, gz, gyaw, alpha = 0.45f, isPreview = true)
    }

    private fun drawStructurePiece(
        type: BuildPieceType,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        alpha: Float,
        isPreview: Boolean
    ) {
        val r = if (isPreview) 0.18f else 0.56f
        val g = if (isPreview) 0.88f else 0.42f
        val b = if (isPreview) 1.0f else 0.24f
        val em = if (isPreview) 0.55f else 0.05f

        when (type) {
            BuildPieceType.WALL -> {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, x, y + 1.4f, z)
                Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 3.0f, 2.8f, 0.22f)
                drawCurrentMatrix(r, g, b, em, alpha, 0)
                // Steel cross-brace
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, x, y + 1.4f, z)
                Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, 35f, 0f, 0f, 1f)
                Matrix.scaleM(modelMatrix, 0, 3.4f, 0.16f, 0.26f)
                drawCurrentMatrix(0.32f, 0.35f, 0.38f, em, alpha, 0)
            }
            BuildPieceType.RAMP -> {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, x, y + 1.4f, z)
                Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, -43f, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, 3.0f, 0.22f, 4.1f)
                drawCurrentMatrix(r * 0.9f, g * 0.85f, b * 0.85f, em, alpha, 0)
            }
            BuildPieceType.FLOOR -> {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, x, y, z)
                Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 3.0f, 0.22f, 3.0f)
                drawCurrentMatrix(r, g, b, em, alpha, 0)
            }
            BuildPieceType.SPIKE_BARRICADE -> {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, x, y + 0.75f, z)
                Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 3.0f, 1.5f, 0.35f)
                drawCurrentMatrix(0.34f, 0.36f, 0.40f, em, alpha, 0)
                for (sx in listOf(-1.0f, 0f, 1.0f)) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, y + 1.15f, z)
                    Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                    Matrix.translateM(modelMatrix, 0, sx, 0f, -0.35f)
                    Matrix.rotateM(modelMatrix, 0, 38f, 1f, 0f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.14f, 0.14f, 1.1f)
                    drawCurrentMatrix(0.88f, 0.22f, 0.18f, em + 0.2f, alpha, 0)
                }
            }
        }
    }

    private fun renderQuestGivers() {
        for (npc in simulation.questGivers) {
            val nx = npc.x
            val nz = npc.z
            val yaw = npc.yawDeg
            renderArticulatedLimb(nx, nz, yaw, 0f, -0.15f, 0.38f, 0f, 0.22f, 0.76f, 0.24f, 0f, 0.12f, 0.13f, 0.16f)
            renderArticulatedLimb(nx, nz, yaw, 0f, 0.15f, 0.38f, 0f, 0.22f, 0.76f, 0.24f, 0f, 0.12f, 0.13f, 0.16f)
            // Dark black hoodie torso matching the photo
            renderArticulatedLimb(nx, nz, yaw, 0f, 0f, 1.08f, 0f, 0.56f, 0.72f, 0.30f, 0f, 0.10f, 0.10f, 0.12f)
            renderArticulatedLimb(nx, nz, yaw, 0f, -0.36f, 1.06f, 0.05f, 0.17f, 0.62f, 0.17f, -15f, 0.11f, 0.11f, 0.13f)
            renderArticulatedLimb(nx, nz, yaw, 0f, 0.36f, 1.06f, 0.05f, 0.17f, 0.62f, 0.17f, -15f, 0.11f, 0.11f, 0.13f)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, nx, 1.66f, nz)
            Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.45f, 0.48f, 0.45f)
            drawCurrentMatrix(1f, 0.98f, 0.95f, 0.25f, 1f, texQuestGiver)
        }
    }

    private fun renderRemotePlayers() {
        val mgr = simulation.multiplayerManager ?: return
        for (rp in mgr.remotePlayers.values) {
            val alpha = if (rp.isInvisible) 0.28f else 1.0f
            val degYaw = Math.toDegrees(rp.yaw.toDouble()).toFloat() + 180f
            val skin = SkinCatalog.clothing(rp.clothingSkin)
            renderArticulatedLimb(rp.x, rp.z, degYaw, 0f, -0.15f, 0.38f, 0f, 0.22f, 0.76f, 0.24f, 0f, skin.pantsR, skin.pantsG, skin.pantsB, alpha = alpha)
            renderArticulatedLimb(rp.x, rp.z, degYaw, 0f, 0.15f, 0.38f, 0f, 0.22f, 0.76f, 0.24f, 0f, skin.pantsR, skin.pantsG, skin.pantsB, alpha = alpha)
            renderArticulatedLimb(rp.x, rp.z, degYaw, 0f, 0f, 1.08f, 0f, 0.56f, 0.72f, 0.30f, 0f, skin.jacketR, skin.jacketG, skin.jacketB, emissive = skin.emissive, alpha = alpha)
            renderArticulatedLimb(rp.x, rp.z, degYaw, 0f, -0.34f, 1.16f, 0.16f, 0.16f, 0.50f, 0.16f, -45f, skin.accentR, skin.accentG, skin.accentB, emissive = skin.emissive * 0.7f, alpha = alpha)
            renderArticulatedLimb(rp.x, rp.z, degYaw, 0f, 0.34f, 1.16f, 0.16f, 0.16f, 0.50f, 0.16f, -45f, skin.accentR, skin.accentG, skin.accentB, emissive = skin.emissive * 0.7f, alpha = alpha)

            val faceB64 = mgr.faceBase64ById[rp.id]
            val headTex = if (!faceB64.isNullOrBlank()) {
                val hash = faceB64.hashCode()
                if (remoteFaceHashes[rp.id] != hash) {
                    AvatarBitmapUtil.decodeBase64ToBitmap(faceB64)?.let { bmp ->
                        val tex = uploadBitmapTexture(remoteFaceTextures[rp.id] ?: 0, bmp)
                        bmp.recycle()
                        remoteFaceTextures[rp.id] = tex
                        remoteFaceHashes[rp.id] = hash
                    }
                }
                remoteFaceTextures[rp.id] ?: texMehmetFace
            } else {
                texMehmetFace
            }

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, rp.x, 1.66f, rp.z)
            Matrix.rotateM(modelMatrix, 0, degYaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.45f, 0.48f, 0.45f)
            drawCurrentMatrix(1f, 0.96f, 0.92f, 0.18f, alpha, headTex)
        }
    }

    private fun renderSupplyCrates() {
        val time = System.nanoTime() / 1_000_000_000f
        for (c in simulation.crates) {
            if (c.collected) continue
            val bob = 0.42f + sin(time * 2.8f + c.bobOffset) * 0.09f
            val (r, g, b) = when (c.kind) {
                CrateKind.AMMO -> Triple(0.95f, 0.65f, 0.12f)
                CrateKind.SCRAP -> Triple(0.65f, 0.72f, 0.80f)
                CrateKind.TECH -> Triple(0.18f, 0.84f, 0.94f)
                CrateKind.MEDKIT -> Triple(0.24f, 0.86f, 0.38f)
                CrateKind.CASH -> Triple(0.18f, 0.92f, 0.48f)
            }
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, c.x, bob, c.z)
            Matrix.rotateM(modelMatrix, 0, time * 42f + c.id * 25f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.68f, 0.56f, 0.68f)
            drawCurrentMatrix(r, g, b, 0.35f, 1f, 0)
        }
    }

    private fun renderZombies() {
        for (z in simulation.zombies) {
            val s = z.variant.scale
            val degYaw = Math.toDegrees(z.yaw.toDouble()).toFloat()
            val deathFall = if (z.deadTimer >= 0f) minOf(90f, z.deadTimer * 260f) else 0f
            val flash = if (z.hitFlashTimer > 0f) 0.55f else 0f

            val shirtR = when (z.variant) {
                TarikVariant.SHAMBLER -> 0.24f
                TarikVariant.RUNNER -> 0.45f
                TarikVariant.ARMORED -> 0.18f
                TarikVariant.BRUTE -> 0.38f
            } + flash
            val shirtG = 0.26f + flash
            val shirtB = when (z.variant) {
                TarikVariant.ARMORED -> 0.36f
                else -> 0.24f
            } + flash

            val legSwing = if (z.deadTimer < 0f) sin(z.walkPhase) * 26f else 0f
            val armReach = if (z.deadTimer < 0f) -78f + sin(z.walkPhase * 0.7f) * 10f else 0f

            if (z.hasBadClothes) {
                // Tattered / bad-condition clothes: mismatched torn trouser legs, exposed pale skin patches, ragged missing sleeve!
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, -0.16f * s, 0.38f * s, 0f, 0.22f * s, 0.76f * s, 0.24f * s, legSwing, 0.14f, 0.13f, 0.14f)
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, 0.16f * s, 0.48f * s, 0f, 0.22f * s, 0.52f * s, 0.24f * s, -legSwing, 0.28f, 0.25f, 0.22f) // torn pant leg
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, 0.16f * s, 0.18f * s, 0f, 0.18f * s, 0.30f * s, 0.18f * s, -legSwing, 0.44f, 0.52f, 0.42f) // exposed shin

                // Torn shirt torso + blood/dirt blotch + exposed rib wound
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, 0f, 1.08f * s, 0f, 0.54f * s, 0.68f * s, 0.30f * s, 0f, shirtR * 0.8f, shirtG * 0.75f, shirtB * 0.75f)
                val side = if (z.clothesSeed % 2 == 0) 1f else -1f
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, 0.14f * side * s, 1.12f * s, 0.16f * s, 0.24f * s, 0.26f * s, 0.04f * s, 0f, 0.46f, 0.16f, 0.14f) // torn bloodied chest gap

                // Ragged sleeves: one torn off exposing zombie arm, one hanging shred
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, -0.38f * s, 1.24f * s, 0.24f * s, 0.16f * s, 0.62f * s, 0.16f * s, armReach, 0.42f + flash, 0.52f + flash, 0.40f)
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, 0.38f * s, 1.28f * s, 0.18f * s, 0.20f * s, 0.30f * s, 0.20f * s, armReach, shirtR * 0.7f, shirtG * 0.7f, shirtB * 0.7f)
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, 0.38f * s, 1.10f * s, 0.34f * s, 0.15f * s, 0.34f * s, 0.15f * s, armReach, 0.40f + flash, 0.48f + flash, 0.38f)
            } else {
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, -0.16f * s, 0.38f * s, 0f, 0.22f * s, 0.76f * s, 0.24f * s, legSwing, 0.14f, 0.16f, 0.20f)
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, 0.16f * s, 0.38f * s, 0f, 0.22f * s, 0.76f * s, 0.24f * s, -legSwing, 0.14f, 0.16f, 0.20f)
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, 0f, 1.08f * s, 0f, 0.56f * s, 0.72f * s, 0.32f * s, 0f, shirtR, shirtG, shirtB)
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, -0.38f * s, 1.24f * s, 0.24f * s, 0.18f * s, 0.62f * s, 0.18f * s, armReach, 0.42f + flash, 0.52f + flash, 0.40f)
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, 0.38f * s, 1.24f * s, 0.24f * s, 0.18f * s, 0.62f * s, 0.18f * s, armReach, 0.42f + flash, 0.52f + flash, 0.40f)
            }

            // Textured Head with Tarik's actual face
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, z.x, 0f, z.z)
            Matrix.rotateM(modelMatrix, 0, degYaw, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, deathFall, 1f, 0f, 0f)
            Matrix.translateM(modelMatrix, 0, 0f, 1.66f * s, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.46f * s, 0.50f * s, 0.46f * s)
            val headEmissive = if (z.hitFlashTimer > 0f) 0.65f else 0.12f
            drawCurrentMatrix(0.76f + flash, 0.92f + flash, 0.74f + flash, headEmissive, 1f, texTarikFace)

            if (z.deadTimer < 0f) {
                val eyeR = if (z.isAwareOfPlayer) 1.0f else 0.35f
                val eyeG = if (z.isAwareOfPlayer) 0.12f else 0.65f
                val eyeB = if (z.isAwareOfPlayer) 0.12f else 0.85f
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, -0.10f * s, 1.68f * s, 0.235f * s, 0.08f * s, 0.05f * s, 0.04f * s, 0f, eyeR, eyeG, eyeB, emissive = 0.9f)
                renderArticulatedLimb(z.x, z.z, degYaw, deathFall, 0.10f * s, 1.68f * s, 0.235f * s, 0.08f * s, 0.05f * s, 0.04f * s, 0f, eyeR, eyeG, eyeB, emissive = 0.9f)
            }
        }
    }

    private fun renderArticulatedLimb(
        zx: Float, zz: Float, degYaw: Float, deathFall: Float,
        ox: Float, oy: Float, oz: Float,
        sx: Float, sy: Float, sz: Float,
        pitchDeg: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
        alpha: Float = 1f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, zx, 0f, zz)
        Matrix.rotateM(modelMatrix, 0, degYaw, 0f, 1f, 0f)
        if (deathFall != 0f) Matrix.rotateM(modelMatrix, 0, deathFall, 1f, 0f, 0f)
        Matrix.translateM(modelMatrix, 0, ox, oy, oz)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawCurrentMatrix(r, g, b, emissive, alpha, 0)
    }

    private fun renderMehmetThirdPerson() {
        val mx = 0f
        val mz = 17.5f
        val yaw = 180f
        val skin = SkinCatalog.clothing(simulation.progress.selectedClothingSkin)
        val gSkin = SkinCatalog.gun(simulation.progress.selectedGunSkin)

        renderArticulatedLimb(mx, mz, yaw, 0f, -0.15f, 0.38f, 0f, 0.22f, 0.76f, 0.24f, 0f, skin.pantsR, skin.pantsG, skin.pantsB)
        renderArticulatedLimb(mx, mz, yaw, 0f, 0.15f, 0.38f, 0f, 0.22f, 0.76f, 0.24f, 0f, skin.pantsR, skin.pantsG, skin.pantsB)
        renderArticulatedLimb(mx, mz, yaw, 0f, 0f, 1.08f, 0f, 0.56f, 0.72f, 0.30f, 0f, skin.jacketR, skin.jacketG, skin.jacketB, emissive = skin.emissive)
        renderArticulatedLimb(mx, mz, yaw, 0f, -0.34f, 1.16f, 0.20f, 0.17f, 0.52f, 0.17f, -55f, skin.accentR, skin.accentG, skin.accentB, emissive = skin.emissive * 0.7f)
        renderArticulatedLimb(mx, mz, yaw, 0f, 0.34f, 1.16f, 0.20f, 0.17f, 0.52f, 0.17f, -55f, skin.accentR, skin.accentG, skin.accentB, emissive = skin.emissive * 0.7f)

        val localFaceB64 = simulation.progress.customFaceBase64
        val headTex = if (localFaceB64.isNotBlank()) {
            val h = localFaceB64.hashCode()
            if (localCustomFaceHash != h) {
                AvatarBitmapUtil.decodeBase64ToBitmap(localFaceB64)?.let { bmp ->
                    texLocalCustomFace = uploadBitmapTexture(texLocalCustomFace, bmp)
                    bmp.recycle()
                    localCustomFaceHash = h
                }
            }
            if (texLocalCustomFace != 0) texLocalCustomFace else texMehmetFace
        } else {
            texMehmetFace
        }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, mx, 1.66f, mz)
        Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.45f, 0.48f, 0.45f)
        drawCurrentMatrix(1f, 0.96f, 0.92f, 0.18f, 1f, headTex)

        renderArticulatedLimb(mx, mz, yaw, 0f, -0.11f, 1.69f, 0.24f, 0.16f, 0.14f, 0.04f, 0f, 0.08f, 0.08f, 0.10f)
        renderArticulatedLimb(mx, mz, yaw, 0f, 0.11f, 1.69f, 0.24f, 0.16f, 0.14f, 0.04f, 0f, 0.08f, 0.08f, 0.10f)
        renderArticulatedLimb(mx, mz, yaw, 0f, 0f, 1.70f, 0.24f, 0.08f, 0.03f, 0.04f, 0f, 0.08f, 0.08f, 0.10f)
        renderArticulatedLimb(mx, mz, yaw, 0f, 0.06f, 1.12f, 0.38f, 0.12f, 0.18f, 0.72f, 0f, gSkin.bodyR, gSkin.bodyG, gSkin.bodyB, emissive = gSkin.emissive)
    }

    private fun renderGrenades() {
        for (g in simulation.activeGrenades) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, g.x, g.y, g.z)
            Matrix.rotateM(modelMatrix, 0, g.spin, 1f, 0.7f, 0.3f)
            Matrix.scaleM(modelMatrix, 0, 0.22f, 0.26f, 0.22f)
            drawCurrentMatrix(0.24f, 0.34f, 0.18f, 0.1f, 1f, 0)

            val blink = if ((g.fuseSec * 8f).toInt() % 2 == 0) 1.0f else 0.25f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, g.x, g.y + 0.15f, g.z)
            Matrix.scaleM(modelMatrix, 0, 0.09f, 0.09f, 0.09f)
            drawCurrentMatrix(1.0f, 0.16f * blink, 0.10f, 0.95f * blink, 1f, 0)
        }
    }

    private fun renderTracersAndParticles() {
        for (t in simulation.tracers) {
            val mx = (t.x1 + t.x2) * 0.5f
            val my = (t.y1 + t.y2) * 0.5f
            val mz = (t.z1 + t.z2) * 0.5f
            val dx = t.x2 - t.x1
            val dy = t.y2 - t.y1
            val dz = t.z2 - t.z1
            val dist = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
            val yawDeg = Math.toDegrees(kotlin.math.atan2(dx, dz).toDouble()).toFloat()
            val pitchDeg = Math.toDegrees(-kotlin.math.asin((dy / dist).coerceIn(-1f, 1f).toDouble())).toFloat()

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, mx, my, mz)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.035f, 0.035f, dist)
            val alpha = (t.life / t.maxLife).coerceIn(0f, 1f)
            if (t.isTurret) {
                drawCurrentMatrix(0.25f, 0.92f, 1.0f, 0.95f, alpha, 0)
            } else {
                drawCurrentMatrix(1.0f, 0.85f, 0.35f, 0.95f, alpha, 0)
            }
        }

        for (p in simulation.particles) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMatrix, 0, p.size, p.size, p.size)
            drawCurrentMatrix(p.r, p.g, p.b, 0.45f, (p.life / p.maxLife).coerceIn(0f, 1f), 0)
        }
    }

    private fun renderFirstPersonWeapon() {
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        Matrix.setIdentityM(viewMatrix, 0)
        Matrix.multiplyMM(viewProjMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES20.glUniform1f(uFogDensity, 0f)
        GLES20.glUniform3f(uCamPos, 0f, 0f, 0f)

        val gSkin = SkinCatalog.gun(simulation.progress.selectedGunSkin)
        val alpha = if (simulation.isInvisible) 0.34f else 1.0f
        val tintR = if (simulation.isInvisible) 0.25f else 1.0f
        val tintG = if (simulation.isInvisible) 0.88f else 1.0f
        val tintB = if (simulation.isInvisible) 1.0f else 1.0f
        val emissive = if (simulation.isInvisible) 0.45f else gSkin.emissive

        val moving = hypot(simulation.moveInputX, simulation.moveInputY) > 0.08f
        val bobX = if (moving) cos(simulation.walkBobPhase * 0.5f) * 0.015f else 0f
        val bobY = if (moving) sin(simulation.walkBobPhase) * 0.015f else sin(simulation.walkBobPhase) * 0.003f

        val meleeProgress = (simulation.meleeAnimTimer / 0.28f).coerceIn(0f, 1f)
        val meleeSwing = sin(meleeProgress * Math.PI.toFloat())
        val adsLerp = if (simulation.isAds) 1f else 0f
        val baseX = (0.26f * (1f - adsLerp)) + bobX - meleeSwing * 0.16f
        val baseY = (-0.23f * (1f - adsLerp) - 0.16f * adsLerp) + bobY + meleeSwing * 0.04f
        val baseZ = -0.52f + simulation.gunKickback - meleeSwing * 0.26f

        val reloadTilt = if (simulation.isReloading) sin(simulation.reloadTimer * 7f) * 28f - 32f else 0f
        val recoilRise = simulation.gunKickback * 85f
        val meleeSlashYaw = meleeSwing * 46f

        fun drawGunPart(ox: Float, oy: Float, oz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, em: Float = emissive) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, baseX, baseY, baseZ)
            Matrix.rotateM(modelMatrix, 0, meleeSlashYaw, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, recoilRise, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, reloadTilt, 0f, 0f, 1f)
            Matrix.translateM(modelMatrix, 0, ox, oy, oz)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            drawCurrentMatrix(r * tintR, g * tintG, b * tintB, em, alpha, 0)
        }

        val cSkin = SkinCatalog.clothing(simulation.progress.selectedClothingSkin)
        drawGunPart(0.0f, -0.09f, 0.14f, 0.08f, 0.09f, 0.14f, cSkin.accentR, cSkin.accentG, cSkin.accentB)
        drawGunPart(-0.04f, -0.07f, -0.14f, 0.08f, 0.08f, 0.13f, cSkin.jacketR, cSkin.jacketG, cSkin.jacketB)

        when (simulation.activeWeapon) {
            WeaponType.MAG7 -> {
                drawGunPart(0f, 0.01f, 0.0f, 0.09f, 0.11f, 0.36f, gSkin.bodyR, gSkin.bodyG, gSkin.bodyB)
                drawGunPart(0f, 0.045f, -0.22f, 0.055f, 0.055f, 0.36f, gSkin.barrelR, gSkin.barrelG, gSkin.barrelB)
                drawGunPart(0f, -0.10f, 0.07f, 0.055f, 0.14f, 0.08f, gSkin.barrelR, gSkin.barrelG, gSkin.barrelB)
                val pumpOffset = sin((simulation.pumpAnimTimer / 0.42f).coerceIn(0f, 1f) * Math.PI.toFloat()) * 0.09f
                drawGunPart(0f, -0.01f, -0.18f + pumpOffset, 0.085f, 0.075f, 0.16f, gSkin.accentR, gSkin.accentG, gSkin.accentB)
                drawGunPart(0f, 0.08f, -0.36f, 0.016f, 0.025f, 0.02f, 0.98f, 0.68f, 0.12f, em = 0.8f)
            }
            WeaponType.PISTOL -> {
                drawGunPart(0f, 0.02f, -0.05f, 0.055f, 0.065f, 0.26f, gSkin.bodyR, gSkin.bodyG, gSkin.bodyB)
                drawGunPart(0f, -0.06f, 0.05f, 0.048f, 0.11f, 0.065f, gSkin.accentR, gSkin.accentG, gSkin.accentB)
                drawGunPart(0f, 0.06f, -0.16f, 0.014f, 0.018f, 0.02f, 0.25f, 0.95f, 0.45f, em = 0.8f)
            }
            WeaponType.RIFLE -> {
                drawGunPart(0f, 0.01f, -0.05f, 0.07f, 0.09f, 0.44f, gSkin.bodyR, gSkin.bodyG, gSkin.bodyB)
                drawGunPart(0f, 0.03f, -0.34f, 0.035f, 0.035f, 0.34f, gSkin.barrelR, gSkin.barrelG, gSkin.barrelB)
                drawGunPart(0f, -0.09f, -0.02f, 0.045f, 0.14f, 0.07f, gSkin.accentR, gSkin.accentG, gSkin.accentB)
                drawGunPart(0f, 0.08f, 0.02f, 0.045f, 0.045f, 0.09f, gSkin.barrelR, gSkin.barrelG, gSkin.barrelB)
                drawGunPart(0f, 0.08f, 0.02f, 0.014f, 0.014f, 0.015f, 1.0f, 0.18f, 0.18f, em = 0.9f)
            }
            WeaponType.SNIPER -> {
                drawGunPart(0f, 0.0f, -0.06f, 0.068f, 0.085f, 0.50f, gSkin.bodyR, gSkin.bodyG, gSkin.bodyB)
                drawGunPart(0f, 0.035f, -0.44f, 0.03f, 0.03f, 0.48f, gSkin.barrelR, gSkin.barrelG, gSkin.barrelB)
                drawGunPart(0f, 0.085f, -0.05f, 0.048f, 0.048f, 0.24f, gSkin.accentR, gSkin.accentG, gSkin.accentB)
            }
        }

        if (simulation.gunMuzzleFlashTimer > 0f) {
            drawGunPart(0f, 0.035f, -0.46f, 0.16f, 0.16f, 0.12f, 1.0f, 0.78f, 0.22f, em = 1.0f)
        }
    }

    private fun updateProjectedLabels() {
        simulation.projectedLabels.clear()

        fun project(id: Int, name: String, wx: Float, wy: Float, wz: Float, hpFrac: Float, confused: Boolean, isNpc: Boolean) {
            val dist = hypot(wx - simulation.playerX, wz - simulation.playerZ)
            if (dist > 36f) return
            tempVec4[0] = wx; tempVec4[1] = wy; tempVec4[2] = wz; tempVec4[3] = 1f
            Matrix.multiplyMV(tempVec4, 0, viewProjMatrix, 0, tempVec4, 0)
            if (tempVec4[3] <= 0.2f) return
            val ndcX = tempVec4[0] / tempVec4[3]
            val ndcY = tempVec4[1] / tempVec4[3]
            if (ndcX < -0.96f || ndcX > 0.96f || ndcY < -0.95f || ndcY > 0.96f) return
            simulation.projectedLabels += ProjectedTarikLabel(
                id = id,
                name = name,
                normX = ndcX * 0.5f + 0.5f,
                normY = -ndcY * 0.5f + 0.5f,
                hpFraction = hpFrac,
                confused = confused,
                distance = dist,
                isNpc = isNpc
            )
        }

        for (z in simulation.zombies) {
            if (z.deadTimer >= 0f) continue
            project(
                id = z.id,
                name = z.variant.displayTitle,
                wx = z.x,
                wy = 2.08f * z.variant.scale,
                wz = z.z,
                hpFrac = (z.hp / z.maxHp).coerceIn(0f, 1f),
                confused = !z.isAwareOfPlayer,
                isNpc = false
            )
        }

        for (npc in simulation.questGivers) {
            project(
                id = 5000 + npc.id,
                name = "${npc.name} (QUESTS)",
                wx = npc.x,
                wy = 2.2f,
                wz = npc.z,
                hpFrac = 1f,
                confused = false,
                isNpc = true
            )
        }

        simulation.multiplayerManager?.remotePlayers?.values?.forEachIndexed { idx, rp ->
            project(
                id = 8000 + idx,
                name = rp.name,
                wx = rp.x,
                wy = 2.2f,
                wz = rp.z,
                hpFrac = 1f,
                confused = rp.isInvisible,
                isNpc = true
            )
        }
    }

    private fun drawBox(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f, alpha: Float = 1f, texId: Int = 0
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawCurrentMatrix(r, g, b, emissive, alpha, texId)
    }

    private fun drawCurrentMatrix(r: Float, g: Float, b: Float, emissive: Float, alpha: Float, texId: Int) {
        drawMesh(cubeMesh, r, g, b, emissive, alpha, texId)
    }

    private fun drawMesh(mesh: Mesh, r: Float, g: Float, b: Float, emissive: Float, alpha: Float, texId: Int) {
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(uColor, r, g, b)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uAlpha, alpha)
        if (texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(uTex, 0)
            GLES20.glUniform1i(uUseTex, 1)
        } else {
            GLES20.glUniform1i(uUseTex, 0)
        }
        mesh.draw(aPos, aNormal, aUv)
    }

    private fun loadTexture(resId: Int): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        if (ids[0] != 0) {
            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = 2
            }
            val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            bmp.recycle()
        }
        return ids[0]
    }

    private fun uploadBitmapTexture(existingId: Int, bmp: Bitmap): Int {
        val id = if (existingId != 0) existingId else {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            ids[0]
        }
        if (id != 0) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        }
        return id
    }

    private fun createShaderProgram(vsSource: String, fsSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSource)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec2 vTexCoord;
            void main() {
                vec4 worldPos = uModelMatrix * aPosition;
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                vTexCoord = aTexCoord;
                gl_Position = uMvpMatrix * aPosition;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uColor;
            uniform float uEmissive;
            uniform float uAlpha;
            uniform int uUseTexture;
            uniform sampler2D uTexture;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCamPos;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec2 vTexCoord;
            void main() {
                vec3 lightDir = normalize(vec3(0.45, 0.85, 0.35));
                float diff = max(dot(normalize(vNormal), lightDir), 0.0);
                float lighting = 0.32 + diff * 0.68 + uEmissive;
                vec3 baseColor = uColor;
                if (uUseTexture == 1) {
                    baseColor *= texture2D(uTexture, vTexCoord).rgb;
                }
                vec3 litColor = baseColor * lighting;
                float dist = length(vWorldPos - uCamPos);
                float fogFactor = exp(-pow(dist * uFogDensity, 1.6));
                fogFactor = clamp(fogFactor, 0.0, 1.0);
                vec3 finalColor = mix(uFogColor, litColor, fogFactor);
                gl_FragColor = vec4(finalColor, uAlpha);
            }
        """
    }
}
