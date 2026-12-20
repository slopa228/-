package com.example.engine3d

import com.example.audio.AudioEngine
import com.example.model.GameCatalog
import com.example.model.GraphicsQuality
import com.example.model.MapId
import com.example.model.PlayerRenderState
import com.example.model.RoomPlayer
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class RenderMode {
    MENU,
    CHARACTER_PREVIEW,
    GAMEPLAY
}

data class HudSnapshot(
    val phase: String = "WAITING", // WAITING, HIDING, SEEKING, FINISHED
    val remainingSec: Int = 300,
    val foundCount: Int = 0,
    val totalHiders: Int = 3,
    val localRole: String = "HIDER",
    val localFound: Boolean = false,
    val localHidden: Boolean = false,
    val localCrouching: Boolean = false,
    val localSprinting: Boolean = false,
    val stamina: Float = 1f,
    val nearHidingSpotLabel: String? = null,
    val canTagTargetName: String? = null,
    val nearestHiderDistance: Float = 99f,
    val nearestHiderAngleRad: Float = 0f,
    val radarDots: List<RadarDot> = emptyList(),
    val statusBanner: String? = null,
    val equippedGadgetId: String = "",
    val gadgetUsesLeft: Int = 0,
    val gadgetCooldownSec: Int = 0,
    val scannerActive: Boolean = false,
    val turboActive: Boolean = false,
    val cloakActive: Boolean = false,
    val compassActive: Boolean = false,
    val compassDistance: Float = 0f,
    val compassAngleRad: Float = 0f,
    val camYawDeg: Float = 0f
)

data class RadarDot(
    val dx: Float,
    val dz: Float,
    val isSeeker: Boolean,
    val isFound: Boolean,
    val isLocal: Boolean,
    val isDecoy: Boolean = false
)

class GameEngineState(private val audioEngine: AudioEngine) {
    @Volatile var renderMode: RenderMode = RenderMode.MENU
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM
    @Volatile var cameraSensitivity: Float = 1.0f

    @Volatile var activeMapId: MapId = MapId.SCHOOL
    @Volatile var worldMap: WorldMap = MapBuilder.build(MapId.SCHOOL)
    @Volatile var mapDirty: Boolean = false

    // Preview customization
    @Volatile var previewCharId: String = "fox"
    @Volatile var previewShirtHex: String = "#FF6B35"
    @Volatile var previewAccessoryId: String = "none"
    @Volatile var previewYaw: Float = 25f

    // Player input controls (updated from Compose UI thread)
    @Volatile var joyX: Float = 0f
    @Volatile var joyY: Float = 0f
    @Volatile var sprintHeld: Boolean = false
    @Volatile var crouchToggled: Boolean = false
    @Volatile private var jumpRequested: Boolean = false
    @Volatile private var interactRequested: Boolean = false

    // Third-person camera orbit (smoothed toward targets)
    @Volatile var camYaw: Float = 0f
    @Volatile var camPitch: Float = 24f
    @Volatile private var targetCamYaw: Float = 0f
    @Volatile private var targetCamPitch: Float = 24f
    @Volatile private var targetPreviewYaw: Float = 25f

    // Special ~5000-coin gadget runtime state
    @Volatile var equippedGadgetId: String = ""
    @Volatile var gadgetUsesLeft: Int = 0
    @Volatile var gadgetCooldownSec: Float = 0f
    @Volatile var scannerActiveUntilMs: Long = 0L
    @Volatile var turboActiveUntilMs: Long = 0L
    @Volatile var cloakActiveUntilMs: Long = 0L
    @Volatile var compassActiveUntilMs: Long = 0L
    @Volatile var decoyActiveUntilMs: Long = 0L
    @Volatile var decoyX: Float = 0f
    @Volatile var decoyZ: Float = 0f

    // Match state
    val players = java.util.concurrent.CopyOnWriteArrayList<PlayerRenderState>()
    @Volatile var phase: String = "WAITING"
    @Volatile var phaseEndsAtMs: Long = 0L
    @Volatile var seekerUid: String = ""
    @Volatile var localUid: String = ""
    @Volatile var roundNumber: Int = 1
    @Volatile var winnerSide: String = ""

    // Particle bursts (x, y, z, vx, vy, vz, life, color)
    val particles = java.util.concurrent.CopyOnWriteArrayList<Particle>()

    // Callback to sync local player / tag events to Firestore
    var onLocalTagPlayer: ((targetUid: String, isBot: Boolean) -> Unit)? = null
    var onRoundFinished: ((winnerSide: String, foundCount: Int, totalHiders: Int) -> Unit)? = null
    var onPhaseChangedToSeeking: (() -> Unit)? = null

    private var stamina: Float = 1f
    private var sprintExhausted: Boolean = false
    private var stepTimer: Float = 0f
    private var turboTrailTimer: Float = 0f
    private var decoySmokeTimer: Float = 0f
    private var lastCountdownSec: Int = -1
    private var roundEndFired: Boolean = false
    private val botTargets = mutableMapOf<String, Pair<Float, Float>>()
    private val botDecisionTimer = mutableMapOf<String, Float>()
    private val botChosenSpot = mutableMapOf<String, Int>()
    private val botVisitedSpots = mutableMapOf<String, MutableList<Int>>()
    private val botLastPos = mutableMapOf<String, Pair<Float, Float>>()
    private val botStuckTimer = mutableMapOf<String, Float>()
    private val botDetourTimer = mutableMapOf<String, Float>()
    private val botDetourSign = mutableMapOf<String, Float>()
    private val botPauseTimer = mutableMapOf<String, Float>()
    private val botLastSeenPos = mutableMapOf<String, Triple<Float, Float, Long>>()
    private val localTaggedUids = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private var localHidingBanner: String? = null
    private var bannerTimer: Float = 0f

    @Volatile var hudSnapshot: HudSnapshot = HudSnapshot()

    fun isLocalCloaked(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs < cloakActiveUntilMs

    fun resetGadgetForNewRound() {
        val def = GameCatalog.specialItemById(equippedGadgetId)
        gadgetUsesLeft = if (def != null && def.maxUsesPerRound > 0) def.maxUsesPerRound else 0
        gadgetCooldownSec = 0f
        scannerActiveUntilMs = 0L
        turboActiveUntilMs = 0L
        cloakActiveUntilMs = 0L
        compassActiveUntilMs = 0L
        decoyActiveUntilMs = 0L
    }

    fun activateGadget(): Boolean {
        if (phase != "HIDING" && phase != "SEEKING") return false
        val def = GameCatalog.specialItemById(equippedGadgetId) ?: return false
        val lp = localPlayer() ?: return false
        if (lp.found) return false

        if (def.maxUsesPerRound > 0) {
            if (gadgetUsesLeft <= 0) return false
            gadgetUsesLeft -= 1
        } else {
            if (gadgetCooldownSec > 0f) return false
            gadgetCooldownSec = def.cooldownSec.toFloat()
        }

        val now = System.currentTimeMillis()
        when (def.id) {
            "gadget_scanner" -> {
                scannerActiveUntilMs = now + def.durationSec * 1000L
                audioEngine.playHorn()
                showBanner("📡 СКАНЕР: Все игроки видны 2 сек.!")
                spawnBurst(lp.x, lp.y + 0.6f, lp.z, 0xFF00E5FF.toInt(), 16)
            }
            "gadget_turbo" -> {
                turboActiveUntilMs = now + def.durationSec * 1000L
                stamina = 1f
                audioEngine.playJump()
                showBanner("⚡ ТУРБО: +35% скорости на 4 сек.!")
                spawnBurst(lp.x, lp.y, lp.z, 0xFFFACC15.toInt(), 14)
            }
            "gadget_cloak" -> {
                cloakActiveUntilMs = now + def.durationSec * 1000L
                audioEngine.playHide()
                showBanner("🫧 НЕВИДИМОСТЬ на 4 сек.!")
                spawnBurst(lp.x, lp.y + 0.4f, lp.z, 0xFFA855F7.toInt(), 16)
            }
            "gadget_decoy" -> {
                decoyActiveUntilMs = now + def.durationSec * 1000L
                decoyX = lp.x
                decoyZ = lp.z
                audioEngine.playHide()
                showBanner("💨 ПРИМАНКА установлена на 5 сек.!")
                spawnBurst(decoyX, lp.y + 0.5f, decoyZ, 0xFFE2E8F0.toInt(), 22)
            }
            "gadget_compass" -> {
                compassActiveUntilMs = now + def.durationSec * 1000L
                audioEngine.playClick()
                showBanner("🧭 ЭХО-КОМПАС активен (3 сек.)!")
                spawnBurst(lp.x, lp.y + 0.5f, lp.z, 0xFFFF6B35.toInt(), 12)
            }
        }
        return true
    }

    fun applyRemoteRoundFinished(winner: String) {
        roundEndFired = true
        phase = "FINISHED"
        winnerSide = winner
    }

    fun setMap(mapId: MapId) {
        if (activeMapId == mapId) return
        activeMapId = mapId
        mapDirty = true
    }

    fun rebuildMapIfNeeded() {
        if (mapDirty) {
            worldMap = MapBuilder.build(activeMapId)
            mapDirty = false
        }
    }

    fun requestJump() {
        jumpRequested = true
    }

    fun toggleCrouch() {
        crouchToggled = !crouchToggled
        audioEngine.playClick()
    }

    fun requestInteract() {
        interactRequested = true
    }

    fun addCameraDrag(dx: Float, dy: Float) {
        val clampedDx = dx.coerceIn(-90f, 90f)
        val clampedDy = dy.coerceIn(-90f, 90f)
        val sens = 0.17f * cameraSensitivity
        if (renderMode == RenderMode.CHARACTER_PREVIEW) {
            targetPreviewYaw = (targetPreviewYaw + clampedDx * 0.55f) % 360f
        } else {
            targetCamYaw = (targetCamYaw - clampedDx * sens) % 360f
            targetCamPitch = (targetCamPitch + clampedDy * sens * 0.68f).coerceIn(10f, 58f)
        }
    }

    fun setupMatchPlayers(
        localUserUid: String,
        localName: String,
        localCharId: String,
        localShirtHex: String,
        localAccessoryId: String,
        remotePlayers: List<RoomPlayer>,
        assignedSeekerUid: String,
        includeBots: Boolean,
        targetPlayerCount: Int = 6
    ) {
        rebuildMapIfNeeded()
        localUid = localUserUid
        seekerUid = assignedSeekerUid
        roundEndFired = false
        crouchToggled = false
        sprintHeld = false
        stamina = 1f
        sprintExhausted = false
        particles.clear()
        botTargets.clear()
        botDecisionTimer.clear()
        botChosenSpot.clear()
        botVisitedSpots.clear()
        botLastPos.clear()
        botStuckTimer.clear()
        botDetourTimer.clear()
        botDetourSign.clear()
        botPauseTimer.clear()
        botLastSeenPos.clear()
        localTaggedUids.clear()
        resetGadgetForNewRound()

        val list = mutableListOf<PlayerRenderState>()
        val spawns = worldMap.hiderSpawns.shuffled()
        var spawnIdx = 0

        fun nextHiderSpawn(): SpawnPoint {
            val sp = spawns[spawnIdx % spawns.size]
            spawnIdx++
            return sp
        }

        // Add local player
        val localRole = if (localUserUid == assignedSeekerUid) "SEEKER" else "HIDER"
        val localSpawn = if (localRole == "SEEKER") worldMap.seekerSpawn else nextHiderSpawn()
        list += PlayerRenderState(
            uid = localUserUid,
            displayName = localName,
            charId = localCharId,
            shirtColorHex = localShirtHex,
            accessoryId = localAccessoryId,
            role = localRole,
            isBot = false,
            isLocal = true,
            found = false,
            hiddenInSpot = false,
            crouching = false,
            moving = false,
            running = false,
            x = localSpawn.x, y = localSpawn.y, z = localSpawn.z, yaw = localSpawn.yaw
        )
        camYaw = localSpawn.yaw + 180f
        targetCamYaw = camYaw
        targetCamPitch = 24f
        camPitch = 24f

        // Add human remote players
        remotePlayers.filter { it.userId != localUserUid }.forEach { rp ->
            val role = if (rp.userId == assignedSeekerUid) "SEEKER" else "HIDER"
            val sp = if (role == "SEEKER") worldMap.seekerSpawn else nextHiderSpawn()
            list += PlayerRenderState(
                uid = rp.userId,
                displayName = rp.displayName,
                charId = rp.charId,
                shirtColorHex = rp.shirtColorHex,
                accessoryId = rp.accessoryId,
                role = role,
                isBot = false,
                isLocal = false,
                found = rp.found,
                hiddenInSpot = rp.hiddenInSpot,
                crouching = rp.crouching,
                moving = rp.moving,
                running = rp.running,
                x = if (rp.posX != 0.0) rp.posX.toFloat() else sp.x,
                y = rp.posY.toFloat(),
                z = if (rp.posZ != 0.0) rp.posZ.toFloat() else sp.z,
                yaw = rp.yaw.toFloat()
            )
        }

        // Fill with smart cartoon bots if requested so match always feels lively (4-12 players!)
        if (includeBots) {
            val botNames = listOf("Максим", "Лиза", "Артём", "Соня", "Егор", "Мия", "Данил", "Кира", "Лев", "Алиса", "Тимур")
            val needed = (targetPlayerCount - list.size).coerceAtLeast(0).coerceAtMost(11)
            for (i in 0 until needed) {
                val botUid = "bot_$i"
                val botChar = GameCatalog.characters[(i * 2 + roundNumber) % GameCatalog.characters.size]
                val botColor = GameCatalog.shirtColors[(i * 3) % GameCatalog.shirtColors.size].hex
                val botAcc = GameCatalog.accessories[(i % GameCatalog.accessories.size)].id
                val role = if (botUid == assignedSeekerUid) "SEEKER" else "HIDER"
                val sp = if (role == "SEEKER") worldMap.seekerSpawn else nextHiderSpawn()
                list += PlayerRenderState(
                    uid = botUid,
                    displayName = botNames[i % botNames.size],
                    charId = botChar.id,
                    shirtColorHex = botColor,
                    accessoryId = botAcc,
                    role = role,
                    isBot = true,
                    isLocal = false,
                    found = false,
                    hiddenInSpot = false,
                    crouching = false,
                    moving = false,
                    running = false,
                    x = sp.x, y = sp.y, z = sp.z, yaw = sp.yaw
                )
            }
        }

        players.clear()
        players.addAll(list)
        lastCountdownSec = -1
        showBanner(if (localRole == "SEEKER") "Ты ИСКАТЕЛЬ! Жди 20 сек." else "ПРЯЧЬСЯ! У тебя 20 сек.")
    }

    fun applyRemoteSnapshots(remotePlayers: List<RoomPlayer>) {
        val byId = remotePlayers.associateBy { it.userId }
        val activeSeekOrEnd = phase == "SEEKING" || phase == "FINISHED"
        for (idx in players.indices) {
            val p = players[idx]
            if (p.isBot) continue
            val rp = byId[p.uid] ?: continue

            if (p.isLocal) {
                // Critical: accept seeker's `found = true` on our OWN player!
                if (activeSeekOrEnd && rp.found && !p.found) {
                    localTaggedUids.add(p.uid)
                    crouchToggled = false
                    sprintHeld = false
                    joyX = 0f
                    joyY = 0f
                    players[idx] = p.copy(
                        found = true,
                        hiddenInSpot = false,
                        crouching = false,
                        moving = false,
                        running = false
                    )
                    audioEngine.playCatch()
                    spawnBurst(p.x, p.y, p.z, 0xFFFF4D6D.toInt(), 18)
                    showBanner("Тебя поймал искатель!")
                }
                continue
            }

            val mergedFound = if (activeSeekOrEnd) {
                p.found || rp.found || localTaggedUids.contains(p.uid)
            } else {
                false
            }
            if (mergedFound && !p.found) {
                localTaggedUids.add(p.uid)
            }
            val mergedRole = if (phase == "HIDING" || phase == "WAITING") rp.role else p.role
            players[idx] = p.copy(
                role = mergedRole,
                found = mergedFound,
                hiddenInSpot = if (mergedFound) false else rp.hiddenInSpot,
                crouching = if (mergedFound) false else rp.crouching,
                moving = if (mergedFound) false else rp.moving,
                running = if (mergedFound) false else rp.running,
                targetX = rp.posX.toFloat(),
                targetY = rp.posY.toFloat(),
                targetZ = rp.posZ.toFloat(),
                targetYaw = rp.yaw.toFloat(),
                x = p.x, y = p.y, z = p.z, yaw = p.yaw, animPhase = p.animPhase
            )
        }
    }

    fun localPlayer(): PlayerRenderState? = players.firstOrNull { it.isLocal }

    fun spawnBurst(x: Float, y: Float, z: Float, color: Int, count: Int = 14) {
        if (!graphicsQuality.particlesEnabled) return
        repeat(count) {
            val angle = Random.nextFloat() * 6.283f
            val speed = 1.5f + Random.nextFloat() * 4.2f
            particles += Particle(
                x = x, y = y + 0.8f, z = z,
                vx = cos(angle) * speed,
                vy = 2.5f + Random.nextFloat() * 4.0f,
                vz = sin(angle) * speed,
                life = 0.7f + Random.nextFloat() * 0.5f,
                maxLife = 1.2f,
                color = color
            )
        }
    }

    fun showBanner(text: String) {
        localHidingBanner = text
        bannerTimer = 3.2f
    }

    fun step(dtRaw: Float) {
        rebuildMapIfNeeded()
        val dt = dtRaw.coerceIn(0.001f, 0.05f)

        // Update particles
        val deadParticles = mutableListOf<Particle>()
        for (pt in particles) {
            pt.life -= dt
            if (pt.life <= 0f) {
                deadParticles += pt
            } else {
                pt.x += pt.vx * dt
                pt.y += pt.vy * dt
                pt.z += pt.vz * dt
                pt.vy -= 9.8f * dt
                if (pt.y < 0.05f) { pt.y = 0.05f; pt.vy *= -0.35f }
            }
        }
        if (deadParticles.isNotEmpty()) particles.removeAll(deadParticles.toSet())

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) localHidingBanner = null
        }

        if (renderMode != RenderMode.GAMEPLAY) {
            targetPreviewYaw = (targetPreviewYaw + dt * 16f) % 360f
            previewYaw = lerpAngleDeg(previewYaw, targetPreviewYaw, (dt * 12f).coerceAtMost(1f))
            return
        }

        // Frame-rate-independent smooth camera orbit interpolation for silky mobile feel
        val camLerp = (1f - kotlin.math.exp(-16f * dt)).coerceIn(0f, 1f)
        camYaw = lerpAngleDeg(camYaw, targetCamYaw, camLerp)
        camPitch += (targetCamPitch - camPitch) * camLerp

        // Update gadget cooldown
        if (gadgetCooldownSec > 0f) {
            gadgetCooldownSec = (gadgetCooldownSec - dt).coerceAtLeast(0f)
        }

        val nowMs = System.currentTimeMillis()
        var remainingMs = (phaseEndsAtMs - nowMs).coerceAtLeast(0L)
        var remainingSec = ((remainingMs + 999L) / 1000L).toInt()
        var justEnteredSeeking = false

        // Countdown audio ticks
        if (phase == "HIDING" && remainingSec in 1..5 && remainingSec != lastCountdownSec) {
            lastCountdownSec = remainingSec
            audioEngine.playTick()
        }
        if (phase == "HIDING" && remainingMs <= 0L) {
            phase = "SEEKING"
            phaseEndsAtMs = nowMs + 300_000L // 5 minutes!
            remainingMs = 300_000L
            remainingSec = 300
            justEnteredSeeking = true
            audioEngine.playHorn()
            showBanner("ПОИСКИ НАЧАЛИСЬ!")
            onPhaseChangedToSeeking?.invoke()
        }

        val local = localPlayer()
        var nearSpotLabel: String? = null
        var canTagName: String? = null

        // Step local player physics
        if (local != null) {
            val seekerFrozen = (local.role == "SEEKER" && phase == "HIDING")
            val turboActive = nowMs < turboActiveUntilMs
            val moveMag = sqrt(joyX * joyX + joyY * joyY).coerceAtMost(1f)
            val canRun = !sprintExhausted || turboActive
            val wantsRun = (sprintHeld || turboActive) && canRun && !crouchToggled && !local.hiddenInSpot && !local.found && moveMag > 0.25f

            if (wantsRun && !turboActive) {
                stamina = (stamina - dt * 0.24f).coerceAtLeast(0f)
                if (stamina <= 0.02f) sprintExhausted = true
            } else {
                stamina = (stamina + dt * 0.24f).coerceAtMost(1f)
                if (stamina >= 0.30f) sprintExhausted = false
            }

            val baseSpeed = when {
                seekerFrozen || local.hiddenInSpot || local.found -> 0f
                crouchToggled -> 3.0f
                wantsRun -> 8.2f
                local.role == "SEEKER" -> 6.9f
                else -> 5.8f
            }
            val speed = if (turboActive && baseSpeed > 0f) baseSpeed * 1.35f else baseSpeed

            // World-space movement relative to camera yaw
            val camRad = Math.toRadians(camYaw.toDouble()).toFloat()
            val forwardX = -sin(camRad)
            val forwardZ = -cos(camRad)
            val rightX = cos(camRad)
            val rightZ = -sin(camRad)
            val inputX = rightX * joyX + forwardX * (-joyY)
            val inputZ = rightZ * joyX + forwardZ * (-joyY)
            val inputLen = sqrt(inputX * inputX + inputZ * inputZ)
            val moving = inputLen > 0.08f && speed > 0f

            if (moving) {
                val nx = inputX / inputLen
                val nz = inputZ / inputLen
                val moveDist = speed * moveMag * dt
                val targetX = local.x + nx * moveDist
                val targetZ = local.z + nz * moveDist
                val resolved = resolveCollision(local.x, local.y, local.z, targetX, targetZ, 0.45f)
                local.x = resolved.first
                local.z = resolved.second
                val desiredYaw = Math.toDegrees(atan2(nx.toDouble(), nz.toDouble())).toFloat()
                local.yaw = lerpAngleDeg(local.yaw, desiredYaw, (dt * 14f).coerceAtMost(1f))
                local.animPhase += dt * (if (wantsRun) 13.5f else if (crouchToggled) 5f else 9f)
                stepTimer += dt
                if (stepTimer > (if (wantsRun) 0.25f else 0.38f) && local.onGround && !crouchToggled) {
                    stepTimer = 0f
                    audioEngine.playStep()
                }
                if (turboActive) {
                    turboTrailTimer += dt
                    if (turboTrailTimer > 0.08f) {
                        turboTrailTimer = 0f
                        spawnBurst(local.x, local.y - 0.1f, local.z, 0xFFFACC15.toInt(), 2)
                    }
                }
            }
            if (nowMs < decoyActiveUntilMs) {
                decoySmokeTimer += dt
                if (decoySmokeTimer > 0.25f) {
                    decoySmokeTimer = 0f
                    spawnBurst(decoyX, 0.1f, decoyZ, 0xFFE2E8F0.toInt(), 3)
                }
            }

            // Gravity & Jump
            if (jumpRequested) {
                jumpRequested = false
                if (local.onGround && !seekerFrozen && !local.hiddenInSpot && !local.found) {
                    local.vy = 8.4f
                    local.onGround = false
                    crouchToggled = false
                    audioEngine.playJump()
                    spawnBurst(local.x, local.y - 0.5f, local.z, 0xFFE2E8F0.toInt(), 6)
                }
            }

            local.vy -= 21f * dt
            local.y += local.vy * dt
            val groundY = worldMap.groundHeightAt(local.x, local.z, local.y)
            if (local.y <= groundY) {
                local.y = groundY
                local.vy = 0f
                local.onGround = true
            } else {
                local.onGround = false
            }

            // Conveyor push
            for (conv in worldMap.conveyors) {
                if (abs(local.x - conv.cx) < conv.length * 0.5f && abs(local.z - conv.cz) < conv.width * 0.65f && local.y >= conv.y - 0.2f && local.y <= conv.y + 0.5f) {
                    local.x = (local.x + conv.speed * dt).coerceIn(-worldMap.halfWidth + 1.5f, worldMap.halfWidth - 1.5f)
                }
            }

            // Update local flags without clobbering a concurrent remote `found = true` update
            val idx = players.indexOfFirst { it.isLocal }
            if (idx >= 0) {
                val latest = players[idx]
                val isFoundNow = latest.found || local.found || (phase != "HIDING" && phase != "WAITING" && localTaggedUids.contains(local.uid))
                players[idx] = local.copy(
                    found = isFoundNow,
                    hiddenInSpot = if (isFoundNow) false else latest.hiddenInSpot,
                    moving = if (isFoundNow) false else moving,
                    running = if (isFoundNow) false else wantsRun,
                    crouching = if (isFoundNow) false else crouchToggled
                )
            }

            // Hiding spot & Tagging interactions
            val updatedLocal = players.firstOrNull { it.isLocal } ?: local
            if (updatedLocal.role == "HIDER" && !updatedLocal.found) {
                val nearestSpot = worldMap.hidingSpots.minByOrNull { distSq(updatedLocal.x, updatedLocal.z, it.x, it.z) }
                if (nearestSpot != null && distSq(updatedLocal.x, updatedLocal.z, nearestSpot.x, nearestSpot.z) < 5.8f) {
                    nearSpotLabel = if (updatedLocal.hiddenInSpot) "Выйти" else "Спрятаться (${nearestSpot.labelRu})"
                }
                if (interactRequested) {
                    interactRequested = false
                    if (updatedLocal.hiddenInSpot) {
                        setLocalHidden(false, -1)
                        audioEngine.playHide()
                    } else if (nearestSpot != null && distSq(updatedLocal.x, updatedLocal.z, nearestSpot.x, nearestSpot.z) < 5.8f) {
                        setLocalHidden(true, nearestSpot.id)
                        audioEngine.playHide()
                        spawnBurst(updatedLocal.x, updatedLocal.y, updatedLocal.z, 0xFF00E5FF.toInt(), 8)
                    }
                }
            } else if (updatedLocal.role == "SEEKER" && phase == "SEEKING") {
                val taggable = players.filter { it.role == "HIDER" && !it.found }
                    .minByOrNull { distSq(updatedLocal.x, updatedLocal.z, it.x, it.z) }
                if (taggable != null) {
                    val d = sqrt(distSq(updatedLocal.x, updatedLocal.z, taggable.x, taggable.z))
                    if (d < 3.6f) {
                        canTagName = taggable.displayName
                        if (interactRequested || d < 1.85f) {
                            interactRequested = false
                            tagPlayer(taggable.uid)
                        }
                    } else if (interactRequested) {
                        interactRequested = false
                    }
                } else {
                    interactRequested = false
                }
            } else {
                interactRequested = false
            }
        }

        // Smooth remote players & update AI bots
        for (i in players.indices) {
            val p = players[i]
            if (p.isLocal) continue
            if (!p.isBot) {
                p.x += (p.targetX - p.x) * (dt * 10f).coerceAtMost(1f)
                p.y += (p.targetY - p.y) * (dt * 10f).coerceAtMost(1f)
                p.z += (p.targetZ - p.z) * (dt * 10f).coerceAtMost(1f)
                p.yaw = lerpAngleDeg(p.yaw, p.targetYaw, (dt * 12f).coerceAtMost(1f))
                if (p.moving) p.animPhase += dt * (if (p.running) 12f else 8f)
            } else {
                stepBot(i, p, dt)
            }
        }

        // Evaluate win/loss conditions
        val hiders = players.filter { it.role == "HIDER" }
        val foundCount = hiders.count { it.found }
        val totalHiders = hiders.size.coerceAtLeast(1)

        if (!roundEndFired && phase == "SEEKING" && !justEnteredSeeking) {
            if (foundCount >= totalHiders) {
                finishRound("SEEKER", foundCount, totalHiders)
            } else if (remainingMs <= 0L) {
                finishRound("HIDERS", foundCount, totalHiders)
            }
        }

        // Build HUD radar snapshot
        val lp = localPlayer()
        val scannerActive = nowMs < scannerActiveUntilMs
        val turboActive = nowMs < turboActiveUntilMs
        val cloakActive = nowMs < cloakActiveUntilMs
        val compassActive = nowMs < compassActiveUntilMs
        val decoyActive = nowMs < decoyActiveUntilMs

        // Only compute target distance/angle while the paid Echo Compass gadget is actively triggered!
        var compassDist = 99f
        var compassAngle = 0f
        if (lp != null && compassActive) {
            val candidates = if (lp.role == "SEEKER") {
                players.filter { it.role == "HIDER" && !it.found }
            } else {
                players.filter { it.role == "SEEKER" }
            }
            val nearest = candidates.minByOrNull { distSq(lp.x, lp.z, it.x, it.z) }
            if (nearest != null) {
                compassDist = sqrt(distSq(lp.x, lp.z, nearest.x, nearest.z))
                compassAngle = atan2(nearest.x - lp.x, nearest.z - lp.z)
            }
        }

        // Mini-radar: NO passive seeker proximity dots! Only Scanner reveals hidden hiders for 2s.
        val dots = if (lp != null && !(lp.role == "SEEKER" && phase == "HIDING")) {
            val list = players.mapNotNull { p ->
                val dx = (p.x - lp.x) / (worldMap.halfWidth * 1.1f)
                val dz = (p.z - lp.z) / (worldMap.halfDepth * 1.1f)
                val cloakedRemote = !p.isLocal && p.hiddenInSpot && p.role == "HIDER" && scannerActive
                val show = p.isLocal ||
                    p.role == "SEEKER" ||
                    p.found ||
                    (scannerActive && !cloakedRemote)
                if (show) RadarDot(dx.coerceIn(-1f, 1f), dz.coerceIn(-1f, 1f), p.role == "SEEKER", p.found, p.isLocal)
                else null
            }.toMutableList()
            if (decoyActive) {
                val dx = (decoyX - lp.x) / (worldMap.halfWidth * 1.1f)
                val dz = (decoyZ - lp.z) / (worldMap.halfDepth * 1.1f)
                list += RadarDot(dx.coerceIn(-1f, 1f), dz.coerceIn(-1f, 1f), false, false, false, isDecoy = true)
            }
            list
        } else emptyList()

        val gadgetDef = GameCatalog.specialItemById(equippedGadgetId)
        val cdDisplay = if (gadgetDef != null && gadgetDef.maxUsesPerRound == 0) {
            kotlin.math.ceil(gadgetCooldownSec.toDouble()).toInt().coerceAtLeast(0)
        } else 0

        hudSnapshot = HudSnapshot(
            phase = phase,
            remainingSec = remainingSec,
            foundCount = foundCount,
            totalHiders = totalHiders,
            localRole = lp?.role ?: "HIDER",
            localFound = lp?.found ?: false,
            localHidden = lp?.hiddenInSpot ?: false,
            localCrouching = crouchToggled,
            localSprinting = lp?.running ?: false,
            stamina = stamina,
            nearHidingSpotLabel = nearSpotLabel,
            canTagTargetName = canTagName,
            nearestHiderDistance = 99f,
            nearestHiderAngleRad = 0f,
            radarDots = dots,
            statusBanner = localHidingBanner,
            equippedGadgetId = equippedGadgetId,
            gadgetUsesLeft = gadgetUsesLeft,
            gadgetCooldownSec = cdDisplay,
            scannerActive = scannerActive,
            turboActive = turboActive,
            cloakActive = cloakActive,
            compassActive = compassActive,
            compassDistance = compassDist,
            compassAngleRad = compassAngle,
            camYawDeg = camYaw
        )
    }

    private fun setLocalHidden(hidden: Boolean, spotId: Int) {
        val lp = localPlayer() ?: return
        val idx = players.indexOf(lp)
        if (idx >= 0) {
            players[idx] = lp.copy(hiddenInSpot = hidden, hideSpotId = spotId, crouching = hidden)
            crouchToggled = hidden
        }
    }

    fun tagPlayer(targetUid: String) {
        val idx = players.indexOfFirst { it.uid == targetUid }
        if (idx < 0) return
        val target = players[idx]
        if (target.found) return
        localTaggedUids.add(targetUid)
        players[idx] = target.copy(found = true, hiddenInSpot = false, moving = false, running = false)
        cloakActiveUntilMs = 0L // tagging reveals cloaked seeker
        audioEngine.playCatch()
        spawnBurst(target.x, target.y, target.z, 0xFFFFC107.toInt(), 20)
        spawnBurst(target.x, target.y + 0.3f, target.z, 0xFFFF4D6D.toInt(), 12)
        showBanner("Найден: ${target.displayName}!")
        onLocalTagPlayer?.invoke(targetUid, target.isBot)
    }

    private fun finishRound(winner: String, foundCount: Int, totalHiders: Int) {
        roundEndFired = true
        phase = "FINISHED"
        winnerSide = winner
        val lp = localPlayer()
        val won = (winner == "SEEKER" && lp?.role == "SEEKER") || (winner == "HIDERS" && lp?.role == "HIDER")
        if (won) audioEngine.playWin() else audioEngine.playLose()
        onRoundFinished?.invoke(winner, foundCount, totalHiders)
    }

    private fun stepBot(idx: Int, bot: PlayerRenderState, dt: Float) {
        if (bot.found || (bot.role == "SEEKER" && phase == "HIDING")) {
            if (bot.moving) players[idx] = bot.copy(moving = false, running = false)
            return
        }

        val nowMs = System.currentTimeMillis()
        val pauseLeft = (botPauseTimer[bot.uid] ?: 0f) - dt
        if (pauseLeft > 0f) {
            botPauseTimer[bot.uid] = pauseLeft
            if (bot.role == "SEEKER") {
                // Glance around while inspecting a hiding spot
                val scanYaw = (bot.yaw + dt * 110f) % 360f
                players[idx] = bot.copy(moving = false, running = false, yaw = scanYaw)
                // Still catch anyone right next to the seeker while scanning
                checkBotSeekerTag(bot)
            } else if (bot.moving) {
                players[idx] = bot.copy(moving = false, running = false)
            }
            return
        }

        val seeker = players.firstOrNull { it.role == "SEEKER" }
        val spots = worldMap.hidingSpots
        var tx = botTargets[bot.uid]?.first ?: bot.x
        var tz = botTargets[bot.uid]?.second ?: bot.z
        var sprinting = false

        if (bot.role == "HIDER") {
            val seekerDistSq = if (seeker != null) distSq(bot.x, bot.z, seeker.x, seeker.z) else 9999f
            val seekerCanSee = seeker != null && phase == "SEEKING" && seekerDistSq < 196f && hasLineOfSight(seeker.x, seeker.z, bot.x, bot.z)
            val threatened = seeker != null && phase == "SEEKING" && (
                (!bot.hiddenInSpot && seekerDistSq < 68f) ||
                (bot.hiddenInSpot && seekerDistSq < 18f && seekerCanSee)
            )

            // If safely hidden and not threatened, stay quiet in cover!
            if (bot.hiddenInSpot && !threatened && phase == "SEEKING") {
                // Very small chance to relocate later if seeker is far away
                val dTimer = (botDecisionTimer[bot.uid] ?: 12f) - dt
                if (dTimer <= 0f) {
                    botDecisionTimer[bot.uid] = 14f + Random.nextFloat() * 14f
                    if (Random.nextFloat() < 0.25f && seekerDistSq > 160f) {
                        val nextSpot = pickSmartHiderSpot(bot, seeker)
                        if (nextSpot != null) {
                            botChosenSpot[bot.uid] = nextSpot.id
                            botTargets[bot.uid] = spotStandPoint(nextSpot)
                        }
                    }
                } else {
                    botDecisionTimer[bot.uid] = dTimer
                }
                if (bot.moving) players[idx] = bot.copy(moving = false, running = false, crouching = true, hiddenInSpot = true)
                return
            }

            if (threatened && seeker != null) {
                // Smart flee: pick a distant hiding spot in the opposite hemisphere from the seeker!
                sprinting = true
                val dTimer = (botDecisionTimer[bot.uid] ?: 0f) - dt
                if (dTimer <= 0f || distSq(bot.x, bot.z, tx, tz) < 3.5f) {
                    botDecisionTimer[bot.uid] = 1.4f + Random.nextFloat() * 0.8f
                    val fleeSpot = pickSmartHiderSpot(bot, seeker, preferFarFrom = seeker)
                    if (fleeSpot != null) {
                        botChosenSpot[bot.uid] = fleeSpot.id
                        val sp = spotStandPoint(fleeSpot)
                        tx = sp.first; tz = sp.second
                    } else {
                        val dirX = bot.x - seeker.x
                        val dirZ = bot.z - seeker.z
                        val len = sqrt(dirX * dirX + dirZ * dirZ).coerceAtLeast(0.1f)
                        tx = (bot.x + dirX / len * 10f).coerceIn(-worldMap.halfWidth + 2f, worldMap.halfWidth - 2f)
                        tz = (bot.z + dirZ / len * 10f).coerceIn(-worldMap.halfDepth + 2f, worldMap.halfDepth - 2f)
                    }
                    botTargets[bot.uid] = tx to tz
                } else {
                    botDecisionTimer[bot.uid] = dTimer
                }
            } else {
                // Pick an unclaimed hiding spot far from the seeker spawn
                val chosenId = botChosenSpot[bot.uid]
                val chosenSpot = spots.firstOrNull { it.id == chosenId }
                if (chosenSpot == null || !botTargets.containsKey(bot.uid)) {
                    val best = pickSmartHiderSpot(bot, seeker, preferFarFrom = seeker)
                    if (best != null) {
                        botChosenSpot[bot.uid] = best.id
                        val sp = spotStandPoint(best)
                        tx = sp.first; tz = sp.second
                        botTargets[bot.uid] = tx to tz
                    }
                }
                val distToTarget = sqrt(distSq(bot.x, bot.z, tx, tz))
                if (distToTarget < 1.9f && chosenSpot != null) {
                    // Duck smoothly into the hiding spot!
                    val hideYaw = Math.toDegrees(atan2((bot.x - chosenSpot.x).toDouble(), (bot.z - chosenSpot.z).toDouble())).toFloat()
                    players[idx] = bot.copy(moving = false, running = false, crouching = true, hiddenInSpot = true, hideSpotId = chosenSpot.id, yaw = hideYaw)
                    botDecisionTimer[bot.uid] = 16f + Random.nextFloat() * 14f
                    return
                }
            }
        } else {
            // === SMART BOT SEEKER ===
            val visited = botVisitedSpots.getOrPut(bot.uid) { mutableListOf() }

            // 1. Scan for hiders with realistic Line-Of-Sight
            val visibleTarget = players
                .filter { it.role == "HIDER" && !it.found }
                .mapNotNull { h ->
                    val dSq = distSq(bot.x, bot.z, h.x, h.z)
                    val seeRangeSq = if (h.hiddenInSpot) 28f else 289f // 5.3m if hidden, 17m if exposed
                    if (dSq <= seeRangeSq && hasLineOfSight(bot.x, bot.z, h.x, h.z)) h to dSq else null
                }
                .minByOrNull { it.second }
                ?.first

            if (visibleTarget != null) {
                tx = visibleTarget.x
                tz = visibleTarget.z
                botTargets[bot.uid] = tx to tz
                botLastSeenPos[bot.uid] = Triple(tx, tz, nowMs)
                sprinting = true
            } else {
                // 2. Chase last-known corner position for up to 4 seconds
                val mem = botLastSeenPos[bot.uid]
                if (mem != null && nowMs - mem.third < 4000L && distSq(bot.x, bot.z, mem.first, mem.second) > 2.2f) {
                    tx = mem.first
                    tz = mem.second
                    botTargets[bot.uid] = tx to tz
                    sprinting = true
                } else {
                    if (mem != null && distSq(bot.x, bot.z, mem.first, mem.second) <= 2.2f) {
                        botLastSeenPos.remove(bot.uid)
                        botPauseTimer[bot.uid] = 0.45f
                    }
                    // 3. Systematically patrol unvisited hiding spots!
                    val distToGoalSq = distSq(bot.x, bot.z, tx, tz)
                    if (!botTargets.containsKey(bot.uid) || distToGoalSq < 4.5f) {
                        botChosenSpot[bot.uid]?.let { checkedId ->
                            if (!visited.contains(checkedId)) visited.add(checkedId)
                            if (visited.size > (spots.size * 0.7f).toInt().coerceAtLeast(6)) visited.removeAt(0)
                            botPauseTimer[bot.uid] = 0.35f + Random.nextFloat() * 0.25f
                        }
                        val nextSpot = pickSmartSeekerSpot(bot, visited)
                        if (nextSpot != null) {
                            botChosenSpot[bot.uid] = nextSpot.id
                            val sp = spotStandPoint(nextSpot)
                            tx = sp.first; tz = sp.second
                            botTargets[bot.uid] = tx to tz
                        }
                    }
                }
            }
        }

        // Compute desired direction with wall-avoidance steering + stuck detour
        val dx = tx - bot.x
        val dz = tz - bot.z
        val dist = sqrt(dx * dx + dz * dz)

        if (dist > 0.55f) {
            val baseSpeed = when {
                bot.role == "SEEKER" && sprinting -> 6.5f
                bot.role == "SEEKER" -> 5.5f
                sprinting -> 6.3f
                else -> 4.9f
            }

            // Detect stuck & apply detour bias
            val lastPos = botLastPos[bot.uid] ?: (bot.x to bot.z)
            val movedSq = distSq(bot.x, bot.z, lastPos.first, lastPos.second)
            if (movedSq < 0.0004f) {
                val sTimer = (botStuckTimer[bot.uid] ?: 0f) + dt
                botStuckTimer[bot.uid] = sTimer
                if (sTimer > 0.45f) {
                    botStuckTimer[bot.uid] = 0f
                    botDetourTimer[bot.uid] = 0.85f
                    botDetourSign[bot.uid] = if (Random.nextBoolean()) 1f else -1f
                }
            } else {
                botStuckTimer[bot.uid] = 0f
            }
            botLastPos[bot.uid] = bot.x to bot.z

            val detourLeft = (botDetourTimer[bot.uid] ?: 0f) - dt
            val baseDirX = dx / dist
            val baseDirZ = dz / dist
            val (nx, nz) = if (detourLeft > 0f) {
                botDetourTimer[bot.uid] = detourLeft
                val sign = botDetourSign[bot.uid] ?: 1f
                // Steer 75 deg around obstacle
                val angle = atan2(baseDirZ.toDouble(), baseDirX.toDouble()) + sign * 1.25
                cos(angle).toFloat() to sin(angle).toFloat()
            } else {
                steerAroundObstacles(bot.x, bot.y, bot.z, baseDirX, baseDirZ)
            }

            val res = resolveCollision(bot.x, bot.y, bot.z, bot.x + nx * baseSpeed * dt, bot.z + nz * baseSpeed * dt, 0.45f)
            bot.x = res.first
            bot.z = res.second
            bot.y = worldMap.groundHeightAt(bot.x, bot.z, bot.y)
            val targetYaw = Math.toDegrees(atan2(nx.toDouble(), nz.toDouble())).toFloat()
            bot.yaw = lerpAngleDeg(bot.yaw, targetYaw, (dt * 11f).coerceAtMost(1f))
            bot.animPhase += dt * (if (sprinting) 12f else 8.5f)
            players[idx] = bot.copy(moving = true, running = sprinting, crouching = false, hiddenInSpot = false)
        } else {
            players[idx] = bot.copy(moving = false, running = false)
        }

        if (bot.role == "SEEKER" && phase == "SEEKING") {
            checkBotSeekerTag(bot)
        }
    }

    private fun checkBotSeekerTag(seekerBot: PlayerRenderState) {
        val victim = players.firstOrNull {
            it.role == "HIDER" && !it.found && distSq(seekerBot.x, seekerBot.z, it.x, it.z) < 2.5f
        }
        if (victim != null) {
            tagPlayer(victim.uid)
        }
    }

    private fun spotStandPoint(spot: HidingSpot): Pair<Float, Float> {
        val offsets = listOf(0f to 1.45f, 1.45f to 0f, -1.45f to 0f, 0f to -1.45f)
        for ((ox, oz) in offsets) {
            val sx = (spot.x + ox).coerceIn(-worldMap.halfWidth + 1.5f, worldMap.halfWidth - 1.5f)
            val sz = (spot.z + oz).coerceIn(-worldMap.halfDepth + 1.5f, worldMap.halfDepth - 1.5f)
            if (!isPointInsideCollider(sx, spot.y, sz, 0.42f)) return sx to sz
        }
        return spot.x to spot.z
    }

    private fun pickSmartHiderSpot(bot: PlayerRenderState, seeker: PlayerRenderState?, preferFarFrom: PlayerRenderState? = null): HidingSpot? {
        val spots = worldMap.hidingSpots
        if (spots.isEmpty()) return null
        val claimedByOthers = players
            .filter { it.isBot && it.role == "HIDER" && it.uid != bot.uid }
            .mapNotNull { botChosenSpot[it.uid] }
            .toSet()
        val refX = preferFarFrom?.x ?: worldMap.seekerSpawn.x
        val refZ = preferFarFrom?.z ?: worldMap.seekerSpawn.z
        return spots.maxByOrNull { s ->
            val farScore = sqrt(distSq(s.x, s.z, refX, refZ))
            val unclaimedBonus = if (s.id !in claimedByOthers) 8f else -6f
            val curPenalty = if (s.id == botChosenSpot[bot.uid]) -10f else 0f
            val jitter = Random.nextFloat() * 7.5f
            farScore + unclaimedBonus + curPenalty + jitter
        }
    }

    private fun pickSmartSeekerSpot(bot: PlayerRenderState, visited: List<Int>): HidingSpot? {
        val spots = worldMap.hidingSpots
        if (spots.isEmpty()) return null
        val unvisited = spots.filter { it.id !in visited }
        val pool = if (unvisited.isNotEmpty()) unvisited else spots
        // Prefer relatively nearby unvisited spots so patrol sweeps cleanly without wasting time zigzagging
        return pool.minByOrNull { s ->
            sqrt(distSq(bot.x, bot.z, s.x, s.z)) + Random.nextFloat() * 14f
        }
    }

    private fun steerAroundObstacles(x: Float, y: Float, z: Float, dx: Float, dz: Float): Pair<Float, Float> {
        val probeDist = 1.65f
        val baseAngle = atan2(dz.toDouble(), dx.toDouble())
        val candidates = doubleArrayOf(0.0, 0.58, -0.58, 1.15, -1.15, 1.57, -1.57)
        for (offset in candidates) {
            val a = baseAngle + offset
            val tx = (x + cos(a).toFloat() * probeDist).coerceIn(-worldMap.halfWidth + 1.2f, worldMap.halfWidth - 1.2f)
            val tz = (z + sin(a).toFloat() * probeDist).coerceIn(-worldMap.halfDepth + 1.2f, worldMap.halfDepth - 1.2f)
            if (!isPointInsideCollider(tx, y, tz, 0.48f)) {
                return cos(a).toFloat() to sin(a).toFloat()
            }
        }
        return dx to dz
    }

    private fun isPointInsideCollider(x: Float, y: Float, z: Float, r: Float): Boolean {
        for (c in worldMap.colliders) {
            if (y + 1.5f < c.minY || y > c.maxY - 0.35f) continue
            if (x + r > c.minX && x - r < c.maxX && z + r > c.minZ && z - r < c.maxZ) return true
        }
        return false
    }

    private fun hasLineOfSight(x1: Float, z1: Float, x2: Float, z2: Float): Boolean {
        val dx = x2 - x1
        val dz = z2 - z1
        val dist = sqrt(dx * dx + dz * dz)
        if (dist < 1.2f) return true
        val steps = (dist / 1.1f).toInt().coerceIn(2, 18)
        for (i in 1 until steps) {
            val t = i.toFloat() / steps.toFloat()
            val px = x1 + dx * t
            val pz = z1 + dz * t
            for (c in worldMap.colliders) {
                // Only walls/tall objects above waist height (1.6m) block sight
                if (c.maxY < 1.6f || c.minY > 1.4f) continue
                if (px > c.minX && px < c.maxX && pz > c.minZ && pz < c.maxZ) return false
            }
        }
        return true
    }

    fun resolveCollision(oldX: Float, y: Float, oldZ: Float, newX: Float, newZ: Float, radius: Float): Pair<Float, Float> {
        val hw = worldMap.halfWidth - 1.15f
        val hd = worldMap.halfDepth - 1.15f
        var x = newX.coerceIn(-hw, hw)
        var z = newZ.coerceIn(-hd, hd)

        for (c in worldMap.colliders) {
            if (y + 1.5f < c.minY || y > c.maxY - 0.35f) continue
            val hitNewX = x + radius > c.minX && x - radius < c.maxX && oldZ + radius > c.minZ && oldZ - radius < c.maxZ
            if (hitNewX) x = oldX
            val hitNewZ = x + radius > c.minX && x - radius < c.maxX && z + radius > c.minZ && z - radius < c.maxZ
            if (hitNewZ) z = oldZ
        }
        return x to z
    }

    private fun lerpAngleDeg(current: Float, target: Float, t: Float): Float {
        var diff = ((target - current + 540f) % 360f) - 180f
        if (diff < -180f) diff += 360f
        return (current + diff * t) % 360f
    }

    private fun distSq(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x1 - x2; val dz = z1 - z2
        return dx * dx + dz * dz
    }
}

class Particle(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var life: Float, val maxLife: Float, val color: Int
)
