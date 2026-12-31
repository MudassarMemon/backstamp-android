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
import androidx.compose.ui.unit.dp
import com.retroactive.timestamper.domain.DateTimeEditor
import com.retroactive.timestamper.ui.theme.studioColors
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
    val colors = studioColors()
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
                ) { Text("Next", color = colors.cobalt) }
            },
            dismissButton = {
                TextButton(onClick = onDismissDate) { Text("Cancel", color = colors.cobalt) }
            },
            colors = DatePickerDefaults.colors(containerColor = colors.card),
        ) {
            DatePicker(
                state = datePickerState,
                modifier = Modifier.verticalScroll(rememberScrollState()),
                colors = DatePickerDefaults.colors(
                    containerColor = colors.card,
                    selectedDayContainerColor = colors.cobalt,
                    selectedDayContentColor = colors.onCobalt,
                    todayDateBorderColor = colors.cobalt,
                    todayContentColor = colors.cobalt,
                    selectedYearContainerColor = colors.cobalt,
                    currentYearContentColor = colors.cobalt,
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
            containerColor = colors.card,
            title = { Text("Select time", color = colors.text) },
            text = {
                TimePicker(
                    state = timePickerState,
                    modifier = Modifier.padding(top = 8.dp),
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.placeholder,
                        selectorColor = colors.cobalt,
                        periodSelectorSelectedContainerColor = colors.cobalt,
                        periodSelectorSelectedContentColor = colors.onCobalt,
                        timeSelectorSelectedContainerColor = colors.cobaltSoft,
                        timeSelectorSelectedContentColor = colors.cobalt,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { onTimeConfirmed(timePickerState.hour, timePickerState.minute) },
                ) { Text("OK", color = colors.cobalt) }
            },
            dismissButton = {
                TextButton(onClick = onDismissTime) { Text("Cancel", color = colors.cobalt) }
            },
        )
    }
}
