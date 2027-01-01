package com.backstamp.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigationTest {
    @Test
    fun bottomTabsStayReachableAfterStampPdfViewerAndAbout() {
        assertTrue(AppNavigation.showsBottomBar("photos"))
        assertTrue(AppNavigation.showsBottomBar("exports"))
        assertTrue(AppNavigation.showsBottomBar("settings"))
        assertTrue(AppNavigation.showsBottomBar("batch/abc"))
        assertTrue(AppNavigation.showsBottomBar("about"))
        assertFalse(AppNavigation.showsBottomBar("review"))
        assertFalse(AppNavigation.showsBottomBar("gallery"))
        assertFalse(AppNavigation.showsBottomBar("camera"))
        assertEquals("exports", AppNavigation.selectedTab("batch/abc"))
        assertEquals("settings", AppNavigation.selectedTab("about"))
        assertFalse(AppNavigation.restoreTabState("batch/abc", "photos"))
        assertFalse(AppNavigation.restoreTabState("about", "photos"))
        assertTrue(AppNavigation.restoreTabState("exports", "photos"))
        assertFalse(AppNavigation.restoreTabState("exports", "exports"))
    }
}
