package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCatalog
import com.example.model.GameRoom
import com.example.model.MapId
import com.example.model.UserProfile
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralHot
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun AdminPanelScreen(
    currentUserId: String,
    users: List<UserProfile>,
    rooms: List<GameRoom>,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onAdjustCoins: (targetUserId: String, targetName: String, delta: Long) -> Unit,
    onSetCoins: (targetUserId: String, targetName: String, exactCoins: Long) -> Unit,
    onUnlockAll: (targetUserId: String, targetName: String) -> Unit,
    onDeleteRoom: (roomCode: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var tab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedUserId by remember { mutableStateOf<String?>(currentUserId) }
    var pendingDeleteRoom by remember { mutableStateOf<String?>(null) }

    val totalCoins = remember(users) { users.sumOf { it.coins } }
    val totalWins = remember(users) { users.sumOf { it.wins } }
    val filteredUsers = remember(users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter { it.displayName.lowercase().contains(q) || it.userId.lowercase().contains(q) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xEE141236), Color(0xF50B0A1F), Color(0xFA09081A))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight
        val contentMaxModifier = if (isLandscape) {
            Modifier.fillMaxWidth().widthIn(max = 780.dp)
        } else {
            Modifier.fillMaxWidth()
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar (metrics merged inline in landscape to maximize list height)
            Row(
                modifier = contentMaxModifier
                    .padding(horizontal = 12.dp, vertical = if (isLandscape) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = IndigoCard,
                        modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = TextWhite)
                        }
                    }
                    Spacer(Modifier.width(if (isLandscape) 8.dp else 12.dp))
                    Icon(
                        Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(if (isLandscape) 24.dp else 28.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            "Админ-панель",
                            style = if (isLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            color = AmberGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (!isLandscape) {
                            Text("Управление игроками и комнатами", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AdminStatCard("Игроков", "${users.size}", CyanElectric, Modifier.weight(1f), compact = true)
                        AdminStatCard("Монет", formatAdminLong(totalCoins), AmberGold, Modifier.weight(1.3f), compact = true)
                        AdminStatCard("Побед", "$totalWins", MintBright, Modifier.weight(1f), compact = true)
                        AdminStatCard("Комнат", "${rooms.size}", CoralHot, Modifier.weight(1f), compact = true)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IndigoCard,
                    modifier = Modifier.border(1.dp, AmberGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                ) {
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("admin_refresh_btn")) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = AmberGold, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Обновить", tint = AmberGold)
                        }
                    }
                }
            }

            if (!isLandscape) {
                // Summary metrics row (portrait)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminStatCard("Игроков", "${users.size}", CyanElectric, Modifier.weight(1f))
                    AdminStatCard("Монет", formatAdminLong(totalCoins), AmberGold, Modifier.weight(1.3f))
                    AdminStatCard("Побед", "$totalWins", MintBright, Modifier.weight(1f))
                    AdminStatCard("Комнат", "${rooms.size}", CoralHot, Modifier.weight(1f))
                }
            }

            // Error banner (e.g. if Firestore Console rules haven't been published yet)
            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF450A0A),
                    modifier = contentMaxModifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .border(1.dp, CoralHot, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = "$errorMessage\nПроверьте, что обновлённые правила Firestore опубликованы в консоли Firebase (Priatki).",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFECACA),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!isLandscape) {
                Spacer(Modifier.height(4.dp))
            }

            TabRow(
                selectedTabIndex = tab,
                containerColor = IndigoDeep.copy(alpha = 0.7f),
                contentColor = AmberGold,
                modifier = contentMaxModifier
            ) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Игроки (${users.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Комнаты (${rooms.size})") })
            }

            if (tab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CyanElectric) },
                    placeholder = { Text("Поиск по нику или ID...", color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberGold,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    modifier = contentMaxModifier
                        .padding(horizontal = 12.dp, vertical = if (isLandscape) 6.dp else 8.dp)
                        .testTag("admin_search_input")
                )

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 10.dp),
                    modifier = contentMaxModifier.weight(1f)
                ) {
                    if (filteredUsers.isEmpty() && !isLoading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("Игроки не найдены", color = TextMuted)
                            }
                        }
                    }
                    items(filteredUsers, key = { it.userId.ifBlank { it.id } }) { user ->
                        val uid = user.userId.ifBlank { user.id }
                        AdminUserCard(
                            user = user,
                            isMe = uid == currentUserId,
                            expanded = expandedUserId == uid,
                            busy = isLoading,
                            onToggle = { expandedUserId = if (expandedUserId == uid) null else uid },
                            onAdjustCoins = { delta -> onAdjustCoins(uid, user.displayName, delta) },
                            onSetCoins = { exact -> onSetCoins(uid, user.displayName, exact) },
                            onUnlockAll = { onUnlockAll(uid, user.displayName) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 10.dp),
                    modifier = contentMaxModifier.weight(1f)
                ) {
                    if (rooms.isEmpty() && !isLoading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("Активных комнат сейчас нет", color = TextMuted)
                            }
                        }
                    }
                    items(rooms, key = { it.roomCode.ifBlank { it.id } }) { room ->
                        AdminRoomCard(
                            room = room,
                            onDeleteClick = { pendingDeleteRoom = room.roomCode }
                        )
                    }
                }
            }
        }

        if (pendingDeleteRoom != null) {
            val code = pendingDeleteRoom!!
            AlertDialog(
                onDismissRequest = { pendingDeleteRoom = null },
                containerColor = IndigoCard,
                title = { Text("Закрыть комнату $code?", color = TextWhite) },
                text = { Text("Комната будет удалена из базы данных, и игроки больше не смогут к ней подключиться.", color = TextMuted) },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingDeleteRoom = null
                            onDeleteRoom(code)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralHot)
                    ) {
                        Text("Удалить", color = TextWhite)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteRoom = null }) {
                        Text("Отмена", color = TextMuted)
                    }
                }
            )
        }
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(if (compact) 11.dp else 14.dp),
        color = IndigoCard,
        modifier = modifier.border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(if (compact) 11.dp else 14.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = if (compact) 4.dp else 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                color = color,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        }
    }
}

@Composable
private fun AdminUserCard(
    user: UserProfile,
    isMe: Boolean,
    expanded: Boolean,
    busy: Boolean,
    onToggle: () -> Unit,
    onAdjustCoins: (Long) -> Unit,
    onSetCoins: (Long) -> Unit,
    onUnlockAll: () -> Unit
) {
    val ch = GameCatalog.characterById(user.selectedCharId)
    var customAmountText by remember(user.userId) { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (expanded) IndigoCard else Color(0xFF1A1742),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (expanded) 1.8.dp else 1.dp,
                color = if (expanded) AmberGold else GlassBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onToggle)
            .testTag("admin_user_${user.userId.take(8)}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(ch.emoji, fontSize = 28.sp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = TextWhite, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (isMe) {
                            Surface(color = AmberGold, shape = RoundedCornerShape(50)) {
                                Text("ВЫ", fontSize = 9.sp, color = TextDark, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                            }
                        }
                    }
                    Text(
                        text = "ID: ${user.userId.take(12)}… • Побед: ${user.wins} • Пораж.: ${user.losses}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = "Скинов: ${user.unlockedChars.size}/${GameCatalog.characters.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanElectric
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = IndigoDeep) {
                    Text(
                        text = "🪙 ${formatAdminLong(user.coins)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGold,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Быстрая выдача монет:", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(1_000L, 10_000L, 100_000L, 1_000_000L, -1_000L)) { delta ->
                            val label = if (delta > 0) "+${formatAdminLong(delta)}" else formatAdminLong(delta)
                            val btnColor = if (delta > 0) MintBright else CoralHot
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = btnColor,
                                modifier = Modifier.clickable(enabled = !busy) { onAdjustCoins(delta) }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (delta > 0) TextDark else TextWhite,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customAmountText,
                            onValueChange = { raw -> customAmountText = raw.filter { it.isDigit() }.take(8) },
                            placeholder = { Text("Сумма (до 10M)", color = TextMuted, fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanElectric,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = !busy && customAmountText.isNotEmpty(),
                            onClick = {
                                val v = customAmountText.toLongOrNull() ?: return@Button
                                onAdjustCoins(v)
                                customAmountText = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanElectric),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text("+", color = TextDark, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                        Button(
                            enabled = !busy && customAmountText.isNotEmpty(),
                            onClick = {
                                val v = customAmountText.toLongOrNull() ?: return@Button
                                onSetCoins(v)
                                customAmountText = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text("=", color = TextDark, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                    }

                    Button(
                        enabled = !busy,
                        onClick = onUnlockAll,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Открыть все 26 скинов и гаджеты", color = TextWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRoomCard(room: GameRoom, onDeleteClick: () -> Unit) {
    val map = MapId.fromId(room.mapId)
    val statusColor = when (room.status) {
        "WAITING" -> MintBright
        "HIDING" -> AmberGold
        "SEEKING" -> CyanElectric
        else -> CoralHot
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = IndigoCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(map.emoji, fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Комната ${room.roomCode}", style = MaterialTheme.typography.titleMedium, color = TextWhite, fontWeight = FontWeight.ExtraBold)
                    Surface(shape = RoundedCornerShape(50), color = statusColor.copy(alpha = 0.22f)) {
                        Text(room.status, fontSize = 10.sp, color = statusColor, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                    }
                }
                Text(
                    text = "${map.titleRu} • Игроков: ${room.playerCount}/${room.maxPlayers} • Раунд #${room.roundNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            IconButton(onClick = onDeleteClick, modifier = Modifier.testTag("admin_del_room_${room.roomCode}")) {
                Icon(Icons.Default.Delete, contentDescription = "Удалить комнату", tint = CoralHot)
            }
        }
    }
}

private fun formatAdminLong(amount: Long): String {
    val negative = amount < 0
    val absStr = kotlin.math.abs(amount).toString().reversed().chunked(3).joinToString(" ").reversed()
    return if (negative) "-$absStr" else absStr
}
