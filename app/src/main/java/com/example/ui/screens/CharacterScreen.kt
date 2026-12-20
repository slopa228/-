package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCatalog
import com.example.model.UserProfile
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun CharacterScreen(
    profile: UserProfile?,
    equippedGadgetId: String,
    onDragRotate: (dx: Float, dy: Float) -> Unit,
    onEquipChar: (String) -> Unit,
    onEquipColor: (String) -> Unit,
    onEquipAccessory: (String) -> Unit,
    onOpenShop: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val selectedCharId = profile?.selectedCharId ?: "fox"
    val selectedColorHex = profile?.shirtColorHex ?: "#FF6B35"
    val selectedAccId = profile?.accessoryId ?: "none"
    val ownedChars = profile?.unlockedChars ?: GameCatalog.starterCharIds
    val ownedAcc = profile?.unlockedAccessories ?: listOf("none")
    val activeChar = GameCatalog.characterById(selectedCharId)
    val activeGadget = GameCatalog.specialItemById(equippedGadgetId)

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
                    color = IndigoDeep.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .border(1.2.dp, Color(activeChar.rarity.colorHex).copy(alpha = 0.8f), RoundedCornerShape(50))
                ) {
                    Text(
                        text = if (isLandscape) {
                            "${activeChar.emoji} ${activeChar.nameRu} • ${activeChar.rarity.titleRu}"
                        } else {
                            "${activeChar.emoji} ${activeChar.nameRu} (${activeChar.rarity.titleRu}) • ${activeGadget?.let { "${it.emoji} ${it.nameRu}" } ?: "Свайпните для вращения"}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activeChar.rarity == com.example.model.SkinRarity.MYTHIC) Color(0xFFFFD700) else CyanElectric,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        val optionsPane: @Composable (Modifier, RoundedCornerShape) -> Unit = { mod, shape ->
            Surface(
                modifier = mod,
                color = IndigoDeep.copy(alpha = 0.92f),
                shape = shape
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = if (isLandscape) 12.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 10.dp)
                ) {
                // 25 Characters
                Text("Герои (${ownedChars.size}/${GameCatalog.characters.size})", style = MaterialTheme.typography.titleMedium, color = TextMuted, modifier = Modifier.padding(horizontal = 16.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(GameCatalog.characters) { ch ->
                        val owned = ownedChars.contains(ch.id)
                        val active = selectedCharId == ch.id
                        val rarityCol = Color(ch.rarity.colorHex)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) IndigoCard else Color(0xFF1A1742),
                            modifier = Modifier
                                .border(if (active) 2.2.dp else 1.2.dp, if (active) MintBright else rarityCol.copy(alpha = if (owned) 0.7f else 0.35f), RoundedCornerShape(16.dp))
                                .clickable { if (owned) onEquipChar(ch.id) else onOpenShop() }
                                .testTag("char_pick_${ch.id}")
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(ch.emoji, fontSize = 24.sp)
                                    Text(ch.nameRu, style = MaterialTheme.typography.labelSmall, color = if (owned) TextWhite else TextMuted)
                                }
                                if (!owned) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = "Закрыто",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.align(Alignment.TopEnd).size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 12 Outfit Colors (free!)
                Text("Цвет одежды", style = MaterialTheme.typography.titleMedium, color = TextMuted, modifier = Modifier.padding(horizontal = 16.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(GameCatalog.shirtColors) { opt ->
                        val active = selectedColorHex.equals(opt.hex, ignoreCase = true)
                        val c = Color(GameCatalog.parseColorInt(opt.hex))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (active) 3.5.dp else 1.5.dp, if (active) MintBright else Color.White.copy(alpha = 0.45f), CircleShape)
                                .clickable { onEquipColor(opt.hex) }
                                .testTag("color_pick_${opt.hex.removePrefix("#")}")
                        )
                    }
                }

                // 8 Accessories
                Text("Аксессуары", style = MaterialTheme.typography.titleMedium, color = TextMuted, modifier = Modifier.padding(horizontal = 16.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(GameCatalog.accessories) { acc ->
                        val owned = ownedAcc.contains(acc.id)
                        val active = selectedAccId == acc.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) IndigoCard else Color(0xFF1A1742),
                            modifier = Modifier
                                .border(if (active) 2.dp else 1.dp, if (active) CyanElectric else GlassBorder, RoundedCornerShape(14.dp))
                                .clickable { if (owned) onEquipAccessory(acc.id) else onOpenShop() }
                                .testTag("acc_pick_${acc.id}")
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(acc.emoji, fontSize = 20.sp)
                                    Text(acc.nameRu, style = MaterialTheme.typography.labelSmall, color = if (owned) TextWhite else TextMuted)
                                }
                                if (!owned) {
                                    Icon(Icons.Default.Lock, contentDescription = "Закрыто", tint = TextWhite, modifier = Modifier.align(Alignment.TopEnd).size(13.dp))
                                }
                            }
                        }
                    }
                }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().height(topBarH)) {
                ScreenTopBar(title = "Персонаж", coins = profile?.coins ?: 0L, onBack = onBack)
            }
            if (isLandscape) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    previewPane(Modifier.weight(0.38f).fillMaxSize())
                    optionsPane(
                        Modifier.weight(0.62f).fillMaxSize(),
                        RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp)
                    )
                }
            } else {
                previewPane(Modifier.weight(0.45f).fillMaxWidth())
                optionsPane(
                    Modifier.weight(0.55f).fillMaxWidth(),
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
            }
        }
    }
}
