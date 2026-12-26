package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class MissingInfoConfirmTest {
    private val complete = PhotoMetadata(
        dateTimeOriginal = LocalDateTime.of(2026, 12, 25, 14, 55),
        latitude = 40.8257,
        longitude = -73.6982,
        compassDegrees = 42.0,
    )
    private val missingDate = complete.copy(dateTimeOriginal = null)
    private val missingLocation = complete.copy(latitude = null, longitude = null)
    private val noCompass = complete.copy(compassDegrees = null)

    @Test
    fun popupHiddenWhenEverySelectedPhotoHasEnabledFields() {
        val prompt = MissingInfoConfirm.evaluate(
            listOf(
                StampCandidate(complete),
                StampCandidate(complete),
            ),
            StampSettings(),
        )
        assertFalse(prompt.shouldShow)
        assertEquals(0, prompt.missingCount)
        assertEquals(2, prompt.totalCount)
    }

    @Test
    fun popupShownWhenAnySelectedPhotoLacksEnabledDateOrLocation() {
        val prompt = MissingInfoConfirm.evaluate(
            listOf(
                StampCandidate(complete),
                StampCandidate(missingDate),
                StampCandidate(missingLocation),
            ),
            StampSettings(),
        )
        assertTrue(prompt.shouldShow)
        assertEquals(2, prompt.missingCount)
        assertEquals(3, prompt.totalCount)
        assertEquals(
            "2 of 3 photos are missing date or location info. Missing fields will be left off those stamps.",
            prompt.body,
        )
    }

    @Test
    fun disabledTogglesDoNotTriggerPopup() {
        val dateOff = MissingInfoConfirm.evaluate(
            listOf(StampCandidate(missingDate)),
            StampSettings(showDateTime = false, showGps = true),
        )
        assertFalse(dateOff.shouldShow)

        val locationOff = MissingInfoConfirm.evaluate(
            listOf(StampCandidate(missingLocation)),
            StampSettings(showDateTime = true, showGps = false),
        )
        assertFalse(locationOff.shouldShow)
    }

    @Test
    fun uncheckedPhotosAndMissingCompassDoNotTriggerPopup() {
        val prompt = MissingInfoConfirm.evaluate(
            listOf(
                StampCandidate(complete),
                StampCandidate(missingDate, checked = false),
                StampCandidate(noCompass),
            ),
            StampSettings(showCompass = true),
        )
        assertFalse(prompt.shouldShow)
        assertEquals(2, prompt.totalCount)
    }

    @Test
    fun continueOmitsMissingFields() {
        val settings = StampSettings()
        val plan = MissingMetadataPolicy.plan("a", missingLocation, settings, null)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.omitMissing)
        val lines = StampContent.lines(settings, plan.resolved, omitMissing = true)
        assertTrue(lines.none { it.contains("Location") || it.contains("missing", ignoreCase = true) })
        assertTrue(lines.any { it.contains("2026-12-25") })
        val filled = MissingInfoConfirm.evaluate(
            listOf(
                StampCandidate(
                    missingLocation,
                    MetadataOverride(
                        latitude = OverrideField.Value(40.8257),
                        longitude = OverrideField.Value(-73.6982),
                    ),
                ),
            ),
            settings,
        )
        assertFalse(filled.shouldShow)
    }
}
