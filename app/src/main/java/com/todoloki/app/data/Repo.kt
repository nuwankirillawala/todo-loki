package com.todoloki.app.data

import android.content.Context
import com.todoloki.app.alarm.Notifications
import com.todoloki.app.alarm.Scheduler
import com.todoloki.app.settings.Prefs
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class Repo private constructor(private val ctx: Context) {
    val db = AppDb.get(ctx)
    val prefs = Prefs(ctx)

    companion object {
        @Volatile private var inst: Repo? = null
        fun get(ctx: Context): Repo = inst ?: synchronized(this) {
            inst ?: Repo(ctx.applicationContext).also { inst = it }
        }
    }

    private fun now() = System.currentTimeMillis()

    suspend fun reschedule(id: Long) {
        val t = db.tasks().get(id) ?: return
        Scheduler.schedule(ctx, t, prefs.current())
    }

    suspend fun save(t: Task): Long {
        val id = if (t.id == 0L) db.tasks().insert(t.copy(createdAt = now(), updatedAt = now()))
        else { db.tasks().update(t.copy(updatedAt = now())); t.id }
        reschedule(id)
        return id
    }

    suspend fun quickAdd(title: String, day: LocalDate = LocalDate.now(), quadrant: Quadrant? = null): Long {
        val q = quadrant ?: Quadrant.SCHEDULE
        return save(Task(title = title.trim(), planStart = day.toEpochDay(), planEnd = day.toEpochDay(),
            urgent = q.urgent, important = q.important))
    }

    suspend fun complete(id: Long) {
        val t = db.tasks().get(id) ?: return
        if (!t.isActive) return
        db.tasks().update(t.copy(status = Status.DONE, completedAt = now(), snoozedUntil = null, updatedAt = now()))
        Scheduler.cancel(ctx, id)
        Notifications.cancel(ctx, id)
        t.nextOccurrence()?.let { save(it) }
    }

    suspend fun setStatus(id: Long, status: String) {
        val t = db.tasks().get(id) ?: return
        if (status == Status.DONE) { complete(id); return }
        val finished = status == Status.CLOSED
        db.tasks().update(t.copy(status = status, completedAt = if (finished) now() else null, updatedAt = now()))
        if (finished) { Scheduler.cancel(ctx, id); Notifications.cancel(ctx, id) } else reschedule(id)
    }

    suspend fun delete(t: Task) {
        Scheduler.cancel(ctx, t.id)
        Notifications.cancel(ctx, t.id)
        db.tasks().delete(t)
    }

    suspend fun restore(t: Task) {
        db.tasks().insert(t)
        reschedule(t.id)
    }

    suspend fun snooze(id: Long, minutes: Int) {
        val t = db.tasks().get(id) ?: return
        db.tasks().update(t.copy(snoozedUntil = now() + minutes * 60_000L, updatedAt = now()))
        Notifications.cancel(ctx, id)
        reschedule(id)
    }

    /** "Later today": 18:00 if that is still ahead, otherwise in one hour. */
    suspend fun laterToday(id: Long) {
        val evening = LocalDate.now().atTime(LocalTime.of(18, 0))
        val target = if (evening.isAfter(LocalDateTime.now().plusMinutes(30))) evening else LocalDateTime.now().plusHours(1)
        val mins = java.time.Duration.between(LocalDateTime.now(), target).toMinutes().toInt().coerceAtLeast(5)
        snooze(id, mins)
    }

    suspend fun postponeTo(id: Long, day: LocalDate) {
        val t = db.tasks().get(id) ?: return
        val shift = day.toEpochDay() - t.planStart
        val zone = ZoneId.systemDefault()
        val newEnd = t.planEnd + shift
        val newDeadline = t.deadline?.let { dl ->
            val d = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(dl), zone)
            if (d.toLocalDate().toEpochDay() < newEnd) d.plusDays(shift).atZone(zone).toInstant().toEpochMilli() else dl
        }
        db.tasks().update(t.copy(planStart = day.toEpochDay(), planEnd = newEnd, deadline = newDeadline,
            snoozedUntil = null, updatedAt = now()))
        Notifications.cancel(ctx, id)
        reschedule(id)
    }

    suspend fun move(id: Long, q: Quadrant) {
        val t = db.tasks().get(id) ?: return
        db.tasks().update(t.copy(urgent = q.urgent, important = q.important, updatedAt = now()))
    }

    suspend fun addLabel(name: String, color: Long): Long = db.labels().insert(Label(name = name.trim(), color = color))
    suspend fun updateLabel(l: Label) = db.labels().update(l)
    suspend fun deleteLabel(l: Label) {
        db.labels().delete(l)
        db.tasks().allOnce().filter { l.id in it.labelIdList }.forEach { t ->
            db.tasks().update(t.copy(labelIds = t.labelIdList.filter { it != l.id }.joinToString(",")))
        }
    }

    suspend fun rescheduleAll() {
        val s = prefs.current()
        db.tasks().allOnce().forEach { Scheduler.schedule(ctx, it, s) }
        Scheduler.scheduleSummary(ctx, s)
    }
}
