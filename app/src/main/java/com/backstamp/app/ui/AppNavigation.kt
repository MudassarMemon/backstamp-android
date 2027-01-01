package com.backstamp.app.ui

object AppNavigation {
    val tabRoutes = setOf("photos", "settings", "exports")

    fun showsBottomBar(route: String?): Boolean {
        if (route == null) return false
        return route in tabRoutes || route.startsWith("batch/") || route == "about"
    }

    fun selectedTab(route: String?): String? {
        if (route == null) return null
        if (route in tabRoutes) return route
        if (route.startsWith("batch/")) return "exports"
        if (route == "about") return "settings"
        return null
    }

    /**
     * Tab switches must work from overlays (Batch Viewer, About) and after
     * post-stamp navigation. Restoring a saved tab stack after those flows
     * can re-open Exports and make the Photos tap look like a no-op.
     */
    fun restoreTabState(currentRoute: String?, destination: String): Boolean {
        return currentRoute in tabRoutes && destination in tabRoutes && currentRoute != destination
    }
}
