package com.backstamp.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePreferenceTest {
    @Test
    fun missingPreferenceDefaultsToLightAndTogglePersistsTheOppositeShownTheme() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStored(null))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStored("nope"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStored("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStored("DARK"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("SYSTEM"))
        assertFalse(ThemePreference.isDark(ThemeMode.LIGHT, systemDark = true))
        assertFalse(ThemePreference.isDark(ThemeMode.fromStored(null), systemDark = true))
        assertTrue(ThemePreference.isDark(ThemeMode.SYSTEM, systemDark = true))
        assertEquals(ThemeMode.DARK, ThemePreference.toggle(currentlyDark = false))
        assertEquals(ThemeMode.LIGHT, ThemePreference.toggle(currentlyDark = true))
        assertFalse(ThemePreference.isDark(ThemePreference.toggle(currentlyDark = true), systemDark = true))
        assertTrue(ThemePreference.isDark(ThemePreference.toggle(currentlyDark = false), systemDark = false))
        assertEquals("Switch to dark theme", ThemePreference.contentDescription(currentlyDark = false))
        assertEquals("Switch to light theme", ThemePreference.contentDescription(currentlyDark = true))
    }
}
