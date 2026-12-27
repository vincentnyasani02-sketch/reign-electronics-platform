package com.reign.electronics.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.*

data class MapSearchResult(
    val name: String,
    val detail: String,
    val lat: Double,
    val lng: Double
)

object LocationHelper {

    private val executor = Executors.newFixedThreadPool(2)
    private val mainHandler = Handler(Looper.getMainLooper())

    // Comprehensive curated local database of Molo & Rift Valley neighborhoods
    val PRESET_KENYAN_LANDMARKS = listOf(
        MapSearchResult("Molo Posta Hub", "Flagship Store • Posta Rd, Molo Town", -0.2472, 35.7330),
        MapSearchResult("Molo Main Market", "Bus Park & Central Market Square", -0.2485, 35.7345),
        MapSearchResult("TotalEnergies Molo", "Nakuru-Molo Highway Station", -0.2450, 35.7360),
        MapSearchResult("Molo Sub-County Hospital", "Hospital Road, Medical Center", -0.2510, 35.7310),
        MapSearchResult("Milimani Estate Molo", "Residential Hub, North Molo", -0.2430, 35.7300),
        MapSearchResult("Tayari Area Molo", "West Molo Residential Sector", -0.2500, 35.7240),
        MapSearchResult("Turi Link Junction", "St. Andrews Turi Road Entrance", -0.2580, 35.7480),
        MapSearchResult("St. Andrews School Turi", "Private Academy Road, Turi", -0.2640, 35.7520),
        MapSearchResult("Elburgon Town Corridor", "Timber Mill & Main St. Elburgon", -0.2963, 35.8043),
        MapSearchResult("Moto Trading Centre", "South Molo Agricultural Hub", -0.2720, 35.7150),
        MapSearchResult("Mau Summit Junction", "Eldoret-Nakuru Highway Interchange", -0.1650, 35.6880),
        MapSearchResult("Njoro Town Center", "Egerton Road Commercial Zone", -0.3420, 35.9400),
        MapSearchResult("Nakuru CBD (West)", "Kenyatta Avenue & Westside Mall", -0.2833, 36.0667),
        MapSearchResult("Nairobi CBD", "Moi Avenue / City Square", -1.2864, 36.8172)
    )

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
            onResult(-0.2472, 35.7330, "Molo Posta Hub, Posta Rd", false)
            return
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            onResult(-0.2472, 35.7330, "Molo Posta Hub, Posta Rd", false)
            return
        }

        // 1. Try best last known location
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
        if (chosenLoc != null && (System.currentTimeMillis() - chosenLoc.time) < 60_000) {
            val lat = chosenLoc.latitude
            val lng = chosenLoc.longitude
            resolveAddress(context, lat, lng) { addr, ok ->
                onResult(lat, lng, addr, ok)
            }
            return
        }

        // 2. Request a one-time single update if last known is stale or absent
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
                    try { lm.removeUpdates(listener) } catch (_: Exception) {}
                }, 5000)
            } catch (e: Exception) {
                val fallbackLat = chosenLoc?.latitude ?: -0.2472
                val fallbackLng = chosenLoc?.longitude ?: 35.7330
                resolveAddress(context, fallbackLat, fallbackLng) { addr, ok ->
                    onResult(fallbackLat, fallbackLng, addr, ok)
                }
            }
        } else {
            val fallbackLat = chosenLoc?.latitude ?: -0.2472
            val fallbackLng = chosenLoc?.longitude ?: 35.7330
            resolveAddress(context, fallbackLat, fallbackLng) { addr, ok ->
                onResult(fallbackLat, fallbackLng, addr, ok)
            }
        }
    }

    /**
     * Resolves human-readable street/neighborhood address with multiple fallbacks:
     * 1. Android Geocoder
     * 2. OpenStreetMap Nominatim reverse geocode
     * 3. Nearest landmark proximity matching
     */
    fun resolveAddress(
        context: Context,
        lat: Double,
        lng: Double,
        onResult: (address: String, success: Boolean) -> Unit
    ) {
        executor.execute {
            var formatted = ""

            // 1. Android native Geocoder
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
            } catch (_: Exception) {}

            // 2. Nominatim OpenStreetMap fallback if Geocoder is blank or failed
            if (formatted.isBlank() || formatted.contains("Unknown", ignoreCase = true)) {
                try {
                    val urlStr = "https://nominatim.openstreetmap.org/reverse?format=json&lat=$lat&lon=$lng&zoom=18"
                    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 3000
                        readTimeout = 3000
                        setRequestProperty("User-Agent", "ReignElectronicsMobile/1.0")
                    }
                    if (conn.responseCode in 200..299) {
                        val resp = conn.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(resp)
                        val addressObj = json.optJSONObject("address")
                        if (addressObj != null) {
                            val road = addressObj.optString("road", addressObj.optString("pedestrian", ""))
                            val village = addressObj.optString("village", addressObj.optString("suburb", ""))
                            val city = addressObj.optString("city", addressObj.optString("county", "Molo"))
                            val parts = listOf(road, village, city).filter { it.isNotBlank() }
                            if (parts.isNotEmpty()) {
                                formatted = parts.joinToString(", ")
                            }
                        }
                        if (formatted.isBlank()) {
                            formatted = json.optString("display_name", "")
                        }
                    }
                    conn.disconnect()
                } catch (_: Exception) {}
            }

            // 3. Proximity lookup against curated landmark database
            if (formatted.isBlank() || formatted.length > 80) {
                val nearest = findNearestLandmark(lat, lng)
                formatted = if (nearest != null && nearest.second < 2.5) { // within 2.5km
                    "${nearest.first.name} Area (${nearest.first.detail})"
                } else {
                    val latStr = String.format(Locale.US, "%.4f", lat)
                    val lngStr = String.format(Locale.US, "%.4f", lng)
                    "Doorstep Delivery ($latStr, $lngStr), Molo"
                }
            }

            val finalAddress = formatted
            mainHandler.post {
                onResult(finalAddress, true)
            }
        }
    }

    /**
     * Live search: Matches both local Kenyan landmark database and OSM Nominatim.
     */
    fun searchLocations(
        query: String,
        onResult: (List<MapSearchResult>) -> Unit
    ) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            mainHandler.post { onResult(PRESET_KENYAN_LANDMARKS.take(6)) }
            return
        }

        executor.execute {
            val results = mutableListOf<MapSearchResult>()

            // 1. Local landmark substring match (instant)
            for (lm in PRESET_KENYAN_LANDMARKS) {
                if (lm.name.contains(trimmed, ignoreCase = true) || lm.detail.contains(trimmed, ignoreCase = true)) {
                    results.add(lm)
                }
            }

            // 2. Nominatim search if query is 2+ chars
            if (trimmed.length >= 2) {
                try {
                    val encoded = URLEncoder.encode(trimmed, "UTF-8")
                    val urlStr = "https://nominatim.openstreetmap.org/search?format=json&q=$encoded&countrycodes=ke&limit=5"
                    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 3000
                        readTimeout = 3000
                        setRequestProperty("User-Agent", "ReignElectronicsMobile/1.0")
                    }
                    if (conn.responseCode in 200..299) {
                        val resp = conn.inputStream.bufferedReader().use { it.readText() }
                        val arr = JSONArray(resp)
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            val name = item.optString("name", item.optString("display_name").split(",").firstOrNull() ?: trimmed)
                            val display = item.optString("display_name", "")
                            val lat = item.optDouble("lat", 0.0)
                            val lon = item.optDouble("lon", 0.0)
                            if (lat != 0.0 && lon != 0.0) {
                                results.add(MapSearchResult(name, display, lat, lon))
                            }
                        }
                    }
                    conn.disconnect()
                } catch (_: Exception) {}
            }

            // Deduplicate by proximity/name
            val unique = results.distinctBy { it.name.lowercase().trim() }.take(8)
            mainHandler.post {
                onResult(unique)
            }
        }
    }

    private fun findNearestLandmark(lat: Double, lng: Double): Pair<MapSearchResult, Double>? {
        var minDistance = Double.MAX_VALUE
        var nearest: MapSearchResult? = null
        for (lm in PRESET_KENYAN_LANDMARKS) {
            val dist = calculateDistanceKm(lat, lng, lm.lat, lm.lng)
            if (dist < minDistance) {
                minDistance = dist
                nearest = lm
            }
        }
        return if (nearest != null) Pair(nearest, minDistance) else null
    }

    private fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Earth radius in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
