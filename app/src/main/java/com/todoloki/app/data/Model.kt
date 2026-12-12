package com.todoloki.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

enum class Quadrant(val label: String, val hint: String) {
    DO_FIRST("Do first", "Urgent · important"),
    SCHEDULE("Schedule", "Important · not urgent"),
    DELEGATE("Delegate", "Urgent · not important"),
    ELIMINATE("Eliminate", "Neither");

    val urgent get() = this == DO_FIRST || this == DELEGATE
    val important get() = this == DO_FIRST || this == SCHEDULE

    companion object {
        fun of(urgent: Boolean, important: Boolean) = when {
            urgent && important -> DO_FIRST
            important -> SCHEDULE
            urgent -> DELEGATE
            else -> ELIMINATE
        }
    }
}

object Status {
    const val OPEN = "OPEN"
    const val IN_PROGRESS = "IN_PROGRESS"
    const val DONE = "DONE"
    const val CLOSED = "CLOSED"
}

object Repeat {
    const val NONE = "NONE"
    const val DAILY = "DAILY"
    const val WEEKDAYS = "WEEKDAYS"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val EVERY_N = "EVERY_N"

    const val END_NEVER = "NEVER"
    const val END_DATE = "DATE"
    const val END_COUNT = "COUNT"
}

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val links: String = "",
    val contactName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val notes: String = "",
    val planStart: Long = LocalDate.now().toEpochDay(),
    val planEnd: Long = LocalDate.now().toEpochDay(),
    val deadline: Long? = null,
    val scheduledMinutes: Int? = null,
    val reminderMinutes: Int? = null,
    val urgent: Boolean = false,
    val important: Boolean = false,
    val priority: Int = 2,
    val labelIds: String = "",
    val status: String = Status.OPEN,
    val repeatType: String = Repeat.NONE,
    val repeatInterval: Int = 1,
    val repeatDays: Int = 0,
    val repeatDayOfMonth: Int = 1,
    val repeatEndType: String = Repeat.END_NEVER,
    val repeatEndDate: Long? = null,
    val repeatCount: Int = 0,
    val completedAt: Long? = null,
    val snoozedUntil: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val quadrant get() = Quadrant.of(urgent, important)
    val startDate: LocalDate get() = LocalDate.ofEpochDay(planStart)
    val endDate: LocalDate get() = LocalDate.ofEpochDay(planEnd)
    val time: LocalTime? get() = scheduledMinutes?.let { LocalTime.of(it / 60, it % 60) }
    val isActive get() = status == Status.OPEN || status == Status.IN_PROGRESS
    val isFinished get() = !isActive
    val labelIdList: List<Long> get() = labelIds.split(',').mapNotNull { it.trim().toLongOrNull() }
    val linkList: List<String> get() = links.lines().map { it.trim() }.filter { it.isNotEmpty() }

    fun isOverdue(now: LocalDateTime = LocalDateTime.now()): Boolean {
        if (!isActive) return false
        val today = now.toLocalDate()
        if (endDate.isBefore(today)) return true
        val dl = deadline ?: return false
        return Instant.ofEpochMilli(dl).isBefore(now.atZone(ZoneId.systemDefault()).toInstant())
    }

    fun isDueToday(today: LocalDate = LocalDate.now()): Boolean {
        if (!isActive) return false
        if (endDate == today) return true
        val dl = deadline ?: return false
        return Instant.ofEpochMilli(dl).atZone(ZoneId.systemDefault()).toLocalDate() == today
    }

    fun isOnDay(day: LocalDate) = !startDate.isAfter(day) && !endDate.isBefore(day)

    /** Moment the main alert should fire: first day of the plan (or today if already running) at scheduled time. */
    fun alertAt(now: LocalDateTime = LocalDateTime.now()): LocalDateTime? {
        snoozedUntil?.let {
            val s = LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
            if (s.isAfter(now)) return s
        }
        val t = time ?: return null
        var day = startDate
        while (!day.isAfter(endDate)) {
            val at = day.atTime(t)
            if (at.isAfter(now)) return at
            day = day.plusDays(1)
        }
        return null
    }

    /** Next occurrence for a repeating task, or null when the repeat has ended. */
    fun nextOccurrence(): Task? {
        if (repeatType == Repeat.NONE) return null
        if (repeatEndType == Repeat.END_COUNT && repeatCount <= 1) return null
        val start = startDate
        val nextStart: LocalDate = when (repeatType) {
            Repeat.DAILY -> start.plusDays(1)
            Repeat.EVERY_N -> start.plusDays(repeatInterval.coerceAtLeast(1).toLong())
            Repeat.WEEKDAYS -> {
                var d = start.plusDays(1)
                while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) d = d.plusDays(1)
                d
            }
            Repeat.WEEKLY -> {
                val mask = if (repeatDays == 0) (1 shl (start.dayOfWeek.value - 1)) else repeatDays
                var d = start.plusDays(1)
                var guard = 0
                while ((mask and (1 shl (d.dayOfWeek.value - 1))) == 0 && guard < 8) { d = d.plusDays(1); guard++ }
                d
            }
            Repeat.MONTHLY -> {
                val m = start.plusMonths(1)
                m.withDayOfMonth(repeatDayOfMonth.coerceIn(1, m.lengthOfMonth()))
            }
            else -> return null
        }
        if (repeatEndType == Repeat.END_DATE) {
            val end = repeatEndDate ?: return null
            if (nextStart.toEpochDay() > end) return null
        }
        val shift = nextStart.toEpochDay() - planStart
        val zone = ZoneId.systemDefault()
        val newDeadline = deadline?.let {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(it), zone).plusDays(shift).atZone(zone).toInstant().toEpochMilli()
        }
        return copy(
            id = 0,
            planStart = planStart + shift,
            planEnd = planEnd + shift,
            deadline = newDeadline,
            status = Status.OPEN,
            completedAt = null,
            snoozedUntil = null,
            repeatCount = if (repeatEndType == Repeat.END_COUNT) repeatCount - 1 else repeatCount,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
        )
    }
}

@Entity(tableName = "labels")
data class Label(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Long,
)

/** Sort key: quadrant, then priority, then time/deadline. */
val taskOrder: Comparator<Task> = compareBy<Task>({ it.quadrant.ordinal }, { it.priority }, { it.scheduledMinutes ?: 24 * 60 }, { it.deadline ?: Long.MAX_VALUE }, { it.id })
