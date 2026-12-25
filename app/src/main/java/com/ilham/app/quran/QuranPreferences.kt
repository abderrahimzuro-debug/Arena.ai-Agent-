package com.ilham.app.quran

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.quranPreferences by preferencesDataStore(name = "quran_preferences")

data class LastRead(val surah: Int, val ayah: Int)

class QuranPreferences(private val context: Context) {
    private object Keys {
        val lastSurah = intPreferencesKey("last_surah")
        val lastAyah = intPreferencesKey("last_ayah")
        val downloaded = stringSetPreferencesKey("downloaded_recitations")
    }

    val lastRead: Flow<LastRead?> = context.quranPreferences.data.map { preferences ->
        val surah = preferences[Keys.lastSurah]
        val ayah = preferences[Keys.lastAyah]
        if (surah != null && ayah != null) LastRead(surah, ayah) else null
    }

    /** Keys have the form "edition|bitrate|surah"; one entry per cached recitation file. */
    val downloaded: Flow<Set<String>> = context.quranPreferences.data.map { it[Keys.downloaded].orEmpty() }

    suspend fun saveLastRead(surah: Int, ayah: Int) {
        context.quranPreferences.edit {
            it[Keys.lastSurah] = surah
            it[Keys.lastAyah] = ayah
        }
    }

    suspend fun addDownloaded(key: String) {
        context.quranPreferences.edit { it[Keys.downloaded] = it[Keys.downloaded].orEmpty() + key }
    }

    suspend fun clearDownloaded() {
        context.quranPreferences.edit { it.remove(Keys.downloaded) }
    }
}
