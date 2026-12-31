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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retroactive.timestamper.R
import com.retroactive.timestamper.domain.BatchTitleEdit
import com.retroactive.timestamper.domain.DateFormatPreset
import com.retroactive.timestamper.domain.GpsFormat
import com.retroactive.timestamper.domain.StampCorner
import com.retroactive.timestamper.domain.StampSettings
import com.retroactive.timestamper.domain.StampStyle
import com.retroactive.timestamper.ui.components.Hairline
import com.retroactive.timestamper.ui.components.StampPreview
import com.retroactive.timestamper.ui.theme.studioColors

@Composable
fun StampSettingsControls(
    settings: StampSettings,
    onChange: ((StampSettings) -> StampSettings) -> Unit,
) {
    val colors = studioColors()
    var formatDialog by remember { mutableStateOf(false) }
    var locationDialog by remember { mutableStateOf(false) }
    var gpsDialog by remember { mutableStateOf(false) }
    var styleDialog by remember { mutableStateOf(false) }
    var labelDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp)),
    ) {
        ToggleRow(
            title = "Date & Time",
            subtitle = settings.dateFormat.displayExample(),
            checked = settings.showDateTime,
            onChecked = { onChange { s -> s.copy(showDateTime = it) } },
            onClick = { formatDialog = true },
        )
        Hairline()
        ToggleRow(
            title = "Location",
            subtitle = settings.gpsFormat.displayExample(),
            checked = settings.showGps,
            onChecked = { onChange { s -> s.copy(showGps = it) } },
            onClick = { locationDialog = true },
        )
        Hairline()
        ToggleRow(
            title = "Compass",
            subtitle = "Stamp direction when the photo has it",
            checked = settings.showCompass,
            onChecked = { onChange { s -> s.copy(showCompass = it) } },
            onClick = { gpsDialog = true },
        )
        Hairline()
        NavRow(
            title = "Stamp Style",
            subtitle = settings.style.label,
            onClick = { styleDialog = true },
        )
        Hairline()
        NavRow(
            title = "Batch Title",
            subtitle = settings.customLabel.ifBlank { "(applies to all images in a batch)" },
            onClick = { labelDialog = true },
        )
        Hairline()
        Column(Modifier.padding(16.dp)) {
            Text("Text Size", color = colors.text, fontWeight = FontWeight.SemiBold)
            Slider(
                value = settings.textSize,
                onValueChange = { value -> onChange { s -> s.copy(textSize = value) } },
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = colors.cobalt,
                    activeTrackColor = colors.cobalt,
                ),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Small", color = colors.muted, fontSize = 12.sp)
                Text("Medium", color = colors.muted, fontSize = 12.sp)
                Text("Large", color = colors.muted, fontSize = 12.sp)
            }
        }
        Hairline()
        Column(Modifier.padding(16.dp)) {
            Text("Placement", color = colors.text, fontWeight = FontWeight.SemiBold)
            Text("Choose stamp position", color = colors.muted, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            PlacementGrid(selected = settings.corner) { corner ->
                onChange { s -> s.copy(corner = corner) }
            }
        }
    }

    if (formatDialog) {
        ChoiceDialog(
            title = "Date format",
            options = DateFormatPreset.entries.map { it to it.displayExample() },
            selected = settings.dateFormat,
            onSelect = { preset ->
                onChange { s -> s.copy(dateFormat = preset, showDateTime = true) }
                formatDialog = false
            },
            onDismiss = { formatDialog = false },
        )
    }
    if (locationDialog) {
        ChoiceDialog(
            title = "Location Format",
            options = GpsFormat.entries.map { format ->
                format to "${format.title}\n${format.displayExample()}"
            },
            selected = settings.gpsFormat,
            onSelect = { format ->
                onChange { s -> s.copy(gpsFormat = format, showGps = true) }
                locationDialog = false
            },
            onDismiss = { locationDialog = false },
        )
    }
    if (gpsDialog) {
        AlertDialog(
            onDismissRequest = { gpsDialog = false },
            containerColor = colors.card,
            title = { Text("Compass") },
            text = {
                Text(
                    "If a photo has compass direction, it is stamped when Compass is on. Photos without a heading are left unchanged.",
                    color = colors.muted,
                )
            },
            confirmButton = { TextButton(onClick = { gpsDialog = false }) { Text("Done") } },
        )
    }
    if (styleDialog) {
        AlertDialog(
            onDismissRequest = { styleDialog = false },
            containerColor = colors.card,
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
                                    color = if (selected) colors.cobalt else colors.border,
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
                                color = if (selected) colors.cobalt else colors.text,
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
            containerColor = colors.card,
            title = { Text("Batch Title") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = BatchTitleEdit.sanitize(it) },
                    singleLine = true,
                    label = { Text("Batch Title") },
                    placeholder = { Text("(applies to all images in a batch)") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange { s -> s.copy(customLabel = BatchTitleEdit.save(draft)) }
                    labelDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        draft = BatchTitleEdit.clear()
                        onChange { s -> s.copy(customLabel = BatchTitleEdit.clear()) }
                        labelDialog = false
                    }) { Text("Clear") }
                    TextButton(onClick = { labelDialog = false }) { Text("Cancel") }
                }
            },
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
    val colors = studioColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.text, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = colors.muted, fontSize = 13.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onCobalt,
                checkedTrackColor = colors.cobalt,
                checkedBorderColor = colors.cobalt,
                uncheckedThumbColor = colors.switchUncheckedThumb,
                uncheckedTrackColor = colors.switchUncheckedTrack,
                uncheckedBorderColor = colors.switchUncheckedBorder,
                disabledUncheckedThumbColor = colors.switchUncheckedThumb,
                disabledUncheckedTrackColor = colors.placeholder,
                disabledUncheckedBorderColor = colors.border,
            ),
        )
    }
}

@Composable
private fun NavRow(title: String, subtitle: String, onClick: () -> Unit) {
    val colors = studioColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.text, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = colors.muted, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = colors.muted)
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
                    CornerCell(corner, selected == corner) { onSelect(corner) }
                }
            }
        }
    }
}

@Composable
private fun CornerCell(corner: StampCorner, selected: Boolean, onClick: () -> Unit) {
    val colors = studioColors()
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .semantics {
                contentDescription = corner.talkBackLabel()
                this.selected = selected
                role = Role.Button
            }
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) colors.cobalt else colors.card)
            .border(1.dp, if (selected) colors.cobalt else colors.border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    )
}

private fun StampCorner.talkBackLabel(): String {
    return when (this) {
        StampCorner.TOP_LEFT -> "Top left"
        StampCorner.TOP_CENTER -> "Top center"
        StampCorner.TOP_RIGHT -> "Top right"
        StampCorner.MIDDLE_LEFT -> "Middle left"
        StampCorner.CENTER -> "Center"
        StampCorner.MIDDLE_RIGHT -> "Middle right"
        StampCorner.BOTTOM_LEFT -> "Bottom left"
        StampCorner.BOTTOM_CENTER -> "Bottom center"
        StampCorner.BOTTOM_RIGHT -> "Bottom right"
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = studioColors()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Text(
                        text = label,
                        color = if (value == selected) colors.cobalt else colors.text,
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
