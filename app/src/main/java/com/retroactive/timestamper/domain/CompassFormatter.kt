package com.retroactive.timestamper.domain

import kotlin.math.roundToInt

object CompassFormatter {
    private val CARDINALS = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

    fun normalize(degrees: Double?): Double? {
        if (degrees == null) return null
        if (degrees.isNaN() || degrees.isInfinite()) return null
        var wrapped = degrees % 360.0
        if (wrapped < 0.0) wrapped += 360.0
        if (wrapped == 360.0) wrapped = 0.0
        return wrapped
    }

    fun isValid(degrees: Double?): Boolean = normalize(degrees) != null

    fun cardinal(degrees: Double): String {
        val normalized = normalize(degrees) ?: return "N"
        val index = ((normalized + 22.5) / 45.0).toInt() % 8
        return CARDINALS[index]
    }

    fun displayDegrees(degrees: Double): Int {
        val normalized = normalize(degrees) ?: return 0
        val rounded = normalized.roundToInt()
        return if (rounded == 360) 0 else rounded
    }

    fun format(degrees: Double): String {
        val normalized = normalize(degrees) ?: return ""
        return "${cardinal(normalized)} ${displayDegrees(normalized)}°"
    }
}
