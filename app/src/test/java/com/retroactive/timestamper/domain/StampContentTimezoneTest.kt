package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class StampContentTimezoneTest {
    private val metadata = PhotoMetadata(
        dateTimeOriginal = LocalDateTime.of(2026, 1, 1, 17, 5),
        offset = ZoneOffset.of("-05:00"),
    )

    @Test
    fun stampNeverAppendsTimezoneEvenWhenOffsetPresent() {
        val lines = StampContent.lines(
            StampSettings(showGps = false, showCompass = false),
            StampContent.resolve(metadata, null),
            omitMissing = true,
        )
        assertEquals(listOf("2026-01-01 17:05"), lines)
        assertFalse(lines.single().contains("UTC"))
        assertFalse(lines.single().contains("-05:00"))
    }

    @Test
    fun missingCompassIsOmittedWithoutPlaceholder() {
        val lines = StampContent.lines(
            StampSettings(showGps = false, showCompass = true),
            StampContent.resolve(metadata.copy(compassDegrees = null), null),
            omitMissing = false,
        )
        assertEquals(listOf("2026-01-01 17:05"), lines)
        assertTrue(lines.none { it.contains("Compass", ignoreCase = true) || it.contains("Heading", ignoreCase = true) })
    }

    @Test
    fun perPhotoTitleOverridesDefaultLabel() {
        val settings = StampSettings(showGps = false, showCompass = false, customLabel = "Site A")
        val override = MetadataOverride(title = "Unit 4B")
        val lines = StampContent.lines(
            settings,
            StampContent.resolve(metadata, override),
            omitMissing = true,
            photoTitle = StampContent.titleFor(settings, override),
        )
        assertEquals("Unit 4B", lines.first())
        assertEquals("Unit 4B", StampContent.titleFor(settings, override))
        assertEquals("Site A", StampContent.titleFor(settings, MetadataOverride()))
    }
}
