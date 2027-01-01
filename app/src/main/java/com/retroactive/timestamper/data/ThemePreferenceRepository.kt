package com.retroactive.timestamper.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.retroactive.timestamper.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore by preferencesDataStore(name = "theme_preference")

class ThemePreferenceRepository(private val context: Context) {
    val mode: Flow<ThemeMode> = context.themeDataStore.data.map { prefs ->
        ThemeMode.fromStored(prefs[MODE])
    }

    suspend fun setMode(mode: ThemeMode) {
        context.themeDataStore.edit { prefs ->
            prefs[MODE] = mode.name
        }
    }

    companion object {
        private val MODE = stringPreferencesKey("theme_mode")
    }
}
