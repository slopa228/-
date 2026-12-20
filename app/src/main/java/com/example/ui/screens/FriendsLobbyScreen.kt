package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCatalog
import com.example.model.GameRoom
import com.example.model.MapId
import com.example.model.RoomPlayer
import com.example.ui.components.CartoonButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralDark
import com.example.ui.theme.CoralHot
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.MintDark
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun FriendsLobbyScreen(
    currentUserId: String,
    room: GameRoom?,
    players: List<RoomPlayer>,
    selectedMap: MapId,
    fillWithBots: Boolean,
    targetPlayers: Int,
    isBusy: Boolean,
    onCreateRoom: (openMatch: Boolean) -> Unit,
    onJoinRoom: (code: String) -> Unit,
    onSelectMap: (MapId) -> Unit,
    onToggleBots: (Boolean) -> Unit,
    onChangeTargetPlayers: (Int) -> Unit,
    onStartMatch: () -> Unit,
    onLeaveRoom: () -> Unit,
    onCopiedToast: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        if (room != null) onLeaveRoom() else onBack()
    }

    var codeInput by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xAA141236), Color(0xD8141236))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight
        val topBarH = if (isLandscape) 54.dp else 64.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().height(topBarH)) {
                ScreenTopBar(
                    title = if (room == null) "Играть с друзьями" else "Лобби ${room.roomCode}",
                    onBack = { if (room != null) onLeaveRoom() else onBack() }
                )
            }

            if (room == null) {
                val joinCard: @Composable (Modifier) -> Unit = { mod ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = IndigoCard.copy(alpha = 0.92f),
                        modifier = mod.border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                    ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Присоединиться по коду", style = MaterialTheme.typography.titleLarge, color = TextWhite)
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6) },
                            placeholder = { Text("Например: A7K9M2", color = TextMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanElectric,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("room_code_input")
                        )
                        CartoonButton(
                            text = "Войти в комнату",
                            icon = Icons.Default.Login,
                            colorTop = CyanElectric,
                            colorBottom = SkyBlue,
                            contentColor = TextDark,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "join_room_button",
                            onClick = { onJoinRoom(codeInput) }
                        )
                    }
                    }
                }

                val createCard: @Composable (Modifier) -> Unit = { mod ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = IndigoCard.copy(alpha = 0.92f),
                        modifier = mod.border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                    ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Создать новую комнату", style = MaterialTheme.typography.titleLarge, color = TextWhite)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Макс. игроков: $targetPlayers", style = MaterialTheme.typography.bodyLarge, color = TextWhite)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(4, 6, 8, 12).forEach { count ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (targetPlayers == count) AmberGold else IndigoDeep,
                                        modifier = Modifier.clickable { onChangeTargetPlayers(count) }
                                    ) {
                                        Text(
                                            text = "$count",
                                            color = if (targetPlayers == count) TextDark else TextWhite,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                        CartoonButton(
                            text = "Приватная комната (по коду)",
                            icon = Icons.Default.Add,
                            colorTop = MintBright,
                            colorBottom = MintDark,
                            contentColor = TextDark,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "create_private_room_btn",
                            onClick = { onCreateRoom(false) }
                        )
                        CartoonButton(
                            text = "Открытая онлайн-комната",
                            icon = Icons.Default.Add,
                            colorTop = AmberGold,
                            colorBottom = Color(0xFFFF9800),
                            contentColor = TextDark,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "create_public_room_btn",
                            onClick = { onCreateRoom(true) }
                        )
                    }
                    }
                }

                if (isLandscape) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            joinCard(Modifier.weight(0.45f))
                            createCard(Modifier.weight(0.55f))
                        }
                        if (isBusy) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = CyanElectric)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        joinCard(Modifier.fillMaxWidth())
                        createCard(Modifier.fillMaxWidth())
                        if (isBusy) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = CyanElectric)
                            }
                        }
                    }
                }
            } else {
                val isHost = room.hostId == currentUserId
                val codeBanner: @Composable () -> Unit = {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = IndigoCard.copy(alpha = 0.94f),
                        modifier = Modifier.fillMaxWidth().border(1.5.dp, CyanElectric.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("КОД КОМНАТЫ ДЛЯ ДРУЗЕЙ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(room.roomCode, style = MaterialTheme.typography.displayMedium, color = CyanElectric, letterSpacing = 3.sp)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(room.roomCode))
                            onCopiedToast()
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Скопировать код", tint = AmberGold)
                        }
                    }
                    }
                }

                val mapSelector: @Composable () -> Unit = {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MapId.entries) { m ->
                            val active = room.mapEnum() == m
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) m.badgeColor else IndigoDeep.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .border(1.dp, if (active) Color.White else GlassBorder, RoundedCornerShape(14.dp))
                                    .clickable(enabled = isHost) { onSelectMap(m) }
                            ) {
                                Text(
                                    text = "${m.emoji} ${m.titleRu}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) TextDark else TextWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                val botSwitch: @Composable () -> Unit = {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = IndigoDeep.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.SmartToy, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Боты до $targetPlayers игроков", style = MaterialTheme.typography.bodyMedium, color = TextWhite)
                            }
                            Switch(
                                checked = fillWithBots,
                                onCheckedChange = onToggleBots,
                                colors = SwitchDefaults.colors(checkedThumbColor = TextDark, checkedTrackColor = MintBright)
                            )
                        }
                    }
                }

                val playersHeader: @Composable () -> Unit = {
                    Text("Игроки в лобби (${players.size.coerceAtLeast(room.memberUids.size)}/${room.maxPlayers})", style = MaterialTheme.typography.titleMedium, color = TextMuted)
                }

                val playersList: @Composable (Modifier) -> Unit = { mod ->
                    LazyColumn(
                        modifier = mod,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(players) { p ->
                            val ch = GameCatalog.characterById(p.charId)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = IndigoCard.copy(alpha = 0.9f),
                                modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(ch.emoji, fontSize = 26.sp)
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(p.displayName, style = MaterialTheme.typography.titleMedium, color = TextWhite)
                                            Text(
                                                if (p.userId == room.hostId) "Создатель комнаты" else "Готов к игре",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (p.userId == room.hostId) AmberGold else MintBright
                                            )
                                        }
                                    }
                                    Text(if (p.userId == currentUserId) "ВЫ" else "ОНЛАЙН", style = MaterialTheme.typography.labelSmall, color = CyanElectric, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (fillWithBots) {
                            val botCount = (targetPlayers - players.size.coerceAtLeast(1)).coerceAtLeast(0)
                            items(botCount) { idx ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = IndigoDeep.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.SmartToy, contentDescription = null, tint = TextMuted, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Бот #${idx + 1} (заменится игроком)", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                val lobbyActions: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CartoonButton(
                            text = "Выйти",
                            icon = Icons.Default.ExitToApp,
                            colorTop = CoralHot,
                            colorBottom = CoralDark,
                            modifier = Modifier.weight(0.38f),
                            testTag = "leave_lobby_btn",
                            onClick = onLeaveRoom
                        )
                        if (isHost) {
                            CartoonButton(
                                text = "НАЧАТЬ РАУНД",
                                icon = Icons.Default.PlayArrow,
                                colorTop = MintBright,
                                colorBottom = MintDark,
                                contentColor = TextDark,
                                modifier = Modifier.weight(0.62f),
                                testTag = "start_match_btn",
                                onClick = onStartMatch
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = IndigoCard.copy(alpha = 0.9f),
                                modifier = Modifier.weight(0.62f).height(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("Ждём старта...", color = AmberGold, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.49f)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            codeBanner()
                            mapSelector()
                            botSwitch()
                            Spacer(Modifier.weight(1f, fill = true))
                            lobbyActions()
                        }
                        Column(
                            modifier = Modifier.weight(0.51f).fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            playersHeader()
                            playersList(Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        codeBanner()
                        mapSelector()
                        botSwitch()
                        playersHeader()
                        playersList(Modifier.weight(1f).fillMaxWidth())
                        lobbyActions()
                    }
                }
            }
        }
    }
}
