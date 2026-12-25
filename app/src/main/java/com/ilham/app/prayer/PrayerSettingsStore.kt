package com.ilham.app.prayer

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.DateTimeException
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.prayerPreferences by preferencesDataStore(name = "prayer_settings")

class PrayerSettingsStore(private val context: Context) {
    private object Keys {
        val latitude = doublePreferencesKey("latitude")
        val longitude = doublePreferencesKey("longitude")
        val timeZone = stringPreferencesKey("time_zone")
        val hanafi = booleanPreferencesKey("hanafi")
        val adhanEnabled = booleanPreferencesKey("adhan_enabled")
        val locationSource = stringPreferencesKey("location_source")
    }

    val settings: Flow<PrayerSettings> = context.prayerPreferences.data.map { preferences ->
        val defaults = PrayerSettings()
        val storedZone = preferences[Keys.timeZone] ?: defaults.timeZone
        val zone = try {
            ZoneId.of(storedZone).id
        } catch (_: DateTimeException) {
            defaults.timeZone
        }
        val storedLatitude = preferences[Keys.latitude] ?: defaults.latitude
        val storedLongitude = preferences[Keys.longitude] ?: defaults.longitude
        PrayerSettings(
            latitude = storedLatitude.takeIf { it.isFinite() && it in -90.0..90.0 } ?: defaults.latitude,
            longitude = storedLongitude.takeIf { it.isFinite() && it in -180.0..180.0 } ?: defaults.longitude,
            timeZone = zone,
            hanafi = preferences[Keys.hanafi] ?: defaults.hanafi,
            adhanEnabled = preferences[Keys.adhanEnabled] ?: defaults.adhanEnabled,
            locationSource = LocationSource.entries.firstOrNull { it.name == preferences[Keys.locationSource] }
                ?: defaults.locationSource,
        )
    }

    suspend fun saveLocation(latitude: Double, longitude: Double, timeZone: String, source: LocationSource) {
        require(latitude.isFinite() && latitude in -90.0..90.0)
        require(longitude.isFinite() && longitude in -180.0..180.0)
        val normalizedZone = ZoneId.of(timeZone).id
        context.prayerPreferences.edit { preferences ->
            preferences[Keys.latitude] = latitude
            preferences[Keys.longitude] = longitude
            preferences[Keys.timeZone] = normalizedZone
            preferences[Keys.locationSource] = source.name
        }
    }

    suspend fun setHanafi(enabled: Boolean) {
        context.prayerPreferences.edit { it[Keys.hanafi] = enabled }
    }

    suspend fun setAdhanEnabled(enabled: Boolean) {
        context.prayerPreferences.edit { it[Keys.adhanEnabled] = enabled }
    }
}
