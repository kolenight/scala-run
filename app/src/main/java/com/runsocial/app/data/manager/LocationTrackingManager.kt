package com.runsocial.app.data.manager

import android.location.Location
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationTrackingManager @Inject constructor() {
    
    private val _locationUpdates = MutableSharedFlow<Location>(replay = 1)
    val locationUpdates = _locationUpdates.asSharedFlow()
    
    suspend fun emitLocation(location: Location) {
        _locationUpdates.emit(location)
    }
}
