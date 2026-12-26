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
    private val settings = StampSettings()

    @Test
    fun completePhotoAlwaysStamps() {
        val plan = MissingMetadataPolicy.plan("a", complete, settings, null)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.missing.isEmpty())
        assertTrue(plan.omitMissing)
    }

    @Test
    fun missingDateOrLocationNeverBlocksStamp() {
        val plan = MissingMetadataPolicy.plan("b", stripped, settings, null)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.omitMissing)
        assertEquals(listOf(MissingField.DATE, MissingField.GPS), plan.missing)
        val lines = StampContent.lines(settings, StampContent.resolve(stripped, null), omitMissing = true)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun compassAbsenceNeverProducesMissingInfo() {
        val plan = MissingMetadataPolicy.plan("c", noCompass, settings, null)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.missing.isEmpty())
        assertFalse(plan.missing.contains(MissingField.COMPASS))
        val strippedPlan = MissingMetadataPolicy.plan("d", stripped, settings, null)
        assertFalse(strippedPlan.missing.contains(MissingField.COMPASS))
        val fields = StampContent.missingFields(settings, StampContent.resolve(noCompass, null))
        assertTrue(fields.isEmpty())
    }

    @Test
    fun omitMissingStampsWithoutPlaceholders() {
        val plan = MissingMetadataPolicy.plan("e", stripped, settings, null)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.omitMissing)
        val lines = StampContent.lines(settings, plan.resolved, plan.omitMissing)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun manualOverridesFillMissingFields() {
        val override = MetadataOverride(
            dateTime = OverrideField.Value(LocalDateTime.of(2026, 1, 2, 3, 4)),
            latitude = OverrideField.Value(10.0),
            longitude = OverrideField.Value(20.0),
            compassDegrees = OverrideField.Value(90.0),
        )
        val plan = MissingMetadataPolicy.plan("f", stripped, settings, override)
        assertEquals(StampDecision.STAMP, plan.decision)
        assertTrue(plan.missing.isEmpty())
        assertEquals(10.0, plan.resolved.latitude)
    }

    @Test
    fun uncheckedPhotoIsSkippedWithoutDeleting() {
        val plan = MissingMetadataPolicy.plan("g", complete, settings, null, checked = false)
        assertEquals(StampDecision.SKIP, plan.decision)
    }

    @Test
    fun skipOverrideWins() {
        val plan = MissingMetadataPolicy.plan(
            "h",
            complete,
            settings,
            MetadataOverride(skip = true),
        )
        assertEquals(StampDecision.SKIP, plan.decision)
    }
}
