package com.smartscheduler.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.smartscheduler.MainActivity
import com.smartscheduler.data.local.AppDatabase
import com.smartscheduler.data.preferences.UserPreferences
import com.smartscheduler.notification.ReminderReceiver
import kotlinx.coroutines.flow.first
import java.util.Calendar

/**
 * Đặt báo thức bằng AlarmManager.setAlarmClock: loại ưu tiên cao nhất của Android,
 * không bị chế độ tiết kiệm pin (Doze) trì hoãn, và hiện biểu tượng đồng hồ trên thanh trạng thái.
 */
object AlarmScheduler {

    const val KIND_REMINDER = "reminder"
    const val KIND_BLOCK = "block"
    const val KIND_TEST = "test"

    const val EXTRA_KIND = "kind"
    const val EXTRA_ID = "reminder_id"
    const val EXTRA_TITLE = "title"
    const val EXTRA_MESSAGE = "message"

    private const val BLOCK_RC = 2_000_000
    private const val SNOOZE_RC = 3_000_000
    private const val PREFS = "alarm_scheduler"

    fun requestCode(kind: String, id: Long) = when (kind) {
        KIND_BLOCK -> BLOCK_RC + id.toInt()
        KIND_TEST -> 4_000_000
        else -> id.toInt()
    }

    private fun firePendingIntent(ctx: Context, kind: String, id: Long, title: String, message: String, rc: Int): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
        }
        return PendingIntent.getBroadcast(ctx, rc, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun set(ctx: Context, at: Long, pi: PendingIntent) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val show = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val exactOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exactOk) am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    // ── Nhắc nhở một lần ─────────────────────────────────────────────

    fun scheduleReminder(ctx: Context, id: Long, title: String, message: String, at: Long) =
        set(ctx, at, firePendingIntent(ctx, KIND_REMINDER, id, title, message, requestCode(KIND_REMINDER, id)))

    fun cancelReminder(ctx: Context, id: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(firePendingIntent(ctx, KIND_REMINDER, id, "", "", requestCode(KIND_REMINDER, id)))
    }

    /** Báo lại sau [minutes] phút. */
    fun snooze(ctx: Context, kind: String, id: Long, title: String, message: String, minutes: Int = 5) {
        val rc = SNOOZE_RC + (requestCode(kind, id) % 1_000_000)
        set(ctx, System.currentTimeMillis() + minutes * 60_000L, firePendingIntent(ctx, kind, id, title, message, rc))
    }

    /** Báo thức thử sau vài giây, để kiểm tra chuông và quyền. */
    fun test(ctx: Context, seconds: Int = 10) =
        set(ctx, System.currentTimeMillis() + seconds * 1000L,
            firePendingIntent(ctx, KIND_TEST, 0, "Báo thức thử", "Nếu bạn thấy màn này và nghe chuông thì báo thức đã chạy đúng.", requestCode(KIND_TEST, 0)))

    // ── Báo trước các buổi trong lịch tuần ────────────────────────────

    /**
     * Đặt lại báo thức cho mọi buổi trong lịch: mỗi buổi báo trước [lead] phút ở lần diễn ra kế tiếp.
     * Gọi khi mở app, khi lịch thay đổi, sau khi khởi động máy và sau mỗi lần báo (để đặt cho tuần sau).
     */
    suspend fun syncBlocks(ctx: Context) {
        val prefs = UserPreferences(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val store = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val old = store.getStringSet("ids", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

        val enabled = prefs.classAlarm.first() && prefs.notificationsEnabled.first()
        val lead = prefs.classLead.first()
        val blocks = if (enabled) AppDatabase.getInstance(ctx).scheduleDao().getAllBlocks().first() else emptyList()

        val now = System.currentTimeMillis()
        val scheduled = mutableSetOf<Long>()
        for (b in blocks) {
            val at = nextOccurrence(b.dayOfWeek, b.startTime, now + 30_000) - lead * 60_000L
            val fireAt = if (at <= now) at + 7 * 24 * 3600_000L else at
            val msg = buildString {
                append(if (lead > 0) "Bắt đầu sau $lead phút" else "Bắt đầu ngay bây giờ")
                if (b.location.isNotBlank()) append(" · Phòng ${b.location}")
            }
            set(ctx, fireAt, firePendingIntent(ctx, KIND_BLOCK, b.id, b.title, msg, requestCode(KIND_BLOCK, b.id)))
            scheduled += b.id
        }
        // Huỷ báo thức của buổi đã bị xoá hoặc khi tắt tính năng.
        (old - scheduled).forEach { id ->
            am.cancel(firePendingIntent(ctx, KIND_BLOCK, id, "", "", requestCode(KIND_BLOCK, id)))
        }
        store.edit().putStringSet("ids", scheduled.map { it.toString() }.toSet()).apply()
    }

    /** Thời điểm kế tiếp (sau [after]) mà buổi có thứ [dayOfWeek] (0 = CN) và giờ của [timeOfDay] diễn ra. */
    private fun nextOccurrence(dayOfWeek: Int, timeOfDay: Long, after: Long): Long {
        val t = Calendar.getInstance().apply { timeInMillis = timeOfDay }
        val c = Calendar.getInstance().apply {
            timeInMillis = after
            set(Calendar.HOUR_OF_DAY, t.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, t.get(Calendar.MINUTE))
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val target = dayOfWeek + 1 // Calendar: 1 = Chủ nhật
        var add = (target - c.get(Calendar.DAY_OF_WEEK) + 7) % 7
        if (add == 0 && c.timeInMillis <= after) add = 7
        c.add(Calendar.DAY_OF_MONTH, add)
        return c.timeInMillis
    }
}
