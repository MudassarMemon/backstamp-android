package com.retroactive.timestamper.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retroactive.timestamper.R
import com.retroactive.timestamper.domain.DateFormatPreset
import com.retroactive.timestamper.domain.GpsFormat
import com.retroactive.timestamper.domain.MissingMetadataRule
import com.retroactive.timestamper.domain.StampCorner
import com.retroactive.timestamper.domain.StampSettings
import com.retroactive.timestamper.domain.StampStyle
import com.retroactive.timestamper.ui.components.Hairline
import com.retroactive.timestamper.ui.components.StampPreview
import com.retroactive.timestamper.ui.theme.Border
import com.retroactive.timestamper.ui.theme.Cobalt
import com.retroactive.timestamper.ui.theme.Slate600
import com.retroactive.timestamper.ui.theme.Slate900

@Composable
fun StampSettingsControls(
    settings: StampSettings,
    onChange: ((StampSettings) -> StampSettings) -> Unit,
) {
    var formatDialog by remember { mutableStateOf(false) }
    var gpsDialog by remember { mutableStateOf(false) }
    var missingDialog by remember { mutableStateOf(false) }
    var styleDialog by remember { mutableStateOf(false) }
    var labelDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Border, RoundedCornerShape(16.dp)),
    ) {
        ToggleRow(
            title = "Date & Time",
            subtitle = settings.dateFormat.label,
            checked = settings.showDateTime,
            onChecked = { onChange { s -> s.copy(showDateTime = it) } },
            onClick = { formatDialog = true },
        )
        Hairline()
        ToggleRow(
            title = "Show Timezone",
            subtitle = "Append OffsetTimeOriginal only when the photo actually has one",
            checked = settings.showTimezone,
            onChecked = { onChange { s -> s.copy(showTimezone = it) } },
        )
        Hairline()
        ToggleRow(
            title = "GPS & Compass",
            subtitle = "Include location and direction",
            checked = settings.showGps || settings.showCompass,
            onChecked = { enabled ->
                onChange { s -> s.copy(showGps = enabled, showCompass = enabled) }
            },
            onClick = { gpsDialog = true },
        )
        Hairline()
        NavRow(
            title = "Missing Metadata",
            subtitle = settings.missingRule.title,
            onClick = { missingDialog = true },
        )
        Hairline()
        NavRow(
            title = "Stamp Style",
            subtitle = settings.style.label,
            onClick = { styleDialog = true },
        )
        Hairline()
        NavRow(
            title = "Custom Label",
            subtitle = settings.customLabel.ifBlank { "Optional site name or note" },
            onClick = { labelDialog = true },
        )
        Hairline()
        Column(Modifier.padding(16.dp)) {
            Text("Text Size", color = Slate900, fontWeight = FontWeight.SemiBold)
            Slider(
                value = settings.textSize,
                onValueChange = { value -> onChange { s -> s.copy(textSize = value) } },
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = Cobalt,
                    activeTrackColor = Cobalt,
                ),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Small", color = Slate600, fontSize = 12.sp)
                Text("Medium", color = Slate600, fontSize = 12.sp)
                Text("Large", color = Slate600, fontSize = 12.sp)
            }
        }
        Hairline()
        Column(Modifier.padding(16.dp)) {
            Text("Placement", color = Slate900, fontWeight = FontWeight.SemiBold)
            Text("Choose stamp position", color = Slate600, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            PlacementGrid(selected = settings.corner) { corner ->
                onChange { s -> s.copy(corner = corner) }
            }
        }
    }

    if (formatDialog) {
        ChoiceDialog(
            title = "Date format",
            options = DateFormatPreset.entries.map { it to it.label },
            selected = settings.dateFormat,
            onSelect = { preset ->
                onChange { s -> s.copy(dateFormat = preset, showDateTime = true) }
                formatDialog = false
            },
            onDismiss = { formatDialog = false },
        )
    }
    if (gpsDialog) {
        AlertDialog(
            onDismissRequest = { gpsDialog = false },
            title = { Text("GPS & Compass") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleRow(
                        title = "GPS Coordinates",
                        subtitle = settings.gpsFormat.label,
                        checked = settings.showGps,
                        onChecked = { onChange { s -> s.copy(showGps = it) } },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GpsFormat.entries.forEach { format ->
                            val selected = settings.gpsFormat == format
                            Text(
                                text = format.label,
                                color = if (selected) Color.White else Slate900,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) Cobalt else Color(0xFFF1F5F9))
                                    .clickable { onChange { s -> s.copy(gpsFormat = format) } }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                fontSize = 12.sp,
                            )
                        }
                    }
                    ToggleRow(
                        title = "Compass Heading",
                        subtitle = "Captured automatically by the in-app camera. Many stock phone cameras do not record compass direction in EXIF.",
                        checked = settings.showCompass,
                        onChecked = { onChange { s -> s.copy(showCompass = it) } },
                    )
                }
            },
            confirmButton = { TextButton(onClick = { gpsDialog = false }) { Text("Done") } },
        )
    }
    if (missingDialog) {
        ChoiceDialog(
            title = "Missing metadata",
            options = MissingMetadataRule.entries.map { it to it.title },
            selected = settings.missingRule,
            onSelect = { rule ->
                onChange { s -> s.copy(missingRule = rule) }
                missingDialog = false
            },
            onDismiss = { missingDialog = false },
        )
    }
    if (styleDialog) {
        AlertDialog(
            onDismissRequest = { styleDialog = false },
            title = { Text("Stamp style") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StampStyle.entries.forEach { style ->
                        val selected = settings.style == style
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Cobalt else Border,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    onChange { s -> s.copy(style = style) }
                                    styleDialog = false
                                }
                                .padding(8.dp),
                        ) {
                            StampPreview(
                                model = R.drawable.sample_house,
                                lines = listOf("2026-01-01 17:05", "NE 42°"),
                                settings = settings.copy(style = style, corner = StampCorner.BOTTOM_RIGHT),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp),
                                contentDescription = style.label,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = style.label,
                                color = if (selected) Cobalt else Slate900,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { styleDialog = false }) { Text("Close") } },
        )
    }
    if (labelDialog) {
        var draft by remember { mutableStateOf(settings.customLabel) }
        AlertDialog(
            onDismissRequest = { labelDialog = false },
            title = { Text("Custom label") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(48) },
                    singleLine = true,
                    label = { Text("Site name or note") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange { s -> s.copy(customLabel = draft.trim()) }
                    labelDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { labelDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Slate900, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Slate600, fontSize = 13.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            colors = SwitchDefaults.colors(checkedTrackColor = Cobalt),
        )
    }
}

@Composable
private fun NavRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Slate900, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Slate600, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Slate600)
    }
}

@Composable
private fun PlacementGrid(selected: StampCorner, onSelect: (StampCorner) -> Unit) {
    val rows = listOf(
        listOf(StampCorner.TOP_LEFT, StampCorner.TOP_CENTER, StampCorner.TOP_RIGHT),
        listOf(StampCorner.MIDDLE_LEFT, StampCorner.CENTER, StampCorner.MIDDLE_RIGHT),
        listOf(StampCorner.BOTTOM_LEFT, StampCorner.BOTTOM_CENTER, StampCorner.BOTTOM_RIGHT),
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.End,
        modifier = Modifier.fillMaxWidth(),
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { corner ->
                    CornerCell(selected == corner) { onSelect(corner) }
                }
            }
        }
    }
}

@Composable
private fun CornerCell(selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Cobalt else Color.White)
            .border(1.dp, if (selected) Cobalt else Border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    )
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Text(
                        text = label,
                        color = if (value == selected) Cobalt else Slate900,
                        fontWeight = if (value == selected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 10.dp),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
