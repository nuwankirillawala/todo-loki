package com.todoloki.app.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.todoloki.app.MainActivity
import com.todoloki.app.R
import com.todoloki.app.data.Task
import com.todoloki.app.ui.fmtTime

object Notifications {
    const val CH_ALERTS = "alerts"
    const val CH_SUMMARY = "summary"
    private const val SUMMARY_ID = 1

    fun createChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_ALERTS, "Task alerts", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Start times, reminders and passed deadlines"
            enableVibration(true)
        })
        nm.createNotificationChannel(NotificationChannel(CH_SUMMARY, "Daily summary", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "A morning overview of the day"
        })
    }

    fun notifId(taskId: Long) = (taskId % 1_000_000L).toInt() + 100

    private fun canPost(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun openIntent(ctx: Context, taskId: Long?): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (taskId != null) putExtra(MainActivity.EXTRA_TASK, taskId)
        }
        return PendingIntent.getActivity(ctx, (taskId ?: 0L).toInt(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun action(ctx: Context, taskId: Long, action: String, req: Int): PendingIntent {
        val i = Intent(ctx, ActionReceiver::class.java).apply {
            this.action = action
            putExtra(ActionReceiver.EXTRA_TASK, taskId)
        }
        return PendingIntent.getBroadcast(ctx, notifId(taskId) * 8 + req, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun showTask(ctx: Context, task: Task, kind: String, snoozeMinutes: Int) {
        if (!canPost(ctx)) return
        val text = when (kind) {
            Scheduler.KIND_REMINDER -> "Coming up" + (task.time?.let { " at ${fmtTime(it)}" } ?: "")
            Scheduler.KIND_DEADLINE -> "Deadline passed"
            else -> "It's time" + (task.time?.let { " · ${fmtTime(it)}" } ?: "")
        }
        val b = NotificationCompat.Builder(ctx, CH_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(if (task.description.isBlank()) text else "$text\n${task.description}"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (kind == Scheduler.KIND_DEADLINE) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_EVENT)
            .setContentIntent(openIntent(ctx, task.id))
            .setAutoCancel(true)
            .addAction(0, "Done", action(ctx, task.id, ActionReceiver.DONE, 1))
            .addAction(0, "Snooze $snoozeMinutes min", action(ctx, task.id, ActionReceiver.SNOOZE, 2))
            .addAction(0, "Tomorrow", action(ctx, task.id, ActionReceiver.TOMORROW, 3))
        try { NotificationManagerCompat.from(ctx).notify(notifId(task.id), b.build()) } catch (_: SecurityException) {}
    }

    fun showSummary(ctx: Context, title: String, lines: List<String>) {
        if (!canPost(ctx)) return
        val style = NotificationCompat.InboxStyle()
        lines.take(6).forEach { style.addLine(it) }
        if (lines.size > 6) style.setSummaryText("+${lines.size - 6} more")
        val b = NotificationCompat.Builder(ctx, CH_SUMMARY)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(lines.firstOrNull() ?: "Nothing planned. Enjoy the day.")
            .setStyle(style)
            .setContentIntent(openIntent(ctx, null))
            .setAutoCancel(true)
        try { NotificationManagerCompat.from(ctx).notify(SUMMARY_ID, b.build()) } catch (_: SecurityException) {}
    }

    fun cancel(ctx: Context, taskId: Long) = NotificationManagerCompat.from(ctx).cancel(notifId(taskId))
}
