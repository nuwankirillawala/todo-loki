package com.todoloki.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.todoloki.app.data.Quadrant
import com.todoloki.app.data.Repeat
import com.todoloki.app.data.Task
import com.todoloki.app.ui.Chip
import com.todoloki.app.ui.DateDialog
import com.todoloki.app.ui.QuadMark
import com.todoloki.app.ui.Segmented
import com.todoloki.app.ui.TimeDialog
import com.todoloki.app.ui.Ui
import com.todoloki.app.ui.fmtDateTime
import com.todoloki.app.ui.fmtDay
import com.todoloki.app.ui.fmtMinutes
import com.todoloki.app.ui.fmtReminder
import com.todoloki.app.ui.labelColors
import com.todoloki.app.ui.millisToLdt
import com.todoloki.app.ui.toMillis
import com.todoloki.app.ui.weekdayShort
import com.todoloki.app.ui.theme.Inter
import com.todoloki.app.ui.theme.LocalPalette
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

private val repeatTypes = listOf(Repeat.NONE to "Never", Repeat.DAILY to "Daily", Repeat.WEEKDAYS to "Weekdays",
    Repeat.WEEKLY to "Weekly", Repeat.MONTHLY to "Monthly", Repeat.EVERY_N to "Every N days")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditScreen(ui: Ui, id: Long, quadrant: Int, day: Long) {
    val p = LocalPalette.current
    val tasks by ui.vm.tasks.collectAsState()
    val labels by ui.vm.labels.collectAsState()
    val scope = rememberCoroutineScope()
    var d by remember { mutableStateOf<Task?>(null) }
    LaunchedEffect(tasks) {
        if (d == null && tasks != null) {
            d = if (id != 0L) tasks!!.firstOrNull { it.id == id } else {
                val q = Quadrant.entries.getOrNull(quadrant) ?: Quadrant.SCHEDULE
                val start = if (day == Long.MIN_VALUE) LocalDate.now().toEpochDay() else day
                Task(title = "", planStart = start, planEnd = start, urgent = q.urgent, important = q.important)
            }
        }
    }
    val t = d ?: return
    var dialog by remember { mutableStateOf<String?>(null) }
    var more by rememberSaveable { mutableStateOf(id != 0L && (t.links.isNotBlank() || t.contactName.isNotBlank() || t.contactPhone.isNotBlank() || t.contactEmail.isNotBlank() || t.notes.isNotBlank())) }
    var newLabel by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (id == 0L) runCatching { focus.requestFocus() } }

    fun save() {
        if (t.title.isBlank()) return
        scope.launch {
            val fixed = t.copy(
                title = t.title.trim(),
                planEnd = maxOf(t.planEnd, t.planStart),
                reminderMinutes = if (t.scheduledMinutes == null) null else t.reminderMinutes,
                repeatDayOfMonth = if (t.repeatType == Repeat.MONTHLY) t.startDate.dayOfMonth else t.repeatDayOfMonth,
                snoozedUntil = null,
            )
            ui.vm.save(fixed)
            ui.back()
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ui.back() }) { Icon(Icons.Rounded.Close, "Cancel", tint = p.text) }
            Text(if (id == 0L) "New task" else "Edit task", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = p.text, modifier = Modifier.weight(1f))
            Box(
                Modifier.padding(end = 10.dp).height(38.dp).clip(RoundedCornerShape(50))
                    .background(if (t.title.isBlank()) p.surface else p.accent)
                    .clickable(enabled = t.title.isNotBlank()) { save() }.padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) { Text("Save", color = if (t.title.isBlank()) p.faint else p.onAccent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                if (t.title.isEmpty()) Text("What needs doing?", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = p.faint)
                BasicTextField(
                    t.title, { d = t.copy(title = it) },
                    textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = p.text, fontFamily = Inter),
                    cursorBrush = SolidColor(p.accent),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus)
                )
            }
            Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                if (t.description.isEmpty()) Text("Add a description", fontSize = 15.sp, color = p.faint)
                BasicTextField(
                    t.description, { d = t.copy(description = it) },
                    textStyle = TextStyle(fontSize = 15.sp, color = p.muted, fontFamily = Inter, lineHeight = 22.sp),
                    cursorBrush = SolidColor(p.accent),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Heading("When")
            Group {
                Line(Icons.Rounded.Event, "Starts", fmtDay(t.startDate)) { dialog = "start" }
                Line(Icons.Rounded.Event, "Ends", if (t.planEnd > t.planStart) fmtDay(t.endDate) else "Same day") { dialog = "end" }
                Line(Icons.Rounded.Schedule, "Time", t.scheduledMinutes?.let { fmtMinutes(it) } ?: "Any time") { dialog = "time" }
                if (t.scheduledMinutes != null) {
                    Box {
                        Line(Icons.Rounded.Alarm, "Reminder", fmtReminder(t.reminderMinutes)) { dialog = "reminder" }
                        DropdownMenu(dialog == "reminder", { dialog = null }, containerColor = if (p.isLoki) p.raised else p.bg) {
                            listOf(null, 0, 5, 10, 15, 30, 60, 120).forEach { m ->
                                DropdownMenuItem(text = { Text(fmtReminder(m), color = p.text) }, onClick = { d = t.copy(reminderMinutes = m); dialog = null })
                            }
                        }
                    }
                }
                Line(Icons.Rounded.Flag, "Deadline", t.deadline?.let { fmtDateTime(it) } ?: "None", last = true) { dialog = "deadline" }
            }

            Heading("Quadrant")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Quadrant.DO_FIRST to Quadrant.SCHEDULE, Quadrant.DELEGATE to Quadrant.ELIMINATE).forEach { (a, b) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuadTile(a, t.quadrant == a, Modifier.weight(1f)) { d = t.copy(urgent = a.urgent, important = a.important) }
                        QuadTile(b, t.quadrant == b, Modifier.weight(1f)) { d = t.copy(urgent = b.urgent, important = b.important) }
                    }
                }
            }

            Heading("Priority")
            Segmented(listOf("P1 · High", "P2 · Normal", "P3 · Low"), t.priority - 1, { d = t.copy(priority = it + 1) })

            Heading("Labels")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                labels.forEach { l ->
                    val sel = l.id in t.labelIdList
                    Chip(l.name, sel, {
                        val ids = if (sel) t.labelIdList - l.id else t.labelIdList + l.id
                        d = t.copy(labelIds = ids.joinToString(","))
                    }, dot = Color(l.color))
                }
                Chip("New label", false, { newLabel = true }, icon = Icons.Rounded.Add)
            }

            Heading("Repeat")
            Box {
                var open by remember { mutableStateOf(false) }
                Group { Line(Icons.Rounded.Repeat, "Repeats", repeatTypes.first { it.first == t.repeatType }.second, last = true) { open = true } }
                DropdownMenu(open, { open = false }, containerColor = if (p.isLoki) p.raised else p.bg) {
                    repeatTypes.forEach { (k, v) -> DropdownMenuItem(text = { Text(v, color = p.text) }, onClick = {
                        d = t.copy(repeatType = k, repeatDays = if (k == Repeat.WEEKLY && t.repeatDays == 0) 1 shl (t.startDate.dayOfWeek.value - 1) else t.repeatDays)
                        open = false
                    }) }
                }
            }
            if (t.repeatType == Repeat.WEEKLY) {
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..6).forEach { i ->
                        val on = (t.repeatDays and (1 shl i)) != 0
                        Box(
                            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp)).background(if (on) p.accent else p.surface)
                                .clickable { d = t.copy(repeatDays = t.repeatDays xor (1 shl i)) },
                            contentAlignment = Alignment.Center
                        ) { Text(weekdayShort(i).take(2), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (on) p.onAccent else p.text) }
                    }
                }
            }
            if (t.repeatType == Repeat.EVERY_N) {
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Every", color = p.text, fontSize = 15.sp)
                    Stepper(t.repeatInterval, 1..365) { d = t.copy(repeatInterval = it) }
                    Text("days", color = p.text, fontSize = 15.sp)
                }
            }
            if (t.repeatType == Repeat.MONTHLY) {
                Text("On day ${t.startDate.dayOfMonth} of each month", color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            }
            if (t.repeatType != Repeat.NONE) {
                Text("Ends", color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
                Segmented(listOf("Never", "On a date", "After"), when (t.repeatEndType) { Repeat.END_DATE -> 1; Repeat.END_COUNT -> 2; else -> 0 }, {
                    d = when (it) {
                        1 -> t.copy(repeatEndType = Repeat.END_DATE, repeatEndDate = t.repeatEndDate ?: t.startDate.plusMonths(1).toEpochDay())
                        2 -> t.copy(repeatEndType = Repeat.END_COUNT, repeatCount = if (t.repeatCount < 1) 10 else t.repeatCount)
                        else -> t.copy(repeatEndType = Repeat.END_NEVER)
                    }
                })
                if (t.repeatEndType == Repeat.END_DATE) Group(Modifier.padding(top = 8.dp)) {
                    Line(Icons.Rounded.Event, "Last day", t.repeatEndDate?.let { fmtDay(LocalDate.ofEpochDay(it)) } ?: "Pick", last = true) { dialog = "repeatEnd" }
                }
                if (t.repeatEndType == Repeat.END_COUNT) Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Repeat", color = p.text, fontSize = 15.sp)
                    Stepper(t.repeatCount, 1..999) { d = t.copy(repeatCount = it) }
                    Text("times", color = p.text, fontSize = 15.sp)
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 22.dp).clip(RoundedCornerShape(12.dp)).clickable { more = !more }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("More details", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text, modifier = Modifier.weight(1f))
                Text("Links, contact, notes", fontSize = 13.sp, color = p.faint)
                Icon(if (more) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = p.faint)
            }
            if (more) {
                Field("Links (one per line)", t.links, single = false, type = KeyboardType.Uri) { d = t.copy(links = it) }
                Field("Contact name", t.contactName) { d = t.copy(contactName = it) }
                Field("Phone", t.contactPhone, type = KeyboardType.Phone) { d = t.copy(contactPhone = it) }
                Field("Email", t.contactEmail, type = KeyboardType.Email) { d = t.copy(contactEmail = it) }
                Field("Notes", t.notes, single = false) { d = t.copy(notes = it) }
            }
            if (id != 0L) {
                TextButton(onClick = { if (!ui.nav.popBackStack("detail/{id}", inclusive = true)) ui.back(); ui.deleteWithUndo(t) }, modifier = Modifier.padding(top = 16.dp)) {
                    Text("Delete task", color = p.danger, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    when (dialog) {
        "start" -> DateDialog(t.startDate, { dialog = null }) { day ->
            val len = t.planEnd - t.planStart
            d = t.copy(planStart = day.toEpochDay(), planEnd = day.toEpochDay() + len)
        }
        "end" -> DateDialog(t.endDate, { dialog = null }) { day -> d = t.copy(planEnd = maxOf(day.toEpochDay(), t.planStart)) }
        "time" -> TimeDialog(t.scheduledMinutes, { dialog = null }, onClear = if (t.scheduledMinutes != null) ({ d = t.copy(scheduledMinutes = null) }) else null) { m ->
            d = t.copy(scheduledMinutes = m, reminderMinutes = if (t.scheduledMinutes == null) ui.settings.reminderMinutes.takeIf { it >= 0 } else t.reminderMinutes)
        }
        "deadline" -> {
            val cur = t.deadline?.let { millisToLdt(it) }
            DateDialog(cur?.toLocalDate() ?: t.endDate, { if (dialog == "deadline") dialog = null },
                extra = if (t.deadline != null) ({ TextButton(onClick = { d = t.copy(deadline = null); dialog = null }) { Text("Remove") } }) else null
            ) { day ->
                val time = cur?.toLocalTime() ?: t.time ?: LocalTime.of(17, 0)
                d = t.copy(deadline = day.atTime(time).toMillis())
                dialog = "deadlineTime"
            }
        }
        "deadlineTime" -> {
            val cur = t.deadline?.let { millisToLdt(it) }
            TimeDialog(cur?.let { it.hour * 60 + it.minute } ?: (17 * 60), { dialog = null }) { m ->
                val day = cur?.toLocalDate() ?: t.endDate
                d = t.copy(deadline = day.atTime(m / 60, m % 60).toMillis())
            }
        }
        "repeatEnd" -> DateDialog(t.repeatEndDate?.let { LocalDate.ofEpochDay(it) } ?: t.startDate, { dialog = null }) { day ->
            d = t.copy(repeatEndDate = day.toEpochDay())
        }
    }
    if (newLabel) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newLabel = false },
            title = { Text("New label") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("e.g. Work") }) },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = {
                scope.launch {
                    val lid = ui.vm.addLabel(name, labelColors[labels.size % labelColors.size])
                    d = d?.let { cur -> cur.copy(labelIds = (cur.labelIdList + lid).joinToString(",")) }
                }
                newLabel = false
            }) { Text("Add") } },
            dismissButton = { TextButton(onClick = { newLabel = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Heading(text: String) {
    val p = LocalPalette.current
    Text(if (p.isLoki) text.uppercase() else text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted,
        letterSpacing = if (p.isLoki) 1.5.sp else 0.3.sp, fontFamily = if (p.isLoki) p.titleFont else null,
        modifier = Modifier.padding(top = 24.dp, bottom = 10.dp))
}

@Composable
private fun Group(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.surface)) { content() }
}

@Composable
private fun Line(icon: ImageVector, label: String, value: String, last: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = p.faint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, fontSize = 15.sp, color = p.text, modifier = Modifier.weight(1f))
            Text(value, fontSize = 15.sp, color = p.muted, fontWeight = FontWeight.Medium)
        }
        if (!last) Box(Modifier.fillMaxWidth().padding(start = 46.dp).height(1.dp).background(p.line))
    }
}

@Composable
private fun QuadTile(q: Quadrant, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape).background(if (selected) p.accentSoft else p.surface)
            .border(if (selected) 1.6.dp else 1.dp, if (selected) p.accent else Color.Transparent, shape)
            .clickable(onClick = onClick).padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            QuadMark(q, 12.dp); Spacer(Modifier.width(8.dp))
            Text(q.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
        }
        Text(q.hint, fontSize = 11.sp, color = p.muted, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun Stepper(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(p.surface).clickable { onChange((value - 1).coerceIn(range)) }, contentAlignment = Alignment.Center) {
            Text("−", color = p.text, fontSize = 18.sp)
        }
        Text("$value", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp))
        Box(Modifier.size(34.dp).clip(CircleShape).background(p.surface).clickable { onChange((value + 1).coerceIn(range)) }, contentAlignment = Alignment.Center) {
            Text("+", color = p.text, fontSize = 18.sp)
        }
    }
}

@Composable
private fun Field(label: String, value: String, single: Boolean = true, type: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = single, minLines = if (single) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = type, capitalization = if (type == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
    )
}
