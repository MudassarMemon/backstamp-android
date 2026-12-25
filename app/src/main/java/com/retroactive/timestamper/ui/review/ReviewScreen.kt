package com.retroactive.timestamper.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.retroactive.timestamper.domain.MetadataOverride
import com.retroactive.timestamper.domain.MissingField
import com.retroactive.timestamper.domain.StampContent
import com.retroactive.timestamper.domain.StampDecision
import com.retroactive.timestamper.domain.StampSettings
import com.retroactive.timestamper.domain.TimestampFormatter
import com.retroactive.timestamper.ui.AppViewModel
import com.retroactive.timestamper.ui.SelectedPhoto
import com.retroactive.timestamper.ui.StampProgress
import com.retroactive.timestamper.ui.components.AmberChip
import com.retroactive.timestamper.ui.components.StampPreview
import com.retroactive.timestamper.ui.settings.StampSettingsControls
import com.retroactive.timestamper.ui.theme.Border
import com.retroactive.timestamper.ui.theme.Cobalt
import com.retroactive.timestamper.ui.theme.Slate600
import com.retroactive.timestamper.ui.theme.Slate900
import java.time.LocalDateTime

@Composable
fun ReviewScreen(
    photos: List<SelectedPhoto>,
    settings: StampSettings,
    reviewIndex: Int,
    showMissingOnly: Boolean,
    progress: StampProgress,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onStamped: () -> Unit,
) {
    if (photos.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("No photos selected.", color = Slate600)
            TextButton(onClick = onBack) { Text("Back") }
        }
        return
    }

    val missingCount = photos.count { viewModel.planFor(it, settings).decision == StampDecision.NEEDS_REVIEW }
    val visible = if (showMissingOnly) {
        photos.filter { viewModel.missingFields(it, settings).isNotEmpty() || it.override.skip }
    } else {
        photos
    }
    val safeIndex = reviewIndex.coerceIn(0, (visible.size - 1).coerceAtLeast(0))
    val current = visible.getOrNull(safeIndex) ?: photos.first()
    val resolved = StampContent.resolve(current.metadata, current.override)
    val omitMissing = current.override.omitMissing ||
        viewModel.planFor(current, settings).omitMissing
    val lines = StampContent.lines(settings, resolved, omitMissing)
    var settingsOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Text("Review & Stamp", color = Slate900, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
        Text("Check each photo, fill missing metadata, then stamp copies.", color = Slate600, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        StampPreview(
            model = current.imported.cacheFile,
            lines = lines,
            settings = settings,
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp),
            contentDescription = current.imported.displayName,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            visible.forEachIndexed { index, photo ->
                val selected = photo.id == current.id
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, if (selected) Cobalt else Border, RoundedCornerShape(10.dp))
                        .clickable { viewModel.setReviewIndex(index) },
                ) {
                    AsyncImage(
                        model = photo.imported.cacheFile,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = showMissingOnly,
                onClick = {
                    viewModel.setShowMissingOnly(!showMissingOnly)
                    viewModel.setReviewIndex(0)
                },
                label = { Text("Fix Missing ($missingCount)") },
            )
            if (current.override.skip) AmberChip("Skipped")
            viewModel.missingFields(current, settings).forEach { field ->
                AmberChip(
                    when (field) {
                        MissingField.DATE -> "No Date"
                        MissingField.GPS -> "No GPS"
                        MissingField.COMPASS -> "No Heading"
                    },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        MetadataEditor(
            photo = current,
            onSave = { viewModel.updateOverride(current.id, it) },
            onApplyBatch = { viewModel.applyOverrideToBatch(it) },
            onSkip = {
                viewModel.updateOverride(current.id, current.override.copy(skip = !current.override.skip))
            },
            onOmit = {
                viewModel.updateOverride(current.id, current.override.copy(omitMissing = true, skip = false))
            },
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { settingsOpen = !settingsOpen },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(if (settingsOpen) "Hide Stamp Settings" else "Stamp Settings")
        }
        if (settingsOpen) {
            Spacer(Modifier.height(10.dp))
            StampSettingsControls(settings = settings, onChange = viewModel::updateSettings)
        }
        Spacer(Modifier.height(16.dp))
        if (progress.running) {
            Text(progress.message.ifBlank { "Stamping…" }, color = Slate900, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (progress.total == 0) 0f else progress.current / progress.total.toFloat() },
                modifier = Modifier.fillMaxWidth(),
                color = Cobalt,
            )
            Spacer(Modifier.height(12.dp))
        }
        Button(
            onClick = { viewModel.stampBatch { id -> if (id != null) onStamped() } },
            enabled = !progress.running,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Cobalt),
        ) {
            val stampCount = photos.count { viewModel.planFor(it, settings).decision != StampDecision.SKIP }
            Text("Stamp $stampCount Photos", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MetadataEditor(
    photo: SelectedPhoto,
    onSave: (MetadataOverride) -> Unit,
    onApplyBatch: (MetadataOverride) -> Unit,
    onSkip: () -> Unit,
    onOmit: () -> Unit,
) {
    val resolved = StampContent.resolve(photo.metadata, photo.override)
    var dateText by remember(photo.id, resolved.dateTimeOriginal) {
        mutableStateOf(
            resolved.dateTimeOriginal?.let { TimestampFormatter.format(it, com.retroactive.timestamper.domain.DateFormatPreset.ISO) }
                ?: "",
        )
    }
    var latText by remember(photo.id, resolved.latitude) { mutableStateOf(resolved.latitude?.toString().orEmpty()) }
    var lonText by remember(photo.id, resolved.longitude) { mutableStateOf(resolved.longitude?.toString().orEmpty()) }
    var headingText by remember(photo.id, resolved.compassDegrees) {
        mutableStateOf(resolved.compassDegrees?.toString().orEmpty())
    }

    fun parsedOverride(): MetadataOverride {
        val date = TimestampFormatter.parseExifDateTime(dateText.replace('-', ':').let {
            if (it.length >= 16 && it[4] == ':') it else dateText
        }) ?: parseIsoLocal(dateText)
        return photo.override.copy(
            dateTime = date,
            latitude = latText.toDoubleOrNull(),
            longitude = lonText.toDoubleOrNull(),
            compassDegrees = headingText.toDoubleOrNull(),
            skip = false,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Border, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Metadata for this photo", color = Slate900, fontWeight = FontWeight.SemiBold)
        Text(photo.imported.displayName, color = Slate600, fontSize = 12.sp)
        OutlinedTextField(
            value = dateText,
            onValueChange = { dateText = it },
            label = { Text("Date & time (YYYY-MM-DD HH:mm)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = latText,
                onValueChange = { latText = it },
                label = { Text("Latitude") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = lonText,
                onValueChange = { lonText = it },
                label = { Text("Longitude") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = headingText,
            onValueChange = { headingText = it },
            label = { Text("Compass heading 0–360°") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onSave(parsedOverride()) }, colors = ButtonDefaults.buttonColors(containerColor = Cobalt)) {
                Text("Apply to photo")
            }
            OutlinedButton(onClick = { onApplyBatch(parsedOverride()) }) {
                Text("Apply to batch")
            }
        }
        Row {
            TextButton(onClick = onSkip) { Text(if (photo.override.skip) "Unskip photo" else "Skip photo") }
            TextButton(onClick = onOmit) { Text("Omit missing fields") }
        }
    }
}

private fun parseIsoLocal(raw: String): LocalDateTime? {
    return try {
        LocalDateTime.parse(raw.trim().replace(' ', 'T').let { if (it.length == 16) "$it:00" else it })
    } catch (_: Exception) {
        TimestampFormatter.parseExifDateTime(raw)
    }
}
