package com.retroactive.timestamper.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.retroactive.timestamper.domain.DateFormatPreset
import com.retroactive.timestamper.domain.GpsFormat
import com.retroactive.timestamper.domain.MissingMetadataRule
import com.retroactive.timestamper.domain.StampCorner
import com.retroactive.timestamper.domain.StampSettings
import com.retroactive.timestamper.domain.StampStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "stamp_settings")

class StampSettingsRepository(private val context: Context) {
    val settings: Flow<StampSettings> = context.settingsDataStore.data.map { prefs ->
        StampSettings(
            showDateTime = prefs[SHOW_DATE] ?: true,
            dateFormat = prefs[DATE_FORMAT]?.let { runCatching { DateFormatPreset.valueOf(it) }.getOrNull() }
                ?: DateFormatPreset.ISO,
            showTimezone = prefs[SHOW_TIMEZONE] ?: false,
            showGps = prefs[SHOW_GPS] ?: true,
            gpsFormat = prefs[GPS_FORMAT]?.let { runCatching { GpsFormat.valueOf(it) }.getOrNull() }
                ?: GpsFormat.DECIMAL,
            showCompass = prefs[SHOW_COMPASS] ?: true,
            customLabel = prefs[CUSTOM_LABEL].orEmpty(),
            missingRule = prefs[MISSING_RULE]?.let { runCatching { MissingMetadataRule.valueOf(it) }.getOrNull() }
                ?: MissingMetadataRule.ASK_MANUAL,
            textSize = prefs[TEXT_SIZE] ?: 0.5f,
            corner = prefs[CORNER]?.let { runCatching { StampCorner.valueOf(it) }.getOrNull() }
                ?: StampCorner.BOTTOM_RIGHT,
            style = prefs[STYLE]?.let { runCatching { StampStyle.valueOf(it) }.getOrNull() }
                ?: StampStyle.DARK_PILL,
        )
    }

    suspend fun update(transform: (StampSettings) -> StampSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = StampSettings(
                showDateTime = prefs[SHOW_DATE] ?: true,
                dateFormat = prefs[DATE_FORMAT]?.let { runCatching { DateFormatPreset.valueOf(it) }.getOrNull() }
                    ?: DateFormatPreset.ISO,
                showTimezone = prefs[SHOW_TIMEZONE] ?: false,
                showGps = prefs[SHOW_GPS] ?: true,
                gpsFormat = prefs[GPS_FORMAT]?.let { runCatching { GpsFormat.valueOf(it) }.getOrNull() }
                    ?: GpsFormat.DECIMAL,
                showCompass = prefs[SHOW_COMPASS] ?: true,
                customLabel = prefs[CUSTOM_LABEL].orEmpty(),
                missingRule = prefs[MISSING_RULE]?.let { runCatching { MissingMetadataRule.valueOf(it) }.getOrNull() }
                    ?: MissingMetadataRule.ASK_MANUAL,
                textSize = prefs[TEXT_SIZE] ?: 0.5f,
                corner = prefs[CORNER]?.let { runCatching { StampCorner.valueOf(it) }.getOrNull() }
                    ?: StampCorner.BOTTOM_RIGHT,
                style = prefs[STYLE]?.let { runCatching { StampStyle.valueOf(it) }.getOrNull() }
                    ?: StampStyle.DARK_PILL,
            )
            val next = transform(current)
            prefs[SHOW_DATE] = next.showDateTime
            prefs[DATE_FORMAT] = next.dateFormat.name
            prefs[SHOW_TIMEZONE] = next.showTimezone
            prefs[SHOW_GPS] = next.showGps
            prefs[GPS_FORMAT] = next.gpsFormat.name
            prefs[SHOW_COMPASS] = next.showCompass
            prefs[CUSTOM_LABEL] = next.customLabel
            prefs[MISSING_RULE] = next.missingRule.name
            prefs[TEXT_SIZE] = next.textSize
            prefs[CORNER] = next.corner.name
            prefs[STYLE] = next.style.name
        }
    }

    companion object {
        private val SHOW_DATE = booleanPreferencesKey("show_date")
        private val DATE_FORMAT = stringPreferencesKey("date_format")
        private val SHOW_TIMEZONE = booleanPreferencesKey("show_timezone")
        private val SHOW_GPS = booleanPreferencesKey("show_gps")
        private val GPS_FORMAT = stringPreferencesKey("gps_format")
        private val SHOW_COMPASS = booleanPreferencesKey("show_compass")
        private val CUSTOM_LABEL = stringPreferencesKey("custom_label")
        private val MISSING_RULE = stringPreferencesKey("missing_rule")
        private val TEXT_SIZE = floatPreferencesKey("text_size")
        private val CORNER = stringPreferencesKey("corner")
        private val STYLE = stringPreferencesKey("style")
    }
}
