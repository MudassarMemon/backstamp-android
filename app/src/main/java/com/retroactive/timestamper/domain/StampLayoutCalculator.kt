package com.retroactive.timestamper.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class StampLayout(
    val textSizePx: Float,
    val paddingPx: Float,
    val lineGapPx: Float,
    val insetPx: Float,
    val cornerRadiusPx: Float,
    val corner: StampCorner,
)

data class StampBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

object StampLayoutCalculator {
    fun textSizePx(imageWidth: Int, imageHeight: Int, slider: Float): Float {
        val minSide = min(imageWidth, imageHeight).toFloat()
        val t = slider.coerceIn(0f, 1f)
        val fraction = 0.026f + (0.050f - 0.026f) * t
        return max(12f, minSide * fraction)
    }

    fun layout(
        imageWidth: Int,
        imageHeight: Int,
        settings: StampSettings,
    ): StampLayout {
        val textSize = textSizePx(imageWidth, imageHeight, settings.textSize)
        return StampLayout(
            textSizePx = textSize,
            paddingPx = textSize * 0.45f,
            lineGapPx = textSize * 0.22f,
            insetPx = max(12f, min(imageWidth, imageHeight) * 0.028f),
            cornerRadiusPx = textSize * 0.38f,
            corner = settings.corner,
        )
    }

    fun place(
        imageWidth: Int,
        imageHeight: Int,
        boxWidth: Float,
        boxHeight: Float,
        layout: StampLayout,
    ): StampBox {
        val inset = layout.insetPx
        val left: Float
        val top: Float
        when (layout.corner) {
            StampCorner.TOP_LEFT -> {
                left = inset
                top = inset
            }
            StampCorner.TOP_RIGHT -> {
                left = imageWidth - inset - boxWidth
                top = inset
            }
            StampCorner.BOTTOM_LEFT -> {
                left = inset
                top = imageHeight - inset - boxHeight
            }
            StampCorner.BOTTOM_RIGHT -> {
                left = imageWidth - inset - boxWidth
                top = imageHeight - inset - boxHeight
            }
        }
        return StampBox(
            left = left.coerceAtLeast(0f),
            top = top.coerceAtLeast(0f),
            right = (left + boxWidth).coerceAtMost(imageWidth.toFloat()),
            bottom = (top + boxHeight).coerceAtMost(imageHeight.toFloat()),
        )
    }

    fun boxSize(
        lineWidths: List<Float>,
        lineCount: Int,
        layout: StampLayout,
    ): Pair<Float, Float> {
        val contentWidth = (lineWidths.maxOrNull() ?: 0f)
        val contentHeight = if (lineCount <= 0) {
            0f
        } else {
            lineCount * layout.textSizePx + (lineCount - 1) * layout.lineGapPx
        }
        val width = contentWidth + layout.paddingPx * 2
        val height = contentHeight + layout.paddingPx * 2
        return width to height
    }

    fun previewTextSp(slider: Float): Float {
        val t = slider.coerceIn(0f, 1f)
        return 11f + 7f * t
    }

    fun nearestStep(slider: Float): TextSizeStep {
        val t = slider.coerceIn(0f, 1f)
        return when {
            t < 0.25f -> TextSizeStep.SMALL
            t > 0.75f -> TextSizeStep.LARGE
            else -> TextSizeStep.MEDIUM
        }
    }

    fun snapLabel(slider: Float): String = nearestStep(slider).label

    fun roundPx(value: Float): Int = value.roundToInt()
}
