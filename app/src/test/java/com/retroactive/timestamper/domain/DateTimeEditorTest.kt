package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TimeZone

class DateTimeEditorTest {
    private val stamp = LocalDateTime.of(2026, 12, 25, 17, 5)

    @Test
    fun readableFormatUsesMonthNameAndTwelveHourClock() {
        assertEquals("December 25, 2026, 5:05 PM", DateTimeEditor.format(stamp))
        assertEquals(
            "January 1, 2026, 12:00 AM",
            DateTimeEditor.format(LocalDateTime.of(2026, 1, 1, 0, 0)),
        )
        assertEquals(
            "2026-12-25 17:05",
            TimestampFormatter.format(stamp, DateFormatPreset.ISO),
        )
    }

    @Test
    fun typedParsingAcceptsReadableAndCommonForms() {
        assertEquals(stamp, DateTimeEditor.parse("December 25, 2026, 5:05 PM"))
        assertEquals(stamp, DateTimeEditor.parse("December 25, 2026 5:05 PM"))
        assertEquals(stamp, DateTimeEditor.parse("12/25/2026 5:05 PM"))
        assertEquals(stamp, DateTimeEditor.parse("12/25/2026 5:05 pm"))
        assertEquals(stamp, DateTimeEditor.parse("2026-12-25 17:05"))
        assertEquals(stamp, DateTimeEditor.parse("2026-12-25T17:05"))
        assertEquals(stamp, DateTimeEditor.parse("  2026-12-25   17:05  "))
    }

    @Test
    fun invalidTypedInputKeepsTextAndDoesNotCommit() {
        val invalid = DateTimeEditor.onTyped("December 25")
        assertEquals("December 25", invalid.text)
        assertEquals(DateTimeEditor.Commit.None, invalid.commit)
        assertEquals(DateTimeEditor.INVALID_MESSAGE, invalid.error)
        assertNull(invalid.parsed)

        val nonsense = DateTimeEditor.onTyped("not a date")
        assertEquals(DateTimeEditor.Commit.None, nonsense.commit)
        assertNotNull(nonsense.error)

        val cleared = DateTimeEditor.onTyped("   ")
        assertEquals(DateTimeEditor.Commit.Cleared, cleared.commit)
        assertNull(cleared.error)

        val valid = DateTimeEditor.onTyped("12/25/2026 5:05 PM")
        assertEquals(DateTimeEditor.Commit.Value(stamp), valid.commit)
        assertNull(valid.error)
        assertEquals("12/25/2026 5:05 PM", valid.text)
    }

    @Test
    fun pickerUtcMillisKeepTheCalendarDayAcrossTimeZones() {
        val date = LocalDate.of(2026, 12, 25)
        val utcMillis = DateTimeEditor.utcMillisForPicker(date)
        assertEquals(date, DateTimeEditor.localDateFromPickerUtcMillis(utcMillis))
        assertEquals(
            date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            utcMillis,
        )

        val zones = listOf(
            "UTC",
            "America/New_York",
            "America/Los_Angeles",
            "Pacific/Auckland",
            "Asia/Tokyo",
        )
        val original = TimeZone.getDefault()
        try {
            zones.forEach { zoneId ->
                TimeZone.setDefault(TimeZone.getTimeZone(zoneId))
                assertEquals(
                    "picker millis should stay on $date in $zoneId",
                    date,
                    DateTimeEditor.localDateFromPickerUtcMillis(DateTimeEditor.utcMillisForPicker(date)),
                )
            }
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Auckland"))
            val aucklandMidnight = date.atStartOfDay(ZoneId.of("Pacific/Auckland")).toInstant().toEpochMilli()
            assertEquals(
                LocalDate.of(2026, 12, 24),
                DateTimeEditor.localDateFromPickerUtcMillis(aucklandMidnight),
            )
            assertEquals(date, DateTimeEditor.localDateFromPickerUtcMillis(utcMillis))
        } finally {
            TimeZone.setDefault(original)
        }
    }
}
