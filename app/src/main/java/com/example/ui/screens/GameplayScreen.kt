package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.South
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.engine3d.HudSnapshot
import com.example.model.GameCatalog
import com.example.model.RoundResultSummary
import com.example.ui.components.ActionCircleButton
import com.example.ui.components.CartoonButton
import com.example.ui.components.GadgetHudButton
import com.example.ui.components.MiniRadarMap
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralDark
import com.example.ui.theme.CoralHot
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.MintDark
import com.example.ui.theme.PurplePop
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameplayScreen(
    hud: HudSnapshot,
    roomCode: String?,
    isHost: Boolean,
    roundResult: RoundResultSummary?,
    onJoystick: (Float, Float) -> Unit,
    onCameraDrag: (Float, Float) -> Unit,
    onJump: () -> Unit,
    onToggleCrouch: () -> Unit,
    onToggleSprint: () -> Unit,
    onActivateGadget: () -> Unit,
    onInteract: () -> Unit,
    onNextRound: () -> Unit,
    onExitMatch: () -> Unit
) {
    BackHandler { onExitMatch() }

    val mins = hud.remainingSec / 60
    val secs = hud.remainingSec % 60
    val timerText = String.format("%d:%02d", mins, secs)
    val isSeeker = hud.localRole == "SEEKER"
    val seekerBlind = isSeeker && hud.phase == "HIDING"
    val equippedGadget = GameCatalog.specialItemById(hud.equippedGadgetId)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 500.dp
        val joySize = if (isCompactHeight) 118.dp else 138.dp
        val radarSize = if (isCompactHeight) 68.dp else 84.dp
        val btnPrimary = if (isCompactHeight) 62.dp else 72.dp
        val btnSecondary = if (isCompactHeight) 52.dp else 58.dp
        val bottomPad = if (isCompactHeight) 10.dp else 18.dp

        // Independent multi-touch camera swipe layer (tracks its own pointerId so left joystick never breaks camera!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val pointerId = down.id
                        var lastPos = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) break
                            if (!change.isConsumed) {
                                val delta = change.position - lastPos
                                lastPos = change.position
                                change.consume()
                                if (kotlin.math.abs(delta.x) > 0.4f || kotlin.math.abs(delta.y) > 0.4f) {
                                    onCameraDrag(delta.x, delta.y)
                                }
                            }
                        }
                    }
                }
        )

        // (Seeker solid black blindfold overlay is drawn on TOP of HUD/radar below!)

        // Top HUD bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 6.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Role + Found counter + Stamina
            Column(verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSeeker) CoralHot else MintBright,
                        modifier = Modifier.border(1.5.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = if (isSeeker) "🔍 ИСКАТЕЛЬ" else if (hud.localFound) "👻 НАЙДЕН" else "🫣 ПРЯЧУСЬ",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSeeker) TextWhite else TextDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = IndigoDeep.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = "Найдено ${hud.foundCount}/${hud.totalHiders}",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberGold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                    if (isCompactHeight && roomCode != null) {
                        Surface(shape = RoundedCornerShape(10.dp), color = IndigoDeep.copy(alpha = 0.65f)) {
                            Text(
                                "Комната: $roomCode",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanElectric,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                if (!isCompactHeight && roomCode != null) {
                    Surface(shape = RoundedCornerShape(10.dp), color = IndigoDeep.copy(alpha = 0.65f)) {
                        Text(
                            "Комната: $roomCode",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanElectric,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                // Stamina bar
                LinearProgressIndicator(
                    progress = { hud.stamina },
                    color = if (hud.turboActive) AmberGold else CyanElectric,
                    trackColor = IndigoDeep.copy(alpha = 0.65f),
                    modifier = Modifier.width(120.dp).height(6.dp)
                )
            }

            // Center: Timer Pill
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = IndigoDeep.copy(alpha = 0.86f),
                modifier = Modifier.border(1.5.dp, if (hud.phase == "HIDING") AmberGold else CyanElectric, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (hud.phase == "HIDING") "ПРЯЧЬТЕСЬ" else "ОСТАЛОСЬ",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hud.phase == "HIDING") AmberGold else CyanElectric
                    )
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Right: Radar + Close
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IndigoDeep.copy(alpha = 0.8f)
                ) {
                    IconButton(onClick = onExitMatch, modifier = Modifier.testTag("exit_match_btn")) {
                        Icon(Icons.Default.Close, contentDescription = "Выйти из матча", tint = TextWhite)
                    }
                }
                MiniRadarMap(
                    dots = hud.radarDots,
                    scannerActive = hud.scannerActive,
                    sizeDp = radarSize
                )
            }
        }

        // Top-Center Active Alert Stack (Scanner / Compass / Seeker Proximity)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = if (isCompactHeight) 62.dp else 76.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hud.scannerActive) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CyanElectric,
                    modifier = Modifier.border(1.5.dp, Color.White, RoundedCornerShape(50))
                ) {
                    Text(
                        text = "📡 СКАНЕР: Все игроки подсвечены!",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextDark,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            } else if (hud.compassActive && hud.compassDistance < 95f) {
                val relArrow = compassArrowFor(hud.compassAngleRad, hud.camYawDeg)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AmberGold,
                    modifier = Modifier.border(1.5.dp, Color.White, RoundedCornerShape(50))
                ) {
                    Text(
                        text = "🧭 $relArrow Ближайшая цель: ${hud.compassDistance.toInt()}м",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextDark,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }
            if (hud.localFound && !isSeeker && hud.phase == "SEEKING") {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CoralHot,
                    modifier = Modifier.border(1.5.dp, Color.White, RoundedCornerShape(50))
                ) {
                    Text(
                        text = "👻 ТЕБЯ ПОЙМАЛИ! Жди конца раунда",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextWhite,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Status banner
        AnimatedVisibility(
            visible = hud.statusBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center).padding(bottom = if (isCompactHeight) 90.dp else 140.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IndigoDeep.copy(alpha = 0.88f),
                modifier = Modifier.border(1.dp, CyanElectric.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            ) {
                Text(
                    text = hud.statusBanner.orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    color = AmberGold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        // Bottom Controls: Left Virtual Joystick, Right Action Cluster
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = bottomPad),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            VirtualJoystick(
                size = joySize,
                sprinting = hud.localSprinting || hud.turboActive,
                onMove = onJoystick
            )

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp)
            ) {
                // Contextual interact chip (Hide inside spot / Tag hider!)
                val interactLabel = hud.canTagTargetName?.let { "ПОЙМАТЬ: $it!" } ?: hud.nearHidingSpotLabel
                if (interactLabel != null) {
                    CartoonButton(
                        text = interactLabel,
                        icon = if (isSeeker) Icons.Default.Search else Icons.Default.VisibilityOff,
                        colorTop = if (isSeeker) CoralHot else CyanElectric,
                        colorBottom = if (isSeeker) CoralDark else Color(0xFF0284C7),
                        contentColor = if (isSeeker) TextWhite else TextDark,
                        testTag = "context_interact_btn",
                        onClick = onInteract
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (equippedGadget != null) {
                        val gadgetActive = when (equippedGadget.id) {
                            "gadget_scanner" -> hud.scannerActive
                            "gadget_turbo" -> hud.turboActive
                            "gadget_cloak" -> hud.cloakActive
                            "gadget_compass" -> hud.compassActive
                            else -> false
                        }
                        GadgetHudButton(
                            emoji = equippedGadget.emoji,
                            label = equippedGadget.nameRu,
                            accentColor = Color(equippedGadget.color),
                            usesLeft = hud.gadgetUsesLeft,
                            cooldownSec = hud.gadgetCooldownSec,
                            maxUsesPerRound = equippedGadget.maxUsesPerRound,
                            active = gadgetActive,
                            size = btnSecondary,
                            onClick = onActivateGadget
                        )
                    }
                    ActionCircleButton(
                        icon = Icons.Default.DirectionsRun,
                        label = "Спринт",
                        color = AmberGold,
                        active = hud.localSprinting || hud.turboActive,
                        size = btnSecondary,
                        testTag = "sprint_button",
                        onClick = onToggleSprint
                    )
                    ActionCircleButton(
                        icon = Icons.Default.South,
                        label = "Присесть",
                        color = PurplePop,
                        active = hud.localCrouching,
                        size = btnSecondary,
                        testTag = "crouch_button",
                        onClick = onToggleCrouch
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActionCircleButton(
                        icon = Icons.Default.TouchApp,
                        label = "Действие",
                        color = CyanElectric,
                        size = btnPrimary - 8.dp,
                        testTag = "interact_button",
                        onClick = onInteract
                    )
                    ActionCircleButton(
                        icon = Icons.Default.ArrowUpward,
                        label = "Прыжок",
                        color = MintBright,
                        size = btnPrimary,
                        testTag = "jump_button",
                        onClick = onJump
                    )
                }
            }
        }

        // Solid pure BLACK blindfold overlay for the seeker during the hiding countdown!
        // Covers 3D world, mini-radar, and controls so the seeker cannot peek.
        if (seekerBlind) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                                if (event.changes.none { it.pressed }) break
                            }
                        }
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1F1F2E),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                ) {
                    IconButton(onClick = onExitMatch, modifier = Modifier.testTag("blindfold_exit_btn")) {
                        Icon(Icons.Default.Close, contentDescription = "Выйти из матча", tint = TextWhite)
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🙈 ГЛАЗА ЗАКРЫТЫ", style = MaterialTheme.typography.headlineLarge, color = CoralHot)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${hud.remainingSec}",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp),
                        color = AmberGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Ты искатель! Прячущиеся выбирают укрытия...",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Round Finished Winner Dialog (always shown to ALL players with exact winner name!)
        if (roundResult != null) {
            Dialog(onDismissRequest = {}) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = IndigoCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, if (roundResult.localWon) AmberGold else CoralHot, RoundedCornerShape(28.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (roundResult.localWon) "🏆 ПОБЕДА!" else "😔 ПОРАЖЕНИЕ",
                            style = MaterialTheme.typography.displayMedium,
                            color = if (roundResult.localWon) AmberGold else CoralHot
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = roundResult.winnerLabel.ifBlank {
                                if (roundResult.winnerSide == "SEEKER") "Победил искатель: ${roundResult.seekerName}!"
                                else "Победили прячущиеся!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = IndigoDeep,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ResultStat("Найдено", "${roundResult.foundCount}/${roundResult.totalHiders}", CyanElectric)
                                ResultStat("Награда", "+${roundResult.coinsEarned} 🪙", AmberGold)
                                ResultStat("Раунд", "#${roundResult.roundNumber}", MintBright)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        CartoonButton(
                            text = if (isHost) "Следующий раунд" else "В лобби",
                            icon = Icons.Default.EmojiEvents,
                            colorTop = MintBright,
                            colorBottom = MintDark,
                            contentColor = TextDark,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "next_round_btn",
                            onClick = onNextRound
                        )
                        Spacer(Modifier.height(8.dp))
                        CartoonButton(
                            text = "В меню",
                            icon = Icons.Default.Close,
                            colorTop = Color(0xFF475569),
                            colorBottom = Color(0xFF1E293B),
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "result_menu_btn",
                            onClick = onExitMatch
                        )
                    }
                }
            }
        }
    }
}

private fun compassArrowFor(targetAngleRad: Float, camYawDeg: Float): String {
    val camRad = Math.toRadians(camYawDeg.toDouble())
    // Forward vector is (-sin(cam), -cos(cam)), target vector is (sin(t), cos(t))
    val tx = sin(targetAngleRad.toDouble())
    val tz = cos(targetAngleRad.toDouble())
    val fx = -sin(camRad)
    val fz = -cos(camRad)
    val rx = cos(camRad)
    val rz = -sin(camRad)
    val forwardDot = tx * fx + tz * fz
    val rightDot = tx * rx + tz * rz
    val deg = Math.toDegrees(atan2(rightDot, forwardDot))
    return when {
        deg in -25.0..25.0 -> "⬆️"
        deg in 25.0..70.0 -> "↗️"
        deg in 70.0..115.0 -> "➡️"
        deg in 115.0..155.0 -> "↘️"
        deg in -70.0..-25.0 -> "↖️"
        deg in -115.0..-70.0 -> "⬅️"
        deg in -155.0..-115.0 -> "↙️"
        else -> "⬇️"
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

