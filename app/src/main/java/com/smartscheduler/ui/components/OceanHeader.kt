package com.smartscheduler.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val Night = Color(0xFF0A1628)
private val WaveFar = Color(0xFF12305A)
private val WaveNear = Color(0xFF1B4F8A)
private val Foam = Color(0xFF8FD3E8)

// Cá voi pixel, cùng hình với icon app. # thân, @ bụng, o mắt.
private val WHALE = listOf(
    "....##########............",
    "..##############......##..",
    ".################....###..",
    "#####o############..###...",
    "#####################.....",
    "#@@@@@@@@@###########.....",
    ".#@@@@@@@@@@#########.....",
    "..##@@@@@@@@@#######..##..",
    "....#####@@@@@####.....##.",
    "..........######.........."
)

/** Khung chào ở màn hình Tổng quan: sóng pixel và cá voi, chỉ vẽ bằng Canvas nên rất nhẹ. */
@Composable
fun OceanHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "ocean")
    val shift by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "wave"
    )
    val bob by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse, StartOffset(0)),
        label = "bob"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(20.dp))
    ) {
        val themeImage = com.smartscheduler.ui.theme.LocalThemeImage.current
        if (themeImage != null) {
            coil.compose.AsyncImage(
                model = themeImage,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                Modifier.matchParentSize().background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                    )
                )
            )
        } else Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(Night)
            val px = 4.dp.toPx()
            drawPixelWave(WaveFar, baseY = size.height - 6 * px, amp = 2, period = 46f, shift = -shift, px = px)
            drawPixelWave(WaveNear, baseY = size.height - 3 * px, amp = 1, period = 30f, shift = shift, px = px)
            // Nhấp nhô theo bước 1 pixel cho đúng chất pixel art.
            val dy = (bob * 1.5f).roundToInt() * px
            val whaleW = WHALE[0].length * px
            drawWhale(Offset(size.width - whaleW - 6 * px, 5 * px + dy), px)
        }
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = Foam)
        }
    }
}

private fun DrawScope.drawPixelWave(color: Color, baseY: Float, amp: Int, period: Float, shift: Float, px: Float) {
    val cols = (size.width / px).toInt() + 1
    for (i in 0..cols) {
        val phase = (i / period + shift) * 2 * PI
        val h = ((sin(phase) + 1) / 2 * amp).roundToInt()
        val top = baseY - h * px
        drawRect(color, Offset(i * px, top), Size(px, size.height - top))
    }
}

private fun DrawScope.drawWhale(origin: Offset, px: Float) {
    WHALE.forEachIndexed { y, row ->
        row.forEachIndexed { x, c ->
            val color = when (c) {
                '#' -> Color(0xFF4FA3D9)
                '@' -> Color(0xFFCAF0F8)
                'o' -> Color.White
                else -> return@forEachIndexed
            }
            drawRect(color, Offset(origin.x + x * px, origin.y + y * px), Size(px, px))
        }
    }
}
