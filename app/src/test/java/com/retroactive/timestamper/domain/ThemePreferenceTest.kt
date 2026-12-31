package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePreferenceTest {
    @Test
    fun defaultFollowsSystemAndTogglePersistsTheOppositeShownTheme() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("nope"))
        assertFalse(ThemePreference.isDark(ThemeMode.SYSTEM, systemDark = false))
        assertTrue(ThemePreference.isDark(ThemeMode.SYSTEM, systemDark = true))
        assertEquals(ThemeMode.DARK, ThemePreference.toggle(currentlyDark = false))
        assertEquals(ThemeMode.LIGHT, ThemePreference.toggle(currentlyDark = true))
        assertFalse(ThemePreference.isDark(ThemePreference.toggle(currentlyDark = true), systemDark = true))
        assertTrue(ThemePreference.isDark(ThemePreference.toggle(currentlyDark = false), systemDark = false))
        assertEquals("Switch to dark theme", ThemePreference.contentDescription(currentlyDark = false))
        assertEquals("Switch to light theme", ThemePreference.contentDescription(currentlyDark = true))
    }
}
