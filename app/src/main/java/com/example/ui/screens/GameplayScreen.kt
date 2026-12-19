package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.example.model.RoundResultSummary
import com.example.ui.components.ActionCircleButton
import com.example.ui.components.CartoonButton
import com.example.ui.components.MiniRadarMap
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralDark
import com.example.ui.theme.CoralHot
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.MintDark
import com.example.ui.theme.PurplePop
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun GameplayScreen(
    hud: HudSnapshot,
    roomCode: String?,
    roundResult: RoundResultSummary?,
    onJoystick: (Float, Float) -> Unit,
    onCameraDrag: (Float, Float) -> Unit,
    onJump: () -> Unit,
    onToggleCrouch: () -> Unit,
    onSprintChange: (Boolean) -> Unit,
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

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen swipe layer for third-person camera orbit
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onCameraDrag(dragAmount.x, dragAmount.y)
                    }
                }
        )

        // Seeker blind countdown curtain during 20s hiding phase!
        if (seekerBlind) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xDD141236)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("👀 ТЫ ИСКАТЕЛЬ", style = MaterialTheme.typography.headlineLarge, color = CoralHot)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${hud.remainingSec}",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp),
                        color = AmberGold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Игроки прячутся... Скоро начнём поиски!",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Top HUD bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Role + Found counter + Exit
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSeeker) CoralHot else MintBright,
                        modifier = Modifier.border(1.5.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = if (isSeeker) "🔍 ИСКАТЕЛЬ" else if (hud.localFound) "👻 НАЙДЕН" else "🫣 ПРЯЧУСЬ",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSeeker) TextWhite else TextDark,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                if (roomCode != null) {
                    Surface(shape = RoundedCornerShape(10.dp), color = IndigoDeep.copy(alpha = 0.65f)) {
                        Text("Комната: $roomCode", style = MaterialTheme.typography.labelSmall, color = CyanElectric, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                // Stamina bar
                LinearProgressIndicator(
                    progress = { hud.stamina },
                    color = CyanElectric,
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
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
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
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IndigoDeep.copy(alpha = 0.8f)
                ) {
                    IconButton(onClick = onExitMatch, modifier = Modifier.testTag("exit_match_btn")) {
                        Icon(Icons.Default.Close, contentDescription = "Выйти из матча", tint = TextWhite)
                    }
                }
                MiniRadarMap(dots = hud.radarDots)
            }
        }

        // Dynamic Proximity Alert for Seeker!
        if (isSeeker && hud.phase == "SEEKING" && hud.nearestHiderDistance < 12f) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (hud.nearestHiderDistance < 4.5f) CoralHot else AmberGold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 86.dp)
            ) {
                Text(
                    text = if (hud.nearestHiderDistance < 4.5f) "🔥 ОЧЕНЬ БЛИЗКО! (${hud.nearestHiderDistance.toInt()}м)" else "📡 Цель рядом (~${hud.nearestHiderDistance.toInt()}м)",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hud.nearestHiderDistance < 4.5f) TextWhite else TextDark,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Status banner
        AnimatedVisibility(
            visible = hud.statusBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center).padding(bottom = 140.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IndigoDeep.copy(alpha = 0.86f),
                modifier = Modifier.border(1.dp, CyanElectric.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            ) {
                Text(
                    text = hud.statusBanner.orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    color = AmberGold,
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
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            VirtualJoystick(
                size = 136.dp,
                onMove = onJoystick
            )

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActionCircleButton(
                        icon = Icons.Default.DirectionsRun,
                        label = "Спринт",
                        color = AmberGold,
                        size = 56.dp,
                        testTag = "sprint_button",
                        onClick = { onSprintChange(true) }
                    )
                    ActionCircleButton(
                        icon = Icons.Default.South,
                        label = "Присесть",
                        color = PurplePop,
                        active = hud.localCrouching,
                        size = 58.dp,
                        testTag = "crouch_button",
                        onClick = onToggleCrouch
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActionCircleButton(
                        icon = Icons.Default.TouchApp,
                        label = "Действие",
                        color = CyanElectric,
                        size = 62.dp,
                        testTag = "interact_button",
                        onClick = onInteract
                    )
                    ActionCircleButton(
                        icon = Icons.Default.ArrowUpward,
                        label = "Прыжок",
                        color = MintBright,
                        size = 72.dp,
                        testTag = "jump_button",
                        onClick = onJump
                    )
                }
            }
        }

        // Round Finished Winner Dialog
        if (roundResult != null) {
            Dialog(onDismissRequest = {}) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = IndigoCard,
                    modifier = Modifier.fillMaxWidth().border(2.dp, if (roundResult.localWon) AmberGold else CoralHot, RoundedCornerShape(28.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (roundResult.localWon) "🏆 ПОБЕДА!" else "😔 ПОРАЖЕНИЕ",
                            style = MaterialTheme.typography.displayMedium,
                            color = if (roundResult.localWon) AmberGold else CoralHot
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (roundResult.winnerSide == "SEEKER") "Искатель (${roundResult.seekerName}) нашёл всех!" else "Прячущиеся выдержали раунд!",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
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
                        Spacer(Modifier.height(16.dp))
                        CartoonButton(
                            text = "Следующий раунд",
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

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}
