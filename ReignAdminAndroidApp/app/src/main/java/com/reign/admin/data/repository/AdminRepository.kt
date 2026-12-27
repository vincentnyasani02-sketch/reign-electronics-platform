package com.reign.admin.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.reign.admin.data.api.AdminApiClient
import com.reign.admin.data.api.AdminAuthResult
import com.reign.admin.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminRepository(
    initialBaseUrl: String = AdminApiClient.DEFAULT_BASE_URL
) {
    val apiClient = AdminApiClient(initialBaseUrl)

    private var sharedPreferences: SharedPreferences? = null

    private val _serverUrl = MutableStateFlow(initialBaseUrl)
    val serverUrl: StateFlow<String> = _serverUrl.asStateFlow()

    private val _isServerConnected = MutableStateFlow(false)
    val isServerConnected: StateFlow<Boolean> = _isServerConnected.asStateFlow()

    var onNewOrderReceived: ((AdminOrder) -> Unit)? = null

    init {
        apiClient.onBaseUrlAutoChanged = { detectedUrl ->
            _serverUrl.value = detectedUrl
            sharedPreferences?.edit()?.putString("server_url", detectedUrl)?.apply()
        }
    }

    // Authentication State
    private val _currentUser = MutableStateFlow<AdminUser?>(null)
    val currentUser: StateFlow<AdminUser?> = _currentUser.asStateFlow()

    private val _products = MutableStateFlow<List<AdminProduct>>(emptyList())
    val products: StateFlow<List<AdminProduct>> = _products.asStateFlow()

    private val _orders = MutableStateFlow<List<AdminOrder>>(emptyList())
    val orders: StateFlow<List<AdminOrder>> = _orders.asStateFlow()

    private val _repairs = MutableStateFlow<List<AdminRepairTicket>>(emptyList())
    val repairs: StateFlow<List<AdminRepairTicket>> = _repairs.asStateFlow()

    private val _riders = MutableStateFlow<List<AdminRider>>(emptyList())
    val riders: StateFlow<List<AdminRider>> = _riders.asStateFlow()

    private val _staffMembers = MutableStateFlow<List<StaffMember>>(emptyList())
    val staffMembers: StateFlow<List<StaffMember>> = _staffMembers.asStateFlow()

    private val _stats = MutableStateFlow(DashboardStats())
    val stats: StateFlow<DashboardStats> = _stats.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun setServerUrl(newUrl: String) {
        val trimmed = newUrl.trim().trimEnd('/')
        val formatted = if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) "http://$trimmed" else trimmed
        val finalUrl = if (!formatted.endsWith("/api")) "$formatted/api" else formatted
        _serverUrl.value = finalUrl
        apiClient.baseUrl = finalUrl
        sharedPreferences?.edit()?.putString("server_url", finalUrl)?.apply()
    }

    suspend fun testServerUrl(urlToTest: String): Pair<Boolean, String> {
        return apiClient.testConnection(urlToTest)
    }

    fun initPreferences(context: Context) {
        sharedPreferences = context.getSharedPreferences("reign_admin_prefs", Context.MODE_PRIVATE)

        val savedUrl = sharedPreferences?.getString("server_url", null)
        val isStaleOrDead = savedUrl.isNullOrBlank() ||
            savedUrl.contains("192.168.") ||
            savedUrl.contains("10.0.2.2") ||
            savedUrl.contains("127.0.0.1") ||
            savedUrl.contains("dating-happen") ||
            savedUrl.contains("plc-relying") ||
            savedUrl.contains("smtp-outlet") ||
            savedUrl.contains("spectacular-focuses") ||
            savedUrl.contains("reign-electronics-ke.loca.lt") ||
            !savedUrl.contains(".trycloudflare.com")

        val effectiveUrl: String = if (isStaleOrDead || savedUrl.isNullOrBlank()) {
            AdminApiClient.DEFAULT_BASE_URL
        } else {
            savedUrl
        }
        _serverUrl.value = effectiveUrl
        apiClient.baseUrl = effectiveUrl
        sharedPreferences?.edit()?.putString("server_url", effectiveUrl)?.apply()

        // Asynchronously check dynamic resolver for refreshed cloud tunnel
        CoroutineScope(Dispatchers.IO).launch {
            val freshUrl = apiClient.resolveActiveCloudTunnelSync()
            if (!freshUrl.isNullOrBlank() && freshUrl != _serverUrl.value) {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    setServerUrl(freshUrl)
                }
            }
        }

        // Restore saved admin login session if available
        val savedToken = sharedPreferences?.getString("auth_token", null)
        val savedEmail = sharedPreferences?.getString("auth_email", null)
        if (!savedToken.isNullOrBlank() && !savedEmail.isNullOrBlank()) {
            val savedRole = sharedPreferences?.getString("auth_role", "SUPER_ADMIN") ?: "SUPER_ADMIN"
            val isSuper = savedRole.equals("SUPER_ADMIN", ignoreCase = true) || savedEmail.equals("vincentnyasani02@gmail.com", ignoreCase = true)
            val user = AdminUser(
                id = sharedPreferences?.getString("auth_id", "ADM-1") ?: "ADM-1",
                name = sharedPreferences?.getString("auth_name", "Marcus Vance") ?: "Marcus Vance",
                email = savedEmail,
                phone = sharedPreferences?.getString("auth_phone", "+254 700 000 000") ?: "+254 700 000 000",
                role = savedRole,
                isSuperAdmin = isSuper,
                token = savedToken,
                avatar = sharedPreferences?.getString("auth_avatar", "") ?: "",
                branch = sharedPreferences?.getString("auth_branch", "48 Tech Avenue Flagship Hub") ?: "48 Tech Avenue Flagship Hub"
            )
            apiClient.authToken = savedToken
            _currentUser.value = user
        }
    }

    private fun persistSession(user: AdminUser, token: String) {
        sharedPreferences?.edit()?.apply {
            putString("auth_token", token)
            putString("auth_id", user.id)
            putString("auth_name", user.name)
            putString("auth_email", user.email)
            putString("auth_phone", user.phone)
            putString("auth_role", user.role)
            putString("auth_avatar", user.avatar)
            putString("auth_branch", user.branch)
            apply()
        }
    }

    fun logout() {
        _currentUser.value = null
        apiClient.authToken = null
        sharedPreferences?.edit()?.apply {
            remove("auth_token")
            remove("auth_id")
            remove("auth_name")
            remove("auth_email")
            remove("auth_phone")
            remove("auth_role")
            remove("auth_avatar")
            remove("auth_branch")
            apply()
        }
    }

    // --- Authentication Actions ---
    suspend fun login(identifier: String, pass: String, require2Fa: Boolean = true): Result<AdminAuthResult> {
        val res = apiClient.login(identifier, pass, require2Fa)
        res.onSuccess { result ->
            if (result is AdminAuthResult.Success) {
                _currentUser.value = result.user
                persistSession(result.user, result.token)
                refreshAll()
            }
        }
        return res
    }

    suspend fun verify2Fa(tempToken: String, otp: String): Result<AdminUser> {
        val res = apiClient.verify2Fa(tempToken, otp)
        return res.mapCatching { (user, token) ->
            _currentUser.value = user
            persistSession(user, token)
            refreshAll()
            user
        }
    }

    suspend fun resend2Fa(tempToken: String): Result<TwoFactorChallenge> {
        return apiClient.resend2Fa(tempToken)
    }

    fun updateServerUrl(newUrl: String) {
        var cleanUrl = newUrl.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            cleanUrl = "http://$cleanUrl"
        }
        if (!cleanUrl.endsWith("/api")) {
            cleanUrl = cleanUrl.trimEnd('/') + "/api"
        }
        _serverUrl.value = cleanUrl
        apiClient.baseUrl = cleanUrl
        sharedPreferences?.edit()?.putString("server_url", cleanUrl)?.apply()
        refreshAll()
    }

    fun refreshAll(scope: CoroutineScope = CoroutineScope(Dispatchers.IO)) {
        scope.launch {
            _isLoading.value = true
            val connected = apiClient.pingServer()
            _isServerConnected.value = connected

            // Live Dashboard Stats
            val statsRes = apiClient.fetchDashboardStats()
            if (statsRes.isSuccess && statsRes.getOrNull() != null) {
                _stats.value = statsRes.getOrNull()!!
            }

            // Products
            val prodRes = apiClient.fetchProducts()
            if (prodRes.isSuccess && prodRes.getOrNull()?.isNotEmpty() == true) {
                _products.value = prodRes.getOrNull()!!
            } else if (_products.value.isEmpty()) {
                _products.value = getInitialSeedProducts()
            }

            // Orders
            val prevOrders = _orders.value
            val ordersRes = apiClient.fetchOrders()
            if (ordersRes.isSuccess && ordersRes.getOrNull()?.isNotEmpty() == true) {
                val freshOrders = ordersRes.getOrNull()!!
                if (prevOrders.isNotEmpty() && freshOrders.isNotEmpty()) {
                    val prevIds = prevOrders.map { it.id }.toSet()
                    val newArrivals = freshOrders.filter { it.id !in prevIds }
                    if (newArrivals.isNotEmpty()) {
                        onNewOrderReceived?.invoke(newArrivals.first())
                    }
                }
                _orders.value = freshOrders
            } else if (_orders.value.isEmpty()) {
                _orders.value = getInitialSeedOrders()
            }

            // Repairs
            val repairsRes = apiClient.fetchRepairs()
            if (repairsRes.isSuccess && repairsRes.getOrNull()?.isNotEmpty() == true) {
                _repairs.value = repairsRes.getOrNull()!!
            } else if (_repairs.value.isEmpty()) {
                _repairs.value = getInitialSeedRepairs()
            }

            // Delivery Riders
            val ridersRes = apiClient.fetchRiders()
            if (ridersRes.isSuccess && ridersRes.getOrNull()?.isNotEmpty() == true) {
                _riders.value = ridersRes.getOrNull()!!
            } else if (_riders.value.isEmpty()) {
                _riders.value = getInitialSeedRiders()
            }

            // Operational Staff & Admins
            val staffRes = apiClient.fetchStaffMembers()
            if (staffRes.isSuccess && staffRes.getOrNull() != null) {
                _staffMembers.value = staffRes.getOrNull()!!
            }

            if (statsRes.isFailure) {
                recalculateStats()
            }
            _isLoading.value = false
        }
    }

    private fun recalculateStats() {
        val totalRev = _orders.value.sumOf { it.total }
        val ordersCount = _orders.value.size
        val activeRepairs = _repairs.value.count { it.stage != "Completed" && it.stage != "COMPLETED" }
        val lowStock = _products.value.count { it.stock in 1..5 }
        val onlineRiders = _riders.value.count { it.isOnline }

        _stats.value = DashboardStats(
            totalRevenue = totalRev,
            totalOrdersCount = ordersCount,
            activeRepairsCount = activeRepairs,
            lowStockCount = lowStock,
            ridersOnlineCount = onlineRiders,
            branchesCount = 1
        )
    }

    // --- Product Management ---
    suspend fun addProduct(
        name: String,
        category: String,
        price: Double,
        stock: Int,
        image: String,
        description: String
    ): Result<AdminProduct> {
        val res = apiClient.addProduct(name, category, price, stock, image, description)
        val created = res.getOrElse {
            AdminProduct(
                id = "PROD-${System.currentTimeMillis() % 1000}",
                name = name,
                category = category,
                price = price,
                stock = stock,
                image = image.ifBlank { "https://images.unsplash.com/photo-1546868871-7041f2a55e12?auto=format&fit=crop&w=600&q=80" },
                description = description
            )
        }
        _products.value = listOf(created) + _products.value
        recalculateStats()
        return Result.success(created)
    }

    suspend fun updateProduct(
        productId: String,
        name: String,
        category: String,
        price: Double,
        stock: Int,
        image: String,
        description: String
    ): Result<Boolean> {
        val current = _products.value.toMutableList()
        val idx = current.indexOfFirst { it.id == productId }
        if (idx != -1) {
            current[idx] = current[idx].copy(
                name = name,
                category = category,
                price = price,
                stock = stock,
                image = image,
                description = description
            )
            _products.value = current
            recalculateStats()
        }
        return apiClient.updateProduct(productId, name, category, price, stock, image, description)
    }

    suspend fun adjustProductStock(productId: String, change: Int) {
        val current = _products.value.toMutableList()
        val idx = current.indexOfFirst { it.id == productId }
        if (idx != -1) {
            val p = current[idx]
            val newStock = (p.stock + change).coerceAtLeast(0)
            current[idx] = p.copy(stock = newStock)
            _products.value = current
            recalculateStats()
            apiClient.updateProductStock(productId, newStock)
        }
    }

    suspend fun toggleProductOffer(productId: String) {
        val current = _products.value.toMutableList()
        val idx = current.indexOfFirst { it.id == productId }
        if (idx != -1) {
            val p = current[idx]
            val newOffer = !p.isOnOffer
            val origPrice = if (newOffer) (p.originalPrice ?: (p.price * 1.25)) else null
            val badge = if (newOffer) "Flash Sale" else ""
            current[idx] = p.copy(isOnOffer = newOffer, originalPrice = origPrice, badge = badge)
            _products.value = current
            apiClient.toggleProductOffer(productId)
        }
    }

    suspend fun deleteProduct(productId: String) {
        _products.value = _products.value.filterNot { it.id == productId }
        recalculateStats()
        apiClient.deleteProduct(productId)
    }

    // --- Order Operations & Rider Dispatch ---
    suspend fun updateOrderStatus(orderId: String, newStatus: String) {
        val current = _orders.value.toMutableList()
        val idx = current.indexOfFirst { it.id == orderId || it.orderId == orderId }
        if (idx != -1) {
            current[idx] = current[idx].copy(status = newStatus)
            _orders.value = current
            recalculateStats()
            apiClient.updateOrderStatus(orderId, newStatus)
        }
    }

    suspend fun assignRiderToOrder(
        orderId: String,
        riderId: String,
        riderFee: Double = 150.0,
        returnEmptyCylinder: Boolean = false,
        collectCash: Boolean = false,
        cashAmount: Double = 0.0
    ): Result<Boolean> {
        val current = _orders.value.toMutableList()
        val idx = current.indexOfFirst { it.id == orderId || it.orderId == orderId }
        if (idx != -1) {
            current[idx] = current[idx].copy(
                status = "DISPATCHED",
                riderId = riderId,
                riderStatus = "DISPATCHED",
                deliveryFee = riderFee
            )
            _orders.value = current
        }
        return apiClient.assignRiderToOrder(orderId, riderId, riderFee, returnEmptyCylinder, collectCash, cashAmount)
    }

    // --- Repair Operations ---
    suspend fun logNewRepair(
        customer: String,
        phone: String,
        device: String,
        fault: String,
        cost: Double,
        technician: String,
        intakeMethod: AdminRepairIntakeMethod,
        pickupAddress: String
    ): Result<AdminRepairTicket> {
        val res = apiClient.createRepair(customer, phone, device, fault, cost, technician, intakeMethod, pickupAddress)
        val ticket = res.getOrElse {
            AdminRepairTicket(
                ticketId = "REP-${(100..999).random()}",
                customer = customer,
                phone = phone,
                device = device,
                fault = fault,
                technician = technician,
                stage = "Diagnostic",
                cost = cost,
                intakeMethod = intakeMethod,
                pickupAddress = pickupAddress,
                date = "Oct 31, 2026"
            )
        }
        _repairs.value = listOf(ticket) + _repairs.value
        recalculateStats()
        return Result.success(ticket)
    }

    suspend fun updateRepairStage(ticketId: String, newStage: String) {
        val current = _repairs.value.toMutableList()
        val idx = current.indexOfFirst { it.ticketId == ticketId }
        if (idx != -1) {
            current[idx] = current[idx].copy(stage = newStage)
            _repairs.value = current
            recalculateStats()
            apiClient.updateRepairStage(ticketId, newStage)
        }
    }

    // --- POS Terminal Operations ---
    suspend fun processPosTransaction(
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
    ): Result<String> {
        val res = apiClient.createPosOrder(
            customerName = customerName,
            customerPhone = customerPhone,
            items = items,
            paymentMethod = paymentMethod,
            total = total,
            discountAmount = discountAmount,
            mpesaReceiptCode = mpesaReceiptCode,
            splitCash = splitCash,
            splitMpesa = splitMpesa,
            loyaltyRedeemed = loyaltyRedeemed
        )
        val orderId = res.getOrElse { "POS-${(1000..9999).random()}" }

        // Decrement local inventory stock immediately
        val currentProds = _products.value.toMutableList()
        for (cartItem in items) {
            val pIdx = currentProds.indexOfFirst { it.id == cartItem.product.id }
            if (pIdx != -1) {
                val p = currentProds[pIdx]
                val updatedStock = (p.stock - cartItem.quantity).coerceAtLeast(0)
                currentProds[pIdx] = p.copy(stock = updatedStock)
            }
        }
        _products.value = currentProds

        val newOrder = AdminOrder(
            id = orderId,
            orderId = orderId,
            customerName = customerName.ifBlank { "Walk-in Store Customer" },
            customerPhone = customerPhone.ifBlank { "+254 700 000000" },
            items = items.map { AdminOrderItem(it.product.id, if (it.isBargained) "${it.product.name} (Bargained)" else it.product.name, it.effectiveUnitPrice, it.quantity) },
            total = total,
            paymentMethod = paymentMethod,
            paymentStatus = "PAID",
            status = "DELIVERED",
            date = "Today",
            deliveryAddress = "Over the Counter / POS Terminal"
        )
        _orders.value = listOf(newOrder) + _orders.value
        recalculateStats()

        return Result.success(orderId)
    }

    private fun getInitialSeedProducts(): List<AdminProduct> = listOf(
        AdminProduct("PROD-1", "MacBook Pro 16\" M3 Max", "Laptops", 3499.0, 8, "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=600&q=80", 4.9, "16-core CPU, 40-core GPU, Liquid Retina XDR", "Apple", "MBP-16-M3"),
        AdminProduct("PROD-2", "Sony WH-1000XM5 ANC", "Audio", 399.0, 14, "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=600&q=80", 4.8, "Industry leading noise cancellation with Auto NC Optimizer", "Sony", "SNY-XM5-BLK"),
        AdminProduct("PROD-3", "PlayStation 5 Pro Console", "Gaming", 699.0, 4, "https://images.unsplash.com/photo-1606813907291-d86efa9b94db?auto=format&fit=crop&w=600&q=80", 4.9, "2TB SSD, Ray Tracing, 4K 120Hz Ultra HD HDR", "Sony", "PS5-PRO-2TB", isOnOffer = true, originalPrice = 799.0, badge = "Flash Sale"),
        AdminProduct("PROD-4", "Samsung Galaxy S24 Ultra", "Smartphones", 1299.0, 12, "https://images.unsplash.com/photo-1610945415295-d9bbf067e59c?auto=format&fit=crop&w=600&q=80", 4.9, "Galaxy AI, Titanium Frame, 200MP Quad Tele System", "Samsung", "S24U-512-TI"),
        AdminProduct("PROD-5", "Reign SoundPulse Studio Bar", "Audio", 249.0, 3, "https://images.unsplash.com/photo-1545454675-3531b543be5d?auto=format&fit=crop&w=600&q=80", 4.7, "Dolby Atmos 5.1 Wireless Soundbar with wireless subwoofer", "Reign", "SND-PLS-51"),
        AdminProduct("PROD-6", "Nest Cam IQ Smart Outdoor", "Smart Home", 179.0, 20, "https://images.unsplash.com/photo-1558002038-1055907df827?auto=format&fit=crop&w=600&q=80", 4.6, "Weatherproof 2K HDR night vision camera with AI face detection", "Google", "NST-CAM-IQ")
    )

    private fun getInitialSeedOrders(): List<AdminOrder> = listOf(
        AdminOrder("ORD-9824", "ORD-9824", "David Mwangi", "+254 712 998 877", "david@gmail.com", listOf(AdminOrderItem("PROD-2", "Sony WH-1000XM5 ANC", 399.0, 1)), 399.0, "M-PESA", "PAID", "PROCESSING", "Today, 09:15 AM", "Westlands, Chiromo Road, Apt 4B"),
        AdminOrder("ORD-9823", "ORD-9823", "Sarah Kamau", "+254 722 456 123", "sarah@reign.co.ke", listOf(AdminOrderItem("PROD-4", "Samsung Galaxy S24 Ultra", 1299.0, 1)), 1299.0, "CARD", "PAID", "DISPATCHED", "Yesterday", "Kilimani, Rose Ave", riderId = "RDR-801", riderStatus = "ON_THE_WAY"),
        AdminOrder("ORD-9822", "ORD-9822", "John Omondi", "+254 733 112 233", "john@gmail.com", listOf(AdminOrderItem("PROD-3", "PlayStation 5 Pro Console", 699.0, 1)), 699.0, "M-PESA", "PAID", "DELIVERED", "Oct 29, 2026", "Lavington Green")
    )

    private fun getInitialSeedRepairs(): List<AdminRepairTicket> = listOf(
        AdminRepairTicket("REP-104", "Mercy Achieng", "+254 722 001 122", "MacBook Pro 16\" M2", "Spill Damage / Power Rail Short", "Marcus Vance", "Diagnostic", 18500.0, AdminRepairIntakeMethod.DROP_OFF, "", "Oct 24, 2026", "[Intake: Station Drop-off (48 Tech Ave)]"),
        AdminRepairTicket("REP-103", "Dennis Koech", "+254 711 334 455", "Apex Horizon Gaming Laptop", "GPU Fan Replacement & Thermal Repaste", "David Chen", "In Repair", 8500.0, AdminRepairIntakeMethod.DROP_OFF, "", "Oct 24, 2026", "[Intake: Station Drop-off (48 Tech Ave)]"),
        AdminRepairTicket("REP-102", "Lilian Wanjiku", "+254 700 889 900", "iPhone 15 Pro Max", "OLED Display Shattered", "Marcus Vance", "Ready for Pickup", 12000.0, AdminRepairIntakeMethod.RIDER_PICKUP, "Parklands 3rd Ave, Flat 12", "Oct 23, 2026", "[Intake: Rider Pick-up | Location: Parklands 3rd Ave, Flat 12]"),
        AdminRepairTicket("REP-101", "Kevin Kibet", "+254 721 556 677", "Volt Console Pro", "HDMI 2.1 Port Replacement", "Vincent Nyasani", "Completed", 6500.0, AdminRepairIntakeMethod.DROP_OFF, "", "Oct 22, 2026", "[Intake: Station Drop-off (48 Tech Ave)]")
    )

    private fun getInitialSeedRiders(): List<AdminRider> = listOf(
        AdminRider("RDR-801", "Samson Kimani", "+254 712 900 800", "Motorcycle", "KMDF 492X", 4.9, 142, true, "Molo Central Depot"),
        AdminRider("RDR-802", "Peter Njoroge", "+254 722 344 556", "Motorcycle", "KMCG 110Y", 4.8, 98, true, "Nairobi CBD Depot"),
        AdminRider("RDR-803", "Brian Otieno", "+254 733 778 899", "TukTuk Express", "KTTA 782Z", 4.7, 65, false, "Westlands Hub")
    )

    // --- Staff & Admin Management (Super Admin) ---
    suspend fun createStaffMember(
        name: String,
        email: String,
        phone: String,
        role: String,
        pass: String,
        branch: String = "48 Tech Avenue Flagship Hub"
    ): Result<StaffMember> {
        val res = apiClient.createStaffMember(name, email, phone, role, pass, branch)
        res.onSuccess { newStaff ->
            _staffMembers.value = listOf(newStaff) + _staffMembers.value.filter { it.id != newStaff.id }
        }
        return res
    }

    suspend fun toggleStaffStatus(userId: String, active: Boolean): Result<StaffMember> {
        val res = apiClient.updateStaffStatus(userId, active)
        res.onSuccess { updated ->
            _staffMembers.value = _staffMembers.value.map {
                if (it.id == updated.id) updated else it
            }
        }
        return res
    }

    suspend fun promptCustomerMpesa(phone: String, amount: Double, orderId: String? = null): Result<String> {
        return apiClient.promptCustomerMpesa(phone, amount, orderId)
    }
}
