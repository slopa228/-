package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppRoute
import com.example.model.GameCatalog
import com.example.model.MapId
import com.example.model.UserProfile
import com.example.ui.components.CartoonButton
import com.example.ui.components.CoinBadge
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralDark
import com.example.ui.theme.CoralHot
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.MintDark
import com.example.ui.theme.PurplePop
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun MainMenuScreen(
    profile: UserProfile?,
    selectedMap: MapId,
    isBusy: Boolean,
    canClaimDaily: Boolean,
    isAdmin: Boolean = false,
    onQuickPlay: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onOpenDaily: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    val ch = GameCatalog.characterById(profile?.selectedCharId ?: "fox")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x55141236), Color(0x18141236), Color(0xAA141236))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        val isLandscape = maxWidth > maxHeight
        val isShort = maxHeight < 460.dp

        // Top bar: Player chip + Daily + Leaderboard + Coins
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = IndigoDeep.copy(alpha = 0.80f),
                modifier = Modifier
                    .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                    .clickable { onNavigate(AppRoute.CHARACTER) }
                    .testTag("profile_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = if (isShort) 5.dp else 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(ch.emoji, fontSize = if (isShort) 20.sp else 22.sp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = profile?.displayName ?: "Игрок",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        Text(
                            text = "Побед: ${profile?.wins ?: 0} • ${selectedMap.emoji} ${selectedMap.titleRu}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (canClaimDaily) AmberGold.copy(alpha = 0.92f) else IndigoDeep.copy(alpha = 0.78f),
                    modifier = Modifier.border(1.dp, if (canClaimDaily) Color.White else GlassBorder, RoundedCornerShape(14.dp))
                ) {
                    IconButton(onClick = onOpenDaily, modifier = Modifier.testTag("daily_reward_btn")) {
                        Icon(
                            Icons.Default.CardGiftcard,
                            contentDescription = "Ежедневные награды",
                            tint = if (canClaimDaily) TextDark else AmberGold
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IndigoDeep.copy(alpha = 0.78f),
                    modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                ) {
                    IconButton(onClick = onOpenLeaderboard, modifier = Modifier.testTag("leaderboard_btn")) {
                        Icon(Icons.Default.Leaderboard, contentDescription = "Таблица лидеров", tint = CyanElectric)
                    }
                }
                if (isAdmin) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF3B0764),
                        modifier = Modifier.border(1.2.dp, AmberGold, RoundedCornerShape(14.dp))
                    ) {
                        IconButton(onClick = { onNavigate(AppRoute.ADMIN) }, modifier = Modifier.testTag("admin_panel_btn")) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Админ-панель", tint = AmberGold)
                        }
                    }
                }
                CoinBadge(coins = profile?.coins ?: 0L, onClick = { onNavigate(AppRoute.SHOP) })
            }
        }

        // Title + Menu Buttons (adapts cleanly for portrait and landscape!)
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (isShort) 2.dp else 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 16.dp, bottom = if (isShort) 4.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ПРЯТКИ 3D",
                        style = if (isShort) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge,
                        color = TextWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = IndigoDeep.copy(alpha = 0.76f),
                        modifier = Modifier
                            .border(1.dp, CyanElectric.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .clickable { onNavigate(AppRoute.MAP_SELECT) }
                    ) {
                        Text(
                            text = "${selectedMap.emoji} ${selectedMap.titleRu} • ${selectedMap.hidingSpotsCount} укрытий",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanElectric,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                MenuButtonsCluster(
                    isBusy = isBusy,
                    compact = true,
                    onQuickPlay = onQuickPlay,
                    onNavigate = onNavigate,
                    modifier = Modifier.widthIn(min = 320.dp, max = 410.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ПРЯТКИ 3D",
                    style = MaterialTheme.typography.displayLarge,
                    color = TextWhite
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = IndigoDeep.copy(alpha = 0.72f),
                    modifier = Modifier
                        .border(1.dp, CyanElectric.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .clickable { onNavigate(AppRoute.MAP_SELECT) }
                ) {
                    Text(
                        text = "${selectedMap.emoji} ${selectedMap.titleRu} • ${selectedMap.hidingSpotsCount} укрытий",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanElectric,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(20.dp))
                MenuButtonsCluster(
                    isBusy = isBusy,
                    compact = false,
                    onQuickPlay = onQuickPlay,
                    onNavigate = onNavigate,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)
                )
            }
        }
    }
}

@Composable
private fun MenuButtonsCluster(
    isBusy: Boolean,
    compact: Boolean,
    onQuickPlay: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val gap = if (compact) 7.dp else 10.dp
    val btnHeight = if (compact) 48.dp else 54.dp
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        if (isBusy) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = IndigoCard.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxWidth().height(btnHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CyanElectric, modifier = Modifier.size(28.dp))
                }
            }
        } else {
            CartoonButton(
                text = "ИГРАТЬ",
                icon = Icons.Default.PlayArrow,
                colorTop = MintBright,
                colorBottom = MintDark,
                contentColor = TextDark,
                modifier = Modifier.fillMaxWidth().height(if (compact) 48.dp else 58.dp),
                testTag = "play_button",
                onClick = onQuickPlay
            )
        }

        CartoonButton(
            text = "Играть с друзьями",
            icon = Icons.Default.Group,
            colorTop = CyanElectric,
            colorBottom = SkyBlue,
            contentColor = TextDark,
            modifier = Modifier.fillMaxWidth().height(btnHeight),
            testTag = "friends_button",
            onClick = { onNavigate(AppRoute.FRIENDS_LOBBY) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            CartoonButton(
                text = "Карты",
                icon = Icons.Default.Map,
                colorTop = AmberGold,
                colorBottom = AmberWarm,
                contentColor = TextDark,
                modifier = Modifier.weight(1f).height(btnHeight),
                testTag = "maps_button",
                onClick = { onNavigate(AppRoute.MAP_SELECT) }
            )
            CartoonButton(
                text = "Магазин",
                icon = Icons.Default.Storefront,
                colorTop = CoralHot,
                colorBottom = CoralDark,
                contentColor = TextWhite,
                modifier = Modifier.weight(1f).height(btnHeight),
                testTag = "shop_button",
                onClick = { onNavigate(AppRoute.SHOP) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            CartoonButton(
                text = "Персонаж",
                icon = Icons.Default.Person,
                colorTop = PurplePop,
                colorBottom = Color(0xFF6D28D9),
                contentColor = TextWhite,
                modifier = Modifier.weight(1f).height(btnHeight),
                testTag = "character_button",
                onClick = { onNavigate(AppRoute.CHARACTER) }
            )
            CartoonButton(
                text = "Настройки",
                icon = Icons.Default.Settings,
                colorTop = Color(0xFF475569),
                colorBottom = Color(0xFF1E293B),
                contentColor = TextWhite,
                modifier = Modifier.weight(1f).height(btnHeight),
                testTag = "settings_button",
                onClick = { onNavigate(AppRoute.SETTINGS) }
            )
        }
    }
}
