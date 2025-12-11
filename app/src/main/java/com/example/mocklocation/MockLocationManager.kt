package com.example.mocklocation

import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.SystemClock
import android.util.Log

class MockLocationManager(private val context: Context) {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val providerName = LocationManager.GPS_PROVIDER

    fun startMockLocation() {
        try {
            locationManager.addTestProvider(
                providerName,
                false,
                false,
                false,
                false,
                true,
                true,
                true,
                ProviderProperties.POWER_USAGE_LOW,
                ProviderProperties.ACCURACY_FINE
            )
            locationManager.setTestProviderEnabled(providerName, true)
        } catch (e: SecurityException) {
            Log.e("MockLocationManager", "Permission denied or Mock Location not enabled", e)
            throw e
        } catch (e: IllegalArgumentException) {
             // Provider might already exist, try to remove and add again or just ignore
             try {
                 locationManager.removeTestProvider(providerName)
                 startMockLocation()
             } catch (ex: Exception) {
                 Log.e("MockLocationManager", "Failed to re-add provider", ex)
             }
        }
    }

    fun setLocation(latitude: Double, longitude: Double) {
        val mockLocation = Location(providerName)
        mockLocation.latitude = latitude
        mockLocation.longitude = longitude
        mockLocation.altitude = 0.0
        mockLocation.time = System.currentTimeMillis()
        mockLocation.speed = 0.0f
        mockLocation.bearing = 0.0f
        mockLocation.accuracy = 3.0f
        mockLocation.elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mockLocation.bearingAccuracyDegrees = 0.1f
            mockLocation.verticalAccuracyMeters = 0.1f
            mockLocation.speedAccuracyMetersPerSecond = 0.1f
        }

        try {
            locationManager.setTestProviderLocation(providerName, mockLocation)
        } catch (e: Exception) {
            Log.e("MockLocationManager", "Failed to set location", e)
        }
    }

    fun stopMockLocation() {
        try {
            locationManager.removeTestProvider(providerName)
        } catch (e: Exception) {
            Log.e("MockLocationManager", "Failed to remove provider", e)
        }
    }
}
