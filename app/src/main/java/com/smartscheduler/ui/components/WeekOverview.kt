package com.smartscheduler.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartscheduler.ai.AIPlanner
import com.smartscheduler.data.local.entity.ScheduleBlockEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val FixedColor = Color(0xFF0077B6)
val PlanColor = Color(0xFFE76F51)
private const val DAY_START = 6 * 60   // 06:00
private const val DAY_END = 23 * 60    // 23:00

/** Màu một khối: lịch AI xếp màu san hô, lịch cố định màu biển, còn lại theo màu đã lưu. */
fun blockColor(b: ScheduleBlockEntity): Color = when {
    b.type == AIPlanner.TYPE_PLAN || b.type == AIPlanner.TYPE_PLAN_LOCKED -> PlanColor
    b.isFixed -> FixedColor
    else -> runCatching { Color(android.graphics.Color.parseColor(b.color)) }.getOrDefault(FixedColor)
}

/**
 * Cả tuần trong một khung nhỏ: mỗi cột một ngày (06:00-23:00), mỗi khối là một vạch màu.
 * Bấm vào cột để xem chi tiết ngày đó.
 */
@Composable
fun WeekOverview(
    blocks: List<ScheduleBlockEntity>,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val order = listOf(1, 2, 3, 4, 5, 6, 0) // T2 ... CN
    val labels = mapOf(1 to "T2", 2 to "T3", 3 to "T4", 4 to "T5", 5 to "T6", 6 to "T7", 0 to "CN")
    val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            order.forEach { d ->
                val selected = d == selectedDay
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .clickable { onSelectDay(d) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        labels.getValue(d),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (d == today || selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else if (d == today) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    BoxWithConstraints(
                        Modifier
                            .width(22.dp)
                            .height(120.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    ) {
                        val h = maxHeight
                        blocks.filter { it.dayOfWeek == d }.forEach { b ->
                            val s = (AIPlanner.minutes(b.startTime).coerceIn(DAY_START, DAY_END) - DAY_START).toFloat()
                            val e = (AIPlanner.minutes(b.endTime).coerceIn(DAY_START, DAY_END) - DAY_START).toFloat()
                            val span = (DAY_END - DAY_START).toFloat()
                            if (e > s) Box(
                                Modifier
                                    .offset(y = h * (s / span))
                                    .fillMaxWidth()
                                    .height((h * ((e - s) / span)).coerceAtLeast(3.dp))
                                    .background(blockColor(b))
                            )
                        }
                    }
                }
            }
        }
        Row(
            Modifier.padding(top = 8.dp, start = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Legend(FixedColor, "Lịch cố định")
            Legend(PlanColor, "AI xếp")
            Text("06:00 → 23:00", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Legend(c: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Một dòng gọn: giờ + tên. Bấm để mở phòng học, ghi chú, nút xoá. */
@Composable
fun BlockRow(block: ScheduleBlockEntity, onDelete: () -> Unit, onEdit: () -> Unit = {}) {
    var open by rememberSaveable(block.id) { mutableStateOf(false) }
    val hm = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val color = blockColor(block)
    Row(
        Modifier
            .fillMaxWidth()
            .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable { open = !open }
            .animateContentSize()
    ) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(color))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${hm.format(Date(block.startTime))}–${hm.format(Date(block.endTime))}",
                    style = MaterialTheme.typography.labelLarge,
                    color = color,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(96.dp)
                )
                Text(
                    block.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = if (open) 3 else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (open) {
                Spacer(Modifier.height(6.dp))
                val kind = when {
                    block.type == AIPlanner.TYPE_PLAN -> "AI xếp từ mục Công việc"
                    block.type == AIPlanner.TYPE_PLAN_LOCKED -> "AI xếp, bạn đã chốt giờ"
                    block.isFixed -> "Lịch cố định"
                    else -> "Lịch tự thêm"
                }
                Text(kind, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (block.location.isNotBlank()) Text("Phòng: ${block.location}", style = MaterialTheme.typography.bodyMedium)
                val note = block.description.replace("[ảnh]", "").trim()
                if (note.isNotBlank()) Text(note, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onEdit) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.Edit, contentDescription = "Sửa")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Xoá", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
