package com.todoloki.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.todoloki.app.R
import com.todoloki.app.data.Status
import com.todoloki.app.ui.EmptyNote
import com.todoloki.app.ui.ScreenTitle
import com.todoloki.app.ui.SectionLabel
import com.todoloki.app.ui.Segmented
import com.todoloki.app.ui.TaskRow
import com.todoloki.app.ui.Ui
import com.todoloki.app.ui.fmtDay
import com.todoloki.app.ui.fmtTime
import com.todoloki.app.ui.millisToLdt
import com.todoloki.app.ui.rememberFileImage
import com.todoloki.app.ui.theme.Cinzel
import com.todoloki.app.ui.theme.LocalPalette

@Composable
fun DoneScreen(ui: Ui) {
    val p = LocalPalette.current
    val all by ui.vm.tasks.collectAsState()
    val labels by ui.vm.labels.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tasks = all ?: emptyList()
    val done = tasks.filter { it.status == Status.DONE }.sortedByDescending { it.completedAt ?: it.updatedAt }
    val closed = tasks.filter { it.status == Status.CLOSED }.sortedByDescending { it.completedAt ?: it.updatedAt }
    val list = if (tab == 0) done else closed
    val groups = list.groupBy { millisToLdt(it.completedAt ?: it.updatedAt).toLocalDate() }
    val banner = rememberFileImage(ui.settings.celebrationImage)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
        item { ScreenTitle("Done", "${done.size} completed") }
        if (p.isLoki) item {
            Box(Modifier.fillMaxWidth().height(120.dp).padding(bottom = 12.dp).clip(RoundedCornerShape(18.dp))) {
                if (banner != null) Image(banner, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Image(painterResource(R.drawable.loki_banner), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xCC0B1510), Color.Transparent))))
                Column(Modifier.align(Alignment.CenterStart).padding(18.dp)) {
                    Text("${done.size}", fontFamily = Cinzel, fontWeight = FontWeight.Bold, fontSize = 34.sp, color = Color(0xFFF3E3A8))
                    Text("tasks brought to order", fontSize = 13.sp, color = Color(0xFFD7DCCD))
                }
            }
        }
        item { Segmented(listOf("Done · ${done.size}", "Closed · ${closed.size}"), tab, { tab = it }, Modifier.padding(bottom = 4.dp)) }
        if (list.isEmpty()) item { EmptyNote(if (tab == 0) "Nothing done yet" else "No closed tasks", if (tab == 0) "Finished tasks land here." else "Tasks you decide not to do land here.") }
        groups.forEach { (day, group) ->
            item(key = "h$day") { SectionLabel(fmtDay(day), trailing = "${group.size}") }
            items(group, key = { it.id }) { t ->
                TaskRow(t, labels, { ui.open(t.id) }, { ui.vm.setStatus(t.id, Status.OPEN) }, showTime = false, trailing = {
                    Column(horizontalAlignment = Alignment.End) {
                        TextButton(onClick = { ui.vm.setStatus(t.id, Status.OPEN) }) { Text("Reopen", color = p.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                    }
                })
            }
        }
    }
}
