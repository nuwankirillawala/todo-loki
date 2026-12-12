package com.todoloki.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.todoloki.app.data.Status
import com.todoloki.app.data.Task
import com.todoloki.app.data.taskOrder
import com.todoloki.app.ui.AppViewModel
import com.todoloki.app.ui.EmptyNote
import com.todoloki.app.ui.ScreenTitle
import com.todoloki.app.ui.SectionLabel
import com.todoloki.app.ui.TaskRow
import com.todoloki.app.ui.Ui
import com.todoloki.app.ui.fmtTime
import com.todoloki.app.ui.millisToLdt
import com.todoloki.app.ui.theme.Inter
import com.todoloki.app.ui.theme.LocalPalette
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(ui: Ui) {
    val p = LocalPalette.current
    val all by ui.vm.tasks.collectAsState()
    val labels by ui.vm.labels.collectAsState()
    val tasks = all ?: return
    val now = LocalDateTime.now()
    val today = now.toLocalDate()
    val late = tasks.filter { it.isOverdue(now) }.sortedWith(taskOrder)
    val todays = tasks.filter { it.isActive && !it.isOverdue(now) && (it.isOnDay(today) || it.isDueToday(today)) }
    val timed = todays.filter { it.scheduledMinutes != null }.sortedBy { it.scheduledMinutes }
    val anytime = todays.filter { it.scheduledMinutes == null }.sortedWith(taskOrder)
    val doneToday = tasks.filter { it.status == Status.DONE && it.completedAt?.let { c -> millisToLdt(c).toLocalDate() == today } == true }
        .sortedByDescending { it.completedAt }
    var showDone by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp)
        ) {
            item {
                ScreenTitle(
                    "Today",
                    today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                ) {
                    IconButton(onClick = { ui.settings() }) { Icon(Icons.Rounded.Settings, "Settings", tint = p.muted) }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat("To do", todays.size, Modifier.weight(1f))
                    Stat("Late", late.size, Modifier.weight(1f), danger = late.isNotEmpty())
                    Stat("Done", doneToday.size, Modifier.weight(1f))
                }
            }
            if (p.isLoki && ui.settings.showAssistant) {
                item {
                    AssistantCard(ui.settings, assistantLine(late, timed + anytime, doneToday.size, now), Modifier.padding(top = 12.dp))
                }
            }
            if (late.isNotEmpty()) {
                item { SectionLabel("Late", color = p.danger, trailing = "${late.size}") }
                items(late, key = { "l${it.id}" }) { t ->
                    TaskRow(t, labels, { ui.open(t.id) }, { ui.vm.complete(t.id) }, showDate = true)
                }
            }
            if (timed.isNotEmpty()) {
                item { SectionLabel("Timetable") }
                items(timed, key = { "t${it.id}" }) { t -> TimedRow(ui, t, labels, now) }
            }
            if (anytime.isNotEmpty()) {
                item { SectionLabel(if (timed.isEmpty()) "Tasks" else "Any time") }
                items(anytime, key = { "a${it.id}" }) { t ->
                    TaskRow(t, labels, { ui.open(t.id) }, { ui.vm.complete(t.id) }, onStart = { ui.vm.setStatus(t.id, Status.IN_PROGRESS) })
                }
            }
            if (late.isEmpty() && todays.isEmpty()) {
                item { EmptyNote(if (doneToday.isEmpty()) "A clear day" else "All done for today", "Add a task below, or plan ahead in All tasks.") }
            }
            if (doneToday.isNotEmpty()) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(10.dp)).clickable { showDone = !showDone }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Done today · ${doneToday.size}", color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Icon(if (showDone) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = p.faint)
                    }
                }
                if (showDone) items(doneToday, key = { "d${it.id}" }) { t ->
                    TaskRow(t, labels, { ui.open(t.id) }, { ui.vm.setStatus(t.id, Status.OPEN) })
                }
            }
        }
        QuickAdd(ui.vm, Modifier.align(Alignment.BottomCenter)) { ui.edit(day = LocalDate.now().toEpochDay()) }
    }
}

private fun assistantLine(late: List<Task>, todo: List<Task>, done: Int, now: LocalDateTime): String {
    val next = todo.filter { it.scheduledMinutes != null && it.scheduledMinutes >= now.hour * 60 + now.minute }.minByOrNull { it.scheduledMinutes!! }
    return when {
        late.isNotEmpty() -> "${late.size} task${if (late.size == 1) " has" else "s have"} slipped. Start with \"${late.first().title}\"."
        next != null -> "Next up at ${fmtTime(next.time!!)}: \"${next.title}\"."
        todo.isNotEmpty() -> "${todo.size} task${if (todo.size == 1) "" else "s"} left. Begin with \"${todo.sortedWith(taskOrder).first().title}\"."
        done > 0 -> "All done. The timeline is in order."
        else -> "Nothing planned. A rare, quiet day."
    }
}

@Composable
private fun Stat(label: String, n: Int, modifier: Modifier, danger: Boolean = false) {
    val p = LocalPalette.current
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(if (danger) p.dangerSoft else p.surface).padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text("$n", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if (danger) p.danger else p.text,
            fontFamily = if (p.isLoki) p.titleFont else Inter)
        Text(label, fontSize = 12.sp, color = if (danger) p.danger else p.muted, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TimedRow(ui: Ui, t: Task, labels: List<com.todoloki.app.data.Label>, now: LocalDateTime) {
    val p = LocalPalette.current
    val mins = t.scheduledMinutes ?: 0
    val nowM = now.hour * 60 + now.minute
    val current = t.status == Status.IN_PROGRESS || (nowM >= mins && nowM < mins + 60)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(48.dp), horizontalAlignment = Alignment.Start) {
            Text(fmtTime(t.time!!), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (current) p.text else p.muted)
        }
        Box(Modifier.width(2.dp).height(44.dp).background(if (current) p.accent else p.line))
        TaskRow(t, labels, { ui.open(t.id) }, { ui.vm.complete(t.id) }, Modifier.padding(start = 4.dp), showTime = false,
            onStart = { ui.vm.setStatus(t.id, Status.IN_PROGRESS) })
    }
}

@Composable
private fun QuickAdd(vm: AppViewModel, modifier: Modifier, onMore: () -> Unit) {
    val p = LocalPalette.current
    var text by remember { mutableStateOf("") }
    fun submit() { if (text.isNotBlank()) { vm.quickAdd(text); text = "" } }
    Box(
        modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, p.bg, p.bg)))
            .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars))
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp))
                .background(if (p.isLoki) p.raised else p.surface)
                .border(1.dp, p.line, RoundedCornerShape(16.dp)).padding(start = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMore) { Icon(Icons.Rounded.Add, "New task with details", tint = p.muted) }
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) Text("Add a task for today", color = p.faint, fontSize = 15.sp)
                BasicTextField(
                    text, { text = it }, singleLine = true,
                    textStyle = TextStyle(color = p.text, fontSize = 15.sp, fontFamily = Inter),
                    cursorBrush = SolidColor(p.accent),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (text.isNotBlank()) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(p.accent).clickable { submit() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ArrowUpward, "Add", tint = p.onAccent, modifier = Modifier.size(20.dp)) }
            }
        }
    }
}
