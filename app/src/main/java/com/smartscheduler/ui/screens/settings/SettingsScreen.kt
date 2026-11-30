package com.smartscheduler.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel()
) {
    val context = LocalContext.current

    val googleKey by viewModel.googleAiKey.collectAsStateWithLifecycle()
    val groqKey by viewModel.groqKey.collectAsStateWithLifecycle()
    val preferredProvider by viewModel.preferredAiProvider.collectAsStateWithLifecycle()
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val customImageUri by viewModel.customThemeImageUri.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val reminderMinutes by viewModel.deadlineReminderMinutes.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val testStatus by viewModel.testStatus.collectAsStateWithLifecycle()
    val isTesting by viewModel.isTesting.collectAsStateWithLifecycle()
    val extractedColors by viewModel.extractedColors.collectAsStateWithLifecycle()

    var googleInput by remember(googleKey) { mutableStateOf(googleKey) }
    var groqInput by remember(groqKey) { mutableStateOf(groqKey) }
    var nameInput by remember(userName) { mutableStateOf(userName) }
    var showKey by remember { mutableStateOf(false) }

    LaunchedEffect(customImageUri) {
        if (customImageUri.isNotBlank()) {
            viewModel.refreshExtractedColors(customImageUri)
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            viewModel.saveCustomThemeImage(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Cài đặt", fontWeight = FontWeight.Bold) })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── 1. AI Configuration ──
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "🤖 Cấu hình AI (Free API)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Chọn nhà cung cấp AI mặc định và dán API Key miễn phí của bạn.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = preferredProvider == "google",
                                onClick = { viewModel.savePreferredProvider("google") },
                                label = { Text("Google AI (Gemini)") }
                            )
                            FilterChip(
                                selected = preferredProvider == "groq",
                                onClick = { viewModel.savePreferredProvider("groq") },
                                label = { Text("Groq (khuyên dùng)") }
                            )
                        }

                        if (preferredProvider == "google") {
                            OutlinedTextField(
                                value = googleInput,
                                onValueChange = { googleInput = it },
                                label = { Text("Google AI Studio API Key") },
                                placeholder = { Text("AIza...") },
                                singleLine = true,
                                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showKey = !showKey }) {
                                        Icon(
                                            if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = "Hiện/Ẩn key"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            OutlinedTextField(
                                value = groqInput,
                                onValueChange = { groqInput = it },
                                label = { Text("Groq Cloud API Key") },
                                placeholder = { Text("gsk_...") },
                                singleLine = true,
                                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showKey = !showKey }) {
                                        Icon(
                                            if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = "Hiện/Ẩn key"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (preferredProvider == "google") {
                                        viewModel.saveGoogleAiKey(googleInput)
                                    } else {
                                        viewModel.saveGroqKey(groqInput)
                                    }
                                }
                            ) {
                                Text("Lưu Key")
                            }

                            OutlinedButton(
                                enabled = !isTesting,
                                onClick = {
                                    val keyToTest = if (preferredProvider == "google") googleInput else groqInput
                                    if (preferredProvider == "google") {
                                        viewModel.saveGoogleAiKey(googleInput, notify = false)
                                    } else {
                                        viewModel.saveGroqKey(groqInput, notify = false)
                                    }
                                    viewModel.testApiConnection(preferredProvider, keyToTest)
                                }
                            ) {
                                if (isTesting) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text("Kiểm tra kết nối")
                            }
                        }

                        if (testStatus.isNotBlank()) {
                            Text(
                                text = testStatus,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (testStatus.startsWith("✅")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // ── 2. Theme Customization ──
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "🎨 Giao diện & Theme từ ảnh",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedTheme == "light",
                                onClick = { viewModel.saveSelectedTheme("light") },
                                label = { Text("Sáng") }
                            )
                            FilterChip(
                                selected = selectedTheme == "dark",
                                onClick = { viewModel.saveSelectedTheme("dark") },
                                label = { Text("Tối") }
                            )
                            FilterChip(
                                selected = selectedTheme == "custom",
                                onClick = { viewModel.saveSelectedTheme("custom") },
                                label = { Text("Từ ảnh") }
                            )
                        }

                        Button(
                            onClick = { imagePickerLauncher.launch(arrayOf("image/*")) }
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đẩy ảnh lên để tạo theme")
                        }

                        if (customImageUri.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AsyncImage(
                                    model = Uri.parse(customImageUri),
                                    contentDescription = "Ảnh theme",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )

                                extractedColors?.let { palette ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Bảng màu trích xuất:", style = MaterialTheme.typography.labelMedium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(
                                                palette.primary,
                                                palette.primaryContainer,
                                                palette.secondary,
                                                palette.tertiary,
                                                palette.background
                                            ).forEach { color ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(color)
                                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ThemeCustomizer(viewModel, extractedColors, showImageOptions = selectedTheme == "custom" && customImageUri.isNotBlank())
                    }
                }
            }

            // ── Báo thức ──
            item { AlarmSettingsCard(viewModel) }

            // ── 3. Notifications ──
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "🔔 Thông báo & Deadline",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Bật thông báo nhắc việc", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = { viewModel.saveNotificationsEnabled(it) }
                            )
                        }

                        Text(
                            text = "Nhắc trước deadline: $reminderMinutes phút",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = reminderMinutes.toFloat(),
                            onValueChange = { viewModel.saveDeadlineReminderMinutes(it.roundToInt()) },
                            valueRange = 15f..120f,
                            steps = 6
                        )
                    }
                }
            }

            // ── 4. Profile ──
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "👤 Hồ sơ sinh viên",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                label = { Text("Tên của bạn") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = { viewModel.saveUserName(nameInput.trim()) }) {
                                Text("Lưu")
                            }
                        }
                    }
                }
            }

            // ── 5. About ──
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Về Fishyu Sche",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Phiên bản 1.7. Thời gian biểu cho sinh viên, bơi qua deadline nhẹ nhàng hơn.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
