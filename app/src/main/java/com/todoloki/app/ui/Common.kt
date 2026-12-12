package com.todoloki.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.todoloki.app.data.Label
import com.todoloki.app.data.Quadrant
import com.todoloki.app.data.Repeat
import com.todoloki.app.data.Status
import com.todoloki.app.data.Task
import com.todoloki.app.ui.theme.LocalPalette
import com.todoloki.app.ui.theme.MarkStyle
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JTextStyle
import java.util.Locale

// ---------- formatting ----------

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
private val dayYearFmt = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault())

fun fmtTime(t: LocalTime): String = t.format(timeFmt)
fun fmtMinutes(m: Int): String = fmtTime(LocalTime.of(m / 60, m % 60))

fun fmtDay(d: LocalDate, today: LocalDate = LocalDate.now()): String = when (d) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    today.minusDays(1) -> "Yesterday"
    else -> if (d.year == today.year) d.format(dayFmt) else d.format(dayYearFmt)
}

fun millisToLdt(ms: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault())
fun LocalDateTime.toMillis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
fun fmtDateTime(ms: Long): String = millisToLdt(ms).let { "${fmtDay(it.toLocalDate())} ${fmtTime(it.toLocalTime())}" }

fun fmtReminder(m: Int?): String = when (m) {
    null -> "No reminder"
    0 -> "At start time"
    in 1..59 -> "$m min before"
    60 -> "1 hour before"
    else -> "${m / 60} h before"
}

fun weekdayShort(i: Int): String = DayOfWeek.of(i + 1).getDisplayName(JTextStyle.SHORT, Locale.getDefault())

fun repeatSummary(t: Task): String {
    val base = when (t.repeatType) {
        Repeat.NONE -> return "Doesn't repeat"
        Repeat.DAILY -> "Every day"
        Repeat.WEEKDAYS -> "Every weekday"
        Repeat.WEEKLY -> {
            val days = (0..6).filter { (t.repeatDays and (1 shl it)) != 0 }
            if (days.isEmpty()) "Every week" else "Weekly on " + days.joinToString(", ") { weekdayShort(it) }
        }
        Repeat.MONTHLY -> "Monthly on day ${t.repeatDayOfMonth}"
        Repeat.EVERY_N -> "Every ${t.repeatInterval} days"
        else -> "Repeats"
    }
    val end = when (t.repeatEndType) {
        Repeat.END_DATE -> t.repeatEndDate?.let { " · until ${fmtDay(LocalDate.ofEpochDay(it))}" } ?: ""
        Repeat.END_COUNT -> " · ${t.repeatCount} more time${if (t.repeatCount == 1) "" else "s"}"
        else -> ""
    }
    return base + end
}

enum class Shown(val label: String) { OPEN("Open"), IN_PROGRESS("In progress"), DUE("Due"), LATE("Late"), DONE("Done"), CLOSED("Closed") }

fun shownStatus(t: Task, now: LocalDateTime = LocalDateTime.now()): Shown = when {
    t.status == Status.DONE -> Shown.DONE
    t.status == Status.CLOSED -> Shown.CLOSED
    t.isOverdue(now) -> Shown.LATE
    t.isDueToday(now.toLocalDate()) -> Shown.DUE
    t.status == Status.IN_PROGRESS -> Shown.IN_PROGRESS
    else -> Shown.OPEN
}

val labelColors = listOf(0xFF6366F1, 0xFF0EA5E9, 0xFF10B981, 0xFFF59E0B, 0xFFEF4444, 0xFFEC4899, 0xFF8B5CF6, 0xFF64748B)

@Composable
fun rememberFileImage(path: String): ImageBitmap? = remember(path) {
    if (path.isBlank() || !File(path).exists()) null
    else runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
}

// ---------- small pieces ----------

@Composable
fun QuadMark(q: Quadrant, size: Dp = 10.dp) {
    val p = LocalPalette.current
    val c = p.quadColor(q)
    val style = p.markStyle(q)
    Canvas(Modifier.size(size)) {
        val r = CornerRadius(this.size.minDimension * 0.22f)
        val sw = this.size.minDimension * 0.16f
        val inset = sw / 2
        val box = Size(this.size.width - sw, this.size.height - sw)
        when (style) {
            MarkStyle.FILL -> if (p.isLoki || p.colorQuadrants) drawCircle(c) else drawRoundRect(c, cornerRadius = r)
            MarkStyle.OUTLINE -> drawRoundRect(c, Offset(inset, inset), box, r, style = Stroke(sw))
            MarkStyle.DASHED -> drawRoundRect(c, Offset(inset, inset), box, r,
                style = Stroke(sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(sw * 1.6f, sw * 1.3f))))
            MarkStyle.HALF -> {
                drawRoundRect(c, Offset(inset, inset), box, r, style = Stroke(sw))
                val w = this.size.width; val h = this.size.height
                val path = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(0f, h); close() }
                drawPath(path, c)
            }
        }
    }
}

@Composable
fun Pill(text: String, fg: Color, bg: Color, modifier: Modifier = Modifier) {
    Text(
        text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
fun StatusPill(s: Shown) {
    val p = LocalPalette.current
    when (s) {
        Shown.LATE -> Pill("Late", p.danger, p.dangerSoft)
        Shown.DUE -> Pill("Due today", p.text, p.surface)
        Shown.IN_PROGRESS -> Pill("In progress", p.accent.let { if (p.isDark || p.isLoki) it else it }, p.accentSoft)
        Shown.DONE -> Pill("Done", p.muted, p.surface)
        Shown.CLOSED -> Pill("Closed", p.muted, p.surface)
        Shown.OPEN -> Pill("Open", p.muted, p.surface)
    }
}

@Composable
fun CheckCircle(done: Boolean, onClick: () -> Unit, size: Dp = 24.dp) {
    val p = LocalPalette.current
    Box(
        Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(size).clip(CircleShape)
                .then(if (done) Modifier.background(p.accent) else Modifier.border(1.6.dp, if (p.isLoki) p.accent.copy(alpha = .7f) else p.faint, CircleShape)),
            contentAlignment = Alignment.Center
        ) {
            if (done) Icon(Icons.Rounded.Check, null, tint = p.onAccent, modifier = Modifier.size(size * 0.7f))
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color? = null, trailing: String? = null) {
    val p = LocalPalette.current
    Row(modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (p.isLoki) text.uppercase() else text, color = color ?: p.muted, fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold, letterSpacing = if (p.isLoki) 1.5.sp else 0.3.sp,
            fontFamily = if (p.isLoki) p.titleFont else null, modifier = Modifier.weight(1f)
        )
        if (trailing != null) Text(trailing, color = p.faint, fontSize = 12.sp)
    }
}

@Composable
fun MetaDot() {
    val p = LocalPalette.current
    Text(" · ", color = p.faint, fontSize = 12.sp)
}

/** One task line used across Today, All tasks and Done. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskRow(
    task: Task,
    labels: List<Label>,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onStart: (() -> Unit)? = null,
    showDate: Boolean = false,
    showTime: Boolean = true,
    onLongPress: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = LocalPalette.current
    val shown = shownStatus(task)
    val finished = task.isFinished
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onOpen, onLongClick = onLongPress)
            .padding(end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CheckCircle(finished, onToggle)
        Column(Modifier.weight(1f).padding(start = 2.dp, top = 6.dp, bottom = 6.dp)) {
            Text(
                task.title, color = if (finished) p.faint else p.text, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                textDecoration = if (task.status == Status.DONE) TextDecoration.LineThrough else null
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                QuadMark(task.quadrant, 9.dp)
                Spacer(Modifier.width(6.dp))
                Text(task.quadrant.label, color = p.muted, fontSize = 12.sp, maxLines = 1)
                if (task.priority != 2) { MetaDot(); Text("P${task.priority}", color = if (task.priority == 1) p.text else p.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                if (showDate) { MetaDot(); Text(fmtDay(task.startDate), color = p.muted, fontSize = 12.sp, maxLines = 1) }
                if (showTime) task.time?.let { MetaDot(); Text(fmtTime(it), color = p.muted, fontSize = 12.sp) }
                if (task.repeatType != Repeat.NONE) { MetaDot(); Text("↻", color = p.muted, fontSize = 12.sp) }
                val ls = labels.filter { it.id in task.labelIdList }
                if (ls.isNotEmpty()) {
                    MetaDot()
                    Text(ls.joinToString(", ") { it.name }, color = p.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                }
            }
        }
        if (trailing != null) trailing()
        else if (!finished) {
            when (shown) {
                Shown.LATE -> StatusPill(shown)
                Shown.IN_PROGRESS -> StatusPill(shown)
                Shown.DUE -> if (task.deadline != null) StatusPill(shown)
                else -> {}
            }
            if (onStart != null && task.status == Status.OPEN && shown != Shown.LATE) {
                Box(
                    Modifier.padding(start = 6.dp).size(32.dp).clip(CircleShape).background(p.surface).clickable(onClick = onStart),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.PlayArrow, "Start", tint = p.muted, modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surface).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { i, o ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(9.dp))
                    .background(if (sel) (if (p.isLoki) p.accent else if (p.isDark) p.raised else Color.White) else Color.Transparent)
                    .then(if (sel && !p.isLoki && !p.isDark) Modifier.border(1.dp, p.line, RoundedCornerShape(9.dp)) else Modifier)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(o, fontSize = 13.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (sel) (if (p.isLoki) p.onAccent else p.text) else p.muted, maxLines = 1)
            }
        }
    }
}

/** Rounded chip that can be selected. */
@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, dot: Color? = null) {
    val p = LocalPalette.current
    Row(
        modifier.height(36.dp).clip(RoundedCornerShape(50))
            .background(if (selected) p.accent else p.surface)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot != null) { Box(Modifier.size(8.dp).clip(CircleShape).background(dot)); Spacer(Modifier.width(7.dp)) }
        if (icon != null) { Icon(icon, null, tint = if (selected) p.onAccent else p.muted, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (selected) p.onAccent else p.text, maxLines = 1)
    }
}

@Composable
fun ScreenTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier, actions: @Composable () -> Unit = {}) {
    val p = LocalPalette.current
    Row(modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            if (subtitle != null) Text(subtitle, color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(
                title, color = p.title, fontFamily = p.titleFont,
                fontSize = if (p.isLoki) 28.sp else 32.sp, fontWeight = FontWeight.Bold,
                letterSpacing = if (p.isLoki) 1.sp else (-0.8).sp
            )
        }
        actions()
    }
}

@Composable
fun EmptyNote(title: String, body: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(modifier.fillMaxWidth().padding(vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(body, color = p.muted, fontSize = 14.sp)
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier.clip(RoundedCornerShape(16.dp)).background(if (p.isLoki) p.surface else p.bg)
            .border(1.dp, p.line, RoundedCornerShape(16.dp))
    ) { content() }
}
