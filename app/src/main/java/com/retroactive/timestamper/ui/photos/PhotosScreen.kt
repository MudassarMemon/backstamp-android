package com.retroactive.timestamper.ui.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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
            if (photos.any { viewModel.missingFields(it).isNotEmpty() }) {
                AmberChip("Missing EXIF")
            }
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
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                items(photos, key = { it.id }) { photo ->
                    PhotoThumb(
                        photo = photo,
                        missing = viewModel.missingFields(photo),
                        onRemove = { viewModel.removePhoto(photo.id) },
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(
                onClick = onNext,
                enabled = photos.isNotEmpty(),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cobalt),
            ) {
                Text("Next (${photos.size})  →", fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PhotoThumb(
    photo: SelectedPhoto,
    missing: List<MissingField>,
    onRemove: () -> Unit,
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp)),
    ) {
        AsyncImage(
            model = photo.imported.cacheFile,
            contentDescription = photo.imported.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Cobalt)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Check, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(14.dp))
        }
        if (missing.isNotEmpty()) {
            val label = when {
                missing.size > 1 -> "Missing EXIF"
                missing.contains(MissingField.GPS) -> "No GPS"
                missing.contains(MissingField.DATE) -> "No Date"
                else -> "No Heading"
            }
            AmberChip(
                text = label,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp),
            )
        }
    }
}
