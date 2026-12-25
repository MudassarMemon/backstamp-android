package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class MissingMetadataPolicyTest {
    private val complete = PhotoMetadata(
        dateTimeOriginal = LocalDateTime.of(2026, 12, 25, 14, 55),
        latitude = 40.8,
        longitude = -73.6,
        compassDegrees = 42.0,
    )
    private val stripped = PhotoMetadata()
    private val settingsAsk = StampSettings(missingRule = MissingMetadataRule.ASK_MANUAL)
    private val settingsOmit = StampSettings(missingRule = MissingMetadataRule.OMIT_MISSING)
    private val settingsSkip = StampSettings(missingRule = MissingMetadataRule.SKIP_PHOTO)

    @Test
    fun completePhotoAlwaysStamps() {
        val plan = MissingMetadataPolicy.plan("a", complete, settingsAsk, null)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.missing.isEmpty())
    }

    @Test
    fun askManualFlagsMissingFields() {
        val plan = MissingMetadataPolicy.plan("b", stripped, settingsAsk, null)
        assertEquals(StampDecision.NEEDS_REVIEW, plan.decision)
        assertEquals(listOf(MissingField.DATE, MissingField.GPS, MissingField.COMPASS), plan.missing)
    }

    @Test
    fun omitMissingStampsWithoutPlaceholders() {
        val plan = MissingMetadataPolicy.plan("c", stripped, settingsOmit, null)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.omitMissing)
        val lines = StampContent.lines(settingsOmit, plan.resolved, plan.omitMissing)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun skipPhotoLeavesItUnstamped() {
        val plan = MissingMetadataPolicy.plan("d", stripped, settingsSkip, null)
        assertEquals(StampDecision.SKIP, plan.decision)
    }

    @Test
    fun manualOverridesFillMissingFields() {
        val override = MetadataOverride(
            dateTime = LocalDateTime.of(2026, 1, 2, 3, 4),
            latitude = 10.0,
            longitude = 20.0,
            compassDegrees = 90.0,
        )
        val plan = MissingMetadataPolicy.plan("e", stripped, settingsAsk, override)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.missing.isEmpty())
        assertEquals(10.0, plan.resolved.latitude)
    }

    @Test
    fun skipOverrideWins() {
        val plan = MissingMetadataPolicy.plan(
            "f",
            complete,
            settingsAsk,
            MetadataOverride(skip = true),
        )
        assertEquals(StampDecision.SKIP, plan.decision)
    }

    @Test
    fun omitOverrideResolvesAskQueue() {
        val plan = MissingMetadataPolicy.plan(
            "g",
            stripped,
            settingsAsk,
            MetadataOverride(omitMissing = true),
        )
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.omitMissing)
    }
}
