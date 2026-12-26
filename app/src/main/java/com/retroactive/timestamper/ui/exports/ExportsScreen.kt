package com.retroactive.timestamper.ui.exports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.retroactive.timestamper.data.ExportBatchRecord
import com.retroactive.timestamper.ui.components.SectionLabel
import com.retroactive.timestamper.ui.theme.Border
import com.retroactive.timestamper.ui.theme.Slate600
import com.retroactive.timestamper.ui.theme.Slate900

@Composable
fun ExportsScreen(
    batches: List<ExportBatchRecord>,
    formatTime: (Long) -> String,
    onViewBatch: (String) -> Unit,
    onShare: (String) -> Unit,
    onExportPdf: (String) -> Unit,
    onSharePdf: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<ExportBatchRecord?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                SectionLabel("Exports", "Completed stamped batches")
            }
            if (batches.isNotEmpty()) {
                IconButton(onClick = { onShare(batches.first().id) }) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share latest batch", tint = Slate900)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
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
                        onViewBatch = { onViewBatch(batch.id) },
                        onShare = { onShare(batch.id) },
                        onExportPdf = { onExportPdf(batch.id) },
                        onSharePdf = { onSharePdf(batch.id) },
                        onDelete = { pendingDelete = batch },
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
}

@Composable
private fun BatchCard(
    batch: ExportBatchRecord,
    timeLabel: String,
    onViewBatch: () -> Unit,
    onShare: () -> Unit,
    onExportPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Border, RoundedCornerShape(16.dp))
            .clickable(onClick = onViewBatch)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BatchThumbnail(batch)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(timeLabel, color = Slate900, fontWeight = FontWeight.SemiBold)
            Text(
                "${batch.photoCount} photos · ${batch.formatSummary}",
                color = Slate600,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onViewBatch, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Outlined.Collections, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("View Batch")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onExportPdf) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (batch.pdfUri == null) "Export PDF" else "Rebuild PDF")
                }
                if (batch.pdfUri != null) {
                    TextButton(onClick = onSharePdf) { Text("Share PDF") }
                }
            }
        }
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
