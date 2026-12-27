package com.retroactive.timestamper.ui.review

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.retroactive.timestamper.domain.DateTimeEditor
import com.retroactive.timestamper.ui.theme.Cobalt
import com.retroactive.timestamper.ui.theme.Slate900
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateThenTimePickerDialogs(
    showDatePicker: Boolean,
    showTimePicker: Boolean,
    initialDate: LocalDate,
    initialHour: Int,
    initialMinute: Int,
    onDateConfirmed: (LocalDate) -> Unit,
    onTimeConfirmed: (hour: Int, minute: Int) -> Unit,
    onDismissDate: () -> Unit,
    onDismissTime: () -> Unit,
) {
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeEditor.utcMillisForPicker(initialDate),
        )
        DatePickerDialog(
            onDismissRequest = onDismissDate,
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis ?: return@TextButton
                        onDateConfirmed(DateTimeEditor.localDateFromPickerUtcMillis(millis))
                    },
                    enabled = datePickerState.selectedDateMillis != null,
                ) { Text("Next", color = Cobalt) }
            },
            dismissButton = {
                TextButton(onClick = onDismissDate) { Text("Cancel", color = Cobalt) }
            },
            colors = DatePickerDefaults.colors(containerColor = Color.White),
        ) {
            DatePicker(
                state = datePickerState,
                modifier = Modifier.verticalScroll(rememberScrollState()),
                colors = DatePickerDefaults.colors(
                    containerColor = Color.White,
                    selectedDayContainerColor = Cobalt,
                    selectedDayContentColor = Color.White,
                    todayDateBorderColor = Cobalt,
                    todayContentColor = Cobalt,
                    selectedYearContainerColor = Cobalt,
                    currentYearContentColor = Cobalt,
                ),
            )
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = onDismissTime,
            containerColor = Color.White,
            title = { Text("Select time", color = Slate900) },
            text = {
                TimePicker(
                    state = timePickerState,
                    modifier = Modifier.padding(top = 8.dp),
                    colors = TimePickerDefaults.colors(
                        clockDialColor = Color(0xFFF1F5F9),
                        selectorColor = Cobalt,
                        periodSelectorSelectedContainerColor = Cobalt,
                        periodSelectorSelectedContentColor = Color.White,
                        timeSelectorSelectedContainerColor = Color(0xFFDBEAFE),
                        timeSelectorSelectedContentColor = Cobalt,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { onTimeConfirmed(timePickerState.hour, timePickerState.minute) },
                ) { Text("OK", color = Cobalt) }
            },
            dismissButton = {
                TextButton(onClick = onDismissTime) { Text("Cancel", color = Cobalt) }
            },
        )
    }
}
