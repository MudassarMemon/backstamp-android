package com.retroactive.timestamper.ui.exports

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.retroactive.timestamper.domain.ExportSelection
import com.retroactive.timestamper.ui.theme.studioColors

@Composable
fun DeleteBatchDialog(
    photoCount: Int,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = studioColors()
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = colors.card,
        title = { Text("Delete batch") },
        text = {
            Text(
                "Delete this batch and its $photoCount stamped copies? Your original photos won't be affected.",
                color = colors.text,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Delete") }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Cancel") }
        },
    )
}

@Composable
fun DeleteBatchesDialog(
    batchCount: Int,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = studioColors()
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = colors.card,
        title = { Text(if (batchCount == 1) "Delete batch" else "Delete batches") },
        text = {
            Text(
                ExportSelection.bulkDeletePrompt(batchCount),
                color = colors.text,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Delete") }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Cancel") }
        },
    )
}

@Composable
fun DeletePhotoDialog(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = studioColors()
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = colors.card,
        title = { Text("Delete photo") },
        text = {
            Text(
                "Delete this stamped photo? Your original photo won't be affected.",
                color = colors.text,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Delete") }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Cancel") }
        },
    )
}
