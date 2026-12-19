package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.GameCatalog
import com.example.model.LeaderboardEntry
import com.example.model.UserProfile
import com.example.ui.components.CartoonButton
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun DailyRewardsDialog(
    profile: UserProfile?,
    canClaim: Boolean,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val currentStreak = (profile?.dailyStreak ?: 0L).toInt()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = IndigoCard,
            modifier = Modifier.fillMaxWidth().border(1.5.dp, AmberGold.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🎁 Ежедневные награды", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = TextMuted)
                    }
                }
                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameCatalog.dailyRewards.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { def ->
                                val claimed = def.day <= currentStreak && !canClaim
                                val isToday = if (canClaim) def.day == ((currentStreak % 7) + 1) else def.day == currentStreak
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        isToday && canClaim -> AmberGold
                                        claimed -> MintBright.copy(alpha = 0.22f)
                                        else -> IndigoDeep
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(1.dp, if (isToday) Color.White else GlassBorder, RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(def.labelRu, style = MaterialTheme.typography.labelSmall, color = if (isToday && canClaim) TextDark else TextMuted)
                                        Spacer(Modifier.height(2.dp))
                                        Text("+${def.coins}", style = MaterialTheme.typography.titleMedium, color = if (isToday && canClaim) TextDark else AmberGold)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                CartoonButton(
                    text = if (canClaim) "Забрать награду!" else "Приходите завтра",
                    icon = Icons.Default.CardGiftcard,
                    colorTop = if (canClaim) AmberGold else Color(0xFF475569),
                    colorBottom = if (canClaim) AmberWarm else Color(0xFF334155),
                    contentColor = if (canClaim) TextDark else TextWhite,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "claim_daily_btn",
                    onClick = { if (canClaim) onClaim() else onDismiss() }
                )
            }
        }
    }
}

@Composable
fun LeaderboardDialog(
    entries: List<LeaderboardEntry>,
    currentUserId: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = IndigoCard,
            modifier = Modifier.fillMaxWidth().border(1.5.dp, CyanElectric.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🏆 Таблица лидеров", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = TextMuted)
                    }
                }
                Spacer(Modifier.height(8.dp))

                if (entries.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Сыграйте первый матч, чтобы попасть в рейтинг!", color = TextMuted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(entries) { idx, entry ->
                            val isMe = entry.userId == currentUserId
                            val ch = GameCatalog.characterById(entry.selectedCharId)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMe) CyanElectric.copy(alpha = 0.18f) else IndigoDeep,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, if (isMe) CyanElectric else GlassBorder, RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = when (idx) {
                                                0 -> "🥇"
                                                1 -> "🥈"
                                                2 -> "🥉"
                                                else -> "#${idx + 1}"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = AmberGold,
                                            modifier = Modifier.width(34.dp)
                                        )
                                        Text(ch.emoji, fontSize = 22.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(entry.displayName, style = MaterialTheme.typography.titleMedium, color = TextWhite)
                                            Text("Побед: ${entry.wins} • Поражений: ${entry.losses}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = AmberGold, modifier = Modifier.width(16.dp).height(16.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("${entry.coins}", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
