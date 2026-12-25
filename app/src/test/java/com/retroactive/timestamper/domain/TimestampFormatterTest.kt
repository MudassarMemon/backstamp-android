package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class TimestampFormatterTest {
    private val stamp = LocalDateTime.of(2026, 12, 25, 14, 55, 0)

    @Test
    fun presets() {
        assertEquals("2026-12-25 14:55", TimestampFormatter.format(stamp, DateFormatPreset.ISO))
        assertEquals("12/25/2026 02:55 PM", TimestampFormatter.format(stamp, DateFormatPreset.US))
        assertEquals("Dec 25, 2026 • 2:55 PM", TimestampFormatter.format(stamp, DateFormatPreset.MEDIUM))
    }

    @Test
    fun offsetAppendedWhenPresent() {
        val formatted = TimestampFormatter.format(stamp, DateFormatPreset.ISO, ZoneOffset.of("-05:00"))
        assertEquals("2026-12-25 14:55 UTC-05:00", formatted)
    }

    @Test
    fun parseExifDateAndOffset() {
        assertEquals(stamp, TimestampFormatter.parseExifDateTime("2026:12:25 14:55:00"))
        assertEquals(ZoneOffset.of("-05:00"), TimestampFormatter.parseExifOffset("-05:00"))
        assertEquals(ZoneOffset.UTC, TimestampFormatter.parseExifOffset("Z"))
        assertNull(TimestampFormatter.parseExifDateTime("not-a-date"))
        assertNull(TimestampFormatter.parseExifOffset("nope"))
    }
}
