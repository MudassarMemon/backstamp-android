package com.retroactive.timestamper.ui.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.retroactive.timestamper.domain.GridCell
import com.retroactive.timestamper.domain.GridReorderMath
import com.retroactive.timestamper.domain.MissingField
import com.retroactive.timestamper.ui.AppViewModel
import com.retroactive.timestamper.ui.SelectedPhoto
import com.retroactive.timestamper.ui.components.AmberChip
import com.retroactive.timestamper.ui.components.SectionLabel
import com.retroactive.timestamper.ui.theme.Border
import com.retroactive.timestamper.ui.theme.Cobalt
import com.retroactive.timestamper.ui.theme.Slate600
import com.retroactive.timestamper.ui.theme.Slate900

@Composable
fun PhotosScreen(
    photos: List<SelectedPhoto>,
    viewModel: AppViewModel,
    onSelectPhotos: () -> Unit,
    onTakePhoto: () -> Unit,
    onNext: () -> Unit,
) {
    val checkedCount = photos.count { it.checked }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        SectionLabel("Photos", "Select photos to timestamp")
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onSelectPhotos,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Cobalt),
        ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Select Photos", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onTakePhoto,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = Slate900)
            Spacer(Modifier.size(8.dp))
            Text("Take Photo", color = Slate900, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Selected Photos", color = Slate900, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (photos.any { it.checked && viewModel.missingFields(it).isNotEmpty() }) {
                    AmberChip("Missing Info")
                    Spacer(Modifier.size(8.dp))
                }
                if (photos.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearPhotos() }) {
                        Text("Clear All", color = Slate600, fontSize = 13.sp)
                    }
                }
            }
        }
        if (photos.isNotEmpty()) {
            Text(
                "Long-press a photo to drag and reorder. Uncheck any photo you do not want stamped.",
                color = Slate600,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(10.dp))
        if (photos.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.dp, Border, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Choose gallery photos or take a new one.\nOriginals stay untouched.",
                    color = Slate600,
                    fontSize = 14.sp,
                )
            }
        } else {
            ReorderablePhotoGrid(
                photos = photos,
                missingFor = { viewModel.missingFields(it) },
                onToggle = { viewModel.toggleChecked(it) },
                onMove = { from, to -> viewModel.movePhoto(from, to) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(
                onClick = onNext,
                enabled = checkedCount > 0,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cobalt),
            ) {
                Text("Next ($checkedCount)  →", fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ReorderablePhotoGrid(
    photos: List<SelectedPhoto>,
    missingFor: (SelectedPhoto) -> List<MissingField>,
    onToggle: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val haptic = LocalHapticFeedback.current
    val itemBounds = remember { mutableStateMapOf<String, Rect>() }
    var gridCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var pointerInRoot by remember { mutableStateOf(Offset.Zero) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        state = gridState,
        modifier = modifier.onGloballyPositioned { gridCoordinates = it },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
        userScrollEnabled = draggingId == null,
    ) {
        items(photos, key = { it.id }) { photo ->
            val dragging = draggingId == photo.id
            PhotoThumb(
                photo = photo,
                missing = missingFor(photo),
                dragging = dragging,
                pointerInRoot = pointerInRoot,
                bounds = itemBounds[photo.id],
                onToggle = { onToggle(photo.id) },
                onBounds = { itemBounds[photo.id] = it },
                onDragStart = { start ->
                    draggingId = photo.id
                    val bounds = itemBounds[photo.id]
                    pointerInRoot = (bounds?.topLeft ?: Offset.Zero) + start
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onDrag = { amount ->
                    pointerInRoot += amount
                    val from = photos.indexOfFirst { it.id == draggingId }
                    if (from < 0) return@PhotoThumb
                    val grid = gridCoordinates ?: return@PhotoThumb
                    val local = pointerInRoot - grid.positionInRoot()
                    val cells = gridState.layoutInfo.visibleItemsInfo.map { info ->
                        GridCell(
                            index = info.index,
                            left = info.offset.x.toFloat(),
                            top = info.offset.y.toFloat(),
                            right = (info.offset.x + info.size.width).toFloat(),
                            bottom = (info.offset.y + info.size.height).toFloat(),
                        )
                    }
                    val target = GridReorderMath.targetIndex(local.x, local.y, cells, from)
                    val move = GridReorderMath.moveIndex(from, target, photos.size)
                    if (move != null) onMove(move.first, move.second)
                },
                onDragEnd = { draggingId = null },
            )
        }
    }
}

@Composable
private fun PhotoThumb(
    photo: SelectedPhoto,
    missing: List<MissingField>,
    dragging: Boolean,
    pointerInRoot: Offset,
    bounds: Rect?,
    onToggle: () -> Unit,
    onBounds: (Rect) -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .zIndex(if (dragging) 2f else 0f)
            .graphicsLayer {
                if (dragging && bounds != null) {
                    translationX = pointerInRoot.x - bounds.center.x
                    translationY = pointerInRoot.y - bounds.center.y
                    scaleX = 1.06f
                    scaleY = 1.06f
                    shadowElevation = 18f
                }
            }
            .alpha(if (photo.checked) 1f else 0.45f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .onGloballyPositioned { onBounds(it.boundsInRoot()) }
                .pointerInput(photo.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = onDragStart,
                        onDrag = { change, amount ->
                            change.consume()
                            onDrag(amount)
                        },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragEnd,
                    )
                },
        ) {
            AsyncImage(
                model = photo.imported.cacheFile,
                contentDescription = photo.imported.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Icon(
                imageVector = Icons.Outlined.DragIndicator,
                contentDescription = "Drag to reorder",
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(18.dp),
            )
            if (missing.isNotEmpty()) {
                val label = when {
                    missing.size > 1 -> "Missing Info"
                    missing.contains(MissingField.GPS) -> "No Location"
                    missing.contains(MissingField.DATE) -> "No Date"
                    else -> "Missing Info"
                }
                AmberChip(
                    text = label,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                )
            }
        }
        Checkbox(
            checked = photo.checked,
            onCheckedChange = { onToggle() },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .size(28.dp),
            colors = CheckboxDefaults.colors(
                checkedColor = Cobalt,
                uncheckedColor = Color.White,
                checkmarkColor = Color.White,
            ),
        )
    }
}
