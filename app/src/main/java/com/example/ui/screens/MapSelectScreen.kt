package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MapId
import com.example.ui.components.CartoonButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.MintDark
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun MapSelectScreen(
    selectedMap: MapId,
    onSelectMap: (MapId) -> Unit,
    onPlaySelected: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0x99141236), Color(0xCC141236))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight

        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().height(if (isLandscape) 54.dp else 64.dp)) {
                ScreenTopBar(title = "Выбор карты", onBack = onBack)
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (isLandscape) 185.dp else 158.dp),
                contentPadding = PaddingValues(
                    horizontal = if (isLandscape) 16.dp else 14.dp,
                    vertical = if (isLandscape) 8.dp else 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 12.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(MapId.entries) { map ->
                    val isSelected = map == selectedMap
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (isSelected) IndigoCard.copy(alpha = 0.96f) else IndigoDeep.copy(alpha = 0.80f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) CyanElectric else GlassBorder,
                                shape = RoundedCornerShape(22.dp)
                            )
                            .clickable { onSelectMap(map) }
                            .testTag("map_card_${map.name.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(if (isLandscape) 11.dp else 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            Brush.linearGradient(listOf(map.badgeColor, map.secondaryColor)),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = if (isLandscape) 4.dp else 6.dp)
                                ) {
                                    Text(map.emoji, fontSize = if (isLandscape) 20.sp else 24.sp)
                                }
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Выбрана",
                                        tint = CyanElectric
                                    )
                                }
                            }
                            Spacer(Modifier.height(if (isLandscape) 6.dp else 10.dp))
                            Text(map.titleRu, style = MaterialTheme.typography.titleLarge, color = TextWhite)
                            Spacer(Modifier.height(if (isLandscape) 2.dp else 4.dp))
                            Text(map.subtitleRu, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            Spacer(Modifier.height(if (isLandscape) 8.dp else 10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(color = map.badgeColor.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "${map.hidingSpotsCount} укрытий",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = map.badgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(color = Color.White.copy(alpha = 0.10f), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = map.difficultyRu,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextWhite,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = if (isLandscape) 8.dp else 14.dp),
                contentAlignment = Alignment.Center
            ) {
                CartoonButton(
                    text = "Играть: ${selectedMap.emoji} ${selectedMap.titleRu}",
                    icon = Icons.Default.PlayArrow,
                    colorTop = MintBright,
                    colorBottom = MintDark,
                    contentColor = TextDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isLandscape) Modifier.widthIn(max = 380.dp) else Modifier)
                        .height(if (isLandscape) 48.dp else 56.dp),
                    testTag = "play_selected_map_btn",
                    onClick = onPlaySelected
                )
            }
        }
    }
}
