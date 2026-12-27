package com.retroactive.timestamper.ui.exports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.retroactive.timestamper.data.ExportBatchRecord
import com.retroactive.timestamper.domain.ExportSelection
import com.retroactive.timestamper.ui.components.SectionLabel
import com.retroactive.timestamper.ui.theme.Border
import com.retroactive.timestamper.ui.theme.Cobalt
import com.retroactive.timestamper.ui.theme.CobaltSoft
import com.retroactive.timestamper.ui.theme.Slate600
import com.retroactive.timestamper.ui.theme.Slate900

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExportsScreen(
    batches: List<ExportBatchRecord>,
    formatTime: (Long) -> String,
    onViewBatch: (String) -> Unit,
    onShare: (String) -> Unit,
    onSharePdf: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDeleteSelected: (Collection<String>, onFinished: (Int) -> Unit) -> Unit = { _, done -> done(0) },
) {
    var pendingDelete by remember { mutableStateOf<ExportBatchRecord?>(null) }
    var pendingBulkDelete by remember { mutableStateOf(false) }
    var selection by remember { mutableStateOf(ExportSelection()) }
    val batchIds = batches.map { it.id }

    LaunchedEffect(batchIds) {
        selection = selection.retainExisting(batchIds)
    }
    DisposableEffect(Unit) {
        onDispose { selection = ExportSelection() }
    }
    BackHandler(enabled = selection.active) {
        if (pendingBulkDelete) {
            pendingBulkDelete = false
        } else {
            selection = selection.cancel()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp),
    ) {
        SectionLabel("Exports", "Completed stamped batches")
        Spacer(Modifier.height(16.dp))
        if (selection.active) {
            SelectionBar(
                selection = selection,
                allIds = batchIds,
                onSelectAll = {
                    selection = if (selection.allSelected(batchIds)) {
                        selection.deselectAll()
                    } else {
                        selection.selectAll(batchIds)
                    }
                },
                onDelete = { if (selection.canDelete()) pendingBulkDelete = true },
                onCancel = {
                    selection = selection.cancel()
                    pendingBulkDelete = false
                },
            )
            Spacer(Modifier.height(12.dp))
        }
        if (batches.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.dp, Border, RoundedCornerShape(16.dp))
                    .padding(24.dp),
            ) {
                Text(
                    "Stamped copies land in Pictures/Retroactive Photo Timestamper. Batches stay on this device.",
                    color = Slate600,
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(batches, key = { it.id }) { batch ->
                    BatchCard(
                        batch = batch,
                        timeLabel = formatTime(batch.createdAtEpochMs),
                        selecting = selection.active,
                        selected = batch.id in selection.selectedIds,
                        onViewBatch = { onViewBatch(batch.id) },
                        onShare = { onShare(batch.id) },
                        onSharePdf = { onSharePdf(batch.id) },
                        onDelete = { pendingDelete = batch },
                        onToggle = { selection = selection.toggle(batch.id) },
                        onLongPress = {
                            selection = if (selection.active) {
                                selection.toggle(batch.id)
                            } else {
                                selection.enter(batch.id)
                            }
                        },
                    )
                }
                item {
                    Text(
                        "Batches are stored locally and can be re-exported.",
                        color = Slate600,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
    pendingDelete?.let { batch ->
        DeleteBatchDialog(
            photoCount = batch.photoCount,
            onCancel = { pendingDelete = null },
            onConfirm = {
                pendingDelete = null
                onDelete(batch.id)
            },
        )
    }
    if (pendingBulkDelete) {
        DeleteBatchesDialog(
            batchCount = selection.count,
            onCancel = { pendingBulkDelete = false },
            onConfirm = {
                val ids = selection.selectedIds
                pendingBulkDelete = false
                onDeleteSelected(ids) { deleted ->
                    if (deleted > 0) {
                        selection = selection.cancel()
                    }
                }
            },
        )
    }
}

@Composable
private fun SelectionBar(
    selection: ExportSelection,
    allIds: List<String>,
    onSelectAll: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${selection.count} selected",
            color = Slate900,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onSelectAll) {
            Text(if (selection.allSelected(allIds)) "Deselect All" else "Select All")
        }
        TextButton(onClick = onDelete, enabled = selection.canDelete()) {
            Text("Delete")
        }
        TextButton(onClick = onCancel) {
            Text("Cancel")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BatchCard(
    batch: ExportBatchRecord,
    timeLabel: String,
    selecting: Boolean,
    selected: Boolean,
    onViewBatch: () -> Unit,
    onShare: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) CobaltSoft else Color.White)
            .border(if (selected) 2.dp else 1.dp, if (selected) Cobalt else Border, shape)
            .combinedClickable(
                onClick = { if (selecting) onToggle() else onViewBatch() },
                onLongClick = onLongPress,
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Checkbox(
                checked = selected,
                onCheckedChange = null,
            )
            Spacer(Modifier.width(4.dp))
        }
        BatchThumbnail(batch)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(timeLabel, color = Slate900, fontWeight = FontWeight.SemiBold)
            Text(
                "${batch.photoCount} photos · ${batch.formatSummary}",
                color = Slate600,
                fontSize = 13.sp,
            )
            if (!selecting) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onViewBatch, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Outlined.Collections, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("View Batch")
                    }
                }
                if (batch.pdfUri != null) {
                    TextButton(onClick = onSharePdf) { Text("Share PDF") }
                }
            }
        }
        if (!selecting) {
            Column {
                IconButton(onClick = onShare) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share batch", tint = Slate900)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete batch", tint = Slate900)
                }
            }
        }
    }
}

@Composable
private fun BatchThumbnail(batch: ExportBatchRecord) {
    val photos = batch.photos
    if (photos.size <= 1) {
        AsyncImage(
            model = photos.firstOrNull()?.uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFE2E8F0)),
        )
        return
    }

    val layers = photos.take(3)
    val stackCount = layers.size
    val thumbShape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .width(72.dp + (5 * (stackCount - 1)).dp)
            .height(72.dp + (3 * (stackCount - 1)).dp),
    ) {
        for (index in stackCount - 1 downTo 0) {
            AsyncImage(
                model = layers[index].uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .offset(
                        x = (index * 5).dp,
                        y = ((stackCount - 1 - index) * 3).dp,
                    )
                    .size(72.dp)
                    .shadow(2.dp, thumbShape)
                    .clip(thumbShape)
                    .border(2.dp, Color.White, thumbShape)
                    .background(Color(0xFFE2E8F0)),
            )
        }
    }
}
