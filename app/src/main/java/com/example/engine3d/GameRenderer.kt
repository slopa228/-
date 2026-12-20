package com.example.engine3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.GraphicsQuality
import com.example.model.PlayerRenderState
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class GameRenderer(private val state: GameEngineState) : GLSurfaceView.Renderer {
    private var program = 0
    private var uMvp = 0
    private var uModel = 0
    private var uFogColor = 0
    private var uFogStart = 0
    private var uFogEnd = 0
    private var uAlpha = 0
    private var uTint = 0
    private var aPos = 0
    private var aNormal = 0
    private var aColor = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private lateinit var shadowDiscMesh: GpuMesh
    private lateinit var particleMesh: GpuMesh
    private lateinit var ringMesh: GpuMesh
    private lateinit var conveyorSlatMesh: GpuMesh
    private lateinit var beaconMesh: GpuMesh
    private lateinit var decoyCloudMesh: GpuMesh
    private lateinit var celestialOrbMesh: GpuMesh
    private lateinit var celestialRingMesh: GpuMesh

    private var menuTime = 0f
    private var lastFrameNs = System.nanoTime()
    private var smoothDt = 1f / 60f
    private var camInitialized = false
    private var smoothTargetX = 0f
    private var smoothTargetY = 1.48f
    private var smoothTargetZ = 0f
    private var smoothCamDist = 7.3f

    private val vertexShader = """
        uniform mat4 uMvp;
        uniform mat4 uModel;
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec3 aColor;
        varying vec3 vColor;
        varying vec3 vNormal;
        varying float vDist;
        void main() {
            vec4 worldPos = uModel * vec4(aPos, 1.0);
            gl_Position = uMvp * vec4(aPos, 1.0);
            mat3 normalMat = mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz);
            vec3 n = normalMat * aNormal;
            vNormal = dot(n, n) > 0.0001 ? normalize(n) : vec3(0.0, 1.0, 0.0);
            vColor = aColor;
            vDist = gl_Position.w;
        }
    """.trimIndent()

    private val fragmentShader = """
        precision mediump float;
        varying vec3 vColor;
        varying vec3 vNormal;
        varying float vDist;
        uniform vec3 uFogColor;
        uniform float uFogStart;
        uniform float uFogEnd;
        uniform float uAlpha;
        uniform vec3 uTint;
        void main() {
            vec3 sunDir = normalize(vec3(0.48, 0.82, 0.36));
            vec3 n = dot(vNormal, vNormal) > 0.0001 ? normalize(vNormal) : vec3(0.0, 1.0, 0.0);
            float diff = max(dot(n, sunDir), 0.0);
            // Stylized cartoon two-tone lighting + hemisphere ambient
            float toonDiff = diff * 0.62 + 0.38;
            float hemi = (n.y * 0.5 + 0.5) * 0.18;
            vec3 lit = vColor * uTint * (toonDiff + hemi);
            float fogFactor = clamp((vDist - uFogStart) / (uFogEnd - uFogStart), 0.0, 1.0);
            vec3 finalRgb = mix(lit, uFogColor, fogFactor);
            gl_FragColor = vec4(finalRgb, uAlpha);
        }
    """.trimIndent()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexShader)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }
        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(program, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(program, "uFogEnd")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        uTint = GLES20.glGetUniformLocation(program, "uTint")
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aColor = GLES20.glGetAttribLocation(program, "aColor")

        shadowDiscMesh = MeshBuilder().apply { addDisc(0f, 0.03f, 0f, 0.68f, 0xFF0A0A1A.toInt(), 12) }.build()
        particleMesh = MeshBuilder().apply { addBox(0f, 0f, 0f, 0.24f, 0.24f, 0.24f, 0xFFFFFFFF.toInt(), false) }.build()
        ringMesh = MeshBuilder().apply { addRing(0f, 0.05f, 0f, 0.72f, 0.94f, 0xFFFF4D6D.toInt(), 18) }.build()
        conveyorSlatMesh = MeshBuilder().apply { addBox(0f, 0f, 0f, 0.35f, 0.05f, 1.85f, 0xFFFACC15.toInt(), false) }.build()
        beaconMesh = MeshBuilder().apply { addCylinder(0f, 0f, 0f, 0.42f, 11.5f, 0xFFFFFFFF.toInt(), 10) }.build()
        decoyCloudMesh = MeshBuilder().apply { addSphere(0f, 0.9f, 0f, 1.35f, 0xFFE2E8F0.toInt(), 6, 8) }.build()
        celestialOrbMesh = MeshBuilder().apply { addSphere(0f, 0f, 0f, 0.16f, 0xFFFFFFFF.toInt(), 5, 7) }.build()
        celestialRingMesh = MeshBuilder().apply { addRing(0f, 0f, 0f, 1.05f, 1.18f, 0xFFFFFFFF.toInt(), 24) }.build()
        CharacterMeshBuilder.clearCache()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, aspect, 0.3f, 140f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val rawDt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.002f, 0.045f)
        lastFrameNs = nowNs
        // Lightly damp single-frame timing spikes so motion and camera follow stay silky smooth
        smoothDt += (rawDt - smoothDt) * 0.35f
        val dt = smoothDt
        menuTime += dt

        state.step(dt)

        // Pitch-black blindfold frame while seeker waits for hiders during HIDING countdown!
        if (state.renderMode == RenderMode.GAMEPLAY && state.phase == "HIDING" && state.localPlayer()?.role == "SEEKER") {
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            return
        }

        val map = state.worldMap
        val fogHex = map.mapId.fogHex
        val fr = ((fogHex shr 16) and 0xFF) / 255f
        val fg = ((fogHex shr 8) and 0xFF) / 255f
        val fb = (fogHex and 0xFF) / 255f

        GLES20.glClearColor(fr, fg, fb, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        val quality = state.graphicsQuality
        GLES20.glUniform3f(uFogColor, fr, fg, fb)
        GLES20.glUniform1f(uFogStart, quality.drawDistance * 0.42f)
        GLES20.glUniform1f(uFogEnd, quality.drawDistance)
        GLES20.glUniform3f(uTint, 1f, 1f, 1f)
        GLES20.glUniform1f(uAlpha, 1f)

        // Snapshot local player once per frame so camera and character stay 100% locked together
        val frameLocalPlayer = state.localPlayer()

        // Setup camera based on active mode
        when (state.renderMode) {
            RenderMode.MENU -> {
                camInitialized = false
                val angle = menuTime * 0.22f
                val r = map.menuOrbitRadius
                val eyeX = map.menuTargetX + sin(angle) * r
                val eyeZ = map.menuTargetZ + cos(angle) * r
                Matrix.setLookAtM(viewMatrix, 0, eyeX, 9.5f, eyeZ, map.menuTargetX, map.menuTargetY, map.menuTargetZ, 0f, 1f, 0f)
            }
            RenderMode.CHARACTER_PREVIEW -> {
                camInitialized = false
                Matrix.setLookAtM(viewMatrix, 0, 0f, 2.0f, 4.9f, 0f, 1.05f, 0f, 0f, 1f, 0f)
            }
            RenderMode.GAMEPLAY -> {
                val lp = frameLocalPlayer
                val rawTx = lp?.x ?: 0f
                val rawTy = (lp?.y ?: 0f) + if (lp?.crouching == true) 1.05f else 1.48f
                val rawTz = lp?.z ?: 0f
                val desiredDist = if (lp?.running == true) 8.0f else 7.3f

                if (!camInitialized ||
                    kotlin.math.abs(rawTx - smoothTargetX) > 6f ||
                    kotlin.math.abs(rawTz - smoothTargetZ) > 6f
                ) {
                    smoothTargetX = rawTx
                    smoothTargetY = rawTy
                    smoothTargetZ = rawTz
                    smoothCamDist = desiredDist
                    camInitialized = true
                } else {
                    val followXZ = (1f - exp(-15f * dt)).coerceIn(0f, 1f)
                    val followY = (1f - exp(-10f * dt)).coerceIn(0f, 1f)
                    val followDist = (1f - exp(-6f * dt)).coerceIn(0f, 1f)
                    smoothTargetX += (rawTx - smoothTargetX) * followXZ
                    smoothTargetY += (rawTy - smoothTargetY) * followY
                    smoothTargetZ += (rawTz - smoothTargetZ) * followXZ
                    smoothCamDist += (desiredDist - smoothCamDist) * followDist
                }

                val yawRad = Math.toRadians(state.camYaw.toDouble()).toFloat()
                val pitchRad = Math.toRadians(state.camPitch.toDouble()).toFloat()
                val offX = sin(yawRad) * cos(pitchRad) * smoothCamDist
                val offY = sin(pitchRad) * smoothCamDist
                val offZ = cos(yawRad) * cos(pitchRad) * smoothCamDist
                // Camera wall-avoidance clamp inside map bounds
                val hw = map.halfWidth - 1.2f
                val hd = map.halfDepth - 1.2f
                val eyeX = (smoothTargetX + offX).coerceIn(-hw, hw)
                val eyeZ = (smoothTargetZ + offZ).coerceIn(-hd, hd)
                val eyeY = (smoothTargetY + offY).coerceAtLeast(1.1f)
                Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, smoothTargetX, smoothTargetY, smoothTargetZ, 0f, 1f, 0f)
            }
        }

        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Draw static 3D map
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(map.mesh, 1f)

        // Draw animated conveyors (Factory map!)
        if (map.conveyors.isNotEmpty()) {
            for (conv in map.conveyors) {
                val count = 8
                val spacing = conv.length / count
                for (i in 0 until count) {
                    val shift = ((menuTime * conv.speed + i * spacing) % conv.length + conv.length) % conv.length - conv.length * 0.5f
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, conv.cx + shift, conv.y, conv.cz)
                    drawMesh(conveyorSlatMesh, 1f)
                }
            }
        }

        // Draw campfire animated glow in Forest map
        map.campfirePos?.let { (fx, fy, fz) ->
            val pulse = 0.85f + sin(menuTime * 9f) * 0.25f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, fx, fy + pulse * 0.4f, fz)
            Matrix.scaleM(modelMatrix, 0, pulse, pulse * 1.4f, pulse)
            GLES20.glUniform3f(uTint, 1f, 0.72f, 0.1f)
            drawMesh(particleMesh, 0.7f)
            GLES20.glUniform3f(uTint, 1f, 1f, 1f)
        }

        if (state.renderMode == RenderMode.CHARACTER_PREVIEW) {
            drawSingleCharacter(
                x = 0f, y = 0f, z = 0f, yaw = state.previewYaw,
                charId = state.previewCharId,
                shirtHex = state.previewShirtHex,
                accessoryId = state.previewAccessoryId,
                isSeeker = false, crouching = false, moving = true, running = false,
                found = false, hidden = false, animPhase = menuTime * 4f,
                drawShadow = quality.shadowEnabled
            )
        } else if (state.renderMode == RenderMode.MENU) {
            // Showcase hero standing on the map center
            drawSingleCharacter(
                x = map.menuTargetX, y = 0f, z = map.menuTargetZ + 2f, yaw = sin(menuTime * 0.8f) * 28f,
                charId = state.previewCharId,
                shirtHex = state.previewShirtHex,
                accessoryId = state.previewAccessoryId,
                isSeeker = false, crouching = false, moving = false, running = false,
                found = false, hidden = false, animPhase = menuTime * 2f,
                drawShadow = quality.shadowEnabled
            )
        } else {
            // Gameplay: render all players + active gadget VFX!
            val nowMs = System.currentTimeMillis()
            val scannerActive = nowMs < state.scannerActiveUntilMs
            val localCloaked = nowMs < state.cloakActiveUntilMs
            val turboActive = nowMs < state.turboActiveUntilMs
            val local = frameLocalPlayer

            for (p in state.players) {
                val alphaOverride = when {
                    p.found -> 0.40f
                    p.isLocal && localCloaked -> 0.42f
                    p.hiddenInSpot && !p.isLocal -> if (local?.role == "SEEKER") 0.16f else 0.65f
                    else -> 1f
                }
                drawSingleCharacter(
                    x = p.x, y = p.y, z = p.z, yaw = p.yaw,
                    charId = p.charId,
                    shirtHex = p.shirtColorHex,
                    accessoryId = p.accessoryId,
                    isSeeker = p.role == "SEEKER",
                    crouching = p.crouching,
                    moving = p.moving,
                    running = p.running,
                    found = p.found,
                    hidden = p.hiddenInSpot,
                    animPhase = p.animPhase,
                    drawShadow = quality.shadowEnabled,
                    alpha = alphaOverride
                )

                // Turbo golden ring under local player
                if (p.isLocal && turboActive) {
                    val pulse = 1.15f + sin(menuTime * 14f) * 0.22f
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, p.x, p.y + 0.08f, p.z)
                    Matrix.scaleM(modelMatrix, 0, pulse, 1f, pulse)
                    GLES20.glUniform3f(uTint, 1f, 0.85f, 0.15f)
                    drawMesh(ringMesh, 0.85f)
                    GLES20.glUniform3f(uTint, 1f, 1f, 1f)
                }

                // Scanner vertical glowing beacon beams visible for 2 seconds!
                if (scannerActive && !p.isLocal && !p.found && !(p.hiddenInSpot && p.role == "HIDER")) {
                    val isSeekerTarget = p.role == "SEEKER"
                    val pulse = 0.85f + sin(menuTime * 16f) * 0.25f
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
                    Matrix.scaleM(modelMatrix, 0, pulse, 1f, pulse)
                    if (isSeekerTarget) GLES20.glUniform3f(uTint, 1f, 0.25f, 0.4f)
                    else GLES20.glUniform3f(uTint, 0f, 0.92f, 1f)
                    GLES20.glDepthMask(false)
                    drawMesh(beaconMesh, 0.42f)
                    GLES20.glDepthMask(true)
                    GLES20.glUniform3f(uTint, 1f, 1f, 1f)
                }
            }

            // Decoy smoke cloud
            if (nowMs < state.decoyActiveUntilMs) {
                val puff = 0.92f + sin(menuTime * 7f) * 0.18f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, state.decoyX, 0.1f, state.decoyZ)
                Matrix.scaleM(modelMatrix, 0, puff, puff * 0.9f, puff)
                GLES20.glUniform3f(uTint, 0.85f, 0.95f, 1f)
                drawMesh(decoyCloudMesh, 0.58f)
                GLES20.glUniform3f(uTint, 1f, 1f, 1f)
            }
        }

        // Particles (confetti / dust puffs)
        if (quality.particlesEnabled && state.particles.isNotEmpty()) {
            for (pt in state.particles) {
                val r = ((pt.color shr 16) and 0xFF) / 255f
                val g = ((pt.color shr 8) and 0xFF) / 255f
                val b = (pt.color and 0xFF) / 255f
                val scale = (pt.life / pt.maxLife).coerceIn(0.2f, 1f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, pt.x, pt.y, pt.z)
                Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
                GLES20.glUniform3f(uTint, r, g, b)
                drawMesh(particleMesh, scale)
            }
            GLES20.glUniform3f(uTint, 1f, 1f, 1f)
        }
    }

    private fun drawSingleCharacter(
        x: Float, y: Float, z: Float, yaw: Float,
        charId: String, shirtHex: String, accessoryId: String,
        isSeeker: Boolean, crouching: Boolean, moving: Boolean, running: Boolean,
        found: Boolean, hidden: Boolean, animPhase: Float,
        drawShadow: Boolean, alpha: Float = 1f
    ) {
        val rig = CharacterMeshBuilder.getRig(charId, shirtHex, accessoryId)

        // Soft drop shadow
        if (drawShadow) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y + 0.02f, z)
            drawMesh(shadowDiscMesh, 0.34f * alpha)
        }

        // Seeker red pulsing aura ring on ground
        if (isSeeker && !found) {
            val pulse = 1.0f + sin(menuTime * 6f) * 0.14f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y + 0.04f, z)
            Matrix.scaleM(modelMatrix, 0, pulse, 1f, pulse)
            GLES20.glUniform3f(uTint, 1f, 0.3f, 0.43f)
            drawMesh(ringMesh, 0.85f)
            GLES20.glUniform3f(uTint, 1f, 1f, 1f)
        }

        val scaleY = if (hidden) 0.62f else if (crouching) 0.72f else 1.0f
        val bob = if (moving) sin(animPhase * 2f) * 0.055f else sin(menuTime * 3.2f) * 0.025f
        val swing = if (moving) sin(animPhase) * (if (running) 46f else 28f) else 0f
        val lean = if (running) 14f else if (crouching) 18f else 0f

        val baseMat = FloatArray(16)
        Matrix.setIdentityM(baseMat, 0)
        Matrix.translateM(baseMat, 0, x, y + bob, z)
        Matrix.rotateM(baseMat, 0, yaw, 0f, 1f, 0f)
        Matrix.scaleM(baseMat, 0, 1f, scaleY, 1f)

        // Legs
        drawPart(baseMat, rig.leg, -0.17f, 0.56f, 0f, swing, alpha)
        drawPart(baseMat, rig.leg, 0.17f, 0.56f, 0f, -swing, alpha)

        // Torso
        val torsoMat = FloatArray(16)
        Matrix.translateM(torsoMat, 0, baseMat, 0, 0f, 0.96f, 0f)
        Matrix.rotateM(torsoMat, 0, lean, 1f, 0f, 0f)
        System.arraycopy(torsoMat, 0, modelMatrix, 0, 16)
        drawMesh(rig.torso, alpha)

        // Arms
        drawPart(torsoMat, rig.arm, -0.44f, 0.28f, 0f, -swing, alpha)
        drawPart(torsoMat, rig.arm, 0.44f, 0.28f, 0f, swing, alpha)

        // Seeker magnifying wand in right hand
        if (isSeeker && !found) {
            val wandMat = FloatArray(16)
            Matrix.translateM(wandMat, 0, torsoMat, 0, 0.44f, 0.28f, 0f)
            Matrix.rotateM(wandMat, 0, swing - 25f, 1f, 0f, 0f)
            Matrix.translateM(wandMat, 0, 0f, -0.42f, 0.15f)
            System.arraycopy(wandMat, 0, modelMatrix, 0, 16)
            drawMesh(rig.seekerWand, 1f)
        }

        // Head
        val headMat = FloatArray(16)
        Matrix.translateM(headMat, 0, torsoMat, 0, 0f, 0.72f, 0f)
        System.arraycopy(headMat, 0, modelMatrix, 0, 16)
        drawMesh(rig.headAndDetails, alpha)

        // Accessory (attached relative to head!)
        rig.accessory?.let { accMesh ->
            System.arraycopy(headMat, 0, modelMatrix, 0, 16)
            drawMesh(accMesh, alpha)
        }

        // Animated Mythic Cosmic Aura for the 1,000,000-coin Celestial Archon skin!
        if (charId == "celestial_archon" && alpha > 0.25f) {
            val shimmer = 0.5f + 0.5f * sin(menuTime * 4.5f)
            // Radiant pulsing mandala ring on ground
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y + 0.05f, z)
            val groundPulse = 1.25f + sin(menuTime * 5f) * 0.16f
            Matrix.scaleM(modelMatrix, 0, groundPulse, 1f, groundPulse)
            GLES20.glUniform3f(uTint, 1f, 0.25f + shimmer * 0.6f, 0.9f)
            drawMesh(celestialRingMesh, 0.85f * alpha)

            // Rotating tilted inner gold ring
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y + 1.25f, z)
            Matrix.rotateM(modelMatrix, 0, menuTime * 55f, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, 28f, 1f, 0f, 0f)
            GLES20.glUniform3f(uTint, 1f, 0.86f, 0.15f)
            drawMesh(celestialRingMesh, 0.78f * alpha)

            // Counter-rotating outer cyan galaxy ring
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y + 1.35f, z)
            Matrix.rotateM(modelMatrix, 0, -menuTime * 42f, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, -32f, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, 1.24f, 1f, 1.24f)
            GLES20.glUniform3f(uTint, 0f, 0.95f, 1f)
            drawMesh(celestialRingMesh, 0.68f * alpha)

            // 4 orbiting star orbs around the Archon
            val orbColors = arrayOf(
                floatArrayOf(1f, 0.85f, 0.12f),
                floatArrayOf(0f, 0.96f, 1f),
                floatArrayOf(1f, 0.2f, 0.9f),
                floatArrayOf(1f, 1f, 1f)
            )
            for (k in 0 until 4) {
                val a = menuTime * 2.6f + k * 1.5708f
                val rad = 1.28f + sin(menuTime * 3.5f + k) * 0.12f
                val ox = x + cos(a) * rad
                val oz = z + sin(a) * rad
                val oy = y + 1.25f + sin(menuTime * 3.8f + k * 1.4f) * 0.42f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, ox, oy, oz)
                val os = 0.85f + sin(menuTime * 8f + k) * 0.25f
                Matrix.scaleM(modelMatrix, 0, os, os, os)
                val c = orbColors[k]
                GLES20.glUniform3f(uTint, c[0], c[1], c[2])
                drawMesh(celestialOrbMesh, 0.95f * alpha)
            }
            GLES20.glUniform3f(uTint, 1f, 1f, 1f)
        }
    }

    private fun drawPart(parent: FloatArray, mesh: GpuMesh, ox: Float, oy: Float, oz: Float, rotX: Float, alpha: Float) {
        Matrix.translateM(modelMatrix, 0, parent, 0, ox, oy, oz)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        drawMesh(mesh, alpha)
    }

    private fun drawMesh(mesh: GpuMesh, alpha: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform1f(uAlpha, alpha)

        val buf = mesh.buffer
        val stride = 9 * 4
        buf.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, buf)
        GLES20.glEnableVertexAttribArray(aPos)

        buf.position(3)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, buf)
        GLES20.glEnableVertexAttribArray(aNormal)

        buf.position(6)
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, stride, buf)
        GLES20.glEnableVertexAttribArray(aColor)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }
}
