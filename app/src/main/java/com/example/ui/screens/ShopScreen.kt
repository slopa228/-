package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCatalog
import com.example.model.UserProfile
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextWhite

@Composable
fun ShopScreen(
    profile: UserProfile?,
    onBuyChar: (String) -> Unit,
    onEquipChar: (String) -> Unit,
    onBuyAccessory: (String) -> Unit,
    onEquipAccessory: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var tab by remember { mutableIntStateOf(0) }
    val coins = profile?.coins ?: 0L
    val ownedChars = profile?.unlockedChars ?: GameCatalog.starterCharIds
    val ownedAcc = profile?.unlockedAccessories ?: listOf("none")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(64.dp)) {
            ScreenTopBar(title = "Магазин", coins = coins, onBack = onBack)
        }

        // Transparent window so user sees the live 3D character rotating!
        Spacer(modifier = Modifier.weight(0.32f))

        Surface(
            modifier = Modifier.weight(0.68f).fillMaxWidth(),
            color = IndigoDeep.copy(alpha = 0.90f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = Color.Transparent,
                    contentColor = CyanElectric
                ) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Герои (15)") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Аксессуары (8)") })
                }

                if (tab == 0) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(GameCatalog.characters) { ch ->
                            val owned = ownedChars.contains(ch.id)
                            val equipped = profile?.selectedCharId == ch.id
                            ShopTile(
                                emoji = ch.emoji,
                                title = ch.nameRu,
                                price = ch.price,
                                owned = owned,
                                equipped = equipped,
                                testTag = "shop_char_${ch.id}",
                                onClick = { if (owned) onEquipChar(ch.id) else onBuyChar(ch.id) }
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(GameCatalog.accessories) { acc ->
                            val owned = ownedAcc.contains(acc.id)
                            val equipped = profile?.accessoryId == acc.id
                            ShopTile(
                                emoji = acc.emoji,
                                title = acc.nameRu,
                                price = acc.price,
                                owned = owned,
                                equipped = equipped,
                                testTag = "shop_acc_${acc.id}",
                                onClick = { if (owned) onEquipAccessory(acc.id) else onBuyAccessory(acc.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopTile(
    emoji: String,
    title: String,
    price: Int,
    owned: Boolean,
    equipped: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (equipped) IndigoCard else Color(0xFF1A1742),
        modifier = Modifier
            .border(
                width = if (equipped) 2.dp else 1.dp,
                color = if (equipped) MintBright else if (owned) CyanElectric.copy(alpha = 0.4f) else GlassBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 30.sp)
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = TextWhite, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            when {
                equipped -> {
                    Surface(color = MintBright, shape = RoundedCornerShape(50)) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = TextDark, modifier = Modifier.width(14.dp).height(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Надето", style = MaterialTheme.typography.labelSmall, color = TextDark)
                        }
                    }
                }
                owned -> {
                    Surface(color = CyanElectric.copy(alpha = 0.25f), shape = RoundedCornerShape(50)) {
                        Text("Выбрать", style = MaterialTheme.typography.labelSmall, color = CyanElectric, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                    }
                }
                else -> {
                    Surface(
                        color = AmberGold,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = TextDark, modifier = Modifier.width(13.dp).height(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("$price", style = MaterialTheme.typography.labelSmall, color = TextDark)
                        }
                    }
                }
            }
        }
    }
}
