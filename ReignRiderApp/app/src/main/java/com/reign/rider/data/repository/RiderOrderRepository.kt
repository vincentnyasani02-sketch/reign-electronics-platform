package com.reign.rider.data.repository

import android.content.Context
import android.util.Log
import com.reign.rider.data.model.DeliveryOrder
import com.reign.rider.data.model.DeliveryOrderStatus
import com.reign.rider.data.model.RiderProfile
import com.reign.rider.data.network.RiderApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.reign.rider.util.RiderNotificationHelper
import org.json.JSONArray
import org.json.JSONObject

object RiderOrderRepository {

    private const val DEFAULT_RIDER_ID = "RDR-801"
    private const val PREFS_KEY_RIDER_ID = "logged_in_rider_id"
    private const val PREFS_KEY_IS_LOGGED_IN = "is_rider_logged_in"
    private var appContext: Context? = null
    private var lastAlertedOrderId: String? = null
    private var pollingJob: Job? = null

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _riderProfile = MutableStateFlow(RiderProfile())
    val riderProfile: StateFlow<RiderProfile> = _riderProfile.asStateFlow()

    private val _incomingOrder = MutableStateFlow<DeliveryOrder?>(
        DeliveryOrder(
            id = "REG-GAS-701",
            customerName = "Mama Njeri Kitchen",
            customerPhone = "+254 721 889 900",
            pickupLocation = "Reign Central Gas Depot • Posta Rd Flagship",
            deliveryAddress = "Molo Market Stalls, Block 4, Shop 12",
            landmarkNotes = "Opposite Equity Bank, yellow door",
            cylinderDetail = "ProGas 6kg Refill",
            orderAmount = 2800.0,
            deliveryFeePayout = 250.0,
            paymentMode = "Cash on Delivery (KES 2,800)",
            distanceKm = 1.4,
            estimatedMinutes = 14,
            scheduledSlot = "⚡ Express Now (15-25 mins)",
            customerLat = -0.2472,
            customerLng = 35.7330
        )
    )
    val incomingOrder: StateFlow<DeliveryOrder?> = _incomingOrder.asStateFlow()

    private val _activeOrder = MutableStateFlow<DeliveryOrder?>(null)
    val activeOrder: StateFlow<DeliveryOrder?> = _activeOrder.asStateFlow()

    private val _completedOrders = MutableStateFlow<List<DeliveryOrder>>(
        listOf(
            DeliveryOrder(
                id = "GAS-8930",
                customerName = "Mercy Chebet",
                customerPhone = "+254 721 112 233",
                deliveryAddress = "Hospital Rd near Molo Sub-County Hospital",
                landmarkNotes = "Green gate, Call when arrived",
                cylinderDetail = "6kg K-Gas Refill",
                orderAmount = 1200.0,
                deliveryFeePayout = 200.0,
                paymentMode = "M-Pesa STK (Paid)",
                status = DeliveryOrderStatus.DELIVERED
            ),
            DeliveryOrder(
                id = "GAS-8928",
                customerName = "David Mwangi",
                customerPhone = "+254 733 445 566",
                deliveryAddress = "Turi Link Road, St. Andrews Area",
                landmarkNotes = "Grey stone bungalow",
                cylinderDetail = "13kg TotalEnergies Complete Set",
                orderAmount = 6500.0,
                deliveryFeePayout = 350.0,
                paymentMode = "M-Pesa STK (Paid)",
                status = DeliveryOrderStatus.DELIVERED
            )
        )
    )
    val completedOrders: StateFlow<List<DeliveryOrder>> = _completedOrders.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        RiderApiClient.init(context)

        val prefs = context.getSharedPreferences("reign_rider_prefs", Context.MODE_PRIVATE)
        val savedId = prefs.getString(PREFS_KEY_RIDER_ID, null)
        val loggedIn = prefs.getBoolean(PREFS_KEY_IS_LOGGED_IN, false)
        if (!savedId.isNullOrBlank() && loggedIn) {
            _riderProfile.update { it.copy(id = savedId) }
            _isLoggedIn.value = true
            syncWithBackend()
            startPeriodicPolling()
        } else {
            // First install or logged out: REQUIRE LOGIN OR SIGNUP
            _riderProfile.update { it.copy(id = "") }
            _isLoggedIn.value = false
            _incomingOrder.value = null
        }
    }

    suspend fun registerRider(
        name: String,
        phone: String,
        password: String,
        vehiclePlate: String,
        vehicleType: String,
        nationalId: String,
        depotBase: String
    ): Result<RiderProfile> = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("name", name.trim())
                put("phone", phone.trim())
                put("password", password.trim())
                put("vehiclePlate", vehiclePlate.trim())
                put("vehicleType", vehicleType.trim())
                put("nationalId", nationalId.trim())
                put("depotBase", depotBase.trim())
            }
            val res = RiderApiClient.post("/rider/register", json.toString())
            if (res.isSuccess) {
                val root = JSONObject(res.getOrThrow())
                if (root.optBoolean("success", false)) {
                    val rObj = root.optJSONObject("rider")
                    if (rObj != null) {
                        val newProfile = parseRiderObject(rObj)
                        _riderProfile.value = newProfile
                        _isLoggedIn.value = true
                        saveAuthSession(newProfile.id)
                        syncWithBackend()
                        startPeriodicPolling()
                        return@withContext Result.success(newProfile)
                    }
                }
                Result.failure(Exception(root.optString("error", "Registration failed")))
            } else {
                Result.failure(res.exceptionOrNull() ?: Exception("Network error during registration"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginRider(identifier: String, password: String): Result<RiderProfile> = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("identifier", identifier.trim())
                put("password", password.trim())
            }
            val res = RiderApiClient.post("/rider/login", json.toString())
            if (res.isSuccess) {
                val root = JSONObject(res.getOrThrow())
                if (root.optBoolean("success", false)) {
                    val rObj = root.optJSONObject("rider")
                    if (rObj != null) {
                        val profile = parseRiderObject(rObj)
                        _riderProfile.value = profile
                        _isLoggedIn.value = true
                        saveAuthSession(profile.id)
                        syncWithBackend()
                        startPeriodicPolling()
                        return@withContext Result.success(profile)
                    }
                }
                Result.failure(Exception(root.optString("error", "Login failed")))
            } else {
                Result.failure(res.exceptionOrNull() ?: Exception("Invalid rider credentials"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        _isLoggedIn.value = false
        pollingJob?.cancel()
        lastAlertedOrderId = null
        appContext?.let { ctx ->
            val prefs = ctx.getSharedPreferences("reign_rider_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean(PREFS_KEY_IS_LOGGED_IN, false).apply()
        }
    }

    private fun saveAuthSession(riderId: String) {
        appContext?.let { ctx ->
            val prefs = ctx.getSharedPreferences("reign_rider_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putString(PREFS_KEY_RIDER_ID, riderId)
                .putBoolean(PREFS_KEY_IS_LOGGED_IN, true)
                .apply()
        }
    }

    private fun parseRiderObject(obj: JSONObject): RiderProfile {
        return RiderProfile(
            id = obj.optString("riderId", obj.optString("id", DEFAULT_RIDER_ID)),
            name = obj.optString("name", "Reign Rider"),
            phone = obj.optString("phone", ""),
            email = obj.optString("email", ""),
            vehicleReg = obj.optString("vehiclePlate", "KMDF 492X"),
            vehicleType = obj.optString("vehicleType", "Motorcycle"),
            nationalId = obj.optString("nationalId", ""),
            depotBase = obj.optString("depotBase", "Molo Central Depot"),
            rating = obj.optDouble("rating", 5.0),
            completedTripsToday = obj.optInt("completedTrips", 0),
            todayEarningsKsh = obj.optDouble("todayEarnings", 0.0),
            isOnline = obj.optBoolean("isOnline", true)
        )
    }

    fun syncWithBackend() {
        val riderId = _riderProfile.value.id
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 1. Fetch Profile
                val profRes = RiderApiClient.get("/rider/profile?riderId=$riderId")
                if (profRes.isSuccess) {
                    val root = JSONObject(profRes.getOrThrow())
                    val riderObj = root.optJSONObject("rider")
                    if (riderObj != null) {
                        _riderProfile.update {
                            parseRiderObject(riderObj)
                        }
                    }
                }

                // 2. Fetch Orders
                val ordRes = RiderApiClient.get("/rider/orders?riderId=$riderId")
                if (ordRes.isSuccess) {
                    val root = JSONObject(ordRes.getOrThrow())
                    val arr = root.optJSONArray("orders") ?: JSONArray()
                    if (arr.length() > 0) {
                        val first = arr.getJSONObject(0)
                        val orderId = first.optString("orderId", "GAS-101")
                        val riderStatus = first.optString("riderStatus", "INCOMING")
                        val order = DeliveryOrder(
                            id = orderId,
                            customerName = first.optString("customerName", "Customer"),
                            customerPhone = first.optString("customerPhone", "+254 700 000 000"),
                            pickupLocation = first.optString("pickupLocation", "Reign Central Gas Depot"),
                            deliveryAddress = first.optString("deliveryAddress", "Molo Posta Road"),
                            landmarkNotes = first.optString("landmarkNotes", "Delivery Order"),
                            cylinderDetail = first.optString("cylinderDetail", "6kg Refill"),
                            orderAmount = first.optDouble("orderAmount", 2800.0),
                            deliveryFeePayout = first.optDouble("deliveryFeePayout", first.optDouble("riderFee", 200.0)),
                            paymentMode = first.optString("paymentMode", "M-Pesa STK"),
                            distanceKm = 1.4,
                            estimatedMinutes = 15,
                            scheduledSlot = first.optString("scheduledSlot", "⚡ Express Now"),
                            customerLat = first.optDouble("customerLat", -0.2472),
                            customerLng = first.optDouble("customerLng", 35.7330),
                            returnEmptyCylinder = first.optBoolean("returnEmptyCylinder", false),
                            collectCash = first.optBoolean("collectCash", false),
                            cashAmountToCollect = first.optDouble("cashAmountToCollect", 0.0)
                        )

                        if (riderStatus in listOf("INCOMING", "ACCEPTED")) {
                            if (lastAlertedOrderId != orderId) {
                                lastAlertedOrderId = orderId
                                appContext?.let { ctx ->
                                    RiderNotificationHelper.showDeliveryAssignment(
                                        context = ctx,
                                        orderId = orderId,
                                        customer = order.customerName,
                                        destination = order.deliveryAddress,
                                        payoutKsh = order.deliveryFeePayout
                                    )
                                }
                            }
                        }

                        if (riderStatus == "INCOMING") {
                            _incomingOrder.value = order
                        } else if (riderStatus in listOf("ACCEPTED", "PICKED_UP", "ARRIVED")) {
                            _activeOrder.value = order.copy(
                                status = when (riderStatus) {
                                    "PICKED_UP" -> DeliveryOrderStatus.PICKED_UP
                                    "ARRIVED" -> DeliveryOrderStatus.ARRIVED
                                    else -> DeliveryOrderStatus.ACCEPTED
                                }
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("RiderOrderRepository", "Backend sync deferred: ${e.message}")
            }
        }
    }

    fun startPeriodicPolling() {
        pollingJob?.cancel()
        pollingJob = CoroutineScope(Dispatchers.IO).launch {
            while (true) {
                delay(15000)
                if (_isLoggedIn.value && _riderProfile.value.id.isNotBlank()) {
                    syncWithBackend()
                }
            }
        }
    }

    fun toggleDutyStatus() {
        val newStatus = !_riderProfile.value.isOnline
        _riderProfile.update { it.copy(isOnline = newStatus) }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val json = JSONObject().apply {
                    put("isOnline", newStatus)
                }
                RiderApiClient.put("/rider/profile?riderId=${_riderProfile.value.id}", json.toString())
            } catch (e: Exception) {
                Log.w("RiderOrderRepository", "Online status deferred: ${e.message}")
            }
        }
    }

    fun acceptIncomingOrder() {
        val incoming = _incomingOrder.value ?: return
        val accepted = incoming.copy(status = DeliveryOrderStatus.ACCEPTED)
        _activeOrder.value = accepted
        _incomingOrder.value = null

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val json = JSONObject().apply {
                    put("riderId", _riderProfile.value.id)
                }
                RiderApiClient.post("/rider/orders/${incoming.id}/accept", json.toString())
            } catch (e: Exception) {
                Log.w("RiderOrderRepository", "Accept order deferred: ${e.message}")
            }
        }
    }

    fun declineIncomingOrder() {
        _incomingOrder.value = null
    }

    fun markPickedUpFromDepot() {
        val current = _activeOrder.value ?: return
        _activeOrder.update { it?.copy(status = DeliveryOrderStatus.PICKED_UP) }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val json = JSONObject().apply {
                    put("riderStatus", "PICKED_UP")
                }
                RiderApiClient.post("/rider/orders/${current.id}/status", json.toString())
            } catch (e: Exception) {
                Log.w("RiderOrderRepository", "Status PICKED_UP deferred: ${e.message}")
            }
        }
    }

    fun markArrivedAtDoorstep() {
        val current = _activeOrder.value ?: return
        _activeOrder.update { it?.copy(status = DeliveryOrderStatus.ARRIVED) }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val json = JSONObject().apply {
                    put("riderStatus", "ARRIVED")
                }
                RiderApiClient.post("/rider/orders/${current.id}/status", json.toString())
            } catch (e: Exception) {
                Log.w("RiderOrderRepository", "Status ARRIVED deferred: ${e.message}")
            }
        }
    }

    fun completeDelivery(proofUri: String? = null) {
        val current = _activeOrder.value ?: return
        val completed = current.copy(
            status = DeliveryOrderStatus.DELIVERED,
            proofOfDeliveryUri = proofUri
        )
        _completedOrders.update { listOf(completed) + it }
        _activeOrder.value = null

        // Increment earnings
        _riderProfile.update {
            it.copy(
                completedTripsToday = it.completedTripsToday + 1,
                todayEarningsKsh = it.todayEarningsKsh + completed.deliveryFeePayout
            )
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val json = JSONObject().apply {
                    put("riderStatus", "DELIVERED")
                    if (proofUri != null) put("proofOfDeliveryUri", proofUri)
                }
                RiderApiClient.post("/rider/orders/${current.id}/status", json.toString())
            } catch (e: Exception) {
                Log.w("RiderOrderRepository", "Complete delivery deferred: ${e.message}")
            }
        }
    }

    fun simulateNewIncomingOrder() {
        _incomingOrder.value = DeliveryOrder(
            id = "REG-GAS-${(1000..9999).random()}",
            customerName = listOf("Faith Wanjiru", "Dennis Kiprono", "Grace Muthoni", "Collins Omondi").random(),
            customerPhone = "+254 7${(10..99).random()} ${(100..999).random()} ${(100..999).random()}",
            deliveryAddress = listOf(
                "Molo Posta Rd, Opposite Chemist",
                "Elburgon Highway Junction, Molo",
                "Molo Market Bus Park Stage",
                "Turi Link Rd, Near Academy"
            ).random(),
            landmarkNotes = "Please test anti-tamper seal before installation",
            cylinderDetail = listOf("13kg ProGas Refill", "6kg K-Gas Refill", "13kg TotalEnergies Complete Set").random(),
            orderAmount = listOf(1200.0, 2800.0, 6500.0).random(),
            deliveryFeePayout = listOf(200.0, 250.0, 300.0).random(),
            paymentMode = listOf("Cash on Delivery (Exact Note)", "M-Pesa STK (Verified)").random(),
            distanceKm = 1.8,
            estimatedMinutes = 16
        )
    }
}
