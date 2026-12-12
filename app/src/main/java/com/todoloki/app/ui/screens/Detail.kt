package com.todoloki.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.todoloki.app.data.Repeat
import com.todoloki.app.data.Status
import com.todoloki.app.data.Task
import com.todoloki.app.ui.Chip
import com.todoloki.app.ui.DateDialog
import com.todoloki.app.ui.QuadMark
import com.todoloki.app.ui.StatusPill
import com.todoloki.app.ui.Ui
import com.todoloki.app.ui.fmtDateTime
import com.todoloki.app.ui.fmtDay
import com.todoloki.app.ui.fmtReminder
import com.todoloki.app.ui.fmtTime
import com.todoloki.app.ui.millisToLdt
import com.todoloki.app.ui.repeatSummary
import com.todoloki.app.ui.shownStatus
import com.todoloki.app.ui.theme.LocalPalette
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Composable
fun TopBar(onBack: () -> Unit, title: String = "", actions: @Composable () -> Unit = {}) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = p.text) }
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = p.text, modifier = Modifier.weight(1f))
        actions()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(ui: Ui, id: Long) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val tasks by ui.vm.tasks.collectAsState()
    val labels by ui.vm.labels.collectAsState()
    val list = tasks ?: return
    val t = list.firstOrNull { it.id == id }
    if (t == null) {
        Column(Modifier.fillMaxSize()) {
            TopBar({ ui.back() })
            Text("This task no longer exists.", color = p.muted, modifier = Modifier.padding(24.dp))
        }
        return
    }
    var menu by remember { mutableStateOf(false) }
    var postpone by remember { mutableStateOf(false) }
    fun open(uri: String) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { ui.toast("No app can open this") } }

    Column(Modifier.fillMaxSize()) {
        TopBar({ ui.back() }) {
            IconButton(onClick = { ui.edit(t.id) }) { Icon(Icons.Rounded.Edit, "Edit", tint = p.text) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More", tint = p.text) }
                DropdownMenu(menu, { menu = false }, containerColor = if (p.isLoki) p.raised else p.bg) {
                    if (t.isActive) DropdownMenuItem(text = { Text("Close without doing", color = p.text) }, onClick = { menu = false; ui.vm.setStatus(t.id, Status.CLOSED) })
                    DropdownMenuItem(text = { Text("Duplicate", color = p.text) }, onClick = {
                        menu = false; ui.vm.duplicate(t); ui.toast("Copy added")
                    })
                    DropdownMenuItem(text = { Text("Delete", color = p.danger) }, leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = p.danger) },
                        onClick = { menu = false; ui.back(); ui.deleteWithUndo(t) })
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(shownStatus(t))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(p.surface).padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuadMark(t.quadrant, 9.dp); Spacer(Modifier.width(6.dp))
                    Text(t.quadrant.label, fontSize = 11.sp, color = p.text, fontWeight = FontWeight.SemiBold)
                }
                Text("P${t.priority}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (t.priority == 1) p.onAccent else p.text,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (t.priority == 1) p.accent else p.surface).padding(horizontal = 8.dp, vertical = 3.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(t.title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = p.text, lineHeight = 32.sp,
                fontFamily = if (p.isLoki) p.titleFont else null,
                textDecoration = if (t.status == Status.DONE) TextDecoration.LineThrough else null)
            if (t.description.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(t.description, fontSize = 15.sp, color = p.muted, lineHeight = 22.sp)
            }
            Spacer(Modifier.height(18.dp))
            InfoBox {
                val plan = if (t.planStart == t.planEnd) fmtDay(t.startDate) else "${fmtDay(t.startDate)} → ${fmtDay(t.endDate)}"
                Info(Icons.Rounded.Event, "Plan", plan)
                Info(Icons.Rounded.Schedule, "Time", t.time?.let { fmtTime(it) } ?: "Any time")
                if (t.time != null) Info(Icons.Rounded.Alarm, "Reminder", fmtReminder(t.reminderMinutes))
                Info(Icons.Rounded.Flag, "Deadline", t.deadline?.let { fmtDateTime(it) } ?: "None",
                    valueColor = if (t.deadline != null && t.isOverdue()) p.danger else null)
                if (t.repeatType != Repeat.NONE) Info(Icons.Rounded.Repeat, "Repeat", repeatSummary(t))
                t.snoozedUntil?.let { if (it > System.currentTimeMillis()) Info(Icons.Rounded.Timer, "Snoozed until", fmtTime(millisToLdt(it).toLocalTime())) }
                t.completedAt?.let { Info(Icons.Rounded.Event, if (t.status == Status.CLOSED) "Closed" else "Completed", fmtDateTime(it)) }
            }
            val ls = labels.filter { it.id in t.labelIdList }
            if (ls.isNotEmpty()) {
                Block("Labels", Icons.AutoMirrored.Rounded.Label) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ls.forEach { Chip(it.name, false, {}, dot = Color(it.color)) }
                    }
                }
            }
            if (t.linkList.isNotEmpty()) Block("Links", Icons.Rounded.Link) {
                t.linkList.forEach { l ->
                    Text(l, color = p.accent.let { if (!p.isLoki && !p.isDark && p.accent == Color(0xFF0A0A0A)) Color(0xFF2563EB) else it },
                        fontSize = 14.sp, textDecoration = TextDecoration.Underline,
                        modifier = Modifier.fillMaxWidth().clickable { open(if (l.contains("://")) l else "https://$l") }.padding(vertical = 6.dp))
                }
            }
            if (t.contactName.isNotBlank() || t.contactPhone.isNotBlank() || t.contactEmail.isNotBlank()) Block("Contact", null) {
                if (t.contactName.isNotBlank()) Text(t.contactName, fontSize = 15.sp, color = p.text, fontWeight = FontWeight.Medium)
                val sub = listOf(t.contactPhone, t.contactEmail).filter { it.isNotBlank() }.joinToString(" · ")
                if (sub.isNotBlank()) Text(sub, fontSize = 13.sp, color = p.muted)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (t.contactPhone.isNotBlank()) {
                        Chip("Call", false, { open("tel:${t.contactPhone}") }, icon = Icons.Rounded.Phone)
                        Chip("Message", false, { open("sms:${t.contactPhone}") }, icon = Icons.Rounded.Sms)
                    }
                    if (t.contactEmail.isNotBlank()) Chip("Email", false, { open("mailto:${t.contactEmail}") }, icon = Icons.Rounded.Email)
                }
            }
            if (t.notes.isNotBlank()) Block("Notes", Icons.AutoMirrored.Rounded.Notes) {
                Text(t.notes, fontSize = 15.sp, color = p.text, lineHeight = 22.sp)
            }
            Spacer(Modifier.height(24.dp))
        }
        // action bar
        Row(
            Modifier.fillMaxWidth().background(if (p.isLoki) p.surface else p.bg).navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (t.isActive) {
                if (t.status == Status.OPEN) ActionButton("Start", Modifier.weight(1f)) { ui.vm.setStatus(t.id, Status.IN_PROGRESS) }
                ActionButton("Postpone", Modifier.weight(1f)) { postpone = true }
                ActionButton("Done", Modifier.weight(1.2f), primary = true) { ui.vm.complete(t.id); ui.back() }
            } else {
                ActionButton("Reopen", Modifier.weight(1f), primary = true) { ui.vm.setStatus(t.id, Status.OPEN) }
            }
        }
    }
    if (postpone) PostponeSheet(ui, t) { postpone = false }
}

@Composable
fun ActionButton(text: String, modifier: Modifier = Modifier, primary: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier.height(50.dp).clip(RoundedCornerShape(14.dp))
            .background(if (primary) p.accent else p.surface)
            .then(if (!primary && p.isLoki) Modifier.border(1.dp, p.line, RoundedCornerShape(14.dp)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, color = if (primary) p.onAccent else p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun InfoBox(content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.surface).padding(horizontal = 16.dp, vertical = 6.dp)) { content() }
}

@Composable
private fun Info(icon: ImageVector, label: String, value: String, valueColor: Color? = null) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = p.faint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp, color = p.muted, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, color = valueColor ?: p.text, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Block(title: String, icon: ImageVector?, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted, modifier = Modifier.padding(bottom = 8.dp))
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostponeSheet(ui: Ui, t: Task, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    var pick by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (p.isLoki) p.surface else p.bg) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text("Snooze", fontSize = 13.sp, color = p.muted, fontWeight = FontWeight.SemiBold)
            Row(Modifier.padding(top = 10.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 30).forEach { m -> Chip("$m min", false, { ui.vm.snooze(t.id, m); ui.toast("Snoozed for $m min"); onDismiss() }) }
            }
            Text("Move to", fontSize = 13.sp, color = p.muted, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Option("Later today", "18:00 or in an hour") { ui.vm.laterToday(t.id); ui.toast("Moved to later today"); onDismiss() }
            Option("Tomorrow", fmtDay(today.plusDays(1))) { ui.vm.postpone(t.id, today.plusDays(1)); ui.toast("Moved to tomorrow"); onDismiss() }
            val monday = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
            Option("Next week", fmtDay(monday)) { ui.vm.postpone(t.id, monday); ui.toast("Moved to next week"); onDismiss() }
            Option("Pick a date", "Choose any day") { pick = true }
        }
    }
    if (pick) DateDialog(t.startDate, { pick = false }) { d -> ui.vm.postpone(t.id, d); ui.toast("Moved to ${fmtDay(d)}"); onDismiss() }
}

@Composable
private fun Option(title: String, sub: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 16.sp, color = p.text, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(sub, fontSize = 13.sp, color = p.muted)
    }
}
