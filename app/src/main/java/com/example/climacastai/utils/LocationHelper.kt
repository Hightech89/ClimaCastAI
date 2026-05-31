package com.example.climacastai.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.core.app.ActivityCompat
import com.example.climacastai.data.LocationInfo
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

object LocationHelper {

    suspend fun getCurrentLocation(context: Context): LocationInfo? = suspendCancellableCoroutine { continuation ->
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            if (continuation.isActive) continuation.resume(null)
            return@suspendCancellableCoroutine
        }

        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    if (continuation.isActive) continuation.resume(location.toLocationInfo(context))
                } else {
                    // Try to request a single fresh location update
                    fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        null
                    ).addOnSuccessListener { freshLocation ->
                        if (freshLocation != null) {
                            if (continuation.isActive) continuation.resume(freshLocation.toLocationInfo(context))
                        } else {
                            if (continuation.isActive) continuation.resume(null)
                        }
                    }.addOnFailureListener {
                        if (continuation.isActive) continuation.resume(null)
                    }
                }
            }
            .addOnFailureListener {
                if (continuation.isActive) continuation.resume(null)
            }
    }

    private fun android.location.Location.toLocationInfo(context: Context): LocationInfo {
        val fallback = LocationInfo(
            name = "Your Location",
            latitude = latitude,
            longitude = longitude
        )

        return reverseGeocode(context, latitude, longitude) ?: fallback
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocode(context: Context, latitude: Double, longitude: Double): LocationInfo? {
        return runCatching {
            val address = Geocoder(context, Locale.getDefault())
                .getFromLocation(latitude, longitude, 1)
                ?.firstOrNull()
                ?: return null

            val city = listOfNotNull(
                address.locality,
                address.subAdminArea,
                address.adminArea
            ).firstOrNull { it.isNotBlank() } ?: return null

            LocationInfo(
                name = city,
                latitude = latitude,
                longitude = longitude,
                country = address.countryName,
                admin1 = address.adminArea,
                countryCode = address.countryCode
            )
        }.getOrNull()
    }
}
