package com.smartscheduler.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartscheduler.ai.AIPlanner
import com.smartscheduler.data.local.entity.ScheduleBlockEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_NOTES = listOf(
    "Không học sau 21:00",
    "Chủ nhật nghỉ, không xếp gì",
    "Ưu tiên buổi sáng",
    "Ưu tiên buổi tối",
    "Mỗi buổi tối đa 60 phút",
    "Giữa các buổi nghỉ 15 phút",
    "Không xếp trước 08:00"
)

/** Dặn AI trước khi xếp lịch. Ghi chú được nhớ cho lần sau. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanNotesDialog(initial: String, onDismiss: () -> Unit, onPlan: (String) -> Unit) {
    var text by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dặn AI trước khi xếp") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Viết như nói chuyện, ví dụ: \"Dating PTIT làm buổi tối\", \"T7 đi làm thêm 18h-22h\". AI sẽ ưu tiên những gì bạn dặn.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QUICK_NOTES.forEach { q ->
                        AssistChip(
                            onClick = { if (q !in text) text = (text.trimEnd() + "\n" + q).trim() },
                            label = { Text(q, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Không bắt buộc") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp)
                )
            }
        },
        confirmButton = { TextButton(onClick = { onPlan(text) }) { Text("Xếp lịch") } },
        dismissButton = {
            Row {
                if (text.isNotBlank()) TextButton(onClick = { text = "" }) { Text("Xoá ghi chú") }
                TextButton(onClick = onDismiss) { Text("Huỷ") }
            }
        }
    )
}

/** Đổi ngày/giờ một buổi. Trả về false nếu giờ nhập sai để báo lỗi. */
@Composable
fun EditBlockDialog(
    block: ScheduleBlockEntity,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (day: Int, start: String, end: String) -> Boolean
) {
    val hm = remember { SimpleDateFormat("HH:mm", Locale.US) }
    var day by remember { mutableIntStateOf(block.dayOfWeek) }
    var start by remember { mutableStateOf(hm.format(Date(block.startTime))) }
    var end by remember { mutableStateOf(hm.format(Date(block.endTime))) }
    var error by remember { mutableStateOf(false) }
    val days = listOf(1 to "T2", 2 to "T3", 3 to "T4", 4 to "T5", 5 to "T6", 6 to "T7", 0 to "CN")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(block.title, maxLines = 2) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val note = block.description.replace("[ảnh]", "").trim()
                if (block.location.isNotBlank()) Text("Phòng: ${block.location}", style = MaterialTheme.typography.bodyMedium)
                if (note.isNotBlank()) Text(note, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    days.forEach { (d, label) ->
                        FilterChip(selected = day == d, onClick = { day = d }, label = { Text(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(start, { start = it; error = false }, label = { Text("Bắt đầu") },
                        singleLine = true, isError = error, modifier = Modifier.weight(1f))
                    OutlinedTextField(end, { end = it; error = false }, label = { Text("Kết thúc") },
                        singleLine = true, isError = error, modifier = Modifier.weight(1f))
                }
                if (error) Text("Nhập giờ dạng 14:30, giờ kết thúc phải sau giờ bắt đầu.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                if (block.type == AIPlanner.TYPE_PLAN) Text(
                    "Sau khi lưu, buổi này được chốt: lần xếp sau AI giữ nguyên và xếp việc khác quanh nó.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (onSave(day, start, end)) onDismiss() else error = true }) { Text("Lưu") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = { onDelete(); onDismiss() }) {
                    Text("Xoá", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("Huỷ") }
            }
        }
    )
}
