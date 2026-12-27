package com.reign.admin.data.api

import android.util.Log
import com.reign.admin.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

sealed class AdminAuthResult {
    data class Success(val user: AdminUser, val token: String) : AdminAuthResult()
    data class Requires2Fa(val challenge: TwoFactorChallenge) : AdminAuthResult()
}

class AdminApiClient(var baseUrl: String = DEFAULT_BASE_URL) {

    companion object {
        private const val TAG = "ReignAdminApiClient"
        const val TUNNEL_RESOLVER_URL = "https://ntfy.sh/reign_electronics_active_tunnel_v1/json?poll=1"
        const val DEFAULT_BASE_URL = "https://cooper-accessible-algorithm-mardi.trycloudflare.com/api"
        val FALLBACK_CANDIDATES = listOf(
            DEFAULT_BASE_URL,
            "http://192.168.100.5:5000/api",
            "http://192.168.100.174:5000/api",
            "http://10.0.2.2:5000/api",
            "http://127.0.0.1:5000/api"
        )
    }

    var authToken: String? = null
    var onBaseUrlAutoChanged: ((String) -> Unit)? = null

    fun resolveActiveCloudTunnelSync(): String? {
        return try {
            val url = URL(TUNNEL_RESOLVER_URL)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3500
                readTimeout = 3500
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "ReignAdminMobile/1.0")
            }
            if (conn.responseCode in 200..299) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val lines = text.trim().lines()
                for (line in lines.reversed()) {
                    if (line.isBlank()) continue
                    try {
                        val obj = JSONObject(line)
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
            Log.d(TAG, "Resolver lookup failed: ${e.message}")
            null
        }
    }

    private fun executeSingleHttp(
        targetBaseUrl: String,
        endpoint: String,
        method: String,
        payload: String?
    ): Result<String> {
        return try {
            val cleanEndpoint = if (endpoint.startsWith("/")) endpoint else "/$endpoint"
            val fullUrl = if (endpoint.startsWith("http")) endpoint else "${targetBaseUrl.trimEnd('/')}$cleanEndpoint"
            val url = URL(fullUrl)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.connectTimeout = 5000
            conn.readTimeout = 7000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("ngrok-skip-browser-warning", "true")
            conn.setRequestProperty("bypass-tunnel-reminder", "true")
            conn.setRequestProperty("User-Agent", "ReignAdminMobile/1.0")

            authToken?.let {
                if (it.isNotBlank()) {
                    conn.setRequestProperty("Authorization", "Bearer $it")
                }
            }

            if (payload != null && (method == "POST" || method == "PUT" || method == "PATCH")) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(payload); it.flush() }
            }

            val code = conn.responseCode
            val isSuccess = code in 200..299
            val stream = if (isSuccess) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val reader = BufferedReader(InputStreamReader(stream, "UTF-8"))
            val sb = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                sb.append(line)
            }
            reader.close()
            conn.disconnect()

            val responseBody = sb.toString()
            if (isSuccess) {
                Result.success(responseBody)
            } else {
                var errorMsg = "HTTP $code"
                try {
                    val errJson = JSONObject(responseBody)
                    errorMsg = errJson.optString("error", errJson.optString("message", "HTTP $code"))
                } catch (_: Exception) {}
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun request(
        endpoint: String,
        method: String = "GET",
        payload: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        // 1. Try currently active baseUrl
        val firstAttempt = executeSingleHttp(baseUrl, endpoint, method, payload)
        if (firstAttempt.isSuccess) {
            return@withContext firstAttempt
        }

        // 2. Dynamic self-heal: check global ntfy Cloudflare resolver
        val freshTunnel = resolveActiveCloudTunnelSync()
        if (!freshTunnel.isNullOrBlank() && !freshTunnel.equals(baseUrl.trimEnd('/'), ignoreCase = true)) {
            val retry = executeSingleHttp(freshTunnel, endpoint, method, payload)
            if (retry.isSuccess) {
                baseUrl = freshTunnel
                onBaseUrlAutoChanged?.invoke(freshTunnel)
                Log.i(TAG, "Self-healed Admin API endpoint to dynamically resolved: $freshTunnel")
                return@withContext retry
            }
        }

        // 3. Auto-fallback across LAN and development interfaces
        for (candidate in FALLBACK_CANDIDATES) {
            if (candidate.equals(baseUrl.trimEnd('/'), ignoreCase = true)) continue
            val candResult = executeSingleHttp(candidate, endpoint, method, payload)
            if (candResult.isSuccess) {
                baseUrl = candidate
                onBaseUrlAutoChanged?.invoke(candidate)
                Log.i(TAG, "Auto-failover switched Admin endpoint to: $baseUrl")
                return@withContext candResult
            }
        }

        firstAttempt
    }

    suspend fun testConnection(targetUrl: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val trimmed = targetUrl.trim().trimEnd('/')
        val formatted = if (trimmed.isBlank() || trimmed.equals("auto", ignoreCase = true)) {
            resolveActiveCloudTunnelSync() ?: baseUrl
        } else if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            "http://$trimmed"
        } else {
            trimmed
        }
        val finalUrl = if (!formatted.endsWith("/api")) "$formatted/api" else formatted
        val probeUrl = "$finalUrl/products?limit=1"
        try {
            val url = URL(probeUrl)
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("ngrok-skip-browser-warning", "true")
            conn.setRequestProperty("bypass-tunnel-reminder", "true")
            conn.setRequestProperty("User-Agent", "ReignAdminMobile/1.0")
            val code = conn.responseCode
            if (code in 200..299) {
                baseUrl = finalUrl
                onBaseUrlAutoChanged?.invoke(finalUrl)
                Pair(true, "Connected successfully (HTTP $code)")
            } else {
                Pair(false, "Server responded with HTTP $code")
            }
        } catch (e: Exception) {
            Pair(false, e.localizedMessage ?: "Connection refused / timed out")
        }
    }

    suspend fun pingServer(): Boolean = withContext(Dispatchers.IO) {
        // 1. Try current baseUrl
        try {
            val testUrl = URL("${baseUrl.trimEnd('/')}/products?limit=1")
            val conn = testUrl.openConnection() as HttpURLConnection
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("ngrok-skip-browser-warning", "true")
            conn.setRequestProperty("bypass-tunnel-reminder", "true")
            conn.setRequestProperty("User-Agent", "ReignAdminMobile/1.0")
            if (conn.responseCode in 200..299) {
                return@withContext true
            }
        } catch (_: Exception) {}

        // 2. Check dynamic Cloudflare tunnel resolver
        val freshUrl = resolveActiveCloudTunnelSync()
        if (!freshUrl.isNullOrBlank()) {
            try {
                val testUrl = URL("${freshUrl.trimEnd('/')}/products?limit=1")
                val conn = testUrl.openConnection() as HttpURLConnection
                conn.connectTimeout = 3500
                conn.readTimeout = 3500
                conn.setRequestProperty("Accept", "application/json")
                conn.setRequestProperty("ngrok-skip-browser-warning", "true")
                conn.setRequestProperty("bypass-tunnel-reminder", "true")
                conn.setRequestProperty("User-Agent", "ReignAdminMobile/1.0")
                if (conn.responseCode in 200..299) {
                    baseUrl = freshUrl
                    onBaseUrlAutoChanged?.invoke(freshUrl)
                    return@withContext true
                }
            } catch (_: Exception) {}
        }

        // 3. Fallback candidates
        for (candidate in FALLBACK_CANDIDATES) {
            if (candidate.equals(baseUrl.trimEnd('/'), ignoreCase = true)) continue
            try {
                val testUrl = URL("${candidate.trimEnd('/')}/products?limit=1")
                val conn = testUrl.openConnection() as HttpURLConnection
                conn.connectTimeout = 2500
                conn.readTimeout = 2500
                conn.setRequestProperty("Accept", "application/json")
                conn.setRequestProperty("ngrok-skip-browser-warning", "true")
                conn.setRequestProperty("bypass-tunnel-reminder", "true")
                conn.setRequestProperty("User-Agent", "ReignAdminMobile/1.0")
                if (conn.responseCode in 200..299) {
                    baseUrl = candidate
                    onBaseUrlAutoChanged?.invoke(candidate)
                    return@withContext true
                }
            } catch (_: Exception) {}
        }
        false
    }


    // --- Authentication & 2FA ---
    suspend fun login(identifier: String, pass: String, require2Fa: Boolean = true): Result<AdminAuthResult> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("identifier", identifier)
            put("email", identifier)
            put("password", pass)
            put("require2FA", require2Fa)
        }.toString()

        request("/auth/login", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val is2FaRequired = root.optBoolean("require2FA", false)

            if (is2FaRequired) {
                val challenge = TwoFactorChallenge(
                    tempToken = root.getString("tempToken"),
                    email = root.optString("email", identifier),
                    maskedIdentifier = root.optString("maskedIdentifier", identifier),
                    message = root.optString("message", "2-Step Verification required."),
                    devOtp = if (root.has("devOtp")) root.optString("devOtp") else null,
                    expiresIn = root.optInt("expiresIn", 300),
                    emailDispatched = root.optBoolean("emailDispatched", false),
                    emailStatus = if (root.has("emailStatus") && !root.isNull("emailStatus")) root.getString("emailStatus") else null
                )
                AdminAuthResult.Requires2Fa(challenge)
            } else {
                val token = if (root.has("token") && root.getString("token").isNotBlank()) root.getString("token") else root.optString("accessToken", "")
                val userObj = root.optJSONObject("user") ?: JSONObject()
                val user = parseAdminUser(userObj, token)
                authToken = token
                AdminAuthResult.Success(user, token)
            }
        }
    }

    suspend fun verify2Fa(tempToken: String, otp: String): Result<Pair<AdminUser, String>> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("tempToken", tempToken)
            put("otp", otp)
        }.toString()

        request("/auth/verify-2fa", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val token = if (root.has("token") && root.getString("token").isNotBlank()) root.getString("token") else root.optString("accessToken", "")
            val userObj = root.optJSONObject("user") ?: JSONObject()
            val user = parseAdminUser(userObj, token)
            authToken = token
            Pair(user, token)
        }
    }

    suspend fun resend2Fa(tempToken: String): Result<TwoFactorChallenge> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("tempToken", tempToken)
        }.toString()

        request("/auth/resend-2fa", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            TwoFactorChallenge(
                tempToken = tempToken,
                email = root.optString("email", ""),
                maskedIdentifier = root.optString("maskedIdentifier", ""),
                message = root.optString("message", "A fresh security code has been dispatched."),
                devOtp = if (root.has("devOtp")) root.optString("devOtp") else null,
                expiresIn = root.optInt("expiresIn", 300),
                emailDispatched = root.optBoolean("emailDispatched", false),
                emailStatus = if (root.has("emailStatus") && !root.isNull("emailStatus")) root.getString("emailStatus") else null
            )
        }
    }

    private fun parseAdminUser(obj: JSONObject, token: String): AdminUser {
        val id = obj.optString("id", obj.optString("userId", "ADM-1"))
        val name = obj.optString("name", "Marcus Vance")
        val email = obj.optString("email", "admin@reignshop.com")
        val phone = obj.optString("phone", "+254 700 000 000")
        val role = obj.optString("role", "SUPER_ADMIN").uppercase()
        val isSuper = obj.optBoolean("isSuperAdmin", role == "SUPER_ADMIN" || email.equals("vincentnyasani02@gmail.com", ignoreCase = true))
        val avatar = obj.optString("avatar", "")
        return AdminUser(
            id = id,
            name = name,
            email = email,
            phone = phone,
            role = role,
            isSuperAdmin = isSuper,
            token = token,
            avatar = avatar,
            branch = "48 Tech Avenue Flagship Hub"
        )
    }

    // --- Stats & Dashboard ---
    suspend fun fetchDashboardStats(): Result<DashboardStats> = withContext(Dispatchers.IO) {
        request("/stats/dashboard").mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val metrics = root.optJSONObject("metrics") ?: JSONObject()
            val totalRev = metrics.optDouble("totalRevenue", metrics.optDouble("grossRevenue", 0.0))
            val totalOrders = metrics.optInt("totalOrders", 0)
            val activeRepairs = metrics.optInt("activeRepairs", 0)
            val lowStock = metrics.optInt("lowStockCount", 0)
            val ridersOnline = metrics.optInt("ridersOnline", 0)
            val branches = metrics.optInt("branchesCount", 1)

            DashboardStats(
                totalRevenue = totalRev,
                totalOrdersCount = totalOrders,
                activeRepairsCount = activeRepairs,
                lowStockCount = lowStock,
                ridersOnlineCount = ridersOnline,
                branchesCount = branches
            )
        }
    }

    // --- Products ---
    suspend fun fetchProducts(): Result<List<AdminProduct>> = withContext(Dispatchers.IO) {
        request("/products?limit=150").mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("products") ?: JSONArray()
            val list = mutableListOf<AdminProduct>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", obj.optString("productId", "PROD-$i"))
                val name = obj.optString("title", obj.optString("name", "Product"))
                val category = obj.optString("category", "General")
                val price = obj.optDouble("price", 0.0)
                val stock = obj.optInt("stock", 10)
                val image = obj.optString("image", obj.optString("imageUrl", ""))
                val rating = obj.optDouble("rating", 4.8)
                val description = obj.optString("description", obj.optString("shortDescription", ""))
                val brand = obj.optString("brand", "")
                val sku = obj.optString("sku", id)
                val isOnOffer = obj.optBoolean("isDealOfDay", obj.optBoolean("isOnOffer", false))
                val origPrice = if (obj.has("originalPrice") && !obj.isNull("originalPrice")) obj.optDouble("originalPrice") else null
                val badge = obj.optString("badge", "")

                list.add(
                    AdminProduct(
                        id = id,
                        name = name,
                        category = category,
                        price = price,
                        stock = stock,
                        image = image,
                        rating = rating,
                        description = description,
                        brand = brand,
                        sku = sku,
                        isOnOffer = isOnOffer,
                        originalPrice = origPrice,
                        badge = badge
                    )
                )
            }
            list
        }
    }

    suspend fun addProduct(
        name: String,
        category: String,
        price: Double,
        stock: Int,
        image: String,
        description: String
    ): Result<AdminProduct> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("title", name)
            put("name", name)
            put("category", category)
            put("price", price)
            put("stock", stock)
            put("image", image)
            put("description", description)
        }.toString()

        request("/products", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val pObj = root.optJSONObject("product") ?: root
            val id = pObj.optString("id", "PROD-${System.currentTimeMillis() % 1000}")
            AdminProduct(
                id = id,
                name = name,
                category = category,
                price = price,
                stock = stock,
                image = image,
                description = description
            )
        }
    }

    suspend fun updateProduct(
        productId: String,
        name: String,
        category: String,
        price: Double,
        stock: Int,
        image: String,
        description: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("title", name)
            put("category", category)
            put("price", price)
            put("stock", stock)
            put("image", image)
            put("description", description)
        }.toString()
        request("/products/$productId", "PUT", payload).map { true }
    }

    suspend fun updateProductStock(productId: String, newStock: Int): Result<Boolean> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("stock", newStock)
        }.toString()
        request("/products/$productId", "PUT", payload).map { true }
    }

    suspend fun toggleProductOffer(productId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        request("/products/$productId/toggle-offer", "POST", "{}").map { true }
    }

    suspend fun deleteProduct(productId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        request("/products/$productId", "DELETE").map { true }
    }

    // --- Orders & Rider Dispatch ---
    suspend fun fetchOrders(): Result<List<AdminOrder>> = withContext(Dispatchers.IO) {
        request("/orders").mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("orders") ?: JSONArray()
            val list = mutableListOf<AdminOrder>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", obj.optString("orderId", "ORD-$i"))
                val customerName = obj.optString("customerName", obj.optString("customer", "Guest Customer"))
                val phone = obj.optString("phone", obj.optString("customerPhone", ""))
                val email = obj.optString("email", "")
                val total = obj.optDouble("total", obj.optDouble("totalAmount", 0.0))
                val paymentMethod = obj.optString("paymentMethod", "M-PESA")
                val paymentStatus = obj.optString("paymentStatus", "PAID").uppercase()
                val status = obj.optString("status", "PENDING").uppercase()
                val date = obj.optString("date", obj.optString("dateCreated", "Recent"))
                val address = obj.optString("shippingAddress", obj.optString("deliveryAddress", obj.optString("address", "Nairobi CBD")))
                val orderType = obj.optString("orderType", "ecommerce")
                val riderId = if (obj.has("riderId") && !obj.isNull("riderId")) obj.getString("riderId") else null
                val riderStatus = if (obj.has("riderStatus") && !obj.isNull("riderStatus")) obj.getString("riderStatus") else null
                val deliveryFee = obj.optDouble("deliveryFee", 150.0)

                val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                val items = mutableListOf<AdminOrderItem>()
                for (j in 0 until itemsArr.length()) {
                    val itObj = itemsArr.getJSONObject(j)
                    items.add(
                        AdminOrderItem(
                            productId = itObj.optString("productId", "PROD-$j"),
                            name = itObj.optString("name", itObj.optString("title", "Item")),
                            price = itObj.optDouble("price", 0.0),
                            quantity = itObj.optInt("quantity", 1)
                        )
                    )
                }

                list.add(
                    AdminOrder(
                        id = id,
                        orderId = id,
                        customerName = customerName,
                        customerPhone = phone,
                        customerEmail = email,
                        items = items,
                        total = total,
                        paymentMethod = paymentMethod,
                        paymentStatus = paymentStatus,
                        status = status,
                        date = date,
                        deliveryAddress = address,
                        orderType = orderType,
                        riderId = riderId,
                        riderStatus = riderStatus,
                        deliveryFee = deliveryFee
                    )
                )
            }
            list
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("status", newStatus)
        }.toString()
        request("/orders/$orderId/status", "PUT", payload).map { true }
    }

    suspend fun fetchRiders(): Result<List<AdminRider>> = withContext(Dispatchers.IO) {
        request("/rider/list").mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("riders") ?: JSONArray()
            val list = mutableListOf<AdminRider>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    AdminRider(
                        id = obj.optString("id", "RDR-${801 + i}"),
                        name = obj.optString("name", "Samson Kimani"),
                        phone = obj.optString("phone", "+254 712 900 800"),
                        vehicleType = obj.optString("vehicleType", "Motorcycle"),
                        vehiclePlate = obj.optString("vehiclePlate", "KMDF 492X"),
                        rating = obj.optDouble("rating", 4.9),
                        completedTrips = obj.optInt("completedTrips", 140),
                        isOnline = obj.optBoolean("isOnline", true),
                        depotBase = obj.optString("depotBase", "Molo Central Depot")
                    )
                )
            }
            list
        }
    }

    suspend fun assignRiderToOrder(
        orderId: String,
        riderId: String,
        riderFee: Double = 150.0,
        returnEmptyCylinder: Boolean = false,
        collectCash: Boolean = false,
        cashAmount: Double = 0.0
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("orderId", orderId)
            put("riderId", riderId)
            put("riderFee", riderFee)
            put("deliveryFeePayout", riderFee)
            put("returnEmptyCylinder", returnEmptyCylinder)
            put("collectCash", collectCash)
            put("cashAmountToCollect", cashAmount)
        }.toString()

        request("/rider/assign", "POST", payload).map { true }
    }

    // --- Diagnostic Repairs ---
    suspend fun fetchRepairs(): Result<List<AdminRepairTicket>> = withContext(Dispatchers.IO) {
        request("/repairs").mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("repairs") ?: JSONArray()
            val list = mutableListOf<AdminRepairTicket>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val ticketId = obj.optString("ticketId", obj.optString("id", "REP-$i"))
                val customer = obj.optString("customer", obj.optString("customerName", "Customer"))
                val phone = obj.optString("phone", "")
                val device = obj.optString("device", obj.optString("deviceName", "Device"))
                val fault = obj.optString("fault", obj.optString("issueDescription", "Hardware Diagnostic"))
                val technician = obj.optString("technician", obj.optString("technicianName", "Marcus Vance"))
                val stage = obj.optString("stage", "Diagnostic")
                val cost = obj.optDouble("cost", obj.optDouble("estimatedCost", 0.0))
                val intakeMethodStr = obj.optString("intakeMethod", "DROP_OFF")
                val intakeMethod = if (intakeMethodStr.contains("RIDER", ignoreCase = true)) {
                    AdminRepairIntakeMethod.RIDER_PICKUP
                } else {
                    AdminRepairIntakeMethod.DROP_OFF
                }
                val pickupAddress = obj.optString("pickupAddress", "")
                val date = obj.optString("date", obj.optString("dateCreated", "Oct 31, 2026"))
                val notes = obj.optString("notes", "")

                list.add(
                    AdminRepairTicket(
                        ticketId = ticketId,
                        customer = customer,
                        phone = phone,
                        device = device,
                        fault = fault,
                        technician = technician,
                        stage = stage,
                        cost = cost,
                        intakeMethod = intakeMethod,
                        pickupAddress = pickupAddress,
                        date = date,
                        notes = notes
                    )
                )
            }
            list
        }
    }

    suspend fun createRepair(
        customer: String,
        phone: String,
        device: String,
        fault: String,
        cost: Double,
        technician: String,
        intakeMethod: AdminRepairIntakeMethod,
        pickupAddress: String
    ): Result<AdminRepairTicket> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("customer", customer)
            put("customerName", customer)
            put("phone", phone)
            put("device", device)
            put("deviceName", device)
            put("fault", fault)
            put("issueDescription", fault)
            put("cost", cost)
            put("estimatedCost", cost)
            put("technician", technician)
            put("technicianName", technician)
            put("intakeMethod", if (intakeMethod == AdminRepairIntakeMethod.RIDER_PICKUP) "RIDER_PICKUP" else "DROP_OFF")
            put("pickupAddress", pickupAddress)
        }.toString()

        request("/repairs", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val rObj = root.optJSONObject("repair") ?: root
            val ticketId = rObj.optString("ticketId", "REP-${(100..999).random()}")
            AdminRepairTicket(
                ticketId = ticketId,
                customer = customer,
                phone = phone,
                device = device,
                fault = fault,
                technician = technician,
                stage = "Diagnostic",
                cost = cost,
                intakeMethod = intakeMethod,
                pickupAddress = pickupAddress,
                date = "Just now"
            )
        }
    }

    suspend fun updateRepairStage(ticketId: String, newStage: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("stage", newStage)
        }.toString()
        request("/repairs/$ticketId/stage", "PUT", payload).map { true }
    }

    // --- POS Sales ---
    suspend fun createPosOrder(
        customerName: String,
        customerPhone: String,
        items: List<PosCartItem>,
        paymentMethod: String,
        total: Double,
        discountAmount: Double = 0.0,
        mpesaReceiptCode: String = "",
        splitCash: Double = 0.0,
        splitMpesa: Double = 0.0,
        loyaltyRedeemed: Int = 0
    ): Result<String> = withContext(Dispatchers.IO) {
        val itemsArr = JSONArray()
        for (item in items) {
            val itObj = JSONObject().apply {
                put("productId", item.product.id)
                put("title", item.product.name)
                put("name", item.product.name)
                put("price", item.product.price)
                put("quantity", item.quantity)
            }
            itemsArr.put(itObj)
        }

        val payload = JSONObject().apply {
            put("customerName", customerName.ifBlank { "Walk-in POS Customer" })
            put("customer", customerName.ifBlank { "Walk-in POS Customer" })
            put("phone", customerPhone.ifBlank { "N/A" })
            put("total", total)
            put("totalAmount", total)
            put("discount", discountAmount)
            put("paymentMethod", paymentMethod)
            if (mpesaReceiptCode.isNotBlank()) {
                put("mpesaReceiptNumber", mpesaReceiptCode)
                put("paymentReference", mpesaReceiptCode)
            }
            if (paymentMethod == "SPLIT") {
                val splitObj = JSONObject().apply {
                    put("cash", splitCash)
                    put("mpesa", splitMpesa)
                    put("ref", mpesaReceiptCode)
                }
                put("splitInfo", splitObj)
            }
            put("loyaltyRedeemed", loyaltyRedeemed)
            put("status", "DELIVERED")
            put("paymentStatus", "PAID")
            put("items", itemsArr)
            put("orderType", "pos")
            put("channel", "POS_TERMINAL")
        }.toString()

        request("/orders", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val orderObj = root.optJSONObject("order") ?: root
            orderObj.optString("orderId", orderObj.optString("id", "POS-${System.currentTimeMillis() % 100000}"))
        }
    }

    // --- Staff & Admin Management (Super Admin) ---
    suspend fun fetchStaffMembers(): Result<List<StaffMember>> = withContext(Dispatchers.IO) {
        request("/auth/staff").mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("staff") ?: JSONArray()
            val list = mutableListOf<StaffMember>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", "")
                val name = obj.optString("name", "Staff Member")
                val email = obj.optString("email", "")
                val phone = obj.optString("phone", "")
                val role = obj.optString("role", "ADMIN").uppercase()
                val status = obj.optString("status", "ACTIVE")
                val isActive = obj.optBoolean("isActive", status.equals("ACTIVE", ignoreCase = true))
                val isSuper = obj.optBoolean("isSuperAdmin", role == "SUPER_ADMIN" || email.equals("vincentnyasani02@gmail.com", ignoreCase = true))
                val createdAt = obj.optString("createdAt", "")
                list.add(
                    StaffMember(
                        id = id,
                        name = name,
                        email = email,
                        phone = phone,
                        role = role,
                        status = status,
                        isActive = isActive,
                        isSuperAdmin = isSuper,
                        createdAt = createdAt
                    )
                )
            }
            list
        }
    }

    suspend fun createStaffMember(
        name: String,
        email: String,
        phone: String,
        role: String,
        pass: String,
        branch: String = "48 Tech Avenue Flagship Hub"
    ): Result<StaffMember> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("name", name)
            put("email", email)
            put("phone", phone)
            put("role", role)
            put("password", pass)
            put("branch", branch)
        }.toString()

        request("/auth/staff", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val obj = root.optJSONObject("user") ?: JSONObject()
            val id = obj.optString("id", "")
            val parsedName = obj.optString("name", name)
            val parsedEmail = obj.optString("email", email)
            val parsedPhone = obj.optString("phone", phone)
            val parsedRole = obj.optString("role", role).uppercase()
            val status = obj.optString("status", "ACTIVE")
            val isActive = obj.optBoolean("isActive", true)
            val isSuper = obj.optBoolean("isSuperAdmin", false)
            StaffMember(
                id = id,
                name = parsedName,
                email = parsedEmail,
                phone = parsedPhone,
                role = parsedRole,
                status = status,
                isActive = isActive,
                isSuperAdmin = isSuper
            )
        }
    }

    suspend fun updateStaffStatus(userId: String, active: Boolean): Result<StaffMember> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("isActive", active)
            put("status", if (active) "ACTIVE" else "DISABLED")
        }.toString()

        request("/auth/staff/$userId/status", "PUT", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val obj = root.optJSONObject("user") ?: JSONObject()
            val id = obj.optString("id", userId)
            val parsedName = obj.optString("name", "Staff Member")
            val parsedEmail = obj.optString("email", "")
            val parsedPhone = obj.optString("phone", "")
            val parsedRole = obj.optString("role", "ADMIN").uppercase()
            val status = obj.optString("status", if (active) "ACTIVE" else "DISABLED")
            val isActive = obj.optBoolean("isActive", active)
            val isSuper = obj.optBoolean("isSuperAdmin", false)
            StaffMember(
                id = id,
                name = parsedName,
                email = parsedEmail,
                phone = parsedPhone,
                role = parsedRole,
                status = status,
                isActive = isActive,
                isSuperAdmin = isSuper
            )
        }
    }

    suspend fun promptCustomerMpesa(phone: String, amount: Double, orderId: String? = null): Result<String> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("phone", phone)
            put("phoneNumber", phone)
            put("amount", amount)
            orderId?.let { put("orderId", it) }
        }.toString()

        request("/payments/stk-push", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            root.optString("message", "M-Pesa STK Push prompt sent to $phone.")
        }
    }
}
