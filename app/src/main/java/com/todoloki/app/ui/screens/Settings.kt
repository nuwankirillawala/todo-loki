package com.todoloki.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.todoloki.app.alarm.Notifications
import com.todoloki.app.alarm.Scheduler
import com.todoloki.app.backup.Backup
import com.todoloki.app.data.Label
import com.todoloki.app.data.Quadrant
import com.todoloki.app.data.Task
import com.todoloki.app.settings.AppTheme
import com.todoloki.app.settings.DarkMode
import com.todoloki.app.ui.QuadMark
import com.todoloki.app.ui.Segmented
import com.todoloki.app.ui.TimeDialog
import com.todoloki.app.ui.Ui
import com.todoloki.app.ui.fmtMinutes
import com.todoloki.app.ui.fmtReminder
import com.todoloki.app.ui.labelColors
import com.todoloki.app.ui.rememberFileImage
import com.todoloki.app.ui.theme.LocalPalette
import com.todoloki.app.ui.theme.accentChoices
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(ui: Ui) {
    val p = LocalPalette.current
    val s = ui.settings
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val labels by ui.vm.labels.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    var dialog by remember { mutableStateOf<String?>(null) }
    var imageSlot by remember { mutableStateOf("") }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }

    val notifGranted = remember(refresh) {
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
    val exactOk = remember(refresh) { Scheduler.canExact(ctx) }
    val batteryOk = remember(refresh) { ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val path = ui.vm.importImage(uri, imageSlot) ?: run { ui.toast("Couldn't read that picture"); return@launch }
            ui.vm.updateSettings { when (imageSlot) {
                "launch" -> it.copy(launchImage = path)
                "assistant" -> it.copy(assistantImage = path)
                else -> it.copy(celebrationImage = path)
            } }
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching { Backup.export(ctx, uri) }
                .onSuccess { ui.toast("Saved $it tasks") }.onFailure { ui.toast("Backup failed: ${it.message}") }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingImport = uri }

    fun pick(slot: String) { imageSlot = slot; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    fun startSettings(i: Intent) { runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    Column(Modifier.fillMaxSize()) {
        TopBar({ ui.back() }, "Settings")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding()) {

            Section("Theme")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeCard("Minimal", "Clean black & white", s.theme == AppTheme.MINIMAL, Modifier.weight(1f),
                    listOf(Color.White, Color(0xFF0A0A0A), Color(s.accent))) { ui.vm.updateSettings { it.copy(theme = AppTheme.MINIMAL) } }
                ThemeCard("Loki", "Green & gold, crown", s.theme == AppTheme.LOKI, Modifier.weight(1f),
                    listOf(Color(0xFF0B1510), Color(0xFFD9B24C), Color(0xFF5CC98F))) {
                    ui.vm.updateSettings { it.copy(theme = AppTheme.LOKI) }; ui.vm.splashDone.value = true
                }
            }

            if (s.theme == AppTheme.MINIMAL) {
                Section("Appearance")
                Segmented(listOf("Light", "Dark", "System"), s.darkMode.ordinal, { i -> ui.vm.updateSettings { it.copy(darkMode = DarkMode.entries[i]) } })
                Text("Accent colour", fontSize = 14.sp, color = p.text, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 18.dp, bottom = 10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 6) {
                    accentChoices.forEach { (name, c) ->
                        val sel = s.accent == c
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).border(2.dp, if (sel) p.text else Color.Transparent, CircleShape).padding(4.dp)
                                .clip(CircleShape).background(Color(c)).clickable { ui.vm.updateSettings { it.copy(accent = c) } },
                            contentAlignment = Alignment.Center
                        ) { if (sel) Icon(Icons.Rounded.Check, name, tint = Color.White, modifier = Modifier.size(18.dp)) }
                    }
                }
                Text(accentChoices.firstOrNull { it.second == s.accent }?.first ?: "", fontSize = 12.sp, color = p.muted, modifier = Modifier.padding(top = 6.dp))
                ToggleRow("Colour-code quadrants", "Off: shapes tell quadrants apart", s.colorQuadrants) { v -> ui.vm.updateSettings { it.copy(colorQuadrants = v) } }
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Quadrant.entries.forEach { q ->
                        Row(verticalAlignment = Alignment.CenterVertically) { QuadMark(q, 11.dp); Spacer(Modifier.width(5.dp)); Text(q.label, fontSize = 11.sp, color = p.muted) }
                    }
                }
            } else {
                Section("Loki theme")
                ToggleRow("Launch screen", "Animated crown when the app opens", s.showSplash) { v -> ui.vm.updateSettings { it.copy(showSplash = v) } }
                ToggleRow("Assistant on Today", "A small helper with hints", s.showAssistant) { v -> ui.vm.updateSettings { it.copy(showAssistant = v) } }
                var name by remember { mutableStateOf(s.assistantName) }
                OutlinedTextField(name, { name = it; ui.vm.updateSettings { st -> st.copy(assistantName = it) } },
                    label = { Text("Assistant name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                Section("Your images")
                Text("Pictures from your phone. They stay on this device.", fontSize = 13.sp, color = p.muted, modifier = Modifier.padding(bottom = 8.dp))
                ImageRow("Launch picture", "Replaces the crown screen", s.launchImage, { pick("launch") }) { ui.vm.updateSettings { it.copy(launchImage = "") }; File(s.launchImage).delete() }
                ImageRow("Assistant picture", "Shown in the assistant card", s.assistantImage, { pick("assistant") }) { ui.vm.updateSettings { it.copy(assistantImage = "") }; File(s.assistantImage).delete() }
                ImageRow("Done banner", "Top of the Done screen", s.celebrationImage, { pick("celebration") }) { ui.vm.updateSettings { it.copy(celebrationImage = "") }; File(s.celebrationImage).delete() }
            }

            Section("Text size")
            val scales = listOf(0.9f, 1f, 1.15f)
            Segmented(listOf("Small", "Default", "Large"), scales.indexOfFirst { kotlin.math.abs(it - s.textScale) < 0.01f }.coerceAtLeast(0),
                { i -> ui.vm.updateSettings { it.copy(textScale = scales[i]) } })

            Section("Notifications")
            if (!notifGranted) WarnRow("Notifications are off", "Allow them so alerts can reach you") {
                if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (!exactOk && Build.VERSION.SDK_INT >= 31) WarnRow("Exact alarms are off", "Alerts may arrive a few minutes late") {
                startSettings(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
            }
            if (!batteryOk) WarnRow("Battery optimisation is on", "Turn it off so alerts aren't delayed") {
                startSettings(Intent(AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
            }
            ToggleRow("Daily summary", "A morning overview of your day", s.summaryEnabled) { v -> ui.vm.updateSettings(reschedule = true) { it.copy(summaryEnabled = v) } }
            if (s.summaryEnabled) ValueRow("Summary time", fmtMinutes(s.summaryMinutes)) { dialog = "summary" }
            Box {
                ValueRow("Default reminder", fmtReminder(s.reminderMinutes.takeIf { it >= 0 })) { dialog = "reminder" }
                DropdownMenu(dialog == "reminder", { dialog = null }, containerColor = if (p.isLoki) p.raised else p.bg) {
                    listOf(-1, 0, 5, 10, 15, 30, 60).forEach { m ->
                        DropdownMenuItem(text = { Text(fmtReminder(m.takeIf { it >= 0 }), color = p.text) },
                            onClick = { ui.vm.updateSettings { it.copy(reminderMinutes = m) }; dialog = null })
                    }
                }
            }
            Text("Snooze from a notification", fontSize = 14.sp, color = p.text, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
            val snoozes = listOf(5, 10, 15, 30)
            Segmented(snoozes.map { "$it min" }, snoozes.indexOf(s.snoozeMinutes).coerceAtLeast(0), { i -> ui.vm.updateSettings { it.copy(snoozeMinutes = snoozes[i]) } })
            ValueRow("Send a test alert", "") {
                Notifications.showTask(ctx, Task(id = 999_999, title = "Test alert", description = "Alerts are working."), Scheduler.KIND_START, s.snoozeMinutes)
            }

            Section("Labels")
            labels.forEach { l -> LabelRow(l, { ui.vm.updateLabel(it) }) { ui.vm.deleteLabel(l) } }
            ValueRow("Add a label", "+") { dialog = "label" }

            Section("Backup")
            Text("Save all tasks, labels and settings to a file you choose, or restore from one.", fontSize = 13.sp, color = p.muted)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionButton("Export", Modifier.weight(1f), primary = true) { exporter.launch("todo-backup-${LocalDate.now()}.json") }
                ActionButton("Import", Modifier.weight(1f)) { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
            }
            Text("To-Do · version 1.0 · works fully offline", fontSize = 12.sp, color = p.faint, modifier = Modifier.padding(top = 32.dp, bottom = 32.dp))
        }
    }

    when (dialog) {
        "summary" -> TimeDialog(s.summaryMinutes, { dialog = null }) { m -> ui.vm.updateSettings(reschedule = true) { it.copy(summaryMinutes = m) } }
        "label" -> {
            var name by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { dialog = null }, title = { Text("New label") },
                text = { OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("e.g. Home") }) },
                confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = {
                    scope.launch { ui.vm.addLabel(name, labelColors[labels.size % labelColors.size]) }; dialog = null
                }) { Text("Add") } },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancel") } },
            )
        }
    }
    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Replace all tasks?") },
            text = { Text("Importing replaces every task and label on this phone with the ones in the file.") },
            confirmButton = { TextButton(onClick = {
                pendingImport = null
                scope.launch {
                    runCatching { Backup.import(ctx, uri) }
                        .onSuccess { ui.toast("Restored $it tasks") }.onFailure { ui.toast("Import failed: ${it.message}") }
                }
            }) { Text("Replace", color = p.danger) } },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Section(text: String) {
    val p = LocalPalette.current
    Text(if (p.isLoki) text.uppercase() else text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.title,
        letterSpacing = if (p.isLoki) 1.5.sp else 0.sp, fontFamily = if (p.isLoki) p.titleFont else null,
        modifier = Modifier.padding(top = 28.dp, bottom = 12.dp))
}

@Composable
private fun ThemeCard(title: String, sub: String, selected: Boolean, modifier: Modifier, colors: List<Color>, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.clip(shape).background(if (selected) p.accentSoft else p.surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) p.accent else p.line, shape).clickable(onClick = onClick).padding(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
            colors.forEach { Box(Modifier.size(22.dp).clip(CircleShape).background(it).border(1.dp, p.line, CircleShape)) }
        }
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = p.text, modifier = Modifier.padding(top = 10.dp))
        Text(sub, fontSize = 12.sp, color = p.muted)
    }
}

@Composable
private fun ToggleRow(title: String, sub: String, value: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().clickable { onChange(!value) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = p.text, fontWeight = FontWeight.Medium)
            Text(sub, fontSize = 12.sp, color = p.muted)
        }
        Switch(value, onChange, colors = SwitchDefaults.colors(
            checkedThumbColor = p.onAccent, checkedTrackColor = p.accent,
            uncheckedThumbColor = p.faint, uncheckedTrackColor = p.surface, uncheckedBorderColor = p.line))
    }
}

@Composable
private fun ValueRow(title: String, value: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 15.sp, color = p.text, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(value, fontSize = 15.sp, color = p.muted)
    }
}

@Composable
private fun WarnRow(title: String, sub: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(p.dangerSoft).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = p.danger, fontWeight = FontWeight.SemiBold)
            Text(sub, fontSize = 12.sp, color = p.text)
        }
        Text("Fix", fontSize = 14.sp, color = p.danger, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ImageRow(title: String, sub: String, path: String, onPick: () -> Unit, onClear: () -> Unit) {
    val p = LocalPalette.current
    val img = rememberFileImage(path)
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(p.surface).border(1.dp, p.line, RoundedCornerShape(12.dp))) {
            if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, fontSize = 15.sp, color = p.text, fontWeight = FontWeight.Medium)
            Text(if (img != null) "Your picture" else sub, fontSize = 12.sp, color = p.muted)
        }
        TextButton(onClick = onPick) { Text(if (img != null) "Change" else "Choose", color = p.accent, fontWeight = FontWeight.SemiBold) }
        if (img != null) IconButton(onClick = onClear) { Icon(Icons.Rounded.Delete, "Remove", tint = p.muted) }
    }
}

@Composable
private fun LabelRow(l: Label, onChange: (Label) -> Unit, onDelete: () -> Unit) {
    val p = LocalPalette.current
    var editing by remember { mutableStateOf(false) }
    var colorMenu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box {
            Box(Modifier.size(28.dp).clip(CircleShape).clickable { colorMenu = true }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(Color(l.color)))
            }
            DropdownMenu(colorMenu, { colorMenu = false }, containerColor = if (p.isLoki) p.raised else p.bg) {
                Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    labelColors.forEach { c ->
                        Box(Modifier.size(26.dp).clip(CircleShape).background(Color(c)).clickable { onChange(l.copy(color = c)); colorMenu = false })
                    }
                }
            }
        }
        Text(l.name, fontSize = 15.sp, color = p.text, modifier = Modifier.weight(1f).padding(start = 8.dp).clickable { editing = true })
        IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "Delete label", tint = p.faint) }
    }
    if (editing) {
        var name by remember { mutableStateOf(l.name) }
        AlertDialog(
            onDismissRequest = { editing = false }, title = { Text("Rename label") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onChange(l.copy(name = name.trim())); editing = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } },
        )
    }
}
