package com.backstamp.app.ui.exports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.backstamp.app.data.ExportBatchRecord
import com.backstamp.app.ui.theme.studioColors
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun BatchViewerScreen(
    batch: ExportBatchRecord?,
    pdfExporting: Boolean,
    onShareAll: () -> Unit,
    onSharePhoto: (uri: String, mimeType: String) -> Unit,
    onExportPdf: () -> Unit,
    onOpenInGallery: (uri: String, mimeType: String) -> Unit,
    onDeletePhoto: (uri: String) -> Unit,
    onBack: () -> Unit,
) {
    val colors = studioColors()
    var confirmDelete by remember { mutableStateOf(false) }
    if (batch == null || (batch.photos.isEmpty() && batch.pdfUri.isNullOrBlank())) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("This batch is no longer available.", color = colors.muted)
            TextButton(onClick = onBack) { Text("Back") }
        }
        return
    }
    if (batch.photos.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("The stamped photos in this batch could not be opened.", color = colors.muted)
            if (!batch.pdfUri.isNullOrBlank()) {
                Text("A PDF copy is still listed for this batch.", color = colors.muted)
            }
            TextButton(onClick = onBack) { Text("Back") }
        }
        return
    }

    var gridMode by remember { mutableStateOf(false) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val pagerState = rememberPagerState(initialPage = currentIndex, pageCount = { batch.photos.size })
    val scope = rememberCoroutineScope()
    val lastIndex = batch.photos.lastIndex
    val page = (if (gridMode) currentIndex else pagerState.currentPage).coerceIn(0, lastIndex)
    val photo = batch.photos[page]
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(batch.id, batch.photos.size) {
        val max = batch.photos.lastIndex.coerceAtLeast(0)
        if (currentIndex > max) currentIndex = max
        if (pagerState.currentPage > max) {
            pagerState.scrollToPage(max)
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        scale = 1f
        offset = Offset.Zero
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.card)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${page + 1} of ${batch.photos.size}",
                color = colors.text,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            IconButton(onClick = { gridMode = !gridMode }) {
                Icon(
                    imageVector = if (gridMode) Icons.Outlined.ViewCarousel else Icons.Outlined.GridView,
                    contentDescription = if (gridMode) "Swipe photos" else "Show all photos",
                    tint = colors.text,
                )
            }
            IconButton(onClick = { confirmDelete = true }) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete photo",
                    tint = colors.text,
                )
            }
        }
        if (gridMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f).background(colors.card),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(12.dp),
            ) {
                itemsIndexed(batch.photos, key = { _, item -> item.uri }) { index, item ->
                    AsyncImage(
                        model = item.uri,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (index == currentIndex) 2.dp else 1.dp,
                                color = if (index == currentIndex) colors.cobalt else colors.border,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable {
                                currentIndex = index
                                gridMode = false
                                scope.launch { pagerState.scrollToPage(index) }
                            },
                    )
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = BatchViewerGestures.pagingEnabled(scale),
                modifier = Modifier.weight(1f),
            ) { index ->
                val item = batch.photos[index]
                val active = index == pagerState.currentPage
                Box(
                    Modifier
                        .fillMaxSize()
                        .onSizeChanged { if (active) viewport = it },
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = item.uri,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (active) {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                }
                            }
                            .pointerInput(active, scale) {
                                if (!active) return@pointerInput
                                if (BatchViewerGestures.isZoomed(scale)) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                        scale = nextScale
                                        offset = clampPan(offset + pan, nextScale, viewport)
                                    }
                                } else {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        do {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.count { it.pressed }
                                            if (BatchViewerGestures.consumeHorizontalDrag(scale, pressed)) {
                                                val zoom = event.calculateZoom()
                                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                                scale = nextScale
                                                offset = clampPan(offset + event.calculatePan(), nextScale, viewport)
                                                event.changes.forEach { it.consume() }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                            }
                            .pointerInput(active) {
                                if (!active) return@pointerInput
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (BatchViewerGestures.isZoomed(scale)) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.5f
                                            offset = Offset.Zero
                                        }
                                    },
                                )
                            },
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.card)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp),
        ) {
            if (photo.caption.isNotBlank()) {
                Text(photo.caption, color = colors.muted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onShareAll,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share All")
                }
                OutlinedButton(
                    onClick = { onSharePhoto(photo.uri, photo.mimeType) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Share Photo")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onExportPdf,
                    enabled = !pdfExporting,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (pdfExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.cobalt,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Building PDF…")
                    } else {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export PDF")
                    }
                }
                TextButton(
                    onClick = { onOpenInGallery(photo.uri, photo.mimeType) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Open in Gallery")
                }
            }
        }
    }
    if (confirmDelete) {
        DeletePhotoDialog(
            onCancel = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                currentIndex = page
                onDeletePhoto(photo.uri)
            },
        )
    }
}

internal fun clampPan(offset: Offset, scale: Float, viewport: IntSize): Offset {
    if (scale <= 1.01f || viewport.width == 0 || viewport.height == 0) return Offset.Zero
    val maxX = abs(viewport.width * (scale - 1f) / 2f)
    val maxY = abs(viewport.height * (scale - 1f) / 2f)
    return Offset(
        offset.x.coerceIn(-maxX, maxX),
        offset.y.coerceIn(-maxY, maxY),
    )
}
