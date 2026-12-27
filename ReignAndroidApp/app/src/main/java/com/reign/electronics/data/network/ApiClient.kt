package com.reign.electronics.data.network

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object ApiClient {
    private const val TAG = "ReignApiClient"
    private const val PREFS_KEY_BASE_URL = "reign_custom_backend_url"

    // Default Endpoints - Cloud Host Tunnel is Primary Production Endpoint
    const val CLOUD_HOST_DEFAULT_URL = "https://cooper-accessible-algorithm-mardi.trycloudflare.com/api"
    const val TUNNEL_RESOLVER_URL = "https://ntfy.sh/reign_electronics_active_tunnel_v1/json?poll=1"
    const val LAN_URL = "http://192.168.100.174:5000/api"
    const val EMULATOR_URL = "http://10.0.2.2:5000/api"
    const val LOCALHOST_URL = "http://127.0.0.1:5000/api"

    val CANDIDATE_URLS = listOf(CLOUD_HOST_DEFAULT_URL, LAN_URL, EMULATOR_URL, LOCALHOST_URL)

    private val _activeBaseUrlFlow = MutableStateFlow(CLOUD_HOST_DEFAULT_URL)
    val activeBaseUrlFlow: StateFlow<String> = _activeBaseUrlFlow.asStateFlow()

    private var activeBaseUrl: String = CLOUD_HOST_DEFAULT_URL
    private var authToken: String? = null
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        val prefs = context.getSharedPreferences("reign_network_prefs", Context.MODE_PRIVATE)
        val saved = prefs.getString(PREFS_KEY_BASE_URL, null)

        // Completely tunnel on cloud host: reset if null, local IP, or dead domain
        activeBaseUrl = if (saved.isNullOrBlank() ||
            saved.contains("192.168.") ||
            saved.contains("10.0.2.2") ||
            saved.contains("127.0.0.1") ||
            saved.contains("dating-happen") ||
            saved.contains("smtp-outlet") ||
            saved.contains("plc-relying") ||
            saved.contains("reign-electronics-ke.loca.lt") ||
            !saved.contains(".trycloudflare.com")
        ) {
            prefs.edit().putString(PREFS_KEY_BASE_URL, CLOUD_HOST_DEFAULT_URL).apply()
            CLOUD_HOST_DEFAULT_URL
        } else {
            saved
        }
        _activeBaseUrlFlow.value = activeBaseUrl
        authToken = prefs.getString("reign_jwt_token", null)
        Log.i(TAG, "Reign API Client locked onto Cloud Host Tunnel: $activeBaseUrl")

        // Asynchronously check dynamic resolver for any updated edge tunnel
        CoroutineScope(Dispatchers.IO).launch {
            val freshUrl = resolveActiveCloudTunnelSync()
            if (!freshUrl.isNullOrBlank() && freshUrl != activeBaseUrl) {
                Log.i(TAG, "Auto-discovered active Cloud Host from resolver: $freshUrl")
                withContext(Dispatchers.Main) {
                    setBaseUrl(context, freshUrl)
                }
            }
        }
    }

    fun resolveActiveCloudTunnelSync(): String? {
        return try {
            val url = URL(TUNNEL_RESOLVER_URL)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3500
                readTimeout = 3500
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "ReignMobile/1.0")
            }
            if (connection.responseCode in 200..299) {
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val lines = text.trim().lines()
                for (line in lines.reversed()) {
                    if (line.isBlank()) continue
                    try {
                        val obj = org.json.JSONObject(line)
                        val msg = obj.optString("message", "").trim()
                        if (msg.contains(".trycloudflare.com")) {
                            val clean = msg.trimEnd('/')
                            return if (clean.endsWith("/api")) clean else "$clean/api"
                        }
                    } catch (_: Exception) {}
                }
            }
            null
        } catch (e: Exception) {
            Log.d(TAG, "Resolver sync lookup: ${e.message}")
            null
        }
    }

    suspend fun resolveActiveCloudTunnel(): String? = withContext(Dispatchers.IO) {
        resolveActiveCloudTunnelSync()
    }

    fun resetToCloudHost(context: Context) {
        setBaseUrl(context, CLOUD_HOST_DEFAULT_URL)
    }

    fun setBaseUrl(context: Context, url: String) {
        val trimmed = url.trim().trimEnd('/')
        val formatted = if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            "http://$trimmed"
        } else {
            trimmed
        }
        val finalUrl = if (!formatted.endsWith("/api")) "$formatted/api" else formatted
        activeBaseUrl = finalUrl
        _activeBaseUrlFlow.value = finalUrl

        val prefs = context.getSharedPreferences("reign_network_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString(PREFS_KEY_BASE_URL, finalUrl).apply()
        Log.i(TAG, "Switched active Base URL to: $finalUrl")
    }

    fun getBaseUrl(): String = activeBaseUrl

    fun setAuthToken(context: Context, token: String?) {
        authToken = token
        val prefs = context.getSharedPreferences("reign_network_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("reign_jwt_token", token).apply()
    }

    suspend fun testConnection(targetUrl: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val clean = targetUrl.trim().trimEnd('/')
        val base = if (!clean.startsWith("http://") && !clean.startsWith("https://")) "http://$clean" else clean
        val testEndpoint = if (base.endsWith("/api")) "$base/health" else "$base/api/health"

        try {
            val url = URL(testEndpoint)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("ngrok-skip-browser-warning", "true")
                setRequestProperty("bypass-tunnel-reminder", "true")
                setRequestProperty("User-Agent", "ReignElectronicsMobile/1.0")
            }
            val code = connection.responseCode
            if (code in 200..299) {
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                var detail = "Connected (HTTP $code)"
                try {
                    val j = org.json.JSONObject(text)
                    if (j.has("database")) {
                        detail = "Connected! Database: ${j.getString("database")}"
                    }
                } catch (_: Exception) {}
                Pair(true, detail)
            } else {
                connection.disconnect()
                Pair(false, "Server returned HTTP $code")
            }
        } catch (e: Exception) {
            Pair(false, e.message ?: "Connection timed out / refused")
        }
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
        // 1. Try activeBaseUrl
        val firstAttempt = executeRequest(activeBaseUrl, method, endpoint, jsonBody)
        if (firstAttempt.isSuccess) {
            return firstAttempt
        }

        // 1b. If active cloud tunnel failed, check dynamic resolver for refreshed cloud tunnel
        if (activeBaseUrl.contains(".trycloudflare.com")) {
            val freshUrl = resolveActiveCloudTunnelSync()
            if (!freshUrl.isNullOrBlank() && freshUrl != activeBaseUrl) {
                val retryResult = executeRequest(freshUrl, method, endpoint, jsonBody)
                if (retryResult.isSuccess) {
                    activeBaseUrl = freshUrl
                    _activeBaseUrlFlow.value = freshUrl
                    appContext?.let { ctx ->
                        val prefs = ctx.getSharedPreferences("reign_network_prefs", Context.MODE_PRIVATE)
                        prefs.edit().putString(PREFS_KEY_BASE_URL, freshUrl).apply()
                    }
                    Log.i(TAG, "Dynamic resolver self-healed Cloud Host to: $activeBaseUrl")
                    return retryResult
                }
            }
        }

        // 2. Try failover candidates
        for (candidate in CANDIDATE_URLS) {
            if (candidate == activeBaseUrl) continue
            val candidateResult = executeRequest(candidate, method, endpoint, jsonBody)
            if (candidateResult.isSuccess) {
                activeBaseUrl = candidate
                _activeBaseUrlFlow.value = candidate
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
                setRequestProperty("bypass-tunnel-reminder", "true")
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
