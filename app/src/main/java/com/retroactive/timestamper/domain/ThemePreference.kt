package com.retroactive.timestamper.domain

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    companion object {
        fun fromStored(raw: String?): ThemeMode {
            return entries.firstOrNull { it.name == raw } ?: SYSTEM
        }
    }
}

object ThemePreference {
    fun isDark(mode: ThemeMode, systemDark: Boolean): Boolean {
        return when (mode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    }

    fun toggle(currentlyDark: Boolean): ThemeMode {
        return if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
    }

    fun contentDescription(currentlyDark: Boolean): String {
        return if (currentlyDark) "Switch to light theme" else "Switch to dark theme"
    }
}
