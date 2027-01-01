package com.retroactive.timestamper.ui.photos

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.retroactive.timestamper.domain.GridCell
import com.retroactive.timestamper.domain.GridReorderMath
import com.retroactive.timestamper.domain.MissingField
import com.retroactive.timestamper.ui.AppViewModel
import com.retroactive.timestamper.ui.SelectedPhoto
import com.retroactive.timestamper.ui.StampProgress
import com.retroactive.timestamper.ui.components.AmberChip
import com.retroactive.timestamper.ui.components.SectionLabel
import com.retroactive.timestamper.ui.theme.studioColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PhotosScreen(
    photos: List<SelectedPhoto>,
    progress: StampProgress,
    viewModel: AppViewModel,
    onSelectPhotos: () -> Unit,
    onTakePhoto: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = studioColors()
    val checkedCount = photos.count { it.checked }
    val importing = progress.running
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp),
    ) {
        SectionLabel("Photos", "Select photos to timestamp")
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onSelectPhotos,
            enabled = !importing,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt),
        ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Select Photos", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onTakePhoto,
            enabled = !importing,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = colors.text)
            Spacer(Modifier.size(8.dp))
            Text("Take Photo", color = colors.text, fontWeight = FontWeight.SemiBold)
        }
        if (importing) {
            Spacer(Modifier.height(12.dp))
            Text(
                progress.message.ifBlank { "Reading photos…" },
                color = colors.text,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (progress.total == 0) 0f else progress.current / progress.total.toFloat() },
                modifier = Modifier.fillMaxWidth(),
                color = colors.cobalt,
            )
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Selected Photos", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (photos.any { it.checked && viewModel.missingFields(it).isNotEmpty() }) {
                    AmberChip("Missing Info")
                    Spacer(Modifier.size(8.dp))
                }
                if (photos.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearPhotos() }, enabled = !importing) {
                        Text("Clear All", color = colors.muted, fontSize = 13.sp)
                    }
                }
            }
        }
        if (photos.isNotEmpty()) {
            Text(
                "Long-press a photo to drag and reorder. Uncheck any photo you do not want stamped.",
                color = colors.muted,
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
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = colors.muted,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Choose gallery photos or take a new one.\nOriginals stay untouched.",
                        color = colors.muted,
                        fontSize = 14.sp,
                    )
                }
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
                enabled = checkedCount > 0 && !importing,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt),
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
    val photosState = rememberUpdatedState(photos)
    val onMoveState = rememberUpdatedState(onMove)
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        state = gridState,
        modifier = modifier,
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
                dragOffset = if (dragging) dragOffset else Offset.Zero,
                modifier = if (dragging) Modifier else Modifier.animateItem(),
                onToggle = { onToggle(photo.id) },
                onDragStart = {
                    draggingId = photo.id
                    dragOffset = Offset.Zero
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onDrag = { amount ->
                    dragOffset += amount
                    val currentPhotos = photosState.value
                    val from = currentPhotos.indexOfFirst { it.id == draggingId }
                    if (from < 0) return@PhotoThumb
                    val cells = gridState.layoutInfo.visibleItemsInfo.map { info ->
                        GridCell(
                            index = info.index,
                            left = info.offset.x.toFloat(),
                            top = info.offset.y.toFloat(),
                            right = (info.offset.x + info.size.width).toFloat(),
                            bottom = (info.offset.y + info.size.height).toFloat(),
                        )
                    }
                    val fromCell = cells.firstOrNull { it.index == from } ?: return@PhotoThumb
                    val draggedCenterX = (fromCell.left + fromCell.right) / 2f + dragOffset.x
                    val draggedCenterY = (fromCell.top + fromCell.bottom) / 2f + dragOffset.y
                    val target = GridReorderMath.targetIndex(draggedCenterX, draggedCenterY, cells, from)
                    val move = GridReorderMath.moveIndex(from, target, currentPhotos.size)
                    if (move != null) {
                        val targetCell = cells.firstOrNull { it.index == move.second } ?: return@PhotoThumb
                        val (dx, dy) = GridReorderMath.layoutDelta(fromCell, targetCell)
                        dragOffset = Offset(dragOffset.x - dx, dragOffset.y - dy)
                        onMoveState.value(move.first, move.second)
                    }
                },
                onDragEnd = {
                    draggingId = null
                    dragOffset = Offset.Zero
                },
            )
        }
    }
}

@Composable
private fun PhotoThumb(
    photo: SelectedPhoto,
    missing: List<MissingField>,
    dragging: Boolean,
    dragOffset: Offset,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
) {
    val colors = studioColors()
    val uriKey = photo.imported.sourceUri.toString()
    var bitmap by remember(uriKey, photo.imported.cacheFile.absolutePath) {
        mutableStateOf(ThumbnailCache.get(uriKey))
    }
    LaunchedEffect(uriKey, photo.imported.cacheFile.absolutePath) {
        bitmap = withContext(Dispatchers.IO) {
            ThumbnailCache.load(uriKey, photo.imported.cacheFile)
        }
    }
    val onDragStartState = rememberUpdatedState(onDragStart)
    val onDragState = rememberUpdatedState(onDrag)
    val onDragEndState = rememberUpdatedState(onDragEnd)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .zIndex(if (dragging) 2f else 0f)
            .graphicsLayer {
                if (dragging) {
                    translationX = dragOffset.x
                    translationY = dragOffset.y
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
                .pointerInput(photo.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onDragStartState.value() },
                        onDrag = { change, amount ->
                            change.consume()
                            onDragState.value(amount)
                        },
                        onDragEnd = { onDragEndState.value() },
                        onDragCancel = { onDragEndState.value() },
                    )
                },
        ) {
            val image = bitmap
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = photo.imported.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.placeholder),
                )
            }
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
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.38f)),
            )
            Checkbox(
                checked = photo.checked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.cobalt,
                    uncheckedColor = Color.White,
                    checkmarkColor = Color.White,
                ),
            )
        }
    }
}
