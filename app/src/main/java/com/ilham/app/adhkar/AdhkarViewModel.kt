package com.ilham.app.adhkar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AdhkarViewModel(application: Application) : AndroidViewModel(application) {
    private val store = DhikrCounterStore(application)

    private val _collection = MutableStateFlow<AdhkarCollection?>(null)
    val collection: StateFlow<AdhkarCollection?> = _collection.asStateFlow()

    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed.asStateFlow()

    /** Local day key, refreshed periodically so counters reset at midnight. */
    private val day = MutableStateFlow(todayKey())

    val counts: StateFlow<Map<String, Int>> = day
        .flatMapLatest { store.countsFor(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    init {
        viewModelScope.launch {
            try {
                _collection.value = withContext(Dispatchers.IO) {
                    getApplication<Application>().assets.open(AdhkarParser.ASSET_PATH).use { stream ->
                        AdhkarParser.parse(stream.bufferedReader(Charsets.UTF_8).use { it.readText() })
                    }
                }
            } catch (e: Exception) {
                _loadFailed.value = true
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(60_000)
                day.value = todayKey()
            }
        }
    }

    fun increment(id: String) = change(id, 1)

    fun decrement(id: String) = change(id, -1)

    fun reset(id: String) {
        viewModelScope.launch {
            val current = counts.value[id] ?: 0
            if (current != 0) store.change(day.value, id, -current)
        }
    }

    private fun change(id: String, delta: Int) {
        viewModelScope.launch { store.change(day.value, id, delta) }
    }

    private fun todayKey(): String = LocalDate.now(ZoneId.systemDefault()).toString()
}
