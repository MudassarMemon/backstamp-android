package com.retroactive.timestamper.domain

import kotlin.math.roundToInt

object CompassExif {
    fun directionRational(heading: Double): String {
        val normalized = CompassFormatter.normalize(heading) ?: heading
        return "${(normalized * 100.0).roundToInt()}/100"
    }

    fun normalizeRef(raw: String?): String {
        return when (raw?.trim()?.uppercase()) {
            "T" -> "T"
            "M" -> "M"
            else -> "M"
        }
    }
}
