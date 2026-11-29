package com.smartscheduler.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.smartscheduler.ai.AIPlanner
import com.smartscheduler.data.local.entity.ScheduleBlockEntity
import kotlin.math.roundToInt

private const val START_MIN = 6 * 60
private const val END_MIN = 23 * 60
private val HOUR_HEIGHT = 64.dp

private fun fmt(min: Int) = "%02d:%02d".format(min / 60, min % 60)

/**
 * Lịch một ngày dạng dòng thời gian. Nhấn giữ rồi kéo một buổi để đổi giờ (làm tròn 15 phút).
 * Lịch học quét từ ảnh / lịch cố định không kéo được.
 */
@Composable
fun DayTimeline(
    blocks: List<ScheduleBlockEntity>,
    onTap: (ScheduleBlockEntity) -> Unit,
    onMove: (ScheduleBlockEntity, newStartMin: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pxPerMin = with(LocalDensity.current) { HOUR_HEIGHT.toPx() } / 60f
    val total = HOUR_HEIGHT * ((END_MIN - START_MIN) / 60f)
    Box(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(total)) {
            // Vạch giờ
            for (h in START_MIN / 60..END_MIN / 60) {
                val y = HOUR_HEIGHT * (h - START_MIN / 60).toFloat()
                Text(
                    "%02d:00".format(h),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.offset(y = y - 7.dp)
                )
                Box(
                    Modifier
                        .offset(x = 48.dp, y = y)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )
            }
            blocks.forEach { b -> DraggableBlock(b, pxPerMin, onTap, onMove) }
        }
    }
}

@Composable
private fun DraggableBlock(
    b: ScheduleBlockEntity,
    pxPerMin: Float,
    onTap: (ScheduleBlockEntity) -> Unit,
    onMove: (ScheduleBlockEntity, Int) -> Unit
) {
    val start = AIPlanner.minutes(b.startTime)
    val dur = (AIPlanner.minutes(b.endTime) - start).coerceAtLeast(15)
    val movable = !b.isFixed
    var drag by remember(b.id, b.startTime) { mutableFloatStateOf(0f) }
    // Giờ mới khi đang kéo, làm tròn 15 phút, không ra ngoài 06:00-23:00.
    val previewStart = (start + (drag / pxPerMin / 15f).roundToInt() * 15).coerceIn(START_MIN, END_MIN - dur)
    val color = blockColor(b)
    val dragging = drag != 0f
    val y = ((if (dragging) previewStart else start) - START_MIN) * pxPerMin

    Box(
        Modifier
            .offset { IntOffset(0, y.roundToInt()) }
            .padding(start = 52.dp)
            .fillMaxWidth()
            .height(with(LocalDensity.current) { (dur * pxPerMin).toDp() } - 2.dp)
            .zIndex(if (dragging) 1f else 0f)
            .shadow(if (dragging) 8.dp else 0.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = if (dragging) 0.95f else 0.85f))
            .border(if (dragging) 2.dp else 0.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(10.dp))
            .pointerInput(b.id) { detectTapGestures(onTap = { onTap(b) }) }
            .then(
                if (movable) Modifier.pointerInput(b.id, b.startTime) {
                    detectDragGesturesAfterLongPress(
                        onDrag = { change, amount -> change.consume(); drag += amount.y },
                        onDragEnd = {
                            val target = (start + (drag / pxPerMin / 15f).roundToInt() * 15).coerceIn(START_MIN, END_MIN - dur)
                            drag = 0f
                            if (target != start) onMove(b, target)
                        },
                        onDragCancel = { drag = 0f }
                    )
                } else Modifier
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Column {
            Text(
                b.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = androidx.compose.ui.graphics.Color.White,
                maxLines = if (dur >= 60) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            if (dur >= 40) Text(
                "${fmt(if (dragging) previewStart else start)}–${fmt((if (dragging) previewStart else start) + dur)}" +
                    if (b.location.isNotBlank()) "  ·  ${b.location}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f)
            )
        }
    }
}
