package com.todoloki.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.todoloki.app.data.Quadrant
import com.todoloki.app.data.Task
import com.todoloki.app.data.taskOrder
import com.todoloki.app.ui.Chip
import com.todoloki.app.ui.EmptyNote
import com.todoloki.app.ui.QuadMark
import com.todoloki.app.ui.ScreenTitle
import com.todoloki.app.ui.SectionLabel
import com.todoloki.app.ui.Shown
import com.todoloki.app.ui.TaskRow
import com.todoloki.app.ui.Ui
import com.todoloki.app.ui.fmtDay
import com.todoloki.app.ui.shownStatus
import com.todoloki.app.ui.theme.Inter
import com.todoloki.app.ui.theme.LocalPalette
import java.time.LocalDate
import java.time.LocalDateTime

private enum class Sort(val label: String) { SMART("Smart"), DATE("Plan date"), DEADLINE("Deadline"), PRIORITY("Priority"), QUADRANT("Quadrant"), TITLE("Title"), NEWEST("Newest") }

/** Eisenhower views shown as tabs at the top of All tasks. */
enum class TaskView(val label: String, val quadrant: Quadrant?, val note: String, val test: (Task) -> Boolean) {
    ALL("All", null, "", { true }),
    URGENT("Urgent", null, "Do first + Delegate: tasks that need attention soon", { it.urgent }),
    IMPORTANT("Important", null, "Do first + Schedule: tasks that move your goals", { it.important }),
    DO_FIRST("Do first", Quadrant.DO_FIRST, "Urgent and important: do these now", { it.quadrant == Quadrant.DO_FIRST }),
    SCHEDULE("Schedule", Quadrant.SCHEDULE, "Important, not urgent: plan a time for these", { it.quadrant == Quadrant.SCHEDULE }),
    DELEGATE("Delegate", Quadrant.DELEGATE, "Urgent, not important: hand off or keep short", { it.quadrant == Quadrant.DELEGATE }),
    ELIMINATE("Eliminate", Quadrant.ELIMINATE, "Neither: drop these or do them last", { it.quadrant == Quadrant.ELIMINATE });
}

private val activeStatuses = setOf(Shown.OPEN, Shown.IN_PROGRESS, Shown.DUE, Shown.LATE)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AllTasksScreen(ui: Ui, initialView: String? = null) {
    val p = LocalPalette.current
    val all by ui.vm.tasks.collectAsState()
    val labels by ui.vm.labels.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var statuses by remember { mutableStateOf(activeStatuses) }
    var view by rememberSaveable(initialView) { mutableStateOf(TaskView.entries.firstOrNull { it.name == initialView } ?: TaskView.ALL) }
    var prios by remember { mutableStateOf(emptySet<Int>()) }
    var labelSel by remember { mutableStateOf(emptySet<Long>()) }
    var from by remember { mutableStateOf<Long?>(null) }
    var to by remember { mutableStateOf<Long?>(null) }
    var sort by rememberSaveable { mutableStateOf(Sort.SMART) }
    var sheet by remember { mutableStateOf<String?>(null) }
    var rangeDialog by remember { mutableStateOf(false) }

    val now = LocalDateTime.now()
    val today = now.toLocalDate()
    val q = query.trim().lowercase()
    val base = (all ?: emptyList()).filter { t ->
        (q.isEmpty() || t.title.lowercase().contains(q) || t.description.lowercase().contains(q) || t.notes.lowercase().contains(q)) &&
            shownStatus(t, now) in statuses &&
            (prios.isEmpty() || t.priority in prios) &&
            (labelSel.isEmpty() || t.labelIdList.any { it in labelSel }) &&
            (from == null || t.planEnd >= from!!) && (to == null || t.planStart <= to!!)
    }
    val list = base.filter(view.test)
    val sorted = when (sort) {
        Sort.SMART, Sort.DATE -> list.sortedWith(compareBy<Task>({ it.planStart }).then(taskOrder))
        Sort.DEADLINE -> list.sortedWith(compareBy<Task>({ it.deadline ?: Long.MAX_VALUE }).then(taskOrder))
        Sort.PRIORITY -> list.sortedWith(compareBy<Task>({ it.priority }).then(taskOrder))
        Sort.QUADRANT -> list.sortedWith(taskOrder)
        Sort.TITLE -> list.sortedBy { it.title.lowercase() }
        Sort.NEWEST -> list.sortedByDescending { it.createdAt }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp)) {
            item { ScreenTitle(if (view == TaskView.ALL) "All tasks" else view.label, "${list.size} shown") }
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskView.entries.forEach { v ->
                        ViewTab(v, base.count(v.test), v == view) { view = v }
                    }
                }
            }
            if (view.note.isNotEmpty()) item {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(12.dp)).background(p.surface).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    view.quadrant?.let { QuadMark(it, 12.dp); Spacer(Modifier.width(10.dp)) }
                    Text(view.note, fontSize = 13.sp, color = p.muted)
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(p.surface).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, null, tint = p.faint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Search tasks", color = p.faint, fontSize = 15.sp)
                        BasicTextField(query, { query = it }, singleLine = true, cursorBrush = SolidColor(p.accent),
                            textStyle = TextStyle(color = p.text, fontSize = 15.sp, fontFamily = Inter), modifier = Modifier.fillMaxWidth())
                    }
                    if (query.isNotEmpty()) Icon(Icons.Rounded.Close, "Clear", tint = p.muted, modifier = Modifier.size(20.dp).clickable { query = "" })
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Chip("Sort: ${sort.label}", false, { sheet = "sort" }, icon = Icons.AutoMirrored.Rounded.Sort)
                    Chip(
                        when (statuses) { activeStatuses -> "Active"; Shown.entries.toSet() -> "Any status"; else -> statuses.joinToString(", ") { it.label } },
                        statuses != activeStatuses, { sheet = "status" })
                    Chip(if (prios.isEmpty()) "Priority" else prios.sorted().joinToString(", ") { "P$it" }, prios.isNotEmpty(), { sheet = "prio" })
                    if (labels.isNotEmpty()) Chip(
                        if (labelSel.isEmpty()) "Label" else labels.filter { it.id in labelSel }.joinToString(", ") { it.name },
                        labelSel.isNotEmpty(), { sheet = "label" })
                    Chip(
                        if (from == null && to == null) "Dates" else "${from?.let { fmtDay(LocalDate.ofEpochDay(it)) } ?: "…"} – ${to?.let { fmtDay(LocalDate.ofEpochDay(it)) } ?: "…"}",
                        from != null || to != null, { rangeDialog = true })
                    val anyFilter = statuses != activeStatuses || prios.isNotEmpty() || labelSel.isNotEmpty() || from != null || to != null
                    if (anyFilter) Chip("Clear", false, {
                        statuses = activeStatuses; prios = emptySet(); labelSel = emptySet(); from = null; to = null
                    }, icon = Icons.Rounded.Close)
                }
            }
            if (sorted.isEmpty()) item { EmptyNote("No tasks here", if (all.isNullOrEmpty()) "Tap + to add your first task." else "Try a different search or filter.") }
            if (sort == Sort.SMART) {
                val groups = sorted.groupBy { t ->
                    val s = shownStatus(t, now)
                    when {
                        s == Shown.DONE || s == Shown.CLOSED -> "Finished"
                        s == Shown.LATE -> "Late"
                        t.isOnDay(today) || t.isDueToday(today) -> "Today"
                        t.planStart == today.toEpochDay() + 1 -> "Tomorrow"
                        t.planStart <= today.toEpochDay() + 7 -> "This week"
                        else -> "Later"
                    }
                }
                listOf("Late", "Today", "Tomorrow", "This week", "Later", "Finished").forEach { g ->
                    val group = groups[g] ?: return@forEach
                    item(key = "h$g") { SectionLabel(g, color = if (g == "Late") p.danger else null, trailing = "${group.size}") }
                    items(group, key = { it.id }) { t ->
                        TaskRow(t, labels, { ui.open(t.id) }, { toggle(ui, t) }, showDate = g != "Today")
                    }
                }
            } else {
                items(sorted, key = { it.id }) { t -> TaskRow(t, labels, { ui.open(t.id) }, { toggle(ui, t) }, showDate = true) }
            }
        }
        FloatingActionButton(
            onClick = { ui.edit(quadrant = view.quadrant?.ordinal ?: if (view == TaskView.URGENT) Quadrant.DO_FIRST.ordinal else -1) }, containerColor = p.accent, contentColor = p.onAccent,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Rounded.Add, "New task") }
    }

    if (sheet != null) {
        ModalBottomSheet(onDismissRequest = { sheet = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (p.isLoki) p.surface else p.bg) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
                val title = mapOf("sort" to "Sort by", "status" to "Status", "prio" to "Priority", "label" to "Labels")[sheet]!!
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.text, modifier = Modifier.padding(bottom = 14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (sheet) {
                        "sort" -> Sort.entries.forEach { s -> Chip(s.label, sort == s, { sort = s; sheet = null }) }
                        "status" -> {
                            Chip("Active", statuses == activeStatuses, { statuses = activeStatuses })
                            Chip("Any", statuses == Shown.entries.toSet(), { statuses = Shown.entries.toSet() })
                            Shown.entries.forEach { s -> Chip(s.label, s in statuses && statuses != activeStatuses && statuses != Shown.entries.toSet(), {
                                val base = if (statuses == activeStatuses || statuses == Shown.entries.toSet()) emptySet() else statuses
                                statuses = (if (s in base) base - s else base + s).ifEmpty { activeStatuses }
                            }) }
                        }
                        "prio" -> listOf(1 to "P1 · High", 2 to "P2 · Normal", 3 to "P3 · Low").forEach { (n, l) ->
                            Chip(l, n in prios, { prios = if (n in prios) prios - n else prios + n })
                        }
                        "label" -> labels.forEach { l ->
                            Chip(l.name, l.id in labelSel, { labelSel = if (l.id in labelSel) labelSel - l.id else labelSel + l.id }, dot = Color(l.color))
                        }
                    }
                }
                if (sheet != "sort") TextButton(onClick = { sheet = null }, modifier = Modifier.align(Alignment.End).padding(top = 12.dp)) {
                    Text("Done", color = p.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (rangeDialog) {
        val st = rememberDateRangePickerState(
            initialSelectedStartDateMillis = from?.let { it * 86_400_000L },
            initialSelectedEndDateMillis = to?.let { it * 86_400_000L })
        DatePickerDialog(
            onDismissRequest = { rangeDialog = false },
            confirmButton = { TextButton(onClick = {
                from = st.selectedStartDateMillis?.let { it / 86_400_000L }
                to = (st.selectedEndDateMillis ?: st.selectedStartDateMillis)?.let { it / 86_400_000L }
                rangeDialog = false
            }) { Text("Apply") } },
            dismissButton = { TextButton(onClick = { from = null; to = null; rangeDialog = false }) { Text("Clear") } },
        ) { DateRangePicker(st, modifier = Modifier.height(480.dp), title = { Text("Plan dates", modifier = Modifier.padding(start = 24.dp, top = 16.dp)) }) }
    }
}

private fun toggle(ui: Ui, t: Task) {
    if (t.isActive) ui.vm.complete(t.id) else ui.vm.setStatus(t.id, com.todoloki.app.data.Status.OPEN)
}

@Composable
private fun ViewTab(v: TaskView, count: Int, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.height(40.dp).clip(RoundedCornerShape(12.dp))
            .background(if (selected) p.accent else p.surface)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (v.quadrant != null) { QuadMark(v.quadrant, 10.dp); Spacer(Modifier.width(8.dp)) }
        Text(v.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (selected) p.onAccent else p.text)
        Spacer(Modifier.width(6.dp))
        Text("$count", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (selected) p.onAccent.copy(alpha = .75f) else p.muted)
    }
}
