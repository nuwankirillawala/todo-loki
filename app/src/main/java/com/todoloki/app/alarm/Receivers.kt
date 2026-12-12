package com.todoloki.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.todoloki.app.data.Repo
import com.todoloki.app.ui.fmtTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

private fun BroadcastReceiver.async(block: suspend () -> Unit) {
    val pending = goAsync()
    receiverScope.launch {
        try { block() } finally { pending.finish() }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        val kind = intent.getStringExtra(Scheduler.EXTRA_KIND) ?: return
        val id = intent.getLongExtra(Scheduler.EXTRA_TASK, 0L)
        async {
            val repo = Repo.get(ctx)
            val settings = repo.prefs.current()
            if (kind == Scheduler.KIND_SUMMARY) {
                val today = LocalDate.now()
                val now = LocalDateTime.now()
                val all = repo.db.tasks().allOnce().filter { it.isActive }
                val late = all.filter { it.isOverdue(now) }
                val todays = all.filter { it.isOnDay(today) && !it.isOverdue(now) }.sortedBy { it.scheduledMinutes ?: 24 * 60 }
                val title = when {
                    todays.isEmpty() && late.isEmpty() -> "Nothing planned today"
                    else -> "Today: ${todays.size} task${if (todays.size == 1) "" else "s"}" + if (late.isNotEmpty()) " · ${late.size} late" else ""
                }
                val lines = late.map { "Late · ${it.title}" } + todays.map { t -> (t.time?.let { fmtTime(it) + "  " } ?: "") + t.title }
                Notifications.showSummary(ctx, title, lines)
                Scheduler.scheduleSummary(ctx, settings)
            } else {
                val task = repo.db.tasks().get(id) ?: return@async
                if (!task.isActive) return@async
                Notifications.showTask(ctx, task, kind, settings.snoozeMinutes)
                if (kind == Scheduler.KIND_START) Scheduler.schedule(ctx, task, settings)
            }
        }
    }
}

class ActionReceiver : BroadcastReceiver() {
    companion object {
        const val EXTRA_TASK = "taskId"
        const val DONE = "com.todoloki.app.DONE"
        const val SNOOZE = "com.todoloki.app.SNOOZE"
        const val TOMORROW = "com.todoloki.app.TOMORROW"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        val id = intent.getLongExtra(EXTRA_TASK, 0L)
        if (id == 0L) return
        Notifications.cancel(ctx, id)
        async {
            val repo = Repo.get(ctx)
            when (intent.action) {
                DONE -> repo.complete(id)
                SNOOZE -> repo.snooze(id, repo.prefs.current().snoozeMinutes)
                TOMORROW -> repo.postponeTo(id, LocalDate.now().plusDays(1))
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        async { Repo.get(ctx).rescheduleAll() }
    }
}
