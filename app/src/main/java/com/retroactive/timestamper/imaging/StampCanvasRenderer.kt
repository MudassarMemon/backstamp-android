package com.retroactive.timestamper.imaging

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.retroactive.timestamper.domain.StampLayoutCalculator
import com.retroactive.timestamper.domain.StampSettings
import com.retroactive.timestamper.domain.StampStyle

object StampCanvasRenderer {
    fun draw(
        bitmap: Bitmap,
        lines: List<String>,
        settings: StampSettings,
    ) {
        if (lines.isEmpty()) return
        val canvas = Canvas(bitmap)
        val layout = StampLayoutCalculator.layout(bitmap.width, bitmap.height, settings)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = layout.textSizePx
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = when (settings.style) {
                StampStyle.CLASSIC_AMBER -> Color.parseColor("#FFB000")
                else -> Color.WHITE
            }
            if (settings.style != StampStyle.DARK_PILL) {
                setShadowLayer(layout.textSizePx * 0.18f, 0f, layout.textSizePx * 0.08f, Color.parseColor("#CC000000"))
            }
        }
        val widths = lines.map { textPaint.measureText(it) }
        val (boxWidth, boxHeight) = StampLayoutCalculator.boxSize(widths, lines.size, layout)
        val box = StampLayoutCalculator.place(bitmap.width, bitmap.height, boxWidth, boxHeight, layout)

        if (settings.style == StampStyle.DARK_PILL) {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B3000000")
            }
            canvas.drawRoundRect(
                RectF(box.left, box.top, box.right, box.bottom),
                layout.cornerRadiusPx,
                layout.cornerRadiusPx,
                bg,
            )
        }

        var baseline = box.top + layout.paddingPx + layout.textSizePx * 0.82f
        lines.forEachIndexed { index, line ->
            val textLeft = StampLayoutCalculator.textOriginX(
                box = box,
                lineWidth = widths[index],
                paddingPx = layout.paddingPx,
                align = layout.horizontalAlign,
            )
            canvas.drawText(line, textLeft, baseline, textPaint)
            baseline += layout.textSizePx + layout.lineGapPx
        }
    }
}
