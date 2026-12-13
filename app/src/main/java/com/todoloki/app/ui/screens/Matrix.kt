package com.todoloki.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.todoloki.app.data.Quadrant
import com.todoloki.app.data.Task
import com.todoloki.app.data.taskOrder
import com.todoloki.app.ui.QuadMark
import com.todoloki.app.ui.ScreenTitle
import com.todoloki.app.ui.Shown
import com.todoloki.app.ui.Ui
import com.todoloki.app.ui.fmtDay
import com.todoloki.app.ui.fmtTime
import com.todoloki.app.ui.shownStatus
import com.todoloki.app.ui.theme.LocalPalette
import java.time.LocalDate

@Composable
fun MatrixScreen(ui: Ui) {
    val all by ui.vm.tasks.collectAsState()
    val active = (all ?: emptyList()).filter { it.isActive }.sortedWith(taskOrder)
    val by = active.groupBy { it.quadrant }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ScreenTitle("Matrix", "Tap a title to see its list · long-press a task to move it", Modifier.padding(horizontal = 4.dp))
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 6.dp)) {
            Text("Urgent", fontSize = 11.sp, color = LocalPalette.current.faint, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Not urgent", fontSize = 11.sp, color = LocalPalette.current.faint, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 10.dp))
        }
        Column(Modifier.weight(1f).padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Cell(ui, Quadrant.DO_FIRST, by[Quadrant.DO_FIRST].orEmpty(), Modifier.weight(1f))
                Cell(ui, Quadrant.SCHEDULE, by[Quadrant.SCHEDULE].orEmpty(), Modifier.weight(1f))
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Cell(ui, Quadrant.DELEGATE, by[Quadrant.DELEGATE].orEmpty(), Modifier.weight(1f))
                Cell(ui, Quadrant.ELIMINATE, by[Quadrant.ELIMINATE].orEmpty(), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Cell(ui: Ui, q: Quadrant, tasks: List<Task>, modifier: Modifier) {
    val p = LocalPalette.current
    val tint = if (p.isLoki || p.colorQuadrants) p.quadColor(q).copy(alpha = if (p.isDark) 0.10f else 0.07f) else androidx.compose.ui.graphics.Color.Transparent
    Column(
        modifier.fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(if (p.isLoki) p.surface else p.bg).background(tint)
            .border(1.dp, p.line, RoundedCornerShape(18.dp)).padding(12.dp)
    ) {
        Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable { ui.showView(q.name) }, verticalAlignment = Alignment.CenterVertically) {
            QuadMark(q, 12.dp)
            Spacer(Modifier.width(8.dp))
            Text(q.label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text, modifier = Modifier.weight(1f), fontFamily = if (p.isLoki) p.titleFont else null)
            Text("${tasks.size} ›", fontSize = 13.sp, color = p.muted, fontWeight = FontWeight.SemiBold)
        }
        Text(q.hint, fontSize = 11.sp, color = p.faint, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tasks, key = { it.id }) { t -> MiniTask(ui, t) }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp))
                .clickable { ui.edit(quadrant = q.ordinal, day = LocalDate.now().toEpochDay()) }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Add, null, tint = p.muted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add", fontSize = 12.sp, color = p.muted, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MiniTask(ui: Ui, t: Task) {
    val p = LocalPalette.current
    var menu by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val s = shownStatus(t)
    Box {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (p.isLoki) p.raised else p.surface)
                .combinedClickable(onClick = { ui.open(t.id) }, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); menu = true })
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(t.title, fontSize = 13.sp, color = p.text, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val meta = buildList {
                if (s == Shown.LATE) add("Late")
                add(fmtDay(t.startDate))
                t.time?.let { add(fmtTime(it)) }
                if (t.priority != 2) add("P${t.priority}")
            }.joinToString(" · ")
            Text(meta, fontSize = 11.sp, color = if (s == Shown.LATE) p.danger else p.muted, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
        }
        DropdownMenu(menu, { menu = false }, containerColor = if (p.isLoki) p.raised else p.bg) {
            Text("Move to", fontSize = 12.sp, color = p.muted, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            Quadrant.entries.filter { it != t.quadrant }.forEach { q ->
                DropdownMenuItem(
                    text = { Text(q.label, color = p.text) },
                    leadingIcon = { QuadMark(q, 12.dp) },
                    onClick = { menu = false; ui.vm.move(t.id, q) }
                )
            }
            DropdownMenuItem(text = { Text("Mark done", color = p.text) }, onClick = { menu = false; ui.vm.complete(t.id) })
        }
    }
}
