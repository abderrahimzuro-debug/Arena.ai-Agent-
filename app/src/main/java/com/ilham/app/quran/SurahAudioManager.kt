package com.ilham.app.quran

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

/** Recitation source: cdn.islamic.network, one MP3 per surah, downloaded on demand. */
data class RecitationEdition(val id: String, val bitrate: Int, val reciterName: String) {
    fun url(surah: Int): String = "$BASE_URL/$bitrate/$id/$surah.mp3"

    fun cacheKey(surah: Int): String = "$id|$bitrate|$surah"

    private companion object {
        const val BASE_URL = "https://cdn.islamic.network/quran/audio-surah"
    }
}

object Recitations {
    /** Default edition. Mishary Rashid Alafasy, 128 kbps. */
    val DEFAULT = RecitationEdition(id = "ar.alafasy", bitrate = 128, reciterName = "مشاري راشد العفاسي")
}

enum class PlaybackStatus { IDLE, DOWNLOADING, PLAYING, PAUSED }

enum class AudioError { NO_INTERNET, SERVER, PLAYBACK }

data class PlaybackState(
    val surah: Int? = null,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val error: AudioError? = null,
) {
    val progress: Float get() = if (durationMs > 0) positionMs.toFloat() / durationMs else 0f
}

/**
 * Plays one surah at a time. Files are downloaded to `cacheDir/recitations` on first use,
 * then played locally from that cache. Only the surah being played is held in memory.
 */
class SurahAudioManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val preferences: QuranPreferences,
    private val edition: RecitationEdition = Recitations.DEFAULT,
) {
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var player: MediaPlayer? = null
    private var loadJob: Job? = null
    private var progressJob: Job? = null

    private val cacheDir: File get() = File(context.cacheDir, "recitations").apply { mkdirs() }

    fun togglePlayPause(surah: Int) {
        val current = _state.value
        when {
            current.surah == surah && current.status == PlaybackStatus.PLAYING -> pause()
            current.surah == surah && current.status == PlaybackStatus.PAUSED && player != null -> resume()
            else -> play(surah)
        }
    }

    fun play(surah: Int) {
        releasePlayer()
        loadJob?.cancel()
        _state.value = PlaybackState(surah = surah, status = PlaybackStatus.DOWNLOADING)
        loadJob = scope.launch {
            val file = try {
                withContext(Dispatchers.IO) { ensureCached(surah) }
            } catch (e: ServerException) {
                _state.value = PlaybackState(surah, error = AudioError.SERVER)
                return@launch
            } catch (e: IOException) {
                _state.value = PlaybackState(surah, error = AudioError.NO_INTERNET)
                return@launch
            }
            startPlayer(surah, file)
        }
    }

    fun pause() {
        val mp = player ?: return
        runCatching { mp.pause() }
        progressJob?.cancel()
        _state.value = _state.value.copy(status = PlaybackStatus.PAUSED, positionMs = currentPosition())
    }

    fun resume() {
        val mp = player ?: return
        runCatching { mp.start() }
        _state.value = _state.value.copy(status = PlaybackStatus.PLAYING)
        startProgressUpdates()
    }

    /** [fraction] is 0f..1f of the total length. */
    fun seekTo(fraction: Float) {
        val mp = player ?: return
        val duration = _state.value.durationMs
        if (duration <= 0) return
        val target = (fraction.coerceIn(0f, 1f) * duration).toInt()
        runCatching { mp.seekTo(target) }
        _state.value = _state.value.copy(positionMs = target)
    }

    fun stop() {
        loadJob?.cancel()
        loadJob = null
        releasePlayer()
        _state.value = PlaybackState()
    }

    /** Number of recitation MP3 files actually present in the cache directory. */
    suspend fun countCachedFiles(): Int = withContext(Dispatchers.IO) {
        cacheDir.listFiles { file -> file.isFile && file.name.endsWith(".mp3") && file.length() > 0 }?.size ?: 0
    }

    suspend fun clearCache() {
        stop()
        withContext(Dispatchers.IO) { cacheDir.deleteRecursively() }
        preferences.clearDownloaded()
    }

    fun release() = stop()

    private suspend fun startPlayer(surah: Int, file: File) {
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener {
                progressJob?.cancel()
                releasePlayer()
                _state.value = PlaybackState(surah = surah, status = PlaybackStatus.IDLE)
            }
            mp.prepare()
        } catch (e: Exception) {
            runCatching { mp.release() }
            _state.value = PlaybackState(surah, error = AudioError.PLAYBACK)
            return
        }
        player = mp
        mp.start()
        _state.value = PlaybackState(
            surah = surah,
            status = PlaybackStatus.PLAYING,
            positionMs = 0,
            durationMs = mp.duration.coerceAtLeast(0),
        )
        startProgressUpdates()
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && player != null) {
                _state.value = _state.value.copy(positionMs = currentPosition())
                delay(250)
            }
        }
    }

    private fun currentPosition(): Int = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)

    private fun releasePlayer() {
        progressJob?.cancel()
        progressJob = null
        player?.let { mp -> runCatching { mp.stop() }; runCatching { mp.release() } }
        player = null
    }

    /** Returns the cached file for [surah], downloading it first when missing. Runs on IO. */
    private suspend fun ensureCached(surah: Int): File {
        val file = File(cacheDir, "${edition.id}_${edition.bitrate}_$surah.mp3")
        if (file.isFile && file.length() > 0) return file

        val partial = File(cacheDir, "${file.name}.part")
        val connection = URL(edition.url(surah)).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw ServerException(connection.responseCode)
            }
            connection.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                    }
                }
            }
            if (!partial.renameTo(file)) throw IOException("Could not store recitation file")
        } finally {
            connection.disconnect()
            partial.delete()
        }
        preferences.addDownloaded(edition.cacheKey(surah))
        return file
    }

    private class ServerException(val code: Int) : IOException("HTTP $code")
}
