package com.ilham.app.quran

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MushafViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = QuranPreferences(application)
    private val audio = SurahAudioManager(application, viewModelScope, preferences)

    private val _quran = MutableStateFlow<QuranText?>(null)
    val quran: StateFlow<QuranText?> = _quran.asStateFlow()

    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed.asStateFlow()

    val lastRead: StateFlow<LastRead?> = preferences.lastRead.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _downloadedCount = MutableStateFlow(0)

    /** Count of recitation files actually present on disk, refreshed after playback changes. */
    val downloadedCount: StateFlow<Int> = _downloadedCount.asStateFlow()

    val playback: StateFlow<PlaybackState> = audio.state

    val reciterName: String = Recitations.DEFAULT.reciterName

    init {
        refreshDownloadedCount()
        viewModelScope.launch {
            playback.map { it.status }.distinctUntilChanged().collect { status ->
                if (status == PlaybackStatus.PLAYING || status == PlaybackStatus.IDLE) refreshDownloadedCount()
            }
        }
        viewModelScope.launch {
            try {
                _quran.value = withContext(Dispatchers.IO) {
                    getApplication<Application>().assets.open(QuranParser.ASSET_PATH).use { QuranParser.load(it) }
                }
            } catch (e: Exception) {
                _loadFailed.value = true
            }
        }
    }

    fun markRead(surah: Int, ayah: Int) {
        viewModelScope.launch { preferences.saveLastRead(surah, ayah) }
    }

    fun togglePlayPause(surah: Int) = audio.togglePlayPause(surah)

    fun stopRecitation() = audio.stop()

    fun seekRecitation(fraction: Float) = audio.seekTo(fraction)

    fun clearRecitationCache() {
        viewModelScope.launch {
            audio.clearCache()
            refreshDownloadedCount()
        }
    }

    private fun refreshDownloadedCount() {
        viewModelScope.launch { _downloadedCount.value = audio.countCachedFiles() }
    }

    override fun onCleared() {
        audio.release()
        super.onCleared()
    }
}
