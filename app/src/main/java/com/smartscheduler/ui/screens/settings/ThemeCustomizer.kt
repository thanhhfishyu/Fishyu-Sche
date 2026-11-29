package com.smartscheduler.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartscheduler.theme.ThemeManager

/** Màu nhấn có sẵn, theo concept đại dương. */
private val PRESETS = listOf(
    Color(0xFF0077B6), Color(0xFF00B4D8), Color(0xFF2A9D8F), Color(0xFFE76F51),
    Color(0xFFF4A261), Color(0xFFE86A92), Color(0xFF9D4EDD), Color(0xFFFFD166)
)

/** Tuỳ chỉnh theme: màu nhấn (áp dụng cho mọi theme), độ tối ảnh nền, ảnh hiện ở đâu. */
@Composable
fun ThemeCustomizer(
    viewModel: SettingsViewModel,
    extracted: ThemeManager.ExtractedColors?,
    showImageOptions: Boolean
) {
    val accent by viewModel.themeAccent.collectAsStateWithLifecycle()
    val dim by viewModel.themeDim.collectAsStateWithLifecycle()
    val scope by viewModel.themeScope.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Màu nhấn", style = MaterialTheme.typography.labelLarge)
        val fromImage = listOfNotNull(extracted?.primary, extracted?.secondary, extracted?.tertiary)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ô "tự động": lấy màu từ ảnh, hoặc màu biển mặc định nếu không dùng ảnh.
            Swatch(color = MaterialTheme.colorScheme.surfaceVariant, selected = accent == 0, onClick = { viewModel.saveThemeAccent(0) }) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "Tự động", modifier = Modifier.size(16.dp))
            }
            (fromImage + PRESETS).distinctBy { it.toArgb() }.forEach { c ->
                Swatch(color = c, selected = accent == c.toArgb(), onClick = { viewModel.saveThemeAccent(c.toArgb()) })
            }
        }

        if (showImageOptions) {
            Text("Ảnh nền hiện ở", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = scope == "all", onClick = { viewModel.saveThemeScope("all") }, label = { Text("Toàn app") })
                FilterChip(selected = scope == "header", onClick = { viewModel.saveThemeScope("header") }, label = { Text("Chỉ header") })
            }
            if (scope == "all") {
                // Kéo thì cập nhật số ngay, thả tay mới lưu, để không ghi liên tục.
                var local by remember(dim) { mutableFloatStateOf(dim.toFloat()) }
                Text("Độ tối phủ lên ảnh: ${local.toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = local,
                    onValueChange = { local = it },
                    onValueChangeFinished = { viewModel.saveThemeDim(local.toInt()) },
                    valueRange = 0f..80f
                )
            }
        }
    }
}

@Composable
private fun Swatch(color: Color, selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit = {}) {
    Box(
        Modifier
            .size(34.dp)
            .background(color, CircleShape)
            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected && color != MaterialTheme.colorScheme.surfaceVariant)
            Icon(Icons.Filled.Check, contentDescription = null, tint = if (color.luminance() > 0.5f) Color.Black else Color.White, modifier = Modifier.size(16.dp))
        else content()
    }
}

