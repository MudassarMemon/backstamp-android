package com.retroactive.timestamper.domain

import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimestampFormatter {
    private val iso = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)
    private val us = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a", Locale.US)
    private val medium = DateTimeFormatter.ofPattern("MMM dd, yyyy • h:mm a", Locale.US)

    fun format(
        dateTime: LocalDateTime,
        preset: DateFormatPreset,
        offset: ZoneOffset? = null,
    ): String {
        val base = when (preset) {
            DateFormatPreset.ISO -> dateTime.format(iso)
            DateFormatPreset.US -> dateTime.format(us)
            DateFormatPreset.MEDIUM -> dateTime.format(medium)
        }
        return if (offset != null) "$base ${formatOffset(offset)}" else base
    }

    fun formatOffset(offset: ZoneOffset): String {
        val id = offset.id
        return if (id == "Z") "UTC+00:00" else "UTC$id"
    }

    fun parseExifDateTime(raw: String?): LocalDateTime? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
        val patterns = listOf(
            "yyyy:MM:dd HH:mm:ss",
            "yyyy:MM:dd HH:mm",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd'T'HH:mm:ss",
        )
        for (pattern in patterns) {
            try {
                return LocalDateTime.parse(cleaned, DateTimeFormatter.ofPattern(pattern, Locale.US))
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }

    fun parseExifOffset(raw: String?): ZoneOffset? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
        return try {
            when {
                cleaned.equals("Z", ignoreCase = true) -> ZoneOffset.UTC
                cleaned.matches(Regex("[+-]\\d{2}:\\d{2}")) -> ZoneOffset.of(cleaned)
                cleaned.matches(Regex("[+-]\\d{4}")) -> {
                    val signed = cleaned.substring(0, 3) + ":" + cleaned.substring(3)
                    ZoneOffset.of(signed)
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }
}
