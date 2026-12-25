package com.ilham.app.duas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DuaViewModel(application: Application) : AndroidViewModel(application) {
    private val _collection = MutableStateFlow<DuaCollection?>(null)
    val collection: StateFlow<DuaCollection?> = _collection.asStateFlow()

    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                _collection.value = withContext(Dispatchers.IO) {
                    getApplication<Application>().assets.open(DuaParser.ASSET_PATH).use { stream ->
                        DuaParser.parse(stream.bufferedReader(Charsets.UTF_8).use { it.readText() })
                    }
                }
            } catch (e: Exception) {
                _loadFailed.value = true
            }
        }
    }
}
