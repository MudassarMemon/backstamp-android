package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    private val noCompass = complete.copy(compassDegrees = null)
    private val settingsAsk = StampSettings(missingRule = MissingMetadataRule.ASK_MANUAL)
    private val settingsOmit = StampSettings(missingRule = MissingMetadataRule.OMIT_MISSING)
    private val settingsSkip = StampSettings(missingRule = MissingMetadataRule.SKIP_PHOTO)

    @Test
    fun completePhotoAlwaysStamps() {
        val plan = MissingMetadataPolicy.plan("a", complete, settingsAsk, null)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.missing.isEmpty())
        assertTrue(plan.omitMissing)
    }

    @Test
    fun missingDateOrLocationNeverBlocksStamp() {
        listOf(settingsAsk, settingsOmit, settingsSkip).forEach { settings ->
            val plan = MissingMetadataPolicy.plan("b", stripped, settings, null)
            assertEquals(StampDecision.STAMP, plan.decision)
            assertTrue(plan.omitMissing)
            assertEquals(listOf(MissingField.DATE, MissingField.GPS), plan.missing)
        }
        val lines = StampContent.lines(settingsAsk, StampContent.resolve(stripped, null), omitMissing = true)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun compassAbsenceNeverProducesMissingInfo() {
        val plan = MissingMetadataPolicy.plan("c", noCompass, settingsAsk, null)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.missing.isEmpty())
        assertFalse(plan.missing.contains(MissingField.COMPASS))
        val strippedPlan = MissingMetadataPolicy.plan("d", stripped, settingsAsk, null)
        assertFalse(strippedPlan.missing.contains(MissingField.COMPASS))
        val fields = StampContent.missingFields(settingsAsk, StampContent.resolve(noCompass, null))
        assertTrue(fields.isEmpty())
    }

    @Test
    fun omitMissingStampsWithoutPlaceholders() {
        val plan = MissingMetadataPolicy.plan("e", stripped, settingsOmit, null)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.omitMissing)
        val lines = StampContent.lines(settingsOmit, plan.resolved, plan.omitMissing)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun manualOverridesFillMissingFields() {
        val override = MetadataOverride(
            dateTime = LocalDateTime.of(2026, 1, 2, 3, 4),
            latitude = 10.0,
            longitude = 20.0,
            compassDegrees = 90.0,
        )
        val plan = MissingMetadataPolicy.plan("f", stripped, settingsAsk, override)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.missing.isEmpty())
        assertEquals(10.0, plan.resolved.latitude)
    }

    @Test
    fun uncheckedPhotoIsSkippedWithoutDeleting() {
        val plan = MissingMetadataPolicy.plan("g", complete, settingsAsk, null, checked = false)
        assertEquals(StampDecision.SKIP, plan.decision)
    }

    @Test
    fun skipOverrideWins() {
        val plan = MissingMetadataPolicy.plan(
            "h",
            complete,
            settingsAsk,
            MetadataOverride(skip = true),
        )
        assertEquals(StampDecision.SKIP, plan.decision)
    }
}
