package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine3d.RadarDot
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralHot
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.MintBright
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextWhite
import kotlin.math.sqrt

@Composable
fun CartoonButton(
    text: String,
    icon: ImageVector,
    colorTop: Color,
    colorBottom: Color,
    contentColor: Color = TextWhite,
    modifier: Modifier = Modifier,
    testTag: String = "cartoon_btn",
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(colorTop, colorBottom)))
            .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = text, tint = contentColor, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun CoinBadge(coins: Long, onClick: (() -> Unit)? = null) {
    Surface(
        shape = RoundedCornerShape(50),
        color = IndigoDeep.copy(alpha = 0.85f),
        modifier = Modifier
            .border(1.5.dp, AmberGold.copy(alpha = 0.7f), RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("coin_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.MonetizationOn,
                contentDescription = "Монеты",
                tint = AmberGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = AmberGold
            )
        }
    }
}

@Composable
fun ScreenTopBar(
    title: String,
    coins: Long? = null,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = IndigoCard.copy(alpha = 0.88f),
                modifier = Modifier.border(1.dp, GlassBorder, CircleShape)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Назад",
                        tint = TextWhite
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = TextWhite
            )
        }
        if (coins != null) {
            CoinBadge(coins = coins)
        }
    }
}

@Composable
fun VirtualJoystick(
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    onMove: (x: Float, y: Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val knobColor = CyanElectric

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(IndigoDeep.copy(alpha = 0.45f))
            .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .pointerInput(Unit) {
                val maxRadius = (this.size.width * 0.36f)
                detectDragGestures(
                    onDragStart = { },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val len = sqrt(next.x * next.x + next.y * next.y)
                        knobOffset = if (len > maxRadius) next * (maxRadius / len) else next
                        onMove(
                            (knobOffset.x / maxRadius).coerceIn(-1f, 1f),
                            (knobOffset.y / maxRadius).coerceIn(-1f, 1f)
                        )
                    }
                )
            }
            .testTag("virtual_joystick"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(color = Color.White.copy(alpha = 0.14f), radius = this.size.width * 0.18f, center = center)
            drawCircle(
                color = knobColor.copy(alpha = 0.85f),
                radius = this.size.width * 0.22f,
                center = center + knobOffset
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = this.size.width * 0.08f,
                center = center + knobOffset
            )
        }
    }
}

@Composable
fun ActionCircleButton(
    icon: ImageVector,
    label: String,
    color: Color,
    active: Boolean = false,
    size: Dp = 60.dp,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) color else color.copy(alpha = 0.86f),
        modifier = Modifier
            .size(size)
            .border(if (active) 3.dp else 1.5.dp, Color.White.copy(alpha = if (active) 0.9f else 0.45f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (color == AmberGold || color == CyanElectric || color == MintBright) TextDark else TextWhite,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun MiniRadarMap(
    dots: List<RadarDot>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(IndigoDeep.copy(alpha = 0.72f))
            .border(1.5.dp, CyanElectric.copy(alpha = 0.5f), CircleShape)
            .testTag("mini_radar")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.width * 0.44f
            drawCircle(Color.White.copy(alpha = 0.14f), r * 0.55f, c)
            drawLine(Color.White.copy(alpha = 0.15f), Offset(c.x - r, c.y), Offset(c.x + r, c.y))
            drawLine(Color.White.copy(alpha = 0.15f), Offset(c.x, c.y - r), Offset(c.x, c.y + r))

            for (dot in dots) {
                val px = c.x + dot.dx * r
                val py = c.y + dot.dz * r
                val col = when {
                    dot.isLocal -> MintBright
                    dot.isSeeker -> CoralHot
                    dot.isFound -> Color.Gray
                    else -> AmberGold
                }
                drawCircle(col, if (dot.isLocal) 5.5.dp.toPx() else 4.dp.toPx(), Offset(px, py))
            }
        }
    }
}
