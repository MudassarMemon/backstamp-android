package com.retroactive.timestamper.domain

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

object GpsFormatter {
    fun format(
        latitude: Double,
        longitude: Double,
        format: GpsFormat,
    ): String {
        return when (format) {
            GpsFormat.DECIMAL -> formatDecimal(latitude, longitude)
            GpsFormat.DMS -> formatDms(latitude, longitude)
        }
    }

    fun formatDecimal(latitude: Double, longitude: Double): String {
        val latHem = if (latitude >= 0) "N" else "S"
        val lonHem = if (longitude >= 0) "E" else "W"
        return "${trimDecimal(abs(latitude))}° $latHem, ${trimDecimal(abs(longitude))}° $lonHem"
    }

    fun formatDms(latitude: Double, longitude: Double): String {
        return "${toDms(latitude, true)}, ${toDms(longitude, false)}"
    }

    fun hemisphereLat(latitude: Double): String = if (latitude >= 0) "N" else "S"

    fun hemisphereLon(longitude: Double): String = if (longitude >= 0) "E" else "W"

    fun isValidCoordinate(latitude: Double?, longitude: Double?): Boolean {
        if (latitude == null || longitude == null) return false
        if (latitude.isNaN() || longitude.isNaN()) return false
        if (latitude.isInfinite() || longitude.isInfinite()) return false
        return latitude in -90.0..90.0 && longitude in -180.0..180.0
    }

    private fun trimDecimal(value: Double): String {
        val rounded = (value * 10000.0).roundToInt() / 10000.0
        val text = rounded.toString()
        return if (text.contains('.')) {
            text.trimEnd('0').trimEnd('.')
        } else {
            text
        }
    }

    private fun toDms(value: Double, latitude: Boolean): String {
        val hemisphere = if (latitude) hemisphereLat(value) else hemisphereLon(value)
        val absolute = abs(value)
        var degrees = floor(absolute).toInt()
        val minutesFull = (absolute - degrees) * 60.0
        var minutes = floor(minutesFull).toInt()
        var seconds = ((minutesFull - minutes) * 60.0 * 10.0).roundToInt() / 10.0
        if (seconds >= 60.0) {
            seconds -= 60.0
            minutes += 1
        }
        if (minutes >= 60) {
            minutes -= 60
            degrees += 1
        }
        val secondsText = if (seconds == seconds.toInt().toDouble()) {
            seconds.toInt().toString()
        } else {
            seconds.toString()
        }
        return "$degrees°$minutes'$secondsText\" $hemisphere"
    }
}
