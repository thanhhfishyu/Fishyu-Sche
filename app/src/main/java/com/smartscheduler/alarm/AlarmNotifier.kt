package com.smartscheduler.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.smartscheduler.R

/** Chuông báo thức: kêu lặp lại tới khi tắt, rung, hiện toàn màn hình kể cả khi khoá máy. */
object AlarmNotifier {

    const val CHANNEL_ALARM = "alarm_v1"
    const val ACTION_DISMISS = "com.fishyu.sche.ALARM_DISMISS"
    const val ACTION_SNOOZE = "com.fishyu.sche.ALARM_SNOOZE"
    const val NOTIF_OFFSET = 5_000_000

    fun createChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val ch = NotificationChannel(CHANNEL_ALARM, "Báo thức", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Chuông báo cho nhắc nhở và buổi học"
            setSound(sound, AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build())
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 800, 600, 800, 600)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    fun notifId(kind: String, id: Long) = NOTIF_OFFSET + AlarmScheduler.requestCode(kind, id) % 1_000_000

    private fun extras(i: Intent, kind: String, id: Long, title: String, message: String) = i.apply {
        putExtra(AlarmScheduler.EXTRA_KIND, kind)
        putExtra(AlarmScheduler.EXTRA_ID, id)
        putExtra(AlarmScheduler.EXTRA_TITLE, title)
        putExtra(AlarmScheduler.EXTRA_MESSAGE, message)
    }

    fun ring(ctx: Context, kind: String, id: Long, title: String, message: String) {
        createChannel(ctx)
        val nid = notifId(kind, id)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val screen = PendingIntent.getActivity(
            ctx, nid,
            extras(Intent(ctx, AlarmActivity::class.java), kind, id, title, message)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            flags
        )
        val dismiss = PendingIntent.getBroadcast(ctx, nid,
            extras(Intent(ctx, AlarmActionReceiver::class.java).setAction(ACTION_DISMISS), kind, id, title, message), flags)
        val snooze = PendingIntent.getBroadcast(ctx, nid + 1,
            extras(Intent(ctx, AlarmActionReceiver::class.java).setAction(ACTION_SNOOZE), kind, id, title, message), flags)

        val n = NotificationCompat.Builder(ctx, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(screen, true)
            .setContentIntent(screen)
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(0, "Tắt", dismiss)
            .addAction(0, "Báo lại 5 phút", snooze)
            .setTimeoutAfter(10 * 60_000L) // tự dừng sau 10 phút nếu không ai tắt
            .build()
        n.flags = n.flags or Notification.FLAG_INSISTENT // kêu lặp lại tới khi tắt
        try {
            NotificationManagerCompat.from(ctx).notify(nid, n)
        } catch (_: SecurityException) {
            // Chưa cấp quyền thông báo
        }
    }

    fun stop(ctx: Context, kind: String, id: Long) =
        NotificationManagerCompat.from(ctx).cancel(notifId(kind, id))
}

/** Nút "Tắt" / "Báo lại" ngay trên thông báo. */
class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(AlarmScheduler.EXTRA_KIND) ?: return
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, 0)
        AlarmNotifier.stop(context, kind, id)
        if (intent.action == AlarmNotifier.ACTION_SNOOZE) {
            AlarmScheduler.snooze(
                context, kind, id,
                intent.getStringExtra(AlarmScheduler.EXTRA_TITLE).orEmpty(),
                intent.getStringExtra(AlarmScheduler.EXTRA_MESSAGE).orEmpty()
            )
        }
    }
}
