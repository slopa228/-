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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GraphicsQuality
import com.example.model.LocalSettings
import com.example.model.UserProfile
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
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    settings: LocalSettings,
    onChangeSensitivity: (Float) -> Unit,
    onChangeQuality: (GraphicsQuality) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onSaveNickname: (String) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "Игрок") }

    val profileCard: @Composable () -> Unit = {
        SettingsCard(title = "Профиль и статистика") {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it.take(24) },
                label = { Text("Никнейм", color = TextMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanElectric,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier.fillMaxWidth().testTag("nickname_input")
            )
            Spacer(Modifier.height(8.dp))
            CartoonButton(
                text = "Сохранить имя",
                icon = Icons.Default.Save,
                colorTop = MintBright,
                colorBottom = MintDark,
                contentColor = TextDark,
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_nickname_btn",
                onClick = { onSaveNickname(nameInput) }
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatMini("Побед", "${profile?.wins ?: 0}", MintBright)
                StatMini("Поражений", "${profile?.losses ?: 0}", CoralHot)
                StatMini("Найдено", "${profile?.foundTotal ?: 0}", AmberGold)
            }
        }
    }

    val qualityCard: @Composable () -> Unit = {
        SettingsCard(title = "Качество графики") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GraphicsQuality.entries.forEach { q ->
                    val active = settings.graphicsQuality == q
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) CyanElectric else IndigoDeep,
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, if (active) Color.White else GlassBorder, RoundedCornerShape(14.dp))
                            .clickable { onChangeQuality(q) }
                            .testTag("quality_${q.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(q.titleRu, style = MaterialTheme.typography.labelLarge, color = if (active) TextDark else TextWhite)
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(settings.graphicsQuality.descRu, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
        }
    }

    val sensitivityCard: @Composable () -> Unit = {
        SettingsCard(title = "Чувствительность камеры: ${(settings.cameraSensitivity * 100).roundToInt()}%") {
            Slider(
                value = settings.cameraSensitivity,
                onValueChange = onChangeSensitivity,
                valueRange = 0.4f..2.2f,
                colors = SliderDefaults.colors(
                    thumbColor = CyanElectric,
                    activeTrackColor = CyanElectric,
                    inactiveTrackColor = IndigoDeep
                ),
                modifier = Modifier.testTag("sensitivity_slider")
            )
        }
    }

    val audioCard: @Composable () -> Unit = {
        SettingsCard(title = "Звук и музыка") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VolumeUp, contentDescription = null, tint = AmberGold)
                    Spacer(Modifier.width(10.dp))
                    Text("Звуковые эффекты", style = MaterialTheme.typography.bodyLarge, color = TextWhite)
                }
                Switch(
                    checked = settings.sfxEnabled,
                    onCheckedChange = onToggleSfx,
                    colors = SwitchDefaults.colors(checkedThumbColor = TextDark, checkedTrackColor = MintBright),
                    modifier = Modifier.testTag("sfx_switch")
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = CyanElectric)
                    Spacer(Modifier.width(10.dp))
                    Text("Фоновая музыка", style = MaterialTheme.typography.bodyLarge, color = TextWhite)
                }
                Switch(
                    checked = settings.musicEnabled,
                    onCheckedChange = onToggleMusic,
                    colors = SwitchDefaults.colors(checkedThumbColor = TextDark, checkedTrackColor = MintBright),
                    modifier = Modifier.testTag("music_switch")
                )
            }
        }
    }

    val signOutBtn: @Composable () -> Unit = {
        CartoonButton(
            text = "Выйти из аккаунта",
            icon = Icons.Default.Logout,
            colorTop = CoralHot,
            colorBottom = CoralDark,
            modifier = Modifier.fillMaxWidth(),
            testTag = "sign_out_btn",
            onClick = onSignOut
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xAA141236), Color(0xE0141236))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight

        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().height(if (isLandscape) 54.dp else 64.dp)) {
                ScreenTopBar(title = "Настройки", onBack = onBack)
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(0.46f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        profileCard()
                        signOutBtn()
                    }
                    Column(
                        modifier = Modifier.weight(0.54f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        qualityCard()
                        sensitivityCard()
                        audioCard()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    profileCard()
                    qualityCard()
                    sensitivityCard()
                    audioCard()
                    signOutBtn()
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = IndigoCard.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextWhite)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun StatMini(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}
