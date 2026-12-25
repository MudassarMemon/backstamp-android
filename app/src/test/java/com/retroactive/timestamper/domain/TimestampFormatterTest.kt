package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class TimestampFormatterTest {
    private val stamp = LocalDateTime.of(2026, 12, 25, 14, 55, 0)
    private val afternoon = LocalDateTime.of(2026, 1, 1, 17, 5, 0)
    private val sample = DateFormatPreset.SAMPLE_STAMP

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
    fun displayExamplesAreHumanReadableAndContainNoPatternTokens() {
        val expected = mapOf(
            DateFormatPreset.FULL_ORDINAL to "December 25th, 2026 4:38 PM",
            DateFormatPreset.MEDIUM to "Dec 25, 2026 • 4:38 PM",
            DateFormatPreset.US to "12/25/2026 4:38 PM",
            DateFormatPreset.ISO to "2026-12-25 16:38",
        )
        val patternTokens = listOf(
            "YYYY", "yyyy", "YY", "MMMM d", "MMM d", "MM/DD", "MM/dd",
            "HH:mm", "hh:mm", "h:mm a", "DateTimeFormatter",
        )
        DateFormatPreset.entries.forEach { preset ->
            val label = preset.displayExample(sample)
            assertEquals(expected.getValue(preset), label)
            patternTokens.forEach { token ->
                assertFalse("$preset label leaked pattern token $token: $label", label.contains(token))
            }
            assertTrue(label.contains("2026"))
        }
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
    fun stampsNeverAppendTimezone() {
        val formatted = TimestampFormatter.format(stamp, DateFormatPreset.ISO)
        assertEquals("2026-12-25 14:55", formatted)
        assertFalse(formatted.contains("UTC"))
        assertFalse(formatted.contains("-05:00"))
        assertFalse(formatted.contains("+00:00"))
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
