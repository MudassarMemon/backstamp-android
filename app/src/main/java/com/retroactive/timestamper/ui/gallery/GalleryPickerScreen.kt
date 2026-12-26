package com.retroactive.timestamper.ui.gallery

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.retroactive.timestamper.data.GalleryAccess
import com.retroactive.timestamper.domain.GalleryBatchMerge
import com.retroactive.timestamper.data.GalleryPhoto
import com.retroactive.timestamper.ui.theme.Border
import com.retroactive.timestamper.ui.theme.Cobalt
import com.retroactive.timestamper.ui.theme.Slate600
import com.retroactive.timestamper.ui.theme.Slate900

@Composable
fun GalleryPickerScreen(
    photos: List<GalleryPhoto>,
    access: GalleryAccess,
    hasMediaLocation: Boolean,
    alreadySelectedIds: Set<Long>,
    onConfirm: (List<GalleryPhoto>) -> Unit,
    onRequestMorePhotos: () -> Unit,
    onOpenDocuments: () -> Unit,
    onBack: () -> Unit,
) {
    val selected = remember(alreadySelectedIds) { mutableStateListOf<Long>().apply { addAll(alreadySelectedIds) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp),
    ) {
        Text("Select Photos", color = Slate900, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
        Text(
            "${selected.size} selected",
            color = Cobalt,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            "These are gallery files, so the location stored in each photo can be read offline.",
            color = Slate600,
            fontSize = 14.sp,
        )
        if (!hasMediaLocation) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Media location access is off, so Android may hide GPS coordinates.",
                color = Color(0xFF92400E),
                fontSize = 13.sp,
            )
        }
        if (access == GalleryAccess.PARTIAL) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onRequestMorePhotos, shape = RoundedCornerShape(12.dp)) {
                Text("Allow more photos")
            }
        }
        Spacer(Modifier.height(12.dp))
        if (photos.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.dp, Border, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No gallery photos are available yet.", color = Slate600)
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onOpenDocuments) { Text("Browse files instead") }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                items(photos, key = { it.id }) { photo ->
                    val isSelected = photo.id in selected
                    val inBatch = photo.id in alreadySelectedIds
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val next = GalleryBatchMerge.toggle(selected.toList(), photo.id)
                                selected.clear()
                                selected.addAll(next)
                            },
                    ) {
                        AsyncImage(
                            model = photo.uri,
                            contentDescription = photo.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Cobalt),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        if (inBatch) {
                            Text(
                                "In batch",
                                color = Color.White,
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onBack, shape = RoundedCornerShape(999.dp)) {
                Text("Cancel")
            }
            Button(
                onClick = { onConfirm(photos.filter { it.id in selected }) },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cobalt),
            ) {
                Text("Done (${selected.size})", fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
