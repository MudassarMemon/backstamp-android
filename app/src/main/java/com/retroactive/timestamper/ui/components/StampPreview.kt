package com.retroactive.timestamper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.retroactive.timestamper.domain.StampCorner
import com.retroactive.timestamper.domain.StampHorizontalAlign
import com.retroactive.timestamper.domain.StampLayoutCalculator
import com.retroactive.timestamper.domain.StampSettings
import com.retroactive.timestamper.domain.StampStyle
import com.retroactive.timestamper.ui.theme.studioColors
import kotlin.math.min

@Composable
fun StampPreview(
    model: Any,
    lines: List<String>,
    settings: StampSettings,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val colors = studioColors()
    var intrinsic by remember(model) { mutableStateOf(Size.Unspecified) }
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.placeholder),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val fitted = fittedPreviewSize(
            boxWidthPx = with(density) { maxWidth.toPx() },
            boxHeightPx = with(density) { maxHeight.toPx() },
            image = intrinsic,
        )
        val fittedWidth = with(density) { fitted.width.toDp() }
        val fittedHeight = with(density) { fitted.height.toDp() }
        Box(
            modifier = Modifier
                .width(fittedWidth)
                .height(fittedHeight),
        ) {
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                onSuccess = { state ->
                    intrinsic = state.painter.intrinsicSize
                },
                modifier = Modifier.fillMaxSize(),
            )
            if (lines.isNotEmpty()) {
                val alignment = previewAlignment(settings.corner)
                val textAlign = when (settings.corner.horizontal) {
                    StampHorizontalAlign.LEFT -> TextAlign.Start
                    StampHorizontalAlign.CENTER -> TextAlign.Center
                    StampHorizontalAlign.RIGHT -> TextAlign.End
                }
                val textSize = StampLayoutCalculator.previewTextSp(settings.textSize)
                val style = when (settings.style) {
                    StampStyle.DARK_PILL -> TextStyle(
                        color = Color.White,
                        fontSize = textSize.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = textAlign,
                    )
                    StampStyle.WHITE_SHADOW -> TextStyle(
                        color = Color.White,
                        fontSize = textSize.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = textAlign,
                        shadow = Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 6f),
                    )
                    StampStyle.CLASSIC_AMBER -> TextStyle(
                        color = Color(0xFFFFB000),
                        fontSize = textSize.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = textAlign,
                        shadow = Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 6f),
                    )
                }
                Column(
                    modifier = Modifier
                        .align(alignment)
                        .padding(10.dp)
                        .then(
                            if (settings.style == StampStyle.DARK_PILL) {
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xB3000000))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            } else {
                                Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            },
                        ),
                    horizontalAlignment = when (settings.corner.horizontal) {
                        StampHorizontalAlign.LEFT -> Alignment.Start
                        StampHorizontalAlign.CENTER -> Alignment.CenterHorizontally
                        StampHorizontalAlign.RIGHT -> Alignment.End
                    },
                ) {
                    lines.forEach { line ->
                        Text(text = line, style = style)
                    }
                }
            }
        }
    }
}

internal fun fittedPreviewSize(boxWidthPx: Float, boxHeightPx: Float, image: Size): Size {
    if (boxWidthPx <= 0f || boxHeightPx <= 0f) return Size(boxWidthPx.coerceAtLeast(0f), boxHeightPx.coerceAtLeast(0f))
    if (image == Size.Unspecified || image.width <= 0f || image.height <= 0f) {
        return Size(boxWidthPx, boxHeightPx)
    }
    val scale = min(boxWidthPx / image.width, boxHeightPx / image.height)
    return Size(image.width * scale, image.height * scale)
}

fun previewAlignment(corner: StampCorner): Alignment {
    return when (corner) {
        StampCorner.TOP_LEFT -> Alignment.TopStart
        StampCorner.TOP_CENTER -> Alignment.TopCenter
        StampCorner.TOP_RIGHT -> Alignment.TopEnd
        StampCorner.MIDDLE_LEFT -> Alignment.CenterStart
        StampCorner.CENTER -> Alignment.Center
        StampCorner.MIDDLE_RIGHT -> Alignment.CenterEnd
        StampCorner.BOTTOM_LEFT -> Alignment.BottomStart
        StampCorner.BOTTOM_CENTER -> Alignment.BottomCenter
        StampCorner.BOTTOM_RIGHT -> Alignment.BottomEnd
    }
}
