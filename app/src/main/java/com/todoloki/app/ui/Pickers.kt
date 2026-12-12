package com.todoloki.app.ui

import android.text.format.DateFormat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate

private const val DAY_MS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(initial: LocalDate?, onDismiss: () -> Unit, onRemove: (() -> Unit)? = null, onPick: (LocalDate) -> Unit) {
    val st = rememberDatePickerState(initialSelectedDateMillis = (initial ?: LocalDate.now()).toEpochDay() * DAY_MS)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                st.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(Math.floorDiv(it, DAY_MS))) }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = {
            if (onRemove != null) TextButton(onClick = { onRemove(); onDismiss() }) { Text("Remove") }
            else TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    ) { DatePicker(st) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(initialMinutes: Int?, onDismiss: () -> Unit, onClear: (() -> Unit)? = null, onPick: (Int) -> Unit) {
    val ctx = LocalContext.current
    val m = initialMinutes ?: 9 * 60
    val st = rememberTimePickerState(m / 60, m % 60, DateFormat.is24HourFormat(ctx))
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPick(st.hour * 60 + st.minute); onDismiss() }) { Text("OK") } },
        dismissButton = {
            if (onClear != null) TextButton(onClick = { onClear(); onDismiss() }) { Text("Remove") }
            else TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        text = { TimePicker(st) },
    )
}
