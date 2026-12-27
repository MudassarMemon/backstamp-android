package com.retroactive.timestamper.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.retroactive.timestamper.domain.DateTimeEditor
import com.retroactive.timestamper.domain.MetadataOverride
import com.retroactive.timestamper.domain.MissingField
import com.retroactive.timestamper.domain.OverrideField
import com.retroactive.timestamper.domain.PhotoLocationDisplay
import com.retroactive.timestamper.domain.ReviewCopy
import com.retroactive.timestamper.domain.ReviewFilmstrip
import com.retroactive.timestamper.domain.StampContent
import com.retroactive.timestamper.domain.StampSettings
import com.retroactive.timestamper.ui.AppViewModel
import com.retroactive.timestamper.ui.SelectedPhoto
import com.retroactive.timestamper.ui.StampProgress
import com.retroactive.timestamper.ui.components.AmberChip
import com.retroactive.timestamper.ui.components.StampPreview
import com.retroactive.timestamper.ui.settings.StampSettingsControls
import com.retroactive.timestamper.ui.theme.Amber
import com.retroactive.timestamper.ui.theme.AmberSoft
import com.retroactive.timestamper.ui.theme.Border
import com.retroactive.timestamper.ui.theme.Cobalt
import com.retroactive.timestamper.ui.theme.Slate600
import com.retroactive.timestamper.ui.theme.Slate900
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun ReviewScreen(
    photos: List<SelectedPhoto>,
    settings: StampSettings,
    reviewIndex: Int,
    progress: StampProgress,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onStamped: () -> Unit,
) {
    val checkedPhotos = photos.filter { it.checked }
    if (checkedPhotos.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("No photos checked for stamping.", color = Slate600)
            TextButton(onClick = onBack) { Text("Back") }
        }
        return
    }

    val missingCount = checkedPhotos.count { viewModel.missingFields(it, settings).isNotEmpty() }
    val safeIndex = reviewIndex.coerceIn(0, (checkedPhotos.size - 1).coerceAtLeast(0))
    val current = checkedPhotos.getOrNull(safeIndex) ?: checkedPhotos.first()
    val resolved = StampContent.resolve(current.metadata, current.override)
    val title = StampContent.titleFor(settings, current.override)
    val lines = StampContent.lines(settings, resolved, omitMissing = true, photoTitle = title)
    var settingsOpen by remember { mutableStateOf(false) }
    var confirmMissing by remember { mutableStateOf(false) }
    val missingPrompt = viewModel.missingInfoPrompt(settings)

    fun startStamp() {
        viewModel.stampBatch { id -> if (id != null) onStamped() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Text("Review & Stamp", color = Slate900, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
        Text("Edits update the stamp immediately. Missing date or location is left off.", color = Slate600, fontSize = 14.sp)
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
            checkedPhotos.forEachIndexed { index, photo ->
                val selected = photo.id == current.id
                val badge = ReviewFilmstrip.badgeLabel(viewModel.missingFields(photo, settings))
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
                    if (badge != null) {
                        Text(
                            text = badge,
                            color = Color(0xFF92400E),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(AmberSoft)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val hasIssues = missingCount > 0
            Text(
                text = ReviewCopy.issuesFound(missingCount),
                color = if (hasIssues) Color(0xFF92400E) else Slate600,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (hasIssues) AmberSoft else Color(0xFFF1F5F9))
                    .border(
                        1.dp,
                        if (hasIssues) Amber.copy(alpha = 0.35f) else Border,
                        RoundedCornerShape(999.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
            viewModel.missingFields(current, settings).forEach { field ->
                AmberChip(
                    when (field) {
                        MissingField.DATE -> "No Date"
                        MissingField.GPS -> "No Location"
                        MissingField.COMPASS -> "Missing Info"
                    },
                )
            }
        }
        if (missingCount > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Missing date or location is omitted on every photo unless you type it in.",
                color = Slate600,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(12.dp))
        PhotoInfoEditor(
            photo = current,
            settings = settings,
            onLive = { viewModel.updateOverride(current.id, it) },
            onApplyToBatch = { viewModel.applyActivePhotoToBatch(current.id) },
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
            onClick = {
                if (missingPrompt.shouldShow) confirmMissing = true else startStamp()
            },
            enabled = !progress.running && checkedPhotos.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Cobalt),
        ) {
            Text("Stamp ${checkedPhotos.size} Photos", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(20.dp))
    }

    if (confirmMissing) {
        AlertDialog(
            onDismissRequest = { confirmMissing = false },
            containerColor = Color.White,
            title = { Text("Some photos are missing info") },
            text = { Text(missingPrompt.body) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmMissing = false
                        startStamp()
                    },
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { confirmMissing = false }) { Text("Go Back") }
            },
        )
    }
}

@Composable
private fun PhotoInfoEditor(
    photo: SelectedPhoto,
    settings: StampSettings,
    onLive: (MetadataOverride) -> Unit,
    onApplyToBatch: () -> Unit,
) {
    val resolved = StampContent.resolve(photo.metadata, photo.override)
    var dateText by remember(photo.id) {
        mutableStateOf(resolved.dateTimeOriginal?.let { DateTimeEditor.format(it) }.orEmpty())
    }
    var dateError by remember(photo.id) { mutableStateOf<String?>(null) }
    var latText by remember(photo.id) { mutableStateOf(resolved.latitude?.toString().orEmpty()) }
    var lonText by remember(photo.id) { mutableStateOf(resolved.longitude?.toString().orEmpty()) }
    var headingText by remember(photo.id) {
        mutableStateOf(resolved.compassDegrees?.toString().orEmpty())
    }
    var titleText by remember(photo.id) { mutableStateOf(photo.override.title.orEmpty()) }
    var locationText by remember(photo.id) {
        mutableStateOf(
            PhotoLocationDisplay.cityStateCountry(
                resolved.latitude,
                resolved.longitude,
                photo.override.locationLabel,
            ),
        )
    }
    var moreDetailsOpen by remember(photo.id) { mutableStateOf(false) }
    var showDatePicker by remember(photo.id) { mutableStateOf(false) }
    var showTimePicker by remember(photo.id) { mutableStateOf(false) }
    var pendingDate by remember(photo.id) { mutableStateOf<LocalDate?>(null) }

    fun emit(transform: (MetadataOverride) -> MetadataOverride) {
        onLive(transform(photo.override))
    }

    fun refreshLocationFromCoordinates(latitude: Double?, longitude: Double?) {
        locationText = PhotoLocationDisplay.cityStateCountry(latitude, longitude)
    }

    fun applyDateTime(dateTime: LocalDateTime) {
        dateText = DateTimeEditor.format(dateTime)
        dateError = null
        emit { it.copy(dateTime = OverrideField.Value(dateTime)) }
    }

    LaunchedEffect(photo.id, resolved.latitude, resolved.longitude, photo.override.locationLabel) {
        locationText = PhotoLocationDisplay.cityStateCountry(
            resolved.latitude,
            resolved.longitude,
            photo.override.locationLabel,
        )
    }

    val pickerSeed = resolved.dateTimeOriginal ?: LocalDateTime.now()
    val moreDetailsHint = moreDetailsHint(settings, resolved.latitude, resolved.longitude, resolved.compassDegrees)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Border, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Photo Details", color = Slate900, fontWeight = FontWeight.SemiBold)
        Text(photo.imported.displayName, color = Slate600, fontSize = 12.sp)
        OutlinedTextField(
            value = titleText,
            onValueChange = { value ->
                titleText = value.take(48)
                emit { it.copy(title = titleText.trim().ifBlank { null }) }
            },
            label = { Text("Photo Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = dateText,
            onValueChange = { value ->
                dateText = value
                val edit = DateTimeEditor.onTyped(value)
                dateError = edit.error
                when (val commit = edit.commit) {
                    DateTimeEditor.Commit.Cleared -> emit { it.copy(dateTime = OverrideField.cleared()) }
                    is DateTimeEditor.Commit.Value -> emit { it.copy(dateTime = OverrideField.Value(commit.dateTime)) }
                    DateTimeEditor.Commit.None -> Unit
                }
            },
            label = { Text("Date & Time") },
            placeholder = { Text("December 25, 2026, 5:05 PM") },
            singleLine = true,
            isError = dateError != null,
            supportingText = dateError?.let { message -> { Text(message) } },
            trailingIcon = {
                IconButton(onClick = { showDatePicker = true }) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = "Pick date and time",
                        tint = Cobalt,
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = locationText,
            onValueChange = { value ->
                locationText = value
                emit { it.copy(locationLabel = value.trim().ifBlank { null }) }
            },
            label = { Text("Location") },
            placeholder = { Text("City, State, Country") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { moreDetailsOpen = !moreDetailsOpen }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("More Details", color = Slate900, fontWeight = FontWeight.SemiBold)
                if (!moreDetailsOpen && moreDetailsHint != null) {
                    Text(moreDetailsHint, color = Slate600, fontSize = 12.sp)
                }
            }
            Icon(
                imageVector = if (moreDetailsOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (moreDetailsOpen) "Hide more details" else "Show more details",
                tint = Slate600,
            )
        }
        if (moreDetailsOpen) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = latText,
                    onValueChange = { value ->
                        latText = value
                        val nextLat = value.toDoubleOrNull()
                        when {
                            value.isBlank() -> {
                                emit { it.copy(latitude = OverrideField.cleared(), locationLabel = null) }
                                refreshLocationFromCoordinates(null, lonText.toDoubleOrNull() ?: resolved.longitude)
                            }
                            nextLat != null -> {
                                emit { it.copy(latitude = OverrideField.Value(nextLat), locationLabel = null) }
                                refreshLocationFromCoordinates(nextLat, lonText.toDoubleOrNull() ?: resolved.longitude)
                            }
                        }
                    },
                    label = { Text("Latitude") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = lonText,
                    onValueChange = { value ->
                        lonText = value
                        val nextLon = value.toDoubleOrNull()
                        when {
                            value.isBlank() -> {
                                emit { it.copy(longitude = OverrideField.cleared(), locationLabel = null) }
                                refreshLocationFromCoordinates(latText.toDoubleOrNull() ?: resolved.latitude, null)
                            }
                            nextLon != null -> {
                                emit { it.copy(longitude = OverrideField.Value(nextLon), locationLabel = null) }
                                refreshLocationFromCoordinates(latText.toDoubleOrNull() ?: resolved.latitude, nextLon)
                            }
                        }
                    },
                    label = { Text("Longitude") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = headingText,
                onValueChange = { value ->
                    headingText = value
                    when {
                        value.isBlank() -> emit { it.copy(compassDegrees = OverrideField.cleared()) }
                        value.toDoubleOrNull() != null -> emit { it.copy(compassDegrees = OverrideField.Value(value.toDouble())) }
                    }
                },
                label = { Text("Compass heading 0–360°") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = Border)
        Spacer(Modifier.height(4.dp))
        Text(
            "*Copies these details to every photo in the batch.",
            color = Slate600,
            fontSize = 12.sp,
        )
        OutlinedButton(
            onClick = onApplyToBatch,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("Apply to Batch")
        }
    }

    DateThenTimePickerDialogs(
        showDatePicker = showDatePicker,
        showTimePicker = showTimePicker,
        initialDate = pendingDate ?: pickerSeed.toLocalDate(),
        initialHour = pickerSeed.hour,
        initialMinute = pickerSeed.minute,
        onDateConfirmed = { date ->
            pendingDate = date
            showDatePicker = false
            showTimePicker = true
        },
        onTimeConfirmed = { hour, minute ->
            val date = pendingDate ?: pickerSeed.toLocalDate()
            applyDateTime(DateTimeEditor.combine(date, hour, minute))
            pendingDate = null
            showTimePicker = false
        },
        onDismissDate = {
            showDatePicker = false
            pendingDate = null
        },
        onDismissTime = {
            showTimePicker = false
            pendingDate = null
        },
    )
}

private fun moreDetailsHint(
    settings: StampSettings,
    latitude: Double?,
    longitude: Double?,
    compassDegrees: Double?,
): String? {
    val hints = mutableListOf<String>()
    if (settings.showGps && (latitude == null || longitude == null)) {
        hints += "Coordinates missing"
    }
    if (settings.showCompass && compassDegrees == null) {
        hints += "Compass missing"
    }
    return hints.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}
