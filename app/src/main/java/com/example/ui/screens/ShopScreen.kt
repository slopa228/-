package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCatalog
import com.example.model.SkinRarity
import com.example.model.SpecialItemDef
import com.example.model.UserProfile
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun ShopScreen(
    profile: UserProfile?,
    equippedGadgetId: String,
    onDragRotate: (Float, Float) -> Unit,
    onBuyChar: (String) -> Unit,
    onEquipChar: (String) -> Unit,
    onBuyAccessory: (String) -> Unit,
    onEquipAccessory: (String) -> Unit,
    onBuyGadget: (String) -> Unit,
    onEquipGadget: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var tab by remember { mutableIntStateOf(0) }
    var rarityFilter by remember { mutableStateOf<SkinRarity?>(null) }
    val coins = profile?.coins ?: 0L
    val ownedChars = profile?.unlockedChars ?: GameCatalog.starterCharIds
    val ownedAcc = profile?.unlockedAccessories ?: listOf("none")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight
        val topBarH = if (isLandscape) 54.dp else 64.dp

        val previewPane: @Composable (Modifier) -> Unit = { mod ->
            Box(
                modifier = mod.pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDragRotate(dragAmount.x, dragAmount.y)
                    }
                },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    color = IndigoDeep.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Text(
                        text = if (isLandscape) "Потяните: 360°" else "Потяните, чтобы повернуть героя 360°",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanElectric,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        val catalogPane: @Composable (Modifier, RoundedCornerShape) -> Unit = { mod, shape ->
            Surface(
                modifier = mod,
                color = IndigoDeep.copy(alpha = 0.92f),
                shape = shape
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = Color.Transparent,
                    contentColor = CyanElectric
                ) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Скины (${GameCatalog.characters.size})", maxLines = 1, fontSize = 13.sp) })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Аксессуары", maxLines = 1, fontSize = 13.sp) })
                    Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Предметы (${GameCatalog.specialItems.size})", maxLines = 1, fontSize = 13.sp) })
                }

                when (tab) {
                    0 -> {
                        // Rarity filter chips
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChipPill("Все", rarityFilter == null, CyanElectric) { rarityFilter = null }
                            }
                            items(SkinRarity.entries) { rarity ->
                                FilterChipPill(
                                    label = rarity.titleRu,
                                    selected = rarityFilter == rarity,
                                    color = Color(rarity.colorHex)
                                ) { rarityFilter = rarity }
                            }
                        }
                        val filtered = remember(rarityFilter) {
                            if (rarityFilter == null) GameCatalog.characters
                            else GameCatalog.characters.filter { it.rarity == rarityFilter }
                        }
                        val mythicSkins = remember(filtered) { filtered.filter { it.rarity == SkinRarity.MYTHIC } }
                        val regularSkins = remember(filtered) { filtered.filter { it.rarity != SkinRarity.MYTHIC } }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 112.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = mythicSkins,
                                span = { GridItemSpan(maxLineSpan) }
                            ) { ch ->
                                val owned = ownedChars.contains(ch.id)
                                val equipped = profile?.selectedCharId == ch.id
                                MythicSkinBanner(
                                    emoji = ch.emoji,
                                    name = ch.nameRu,
                                    desc = ch.descRu,
                                    price = ch.price,
                                    owned = owned,
                                    equipped = equipped,
                                    canAfford = coins >= ch.price,
                                    onClick = { if (owned) onEquipChar(ch.id) else onBuyChar(ch.id) }
                                )
                            }
                            items(regularSkins) { ch ->
                                val owned = ownedChars.contains(ch.id)
                                val equipped = profile?.selectedCharId == ch.id
                                ShopTile(
                                    emoji = ch.emoji,
                                    title = ch.nameRu,
                                    rarity = ch.rarity,
                                    price = ch.price,
                                    owned = owned,
                                    equipped = equipped,
                                    testTag = "shop_char_${ch.id}",
                                    onClick = { if (owned) onEquipChar(ch.id) else onBuyChar(ch.id) }
                                )
                            }
                        }
                    }

                    1 -> {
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
                                    rarity = null,
                                    price = acc.price,
                                    owned = owned,
                                    equipped = equipped,
                                    testTag = "shop_acc_${acc.id}",
                                    onClick = { if (owned) onEquipAccessory(acc.id) else onBuyAccessory(acc.id) }
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(GameCatalog.specialItems) { item ->
                                val owned = ownedAcc.contains(item.id)
                                val equipped = equippedGadgetId == item.id
                                SpecialItemCard(
                                    item = item,
                                    owned = owned,
                                    equipped = equipped,
                                    canAfford = coins >= item.price,
                                    onClick = {
                                        when {
                                            equipped -> onEquipGadget("")
                                            owned -> onEquipGadget(item.id)
                                            else -> onBuyGadget(item.id)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().height(topBarH)) {
                ScreenTopBar(title = "Магазин", coins = coins, onBack = onBack)
            }
            if (isLandscape) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    previewPane(Modifier.weight(0.33f).fillMaxSize())
                    catalogPane(
                        Modifier.weight(0.67f).fillMaxSize(),
                        RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp)
                    )
                }
            } else {
                previewPane(Modifier.weight(0.30f).fillMaxWidth())
                catalogPane(
                    Modifier.weight(0.70f).fillMaxWidth(),
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) color else Color(0xFF1A1742),
        modifier = Modifier
            .border(1.dp, if (selected) Color.White.copy(alpha = 0.7f) else color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) TextDark else TextWhite,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun SpecialItemCard(
    item: SpecialItemDef,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(item.color)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (equipped) IndigoCard else Color(0xFF1A1742),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (equipped) 2.dp else 1.2.dp,
                color = if (equipped) MintBright else accent.copy(alpha = 0.65f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .testTag("shop_gadget_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = accent.copy(alpha = 0.18f),
                modifier = Modifier.border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            ) {
                Text(item.emoji, fontSize = 30.sp, modifier = Modifier.padding(12.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.nameRu, style = MaterialTheme.typography.titleMedium, color = TextWhite, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(2.dp))
                Text(item.descRu, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Spacer(Modifier.height(4.dp))
                Text(item.balanceHintRu, style = MaterialTheme.typography.labelSmall, color = accent)
            }
            Spacer(Modifier.width(10.dp))
            when {
                equipped -> Surface(color = MintBright, shape = RoundedCornerShape(50)) {
                    Text("Снять", style = MaterialTheme.typography.labelSmall, color = TextDark, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
                owned -> Surface(color = CyanElectric.copy(alpha = 0.25f), shape = RoundedCornerShape(50)) {
                    Text("Взять", style = MaterialTheme.typography.labelSmall, color = CyanElectric, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
                else -> Surface(color = if (canAfford) AmberGold else Color(0xFF475569), shape = RoundedCornerShape(50)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = if (canAfford) TextDark else TextWhite, modifier = Modifier.width(14.dp).height(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(formatCoins(item.price), style = MaterialTheme.typography.labelSmall, color = if (canAfford) TextDark else TextWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MythicSkinBanner(
    emoji: String,
    name: String,
    desc: String,
    price: Int,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val gradient = Brush.horizontalGradient(
        listOf(Color(0xFF2E1065), Color(0xFF0C4A6E), Color(0xFF4A044E))
    )
    val borderBrush = Brush.horizontalGradient(
        listOf(Color(0xFFFFD700), Color(0xFF00F5FF), Color(0xFFFF2EE6))
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .border(width = if (equipped) 3.dp else 2.2.dp, brush = borderBrush, shape = RoundedCornerShape(22.dp))
            .background(brush = gradient, shape = RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("shop_char_celestial_archon")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF050816).copy(alpha = 0.72f),
                modifier = Modifier.border(1.5.dp, Color(0xFFFFD700), RoundedCornerShape(16.dp))
            ) {
                Text(emoji, fontSize = 36.sp, modifier = Modifier.padding(12.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFF2EE6).copy(alpha = 0.30f)
                ) {
                    Text(
                        text = "✨ МИФИК • ЭКСКЛЮЗИВ",
                        fontSize = 10.sp,
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(name, style = MaterialTheme.typography.titleLarge, color = TextWhite, fontWeight = FontWeight.ExtraBold)
                Text(desc, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE0F2FE), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            when {
                equipped -> Surface(color = MintBright, shape = RoundedCornerShape(50)) {
                    Text("Надето", style = MaterialTheme.typography.labelMedium, color = TextDark, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
                owned -> Surface(color = CyanElectric, shape = RoundedCornerShape(50)) {
                    Text("Выбрать", style = MaterialTheme.typography.labelMedium, color = TextDark, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
                else -> Surface(color = if (canAfford) Color(0xFFFFD700) else Color(0xFF334155), shape = RoundedCornerShape(50)) {
                    Row(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = if (canAfford) TextDark else Color(0xFFFFD700), modifier = Modifier.width(15.dp).height(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(formatCoins(price), style = MaterialTheme.typography.labelMedium, color = if (canAfford) TextDark else TextWhite, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

private fun formatCoins(amount: Int): String =
    amount.toString().reversed().chunked(3).joinToString(" ").reversed()

@Composable
private fun ShopTile(
    emoji: String,
    title: String,
    rarity: SkinRarity?,
    price: Int,
    owned: Boolean,
    equipped: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val rarityColor = rarity?.let { Color(it.colorHex) } ?: GlassBorder
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (equipped) IndigoCard else Color(0xFF1A1742),
        modifier = Modifier
            .border(
                width = if (equipped) 2.2.dp else 1.2.dp,
                color = if (equipped) MintBright else rarityColor.copy(alpha = if (owned) 0.7f else 0.5f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (rarity != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = rarityColor.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = rarity.titleRu,
                        fontSize = 9.sp,
                        color = rarityColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
            Text(emoji, fontSize = 30.sp)
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = TextWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                            Text(formatCoins(price), style = MaterialTheme.typography.labelSmall, color = TextDark)
                        }
                    }
                }
            }
        }
    }
}

