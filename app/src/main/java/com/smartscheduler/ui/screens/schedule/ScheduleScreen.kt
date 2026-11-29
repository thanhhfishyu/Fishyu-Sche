package com.smartscheduler.ui.screens.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartscheduler.ui.components.ScheduleCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel = viewModel()
) {
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()
    val dayBlocks by viewModel.dayBlocks.collectAsStateWithLifecycle()
    val aiSuggestion by viewModel.aiSuggestion.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    val status by viewModel.status.collectAsStateWithLifecycle()
    val planNotes by viewModel.planNotes.collectAsStateWithLifecycle()
    var showNotes by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<com.smartscheduler.data.local.entity.ScheduleBlockEntity?>(null) }
    var dragMode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    val allBlocks by viewModel.allBlocks.collectAsStateWithLifecycle()
    val pickTimetable = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            showAiSheet = true
            viewModel.importFromImage(uri)
        }
    }

    // 1=Mon .. 6=Sat, 0=Sun
    val days = listOf(
        1 to "T2",
        2 to "T3",
        3 to "T4",
        4 to "T5",
        5 to "T6",
        6 to "T7",
        0 to "CN"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thời gian biểu", fontWeight = FontWeight.Bold) },
                actions = {
                    androidx.compose.material3.IconButton(onClick = { pickTimetable.launch("image/*") }) {
                        Icon(Icons.Outlined.DocumentScanner, contentDescription = "Quét thời khoá biểu từ ảnh")
                    }
                    FilledTonalButton(
                        onClick = { showNotes = true },
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI xếp lịch")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Thêm lịch")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            com.smartscheduler.ui.components.WeekOverview(
                blocks = allBlocks,
                selectedDay = selectedDay,
                onSelectDay = { viewModel.selectDay(it) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (dayBlocks.isNotEmpty()) Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = dragMode, onClick = { dragMode = true }, label = { Text("Kéo thả") })
                FilterChip(selected = !dragMode, onClick = { dragMode = false }, label = { Text("Danh sách") })
                if (dragMode) Text("Nhấn giữ rồi kéo để đổi giờ", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (dayBlocks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Chưa có lịch trình",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Quét ảnh thời khoá biểu để có lịch học, rồi bấm \"AI xếp lịch\" để xếp các việc ở mục Công việc vào chỗ trống.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        FilledTonalButton(onClick = { pickTimetable.launch("image/*") }) {
                            Icon(Icons.Outlined.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quét thời khoá biểu từ ảnh")
                        }
                    }
                }
            } else {
                if (dragMode) com.smartscheduler.ui.components.DayTimeline(
                    blocks = dayBlocks,
                    onTap = { editing = it },
                    onMove = { b, m -> viewModel.moveBlock(b, m) },
                    modifier = Modifier.fillMaxSize()
                ) else
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(dayBlocks.sortedBy { com.smartscheduler.ai.AIPlanner.minutes(it.startTime) }, key = { it.id }) { block ->
                        com.smartscheduler.ui.components.BlockRow(
                            block = block,
                            onDelete = { viewModel.deleteBlock(block) },
                            onEdit = { editing = block }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddScheduleBlockDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, desc, type, sH, sM, eH, eM, loc, colorHex, isFixed ->
                viewModel.addBlock(title, desc, type, sH, sM, eH, eM, loc, colorHex, isFixed)
                showAddDialog = false
            }
        )
    }

    if (showNotes) {
        com.smartscheduler.ui.components.PlanNotesDialog(
            initial = planNotes,
            onDismiss = { showNotes = false },
            onPlan = { notes ->
                showNotes = false
                showAiSheet = true
                viewModel.planWithNotes(notes)
            }
        )
    }

    editing?.let { b ->
        com.smartscheduler.ui.components.EditBlockDialog(
            block = b,
            onDismiss = { editing = null },
            onDelete = { viewModel.deleteBlock(b) },
            onSave = { d, st, en -> viewModel.editBlock(b, d, st, en) }
        )
    }

    if (showAiSheet) {
        ModalBottomSheet(onDismissRequest = { showAiSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Trợ lý lịch",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isLoading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("AI đang làm việc, đợi chút nhé...")
                    }
                } else {
                    com.smartscheduler.ui.components.MarkdownText(status.ifBlank { "Đang chờ phản hồi..." })
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddScheduleBlockDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Int, Int, Int, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("class") }
    var typeExpanded by remember { mutableStateOf(false) }

    var startHour by remember { mutableStateOf("08") }
    var startMinute by remember { mutableStateOf("00") }
    var endHour by remember { mutableStateOf("10") }
    var endMinute by remember { mutableStateOf("00") }

    val colorChoices = listOf("#4CAF50", "#1E88E5", "#FF9800", "#9C27B0", "#E53935")
    var selectedColorIndex by remember { mutableIntStateOf(0) }
    var isFixed by remember { mutableStateOf(true) }

    val types = listOf(
        "class" to "Lớp học",
        "study" to "Tự học",
        "work" to "Làm việc",
        "break" to "Nghỉ ngơi",
        "personal" to "Cá nhân"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm lịch trình") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên môn / Hoạt động *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = it }
                ) {
                    OutlinedTextField(
                        value = types.firstOrNull { it.first == selectedType }?.second ?: "Lớp học",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Loại lịch") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        types.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedType = key
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { if (it.length <= 2) startHour = it.filter(Char::isDigit) },
                        label = { Text("Giờ BĐ") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startMinute,
                        onValueChange = { if (it.length <= 2) startMinute = it.filter(Char::isDigit) },
                        label = { Text("Phút") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endHour,
                        onValueChange = { if (it.length <= 2) endHour = it.filter(Char::isDigit) },
                        label = { Text("Giờ KT") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endMinute,
                        onValueChange = { if (it.length <= 2) endMinute = it.filter(Char::isDigit) },
                        label = { Text("Phút") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Địa điểm (VD: Phòng B1-204)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Ghi chú") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Màu:", style = MaterialTheme.typography.labelLarge)
                    colorChoices.forEachIndexed { idx, hex ->
                        val c = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (selectedColorIndex == idx) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else Modifier
                                )
                                .clickable { selectedColorIndex = idx }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFixed, onCheckedChange = { isFixed = it })
                    Text("Lịch cố định hàng tuần (VD: Lịch học)")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            title.trim(),
                            description.trim(),
                            selectedType,
                            (startHour.toIntOrNull() ?: 8).coerceIn(0, 23),
                            (startMinute.toIntOrNull() ?: 0).coerceIn(0, 59),
                            (endHour.toIntOrNull() ?: 10).coerceIn(0, 23),
                            (endMinute.toIntOrNull() ?: 0).coerceIn(0, 59),
                            location.trim(),
                            colorChoices[selectedColorIndex],
                            isFixed
                        )
                    }
                }
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
