package com.reign.electronics.data.network

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object ApiClient {
    private const val TAG = "ReignApiClient"
    private const val PREFS_KEY_BASE_URL = "reign_custom_backend_url"

    // Candidate Backend Endpoints: Public Tunnel, Local Wi-Fi LAN IP, Android Emulator
    const val ONLINE_URL = "https://taisha-uncivilized-skippingly.ngrok-free.dev/api"
    const val LAN_URL = "http://192.168.100.174:5000/api"
    const val EMULATOR_URL = "http://10.0.2.2:5000/api"

    val CANDIDATE_URLS = listOf(ONLINE_URL, LAN_URL, EMULATOR_URL)

    private var activeBaseUrl: String = ONLINE_URL
    private var authToken: String? = null
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        val prefs = context.getSharedPreferences("reign_network_prefs", Context.MODE_PRIVATE)
        val saved = prefs.getString(PREFS_KEY_BASE_URL, null)
        activeBaseUrl = if (saved.isNullOrBlank() || saved.contains("trycloudflare.com")) {
            prefs.edit().putString(PREFS_KEY_BASE_URL, ONLINE_URL).apply()
            ONLINE_URL
        } else {
            saved
        }
        authToken = prefs.getString("reign_jwt_token", null)
        Log.i(TAG, "Reign API Client initialized with Base URL: $activeBaseUrl")
    }

    fun setBaseUrl(context: Context, url: String) {
        activeBaseUrl = url.trim().trimEnd('/')
        val prefs = context.getSharedPreferences("reign_network_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString(PREFS_KEY_BASE_URL, activeBaseUrl).apply()
        Log.i(TAG, "Switched active Base URL to: $activeBaseUrl")
    }

    fun getBaseUrl(): String = activeBaseUrl

    fun setAuthToken(context: Context, token: String?) {
        authToken = token
        val prefs = context.getSharedPreferences("reign_network_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("reign_jwt_token", token).apply()
    }

    suspend fun get(endpoint: String): Result<String> = withContext(Dispatchers.IO) {
        executeWithFailover("GET", endpoint, null)
    }

    suspend fun post(endpoint: String, jsonBody: String): Result<String> = withContext(Dispatchers.IO) {
        executeWithFailover("POST", endpoint, jsonBody)
    }

    suspend fun put(endpoint: String, jsonBody: String): Result<String> = withContext(Dispatchers.IO) {
        executeWithFailover("PUT", endpoint, jsonBody)
    }

    suspend fun delete(endpoint: String): Result<String> = withContext(Dispatchers.IO) {
        executeWithFailover("DELETE", endpoint, null)
    }

    private fun executeWithFailover(method: String, endpoint: String, jsonBody: String?): Result<String> {
        // First try the currently active base URL
        val firstAttempt = executeRequest(activeBaseUrl, method, endpoint, jsonBody)
        if (firstAttempt.isSuccess) {
            return firstAttempt
        }

        // If activeBaseUrl failed with connection error, attempt remaining candidates
        for (candidate in CANDIDATE_URLS) {
            if (candidate == activeBaseUrl) continue
            val candidateResult = executeRequest(candidate, method, endpoint, jsonBody)
            if (candidateResult.isSuccess) {
                activeBaseUrl = candidate
                appContext?.let { ctx ->
                    val prefs = ctx.getSharedPreferences("reign_network_prefs", Context.MODE_PRIVATE)
                    prefs.edit().putString(PREFS_KEY_BASE_URL, candidate).apply()
                }
                Log.i(TAG, "Auto-failover switched active endpoint to: $activeBaseUrl")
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
                setRequestProperty("User-Agent", "ReignElectronicsMobile/1.0")
                if (!authToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $authToken")
                }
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
                var errDetail = "Request failed ($responseCode)"
                try {
                    val errJson = org.json.JSONObject(responseText)
                    if (errJson.has("error")) {
                        errDetail = errJson.getString("error")
                    } else if (errJson.has("message")) {
                        errDetail = errJson.getString("message")
                    }
                } catch (_: Exception) {
                    if (responseText.isNotBlank()) errDetail = responseText
                }
                Log.w(TAG, "[$method] $fullUrl returned error code $responseCode: $responseText")
                Result.failure(Exception(errDetail))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network call failed for [$method] $fullUrl: ${e.message}")
            Result.failure(e)
        }
    }
}
