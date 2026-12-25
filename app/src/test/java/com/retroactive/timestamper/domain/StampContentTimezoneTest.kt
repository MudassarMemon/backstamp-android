package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class StampContentTimezoneTest {
    private val metadata = PhotoMetadata(
        dateTimeOriginal = LocalDateTime.of(2026, 1, 1, 17, 5),
        offset = ZoneOffset.of("-05:00"),
    )

    @Test
    fun defaultStampOmitsTimezone() {
        val lines = StampContent.lines(
            StampSettings(showGps = false, showCompass = false),
            StampContent.resolve(metadata, null),
            omitMissing = true,
        )
        assertEquals(listOf("2026-01-01 17:05"), lines)
        assertFalse(lines.single().contains("UTC"))
    }

    @Test
    fun showTimezoneAppendsPresentOffsetOnly() {
        val withOffset = StampContent.lines(
            StampSettings(showGps = false, showCompass = false, showTimezone = true),
            StampContent.resolve(metadata, null),
            omitMissing = true,
        )
        assertEquals(listOf("2026-01-01 17:05 -05:00"), withOffset)

        val missingOffset = StampContent.lines(
            StampSettings(showGps = false, showCompass = false, showTimezone = true),
            StampContent.resolve(metadata.copy(offset = null), null),
            omitMissing = true,
        )
        assertEquals(listOf("2026-01-01 17:05"), missingOffset)
        assertFalse(missingOffset.single().contains("UTC"))
    }
}
