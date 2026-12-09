package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HidayatApplication
import com.example.domain.PrayerCalculator
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.TimeZone

data class QiblaUiState(
    val cityName: String = "مكة المكرمة",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val qiblaBearing: Float = 0f,
    val distanceKm: Int = 0
)

class QiblaViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = (application as HidayatApplication).preferences

    val uiState: StateFlow<QiblaUiState> = combine(
        prefs.selectedCity,
        prefs.cityLat,
        prefs.cityLon
    ) { city, lat, lon ->
        QiblaUiState(
            cityName = city,
            latitude = lat,
            longitude = lon,
            qiblaBearing = PrayerCalculator.calculateQiblaBearing(lat, lon).toFloat(),
            distanceKm = PrayerCalculator.calculateDistanceToKaabaKm(lat, lon)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QiblaUiState())

    fun updateCoordinatesFromGps(lat: Double, lon: Double) {
        viewModelScope.launch {
            val tzHours = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3_600_000.0
            prefs.setCityLocation("موقعي الحالي (GPS)", lat, lon, tzHours)
            com.example.notifications.PrayerAlarmScheduler.rescheduleFromPreferences(getApplication())
        }
    }
}
