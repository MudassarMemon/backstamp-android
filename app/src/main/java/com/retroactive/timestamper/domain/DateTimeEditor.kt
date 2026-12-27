package com.retroactive.timestamper.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

object DateTimeEditor {
    const val INVALID_MESSAGE = "Enter a valid date and time"

    private val display = formatter("MMMM d, yyyy, h:mm a")
    private val parsePatterns = listOf(
        "MMMM d, uuuu, h:mm a",
        "MMMM d, uuuu h:mm a",
        "MMMM d, uuuu, h:mm:ss a",
        "MMM d, uuuu, h:mm a",
        "MMM d, uuuu h:mm a",
        "M/d/uuuu h:mm a",
        "M/d/uuuu h:mm:ss a",
        "M/d/uuuu H:mm",
        "M/d/uuuu H:mm:ss",
        "uuuu-MM-dd h:mm a",
        "uuuu-MM-dd h:mm:ss a",
        "uuuu-MM-dd H:mm",
        "uuuu-MM-dd H:mm:ss",
        "uuuu-MM-dd'T'H:mm",
        "uuuu-MM-dd'T'H:mm:ss",
        "uuuu:MM:dd H:mm:ss",
        "uuuu:MM:dd H:mm",
    )

    sealed class Commit {
        data object None : Commit()
        data object Cleared : Commit()
        data class Value(val dateTime: LocalDateTime) : Commit()
    }

    data class TypedEdit(
        val text: String,
        val commit: Commit,
        val error: String?,
        val parsed: LocalDateTime?,
    )

    fun format(dateTime: LocalDateTime): String = dateTime.format(display)

    fun parse(raw: String?): LocalDateTime? {
        if (raw.isNullOrBlank()) return null
        val cleaned = normalize(raw)
        for (pattern in parsePatterns) {
            try {
                return LocalDateTime.parse(cleaned, formatter(pattern))
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return TimestampFormatter.parseExifDateTime(cleaned)
    }

    fun onTyped(raw: String): TypedEdit {
        if (raw.isBlank()) {
            return TypedEdit(text = raw, commit = Commit.Cleared, error = null, parsed = null)
        }
        val parsed = parse(raw)
        return if (parsed != null) {
            TypedEdit(text = raw, commit = Commit.Value(parsed), error = null, parsed = parsed)
        } else {
            TypedEdit(text = raw, commit = Commit.None, error = INVALID_MESSAGE, parsed = null)
        }
    }

    fun utcMillisForPicker(date: LocalDate): Long {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    fun localDateFromPickerUtcMillis(utcMillis: Long): LocalDate {
        return Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    }

    fun combine(date: LocalDate, hour: Int, minute: Int): LocalDateTime {
        return LocalDateTime.of(date, LocalTime.of(hour, minute))
    }

    private fun normalize(raw: String): String {
        val collapsed = raw.trim().replace(Regex("\\s+"), " ")
        return collapsed.replace(Regex("(?i)\\b(am|pm)\\b")) { match ->
            match.value.uppercase(Locale.US)
        }
    }

    private fun formatter(pattern: String): DateTimeFormatter {
        return DateTimeFormatter.ofPattern(pattern, Locale.US).withResolverStyle(ResolverStyle.STRICT)
    }
}
