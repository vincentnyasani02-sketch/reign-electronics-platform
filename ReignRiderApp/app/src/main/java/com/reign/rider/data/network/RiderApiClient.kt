package com.reign.rider.data.network

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object RiderApiClient {
    private const val TAG = "ReignRiderApi"
    private const val PREFS_KEY_BASE_URL = "reign_rider_backend_url"

    // Default URLs: Public ngrok Tunnel, Local Wi-Fi LAN, and Android Emulator
    const val ONLINE_URL = "https://taisha-uncivilized-skippingly.ngrok-free.dev/api"
    const val LAN_URL = "http://192.168.100.174:5000/api"
    const val EMULATOR_URL = "http://10.0.2.2:5000/api"

    val CANDIDATE_URLS = listOf(ONLINE_URL, LAN_URL, EMULATOR_URL)

    private var activeBaseUrl: String = ONLINE_URL
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        val prefs = context.getSharedPreferences("reign_rider_prefs", Context.MODE_PRIVATE)
        val saved = prefs.getString(PREFS_KEY_BASE_URL, null)
        activeBaseUrl = if (saved.isNullOrBlank() || saved.contains("trycloudflare.com")) {
            prefs.edit().putString(PREFS_KEY_BASE_URL, ONLINE_URL).apply()
            ONLINE_URL
        } else {
            saved
        }
        Log.i(TAG, "Rider API Client initialized with: $activeBaseUrl")
    }

    fun setBaseUrl(context: Context, url: String) {
        activeBaseUrl = url.trim().trimEnd('/')
        val prefs = context.getSharedPreferences("reign_rider_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString(PREFS_KEY_BASE_URL, activeBaseUrl).apply()
    }

    fun getBaseUrl(): String = activeBaseUrl

    suspend fun get(endpoint: String): Result<String> = withContext(Dispatchers.IO) {
        executeWithFailover("GET", endpoint, null)
    }

    suspend fun post(endpoint: String, jsonBody: String): Result<String> = withContext(Dispatchers.IO) {
        executeWithFailover("POST", endpoint, jsonBody)
    }

    suspend fun put(endpoint: String, jsonBody: String): Result<String> = withContext(Dispatchers.IO) {
        executeWithFailover("PUT", endpoint, jsonBody)
    }

    private fun executeWithFailover(method: String, endpoint: String, jsonBody: String?): Result<String> {
        val firstAttempt = executeRequest(activeBaseUrl, method, endpoint, jsonBody)
        if (firstAttempt.isSuccess) {
            return firstAttempt
        }

        for (candidate in CANDIDATE_URLS) {
            if (candidate == activeBaseUrl) continue
            val candidateResult = executeRequest(candidate, method, endpoint, jsonBody)
            if (candidateResult.isSuccess) {
                activeBaseUrl = candidate
                appContext?.let { ctx ->
                    val prefs = ctx.getSharedPreferences("reign_rider_prefs", Context.MODE_PRIVATE)
                    prefs.edit().putString(PREFS_KEY_BASE_URL, candidate).apply()
                }
                Log.i(TAG, "Rider auto-failover switched to: $activeBaseUrl")
                return candidateResult
            }
        }

        return firstAttempt
    }

    private fun executeRequest(baseUrl: String, method: String, endpoint: String, jsonBody: String?): Result<String> {
        val cleanEndpoint = if (endpoint.startsWith("/")) endpoint else "/$endpoint"
        val fullUrl = "$baseUrl$cleanEndpoint"

        return try {
            val url = URL(fullUrl)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("ngrok-skip-browser-warning", "true")
                setRequestProperty("User-Agent", "ReignRiderMobile/1.0")
                if (jsonBody != null) {
                    doOutput = true
                }
            }

            if (jsonBody != null) {
                OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                    writer.write(jsonBody)
                    writer.flush()
                }
            }

            val responseCode = connection.responseCode
            val inputStream = if (responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream ?: connection.inputStream
            }

            val responseText = BufferedReader(InputStreamReader(inputStream, "UTF-8")).use { it.readText() }
            connection.disconnect()

            if (responseCode in 200..299) {
                Result.success(responseText)
            } else {
                Log.w(TAG, "[$method] $fullUrl failed: $responseCode - $responseText")
                Result.failure(Exception("HTTP $responseCode: $responseText"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network call error for [$method] $fullUrl: ${e.message}")
            Result.failure(e)
        }
    }
}
