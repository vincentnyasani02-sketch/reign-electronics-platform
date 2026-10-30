package com.reign.electronics.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.concurrent.Executors

object LocationHelper {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun fetchLiveLocation(
        context: Context,
        onResult: (address: String, success: Boolean) -> Unit
    ) {
        fetchLiveCoordinates(context) { _, _, address, success ->
            onResult(address, success)
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchLiveCoordinates(
        context: Context,
        onResult: (lat: Double, lng: Double, address: String, success: Boolean) -> Unit
    ) {
        if (!hasLocationPermission(context)) {
            onResult(-0.2472, 35.7330, "Molo Town Flagship Delivery Hub", false)
            return
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            onResult(-0.2472, 35.7330, "Molo Town Flagship Delivery Hub", false)
            return
        }

        // Try getting last known location first for immediate response
        var bestLoc: Location? = null
        val providers = lm.getProviders(true)
        for (provider in providers) {
            val l = lm.getLastKnownLocation(provider) ?: continue
            val currentBest = bestLoc
            if (currentBest == null || l.accuracy < currentBest.accuracy) {
                bestLoc = l
            }
        }

        val chosenLoc = bestLoc
        if (chosenLoc != null) {
            val lat = chosenLoc.latitude
            val lng = chosenLoc.longitude
            resolveAddress(context, lat, lng) { addr, ok ->
                onResult(lat, lng, addr, ok)
            }
            return
        }

        // Request a one-time single update if last known wasn't ready
        val providerToUse = when {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> providers.firstOrNull()
        }

        if (providerToUse != null) {
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    lm.removeUpdates(this)
                    resolveAddress(context, location.latitude, location.longitude) { addr, ok ->
                        onResult(location.latitude, location.longitude, addr, ok)
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }

            try {
                lm.requestSingleUpdate(providerToUse, listener, Looper.getMainLooper())
                mainHandler.postDelayed({
                    lm.removeUpdates(listener)
                }, 6000)
            } catch (e: Exception) {
                resolveAddress(context, -0.2472, 35.7330) { addr, ok ->
                    onResult(-0.2472, 35.7330, addr, ok)
                }
            }
        } else {
            resolveAddress(context, -0.2472, 35.7330) { addr, ok ->
                onResult(-0.2472, 35.7330, addr, ok)
            }
        }
    }

    fun resolveAddress(
        context: Context,
        lat: Double,
        lng: Double,
        onResult: (address: String, success: Boolean) -> Unit
    ) {
        executor.execute {
            var formatted = ""
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val list = geocoder.getFromLocation(lat, lng, 1)
                if (!list.isNullOrEmpty()) {
                    val addr = list[0]
                    val parts = mutableListOf<String>()
                    addr.thoroughfare?.let { parts.add(it) }
                    addr.subLocality?.let { parts.add(it) }
                    addr.locality?.let { parts.add(it) }
                    addr.countryName?.let { parts.add(it) }

                    formatted = if (parts.isNotEmpty()) parts.joinToString(", ") else addr.getAddressLine(0) ?: ""
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            if (formatted.isBlank()) {
                val latStr = String.format(Locale.US, "%.4f", lat)
                val lngStr = String.format(Locale.US, "%.4f", lng)
                formatted = "GPS ($latStr, $lngStr), Molo Town Delivery Zone"
            }

            mainHandler.post {
                onResult(formatted, true)
            }
        }
    }
}
