package com.retroactive.timestamper.ui.exports

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.retroactive.timestamper.domain.ExportSelection
import com.retroactive.timestamper.ui.theme.Slate900

@Composable
fun DeleteBatchDialog(
    photoCount: Int,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Color.White,
        title = { Text("Delete batch") },
        text = {
            Text(
                "Delete this batch and its $photoCount stamped copies? Your original photos won't be affected.",
                color = Slate900,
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
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Color.White,
        title = { Text(if (batchCount == 1) "Delete batch" else "Delete batches") },
        text = {
            Text(
                ExportSelection.bulkDeletePrompt(batchCount),
                color = Slate900,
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
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Color.White,
        title = { Text("Delete photo") },
        text = {
            Text(
                "Delete this stamped photo? Your original photo won't be affected.",
                color = Slate900,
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
