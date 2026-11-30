package com.smartscheduler.ui.screens.settings

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartscheduler.alarm.AlarmScheduler

/** Cài đặt báo thức và các quyền để báo thức chạy ổn định (nhất là trên Xiaomi). */
@Composable
fun AlarmSettingsCard(viewModel: SettingsViewModel) {
    val ctx = LocalContext.current
    val alarmStyle by viewModel.alarmStyle.collectAsStateWithLifecycle()
    val classAlarm by viewModel.classAlarm.collectAsStateWithLifecycle()
    val lead by viewModel.classLead.collectAsStateWithLifecycle()

    // Kiểm tra lại quyền mỗi khi quay về từ màn cài đặt hệ thống.
    var tick by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val exactOk = remember(tick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }
    val fullScreenOk = remember(tick) {
        Build.VERSION.SDK_INT < 34 || ctx.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    }
    val batteryOk = remember(tick) {
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
    }
    val notifOk = remember(tick) { ctx.getSystemService(NotificationManager::class.java).areNotificationsEnabled() }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("⏰ Báo thức", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            SwitchRow("Kêu như đồng hồ báo thức", "Chuông lặp lại tới khi tắt, hiện toàn màn hình cả khi khoá máy", alarmStyle) {
                viewModel.saveAlarmStyle(it)
            }
            SwitchRow("Báo trước buổi học / buổi làm", "Mọi buổi trong Lịch trình, lặp lại hằng tuần", classAlarm) {
                viewModel.saveClassAlarm(it)
            }
            if (classAlarm) {
                var local by remember(lead) { mutableFloatStateOf(lead.toFloat()) }
                Text("Báo trước ${local.toInt()} phút", style = MaterialTheme.typography.labelLarge)
                Slider(local, { local = it }, valueRange = 0f..60f, steps = 11,
                    onValueChangeFinished = { viewModel.saveClassLead(local.toInt()) })
            }

            val missing = listOf(!notifOk, !exactOk, !fullScreenOk, !batteryOk).count { it }
            Text(
                if (missing == 0) "✅ Đã đủ quyền để báo thức chạy đúng giờ."
                else "Cần cấp thêm $missing quyền để báo thức không bị chặn:",
                style = MaterialTheme.typography.bodyMedium
            )
            if (!notifOk) PermButton("Cho phép thông báo") { openAppNotifications(ctx) }
            if (!exactOk) PermButton("Cho phép đặt báo thức chính xác") {
                open(ctx, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
            }
            if (!fullScreenOk) PermButton("Cho phép hiện toàn màn hình") {
                open(ctx, Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}")))
            }
            if (!batteryOk) PermButton("Bỏ giới hạn pin cho app") {
                open(ctx, Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
            }
            if (Build.MANUFACTURER.lowercase() in listOf("xiaomi", "redmi", "poco")) {
                Text(
                    "Máy Xiaomi: vào Thông tin ứng dụng → bật \"Tự khởi chạy\", mục \"Tiết kiệm pin\" chọn \"Không hạn chế\", " +
                        "và trong Thông báo bật \"Màn hình khoá\" + \"Thông báo nổi\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PermButton("Mở thông tin ứng dụng") {
                    open(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }
            }

            FilledTonalButton(onClick = {
                AlarmScheduler.test(ctx, 10)
                Toast.makeText(ctx, "Báo thức thử sẽ kêu sau 10 giây, thử khoá màn hình xem", Toast.LENGTH_LONG).show()
            }) { Text("Thử báo thức (sau 10 giây)") }
        }
    }
}

@Composable
private fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun PermButton(text: String, onClick: () -> Unit) =
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(text) }

private fun open(ctx: Context, i: Intent) {
    try {
        ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        ctx.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun openAppNotifications(ctx: Context) = open(
    ctx,
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
)
