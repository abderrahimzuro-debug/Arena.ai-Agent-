package com.ilham.app.adhkar

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dhikrPreferences by preferencesDataStore(name = "dhikr_counters")

/**
 * Per-day dhikr counters. Counts are stored with the local day they belong to;
 * when the day changes, reads return zero counts and the next write starts a new day.
 */
class DhikrCounterStore(private val context: Context) {
    private object Keys {
        val day = stringPreferencesKey("counter_day")
        val counts = stringPreferencesKey("counter_values")
    }

    fun countsFor(day: String): Flow<Map<String, Int>> = context.dhikrPreferences.data.map { preferences ->
        if (preferences[Keys.day] == day) decode(preferences[Keys.counts]) else emptyMap()
    }

    suspend fun change(day: String, id: String, delta: Int) {
        context.dhikrPreferences.edit { preferences ->
            val current = if (preferences[Keys.day] == day) decode(preferences[Keys.counts]) else emptyMap()
            val next = ((current[id] ?: 0) + delta).coerceAtLeast(0)
            val updated = if (next == 0) current - id else current + (id to next)
            preferences[Keys.day] = day
            preferences[Keys.counts] = encode(updated)
        }
    }

    private fun decode(raw: String?): Map<String, Int> = raw.orEmpty()
        .split(';')
        .mapNotNull { entry ->
            val parts = entry.split('=')
            if (parts.size != 2) return@mapNotNull null
            val value = parts[1].toIntOrNull() ?: return@mapNotNull null
            parts[0] to value
        }
        .toMap()

    private fun encode(counts: Map<String, Int>): String = counts.entries.joinToString(";") { "${it.key}=${it.value}" }
}
