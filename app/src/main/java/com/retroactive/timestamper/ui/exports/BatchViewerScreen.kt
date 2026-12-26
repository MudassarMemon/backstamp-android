package com.retroactive.timestamper.ui.exports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.retroactive.timestamper.data.ExportBatchRecord
import com.retroactive.timestamper.ui.theme.Border
import com.retroactive.timestamper.ui.theme.Cobalt
import com.retroactive.timestamper.ui.theme.Slate600
import com.retroactive.timestamper.ui.theme.Slate900
import kotlinx.coroutines.launch

@Composable
fun BatchViewerScreen(
    batch: ExportBatchRecord?,
    onShareAll: () -> Unit,
    onSharePhoto: (uri: String, mimeType: String) -> Unit,
    onExportPdf: () -> Unit,
    onOpenInGallery: (uri: String, mimeType: String) -> Unit,
    onDeletePhoto: (uri: String) -> Unit,
    onBack: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    if (batch == null || batch.photos.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("This batch is no longer available.", color = Slate600)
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

    LaunchedEffect(batch.id, batch.photos.size) {
        val max = batch.photos.lastIndex.coerceAtLeast(0)
        if (currentIndex > max) currentIndex = max
        if (pagerState.currentPage > max) {
            pagerState.scrollToPage(max)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${page + 1} of ${batch.photos.size}",
                color = Slate900,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            IconButton(onClick = { gridMode = !gridMode }) {
                Icon(
                    imageVector = if (gridMode) Icons.Outlined.ViewCarousel else Icons.Outlined.GridView,
                    contentDescription = if (gridMode) "Swipe photos" else "Show all photos",
                    tint = Slate900,
                )
            }
            IconButton(onClick = { confirmDelete = true }) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete photo",
                    tint = Slate900,
                )
            }
        }
        if (gridMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f).background(Color.White),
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
                                color = if (index == currentIndex) Cobalt else Border,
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
                modifier = Modifier.weight(1f),
            ) { index ->
                val item = batch.photos[index]
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = item.uri,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp),
        ) {
            if (photo.caption.isNotBlank()) {
                Text(photo.caption, color = Slate600, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onShareAll,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Cobalt),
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
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF")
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
