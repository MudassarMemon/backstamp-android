package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class TimestampFormatterTest {
    private val stamp = LocalDateTime.of(2026, 12, 25, 14, 55, 0)
    private val afternoon = LocalDateTime.of(2026, 1, 1, 17, 5, 0)

    @Test
    fun presets() {
        assertEquals("2026-12-25 14:55", TimestampFormatter.format(stamp, DateFormatPreset.ISO))
        assertEquals("12/25/2026 2:55 PM", TimestampFormatter.format(stamp, DateFormatPreset.US))
        assertEquals("Dec 25, 2026 • 2:55 PM", TimestampFormatter.format(stamp, DateFormatPreset.MEDIUM))
        assertEquals("January 1st, 2026 5:05 PM", TimestampFormatter.format(afternoon, DateFormatPreset.FULL_ORDINAL))
        assertEquals("Jan 1, 2026 • 5:05 PM", TimestampFormatter.format(afternoon, DateFormatPreset.MEDIUM))
        assertEquals("01/01/2026 5:05 PM", TimestampFormatter.format(afternoon, DateFormatPreset.US))
        assertEquals("2026-01-01 17:05", TimestampFormatter.format(afternoon, DateFormatPreset.ISO))
    }

    @Test
    fun ordinalSuffixes() {
        val expected = mapOf(
            1 to "st",
            2 to "nd",
            3 to "rd",
            4 to "th",
            11 to "th",
            12 to "th",
            13 to "th",
            21 to "st",
            22 to "nd",
            23 to "rd",
            31 to "st",
        )
        expected.forEach { (day, suffix) ->
            assertEquals("day $day", suffix, TimestampFormatter.ordinalSuffix(day))
            val formatted = TimestampFormatter.format(
                LocalDateTime.of(2026, 1, day.coerceAtMost(31), 17, 5),
                DateFormatPreset.FULL_ORDINAL,
            )
            assertEquals("January $day$suffix, 2026 5:05 PM", formatted)
        }
    }

    @Test
    fun timezoneOmittedByDefaultEvenWhenOffsetPresent() {
        val formatted = TimestampFormatter.format(
            stamp,
            DateFormatPreset.ISO,
            ZoneOffset.of("-05:00"),
            showTimezone = false,
        )
        assertEquals("2026-12-25 14:55", formatted)
        assertFalse(formatted.contains("UTC"))
        assertFalse(formatted.contains("-05:00"))
    }

    @Test
    fun timezoneNeverFabricatedWhenOffsetMissing() {
        val hidden = TimestampFormatter.format(stamp, DateFormatPreset.ISO, null, showTimezone = false)
        val shown = TimestampFormatter.format(stamp, DateFormatPreset.ISO, null, showTimezone = true)
        assertEquals("2026-12-25 14:55", hidden)
        assertEquals("2026-12-25 14:55", shown)
        assertFalse(hidden.contains("UTC"))
        assertFalse(shown.contains("UTC"))
        assertNull(TimestampFormatter.timezoneLabel(null, showTimezone = true))
    }

    @Test
    fun timezoneAppendedOnlyWhenEnabledAndPresent() {
        val formatted = TimestampFormatter.format(
            stamp,
            DateFormatPreset.ISO,
            ZoneOffset.of("-05:00"),
            showTimezone = true,
        )
        assertEquals("2026-12-25 14:55 -05:00", formatted)
        assertFalse(formatted.contains("UTC"))
    }

    @Test
    fun parseExifDateAndOffset() {
        assertEquals(stamp, TimestampFormatter.parseExifDateTime("2026:12:25 14:55:00"))
        assertEquals(ZoneOffset.of("-05:00"), TimestampFormatter.parseExifOffset("-05:00"))
        assertEquals(ZoneOffset.UTC, TimestampFormatter.parseExifOffset("Z"))
        assertNull(TimestampFormatter.parseExifDateTime("not-a-date"))
        assertNull(TimestampFormatter.parseExifOffset("nope"))
        assertNull(TimestampFormatter.parseExifOffset(null))
    }
}
