package com.todoloki.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.todoloki.app.data.Task
import com.todoloki.app.settings.Settings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object Scheduler {
    const val KIND_START = "start"
    const val KIND_REMINDER = "reminder"
    const val KIND_DEADLINE = "deadline"
    const val KIND_SUMMARY = "summary"
    const val EXTRA_TASK = "taskId"
    const val EXTRA_KIND = "kind"

    private fun am(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)

    fun canExact(ctx: Context) = Build.VERSION.SDK_INT < 31 || am(ctx).canScheduleExactAlarms()

    private fun pi(ctx: Context, taskId: Long, kind: String, create: Boolean): PendingIntent? {
        val i = Intent(ctx, AlarmReceiver::class.java).apply {
            action = "com.todoloki.app.ALARM"
            data = Uri.parse("todo://alarm/$kind/$taskId")
            putExtra(EXTRA_TASK, taskId)
            putExtra(EXTRA_KIND, kind)
        }
        val flags = PendingIntent.FLAG_IMMUTABLE or if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(ctx, 0, i, flags)
    }

    private fun setAt(ctx: Context, millis: Long, p: PendingIntent) {
        val am = am(ctx)
        try {
            if (canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, p)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, p)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, p)
        }
    }

    private fun LocalDateTime.millis() = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun cancel(ctx: Context, taskId: Long) {
        for (k in listOf(KIND_START, KIND_REMINDER, KIND_DEADLINE)) pi(ctx, taskId, k, false)?.let { am(ctx).cancel(it); it.cancel() }
    }

    fun schedule(ctx: Context, task: Task, settings: Settings) {
        cancel(ctx, task.id)
        if (!task.isActive || task.id == 0L) return
        val now = LocalDateTime.now()
        val nowMs = System.currentTimeMillis()
        task.alertAt(now)?.let { at ->
            setAt(ctx, at.millis(), pi(ctx, task.id, KIND_START, true)!!)
            val rem = task.reminderMinutes
            val snoozed = (task.snoozedUntil ?: 0L) > nowMs
            if (rem != null && rem > 0 && !snoozed) {
                val r = at.minusMinutes(rem.toLong())
                if (r.isAfter(now)) setAt(ctx, r.millis(), pi(ctx, task.id, KIND_REMINDER, true)!!)
            }
        }
        task.deadline?.let { if (it > nowMs) setAt(ctx, it, pi(ctx, task.id, KIND_DEADLINE, true)!!) }
    }

    fun scheduleSummary(ctx: Context, settings: Settings) {
        val p = pi(ctx, 0, KIND_SUMMARY, true)!!
        am(ctx).cancel(p)
        if (!settings.summaryEnabled) return
        val t = LocalTime.of(settings.summaryMinutes / 60, settings.summaryMinutes % 60)
        var at = LocalDate.now().atTime(t)
        if (!at.isAfter(LocalDateTime.now())) at = at.plusDays(1)
        setAt(ctx, at.millis(), p)
    }
}
