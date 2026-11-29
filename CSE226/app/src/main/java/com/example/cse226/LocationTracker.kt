package com.example.cse226

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface LocationTrackerUIState {
    data object Inactive : LocationTrackerUIState
    data class Active(
        val latitude: Double,
        val longitude: Double,
        val updatesCount: Int,
        val observerStatus: String
    ) : LocationTrackerUIState
}

class LocationSensorEngine(private val onStateChange: (String) -> Unit) : DefaultLifecycleObserver {
    override fun onStart(owner: LifecycleOwner) {
        onStateChange("gps Hardware engine: connected & STREAMING")
    }

    override fun onStop(owner: LifecycleOwner) {
        onStateChange("gps Hardware engine: DISCONNECTED")
    }
}

class LocationTrackerViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<LocationTrackerUIState>(LocationTrackerUIState.Inactive)
    val uiState = _uiState.asStateFlow()
    
    private var currentEngineStatus = "Initialized"
    
    val sensorEngine = LocationSensorEngine { status ->
        currentEngineStatus = status
        updateStatusinCurrentState()
    }
    
    private var trackingJob: Job? = null
    private var updateCounter = 0

    fun startTracking() {
        if (trackingJob?.isActive == true) return
        
        trackingJob = viewModelScope.launch {
            var lat = 32.234
            var lng = 74.2423
            while (isActive) {
                updateCounter++
                lat += 0.001
                lng += 0.001
                _uiState.value = LocationTrackerUIState.Active(
                    latitude = lat,
                    longitude = lng,
                    updatesCount = updateCounter,
                    observerStatus = currentEngineStatus
                )
                delay(1000)
            }
        }
    }
    
    fun stopTracking() {
        trackingJob?.cancel()
        trackingJob = null
        _uiState.value = LocationTrackerUIState.Inactive
    }
    
    private fun updateStatusinCurrentState() {
        val currentState = _uiState.value
        if (currentState is LocationTrackerUIState.Active) {
            _uiState.value = currentState.copy(observerStatus = currentEngineStatus)
        }
    }
}
