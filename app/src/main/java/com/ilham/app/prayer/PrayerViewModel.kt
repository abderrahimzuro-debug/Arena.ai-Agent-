package com.ilham.app.prayer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ilham.app.R
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PrayerViewModel(application: Application) : AndroidViewModel(application) {
    private val store = PrayerSettingsStore(application)
    private val locationProvider = LocationProvider(application)
    private val scheduler = PrayerAlarmScheduler(application)
    private val _now = MutableStateFlow(Instant.now())
    val now = _now.asStateFlow()

    private val _message = MutableStateFlow<Int?>(null)
    val message: StateFlow<Int?> = _message.asStateFlow()
    private val _locating = MutableStateFlow(false)
    val locating = _locating.asStateFlow()

    val settings = store.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        PrayerSettings(),
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                _now.value = Instant.now()
                delay(1_000)
            }
        }
        viewModelScope.launch {
            store.settings.collect { scheduler.reschedule(it) }
        }
    }

    fun saveLocation(latitude: String, longitude: String, timeZone: String) {
        val parsedLatitude = latitude.trim().replace('٫', '.').toDoubleOrNull()
        if (parsedLatitude == null || !parsedLatitude.isFinite() || parsedLatitude !in -90.0..90.0) {
            _message.value = R.string.invalid_latitude
            return
        }
        val parsedLongitude = longitude.trim().replace('٫', '.').toDoubleOrNull()
        if (parsedLongitude == null || !parsedLongitude.isFinite() || parsedLongitude !in -180.0..180.0) {
            _message.value = R.string.invalid_longitude
            return
        }
        val zone = try {
            ZoneId.of(timeZone.trim()).id
        } catch (_: DateTimeException) {
            _message.value = R.string.invalid_timezone
            return
        }
        viewModelScope.launch {
            store.saveLocation(parsedLatitude, parsedLongitude, zone, LocationSource.MANUAL)
            _message.value = R.string.location_saved
        }
    }

    fun useGps() {
        if (_locating.value) return
        _locating.value = true
        viewModelScope.launch {
            val location = locationProvider.currentLocation()
            if (location == null) {
                _message.value = R.string.gps_unavailable
            } else {
                store.saveLocation(location.latitude, location.longitude, locationProvider.deviceTimeZone(), LocationSource.GPS)
                _message.value = R.string.location_saved
            }
            _locating.value = false
        }
    }

    fun setHanafi(enabled: Boolean) = viewModelScope.launch { store.setHanafi(enabled) }

    fun setAdhanEnabled(enabled: Boolean) = viewModelScope.launch { store.setAdhanEnabled(enabled) }

    fun notify(message: Int) { _message.value = message }

    fun clearMessage() { _message.value = null }

    fun deviceTimeZone(): String = locationProvider.deviceTimeZone()

    fun previewAdhan() {
        try {
            AdhanService.play(getApplication(), preview = true)
        } catch (_: Exception) {
            _message.value = R.string.playback_error
        }
    }

    fun stopAdhan() = AdhanService.stop(getApplication())

    private fun normalizeCoordinate(value: String): String = value.trim().map { character ->
        when (character) {
            in '٠'..'٩' -> ('0' + (character - '٠'))
            in '۰'..'۹' -> ('0' + (character - '۰'))
            '٫', ',' -> '.'
            '−' -> '-'
            else -> character
        }
    }.joinToString("")
}
