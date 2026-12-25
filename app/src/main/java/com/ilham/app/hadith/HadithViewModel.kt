package com.ilham.app.hadith

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HadithViewModel(application: Application) : AndroidViewModel(application) {
    private val _collection = MutableStateFlow<HadithCollection?>(null)
    val collection: StateFlow<HadithCollection?> = _collection.asStateFlow()

    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                _collection.value = withContext(Dispatchers.IO) {
                    getApplication<Application>().assets.open(HadithParser.ASSET_PATH).use { stream ->
                        HadithParser.parse(stream.bufferedReader(Charsets.UTF_8).use { it.readText() })
                    }
                }
            } catch (e: Exception) {
                _loadFailed.value = true
            }
        }
    }
}
