package com.reign.electronics.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reign.electronics.data.model.CartItem
import com.reign.electronics.data.model.Product
import com.reign.electronics.data.model.RepairIntakeMethod
import com.reign.electronics.data.model.RepairTicket
import com.reign.electronics.data.model.User
import com.reign.electronics.data.network.ApiClient
import com.reign.electronics.data.repository.AuthRepository
import com.reign.electronics.data.repository.ProductRepository
import com.reign.electronics.data.repository.RepairRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MainViewModel : ViewModel() {

    val categories = ProductRepository.categories
    val userProfile: StateFlow<User> = AuthRepository.currentUser
    val lpgImages: StateFlow<Map<String, String>> = ProductRepository.lpgCylinderImages

    private val _selectedCategory = MutableStateFlow("all")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val liveProductsList: StateFlow<List<Product>> = ProductRepository.liveProducts

    val filteredProducts: StateFlow<List<Product>> = combine(
        ProductRepository.liveProducts,
        _selectedCategory,
        _searchQuery
    ) { products, category, query ->
        products.filter { product ->
            val matchesCategory = (category == "all" || product.category.equals(category, ignoreCase = true))
            val matchesQuery = query.isBlank() ||
                    product.title.contains(query, ignoreCase = true) ||
                    product.category.contains(query, ignoreCase = true) ||
                    product.shortDescription.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProductRepository.getAllProducts())

    // Cart Management (Initialized EMPTY for fresh downloads)
    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    val cartTotal: StateFlow<Double> = _cartItems.combine(_cartItems) { items, _ ->
        items.sumOf { it.totalPrice }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartCount: StateFlow<Int> = _cartItems.combine(_cartItems) { items, _ ->
        items.sumOf { it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Wishlist (Initialized empty)
    private val _wishlistIds = MutableStateFlow<Set<String>>(emptySet())
    val wishlistIds: StateFlow<Set<String>> = _wishlistIds.asStateFlow()

    // Repairs
    private val _repairTickets = MutableStateFlow(RepairRepository.getUserTickets())
    val repairTickets: StateFlow<List<RepairTicket>> = _repairTickets.asStateFlow()

    private val _searchedTicket = MutableStateFlow<RepairTicket?>(null)
    val searchedTicket: StateFlow<RepairTicket?> = _searchedTicket.asStateFlow()

    // Toast/Snackbar notifications
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Real-Time Store Sync State
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncedTime = MutableStateFlow("Live")
    val lastSyncedTime: StateFlow<String> = _lastSyncedTime.asStateFlow()

    // Real-Time Network Connectivity (Jumia-style offline tracking)
    val isOnline: StateFlow<Boolean> = com.reign.electronics.util.NetworkMonitor.isOnline

    init {
        // Initial Cart Sync
        viewModelScope.launch(Dispatchers.IO) {
            val user = userProfile.value
            if (user.isLoggedIn && user.id.isNotBlank()) {
                fetchCartFromBackend(user.id)
            }
        }

        // Automatic sync when device connects to internet
        viewModelScope.launch {
            isOnline.collect { online ->
                if (online) {
                    syncAll(showFeedback = false)
                }
            }
        }

        // Heartbeat periodic auto-sync every 20 seconds (when online)
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                kotlinx.coroutines.delay(20000)
                try {
                    if (com.reign.electronics.util.NetworkMonitor.isCurrentlyOnline()) {
                        ProductRepository.syncWithBackendAsync()
                        com.reign.electronics.data.repository.AppConfigRepository.syncFromBackendAsync()
                        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                        _lastSyncedTime.value = time
                    }
                } catch (_: Exception) {}
            }
        }
    }

    fun syncAll(showFeedback: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            _isSyncing.value = true
            try {
                val pSuccess = ProductRepository.syncWithBackendAsync()
                val cSuccess = com.reign.electronics.data.repository.AppConfigRepository.syncFromBackendAsync()
                val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                _lastSyncedTime.value = time
                if (showFeedback) {
                    if (pSuccess || cSuccess) {
                        _snackbarMessage.value = "Synced latest catalog & settings (${ProductRepository.getAllProducts().size} items)"
                    } else {
                        _snackbarMessage.value = "Store sync completed ($time)"
                    }
                }
            } catch (e: Exception) {
                if (showFeedback) {
                    _snackbarMessage.value = "Sync error: ${e.message}"
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun fetchCartFromBackend(userId: String) {
        if (userId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.get("/cart?user_id=$userId")
                if (res.isSuccess) {
                    val body = res.getOrNull() ?: ""
                    val json = JSONObject(body)
                    if (json.optBoolean("success", false) && json.has("items")) {
                        val itemsArr = json.getJSONArray("items")
                        val loadedItems = mutableListOf<CartItem>()
                        for (i in 0 until itemsArr.length()) {
                            val itemObj = itemsArr.getJSONObject(i)
                            val pid = if (itemObj.has("id")) itemObj.getString("id") else itemObj.optString("productId", "PROD-${i + 1}")
                            val title = itemObj.optString("title", "Product")
                            val price = itemObj.optDouble("price", 0.0)
                            val img = if (itemObj.has("image")) itemObj.getString("image") else itemObj.optString("imageUrl", "")
                            val cat = itemObj.optString("category", "Electronics")
                            val qty = itemObj.optInt("quantity", 1)

                            val existingProd = ProductRepository.getProductById(pid)
                            val prod = existingProd ?: Product(
                                id = pid,
                                title = title,
                                category = cat,
                                price = price,
                                imageUrl = img,
                                shortDescription = title,
                                fullDescription = title
                            )
                            loadedItems.add(CartItem(product = prod, quantity = qty))
                        }
                        _cartItems.value = loadedItems
                        android.util.Log.i("MainViewModel", "Loaded ${loadedItems.size} items from PostgreSQL cart")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("MainViewModel", "Could not sync cart from backend: ${e.message}")
            }
        }
    }

    private fun syncCartToBackend() {
        val user = userProfile.value
        if (!user.isLoggedIn || user.id.isBlank()) return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val itemsArr = JSONArray()
                _cartItems.value.forEach { item ->
                    itemsArr.put(JSONObject().apply {
                        put("id", item.product.id)
                        put("productId", item.product.id)
                        put("title", item.product.title)
                        put("price", item.product.price)
                        put("image", item.product.imageUrl)
                        put("imageUrl", item.product.imageUrl)
                        put("category", item.product.category)
                        put("quantity", item.quantity)
                    })
                }
                val payload = JSONObject().apply {
                    put("userId", user.id)
                    put("user_id", user.id)
                    put("items", itemsArr)
                }
                ApiClient.post("/cart", payload.toString())
                android.util.Log.i("MainViewModel", "Synced ${_cartItems.value.size} items to PostgreSQL cart")
            } catch (e: Exception) {
                android.util.Log.w("MainViewModel", "Cart sync to backend failed: ${e.message}")
            }
        }
    }

    fun selectCategory(catId: String) {
        _selectedCategory.value = catId
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addToCart(product: Product, quantity: Int = 1) {
        val current = _cartItems.value.toMutableList()
        val existingIndex = current.indexOfFirst { it.product.id == product.id }
        if (existingIndex != -1) {
            val oldItem = current[existingIndex]
            current[existingIndex] = oldItem.copy(quantity = oldItem.quantity + quantity)
        } else {
            current.add(CartItem(product, quantity))
        }
        _cartItems.value = current
        showSnackbar("Added ${product.title} to Cart")
        syncCartToBackend()
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == productId }
        if (index != -1) {
            val item = current[index]
            val newQty = item.quantity + delta
            if (newQty <= 0) {
                current.removeAt(index)
            } else {
                current[index] = item.copy(quantity = newQty)
            }
            _cartItems.value = current
            syncCartToBackend()
        }
    }

    fun removeFromCart(productId: String) {
        val current = _cartItems.value.toMutableList()
        current.removeAll { it.product.id == productId }
        _cartItems.value = current
        showSnackbar("Item removed from cart")
        syncCartToBackend()
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        syncCartToBackend()
    }

    fun recordOrderToBackend(
        orderId: String,
        total: Double,
        paymentMethod: String,
        address: String,
        items: List<CartItem>,
        deliveryMethod: String = "Doorstep Delivery",
        deliveryFee: Double = 0.0,
        pickupStation: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val user = userProfile.value
                val itemsArr = JSONArray()
                items.forEach { item ->
                    itemsArr.put(JSONObject().apply {
                        put("productId", item.product.id)
                        put("title", item.product.title)
                        put("price", item.product.price)
                        put("quantity", item.quantity)
                    })
                }
                val hasGas = items.any { it.product.category.contains("gas", ignoreCase = true) || it.product.title.contains("Gas", ignoreCase = true) }
                val gasItem = items.firstOrNull { it.product.category.contains("gas", ignoreCase = true) || it.product.title.contains("Gas", ignoreCase = true) }

                val json = JSONObject().apply {
                    put("orderId", orderId)
                    put("userId", user.id)
                    put("customer", user.name)
                    put("customerName", user.name)
                    put("email", user.email)
                    put("phone", user.phone)
                    put("total", total)
                    put("orderAmount", total)
                    put("payment", paymentMethod)
                    put("paymentMethod", paymentMethod)
                    put("deliveryAddress", address)
                    put("deliveryMethod", deliveryMethod)
                    put("deliveryFee", deliveryFee)
                    if (!pickupStation.isNullOrBlank()) {
                        put("deliveryPoint", pickupStation)
                        put("pickupLocation", pickupStation)
                    }
                    put("items", itemsArr)
                    if (hasGas) {
                        put("orderType", "lpg_delivery")
                        put("cylinderDetail", gasItem?.product?.title ?: "Express Cooking Gas")
                        put("pickupLocation", "Reign Central Gas Depot • Posta Rd Flagship")
                        put("landmarkNotes", address)
                        put("deliveryFee", 250.0)
                        put("riderStatus", "INCOMING")
                        put("scheduledSlot", "⚡ Express Now (15-25 mins)")
                    } else {
                        put("orderType", "ecommerce")
                    }
                }
                ApiClient.post("/orders", json.toString())
            } catch (e: Exception) {
                android.util.Log.w("MainViewModel", "Order sync deferred: ${e.message}")
            }
        }
    }

    fun toggleWishlist(productId: String) {
        val current = _wishlistIds.value.toMutableSet()
        if (current.contains(productId)) {
            current.remove(productId)
            showSnackbar("Removed from Wishlist")
        } else {
            current.add(productId)
            showSnackbar("Saved to Wishlist")
        }
        _wishlistIds.value = current
    }

    fun searchRepairTicket(query: String) {
        _searchedTicket.value = RepairRepository.findTicket(query)
        if (_searchedTicket.value == null && query.isNotBlank()) {
            showSnackbar("No ticket found matching '$query'")
        }
    }

    fun bookRepair(
        name: String,
        phone: String,
        device: String,
        issue: String,
        intakeMethod: RepairIntakeMethod = RepairIntakeMethod.DROP_OFF,
        pickupAddress: String = ""
    ): RepairTicket {
        val ticket = RepairRepository.submitNewRepair(name, phone, device, issue, intakeMethod, pickupAddress)
        _repairTickets.value = RepairRepository.getUserTickets()
        showSnackbar("Repair #${ticket.ticketId} booked (${ticket.intakeMethod.badge})!")
        return ticket
    }

    suspend fun checkIdentifier(identifier: String): Result<AuthRepository.IdentifierCheckResult> {
        return AuthRepository.checkIdentifier(identifier)
    }

    suspend fun registerUser(name: String, email: String, phone: String, pass: String): Result<User> {
        val result = AuthRepository.register(name, email, phone, pass)
        if (result.isSuccess) {
            val user = result.getOrNull()
            showSnackbar("Account created! Welcome, ${user?.name}")
            user?.id?.let { fetchCartFromBackend(it) }
        }
        return result
    }

    suspend fun loginUser(emailOrPhone: String, pass: String): Result<User> {
        val result = AuthRepository.login(emailOrPhone, pass)
        if (result.isSuccess) {
            val user = result.getOrNull()
            showSnackbar("Welcome back, ${user?.name}")
            user?.id?.let { fetchCartFromBackend(it) }
        }
        return result
    }

    suspend fun loginWithOutcome(emailOrPhone: String, pass: String): AuthRepository.LoginOutcome {
        val outcome = AuthRepository.loginWithOutcome(emailOrPhone, pass)
        if (outcome is AuthRepository.LoginOutcome.Success) {
            showSnackbar("Welcome back, ${outcome.user.name}")
            fetchCartFromBackend(outcome.user.id)
        }
        return outcome
    }

    suspend fun verify2FA(tempToken: String, code: String): Result<User> {
        val res = AuthRepository.verify2FA(tempToken, code)
        if (res.isSuccess) {
            val user = res.getOrNull()
            showSnackbar("Verified! Welcome back, ${user?.name}")
            user?.id?.let { fetchCartFromBackend(it) }
        }
        return res
    }

    suspend fun resend2FA(tempToken: String): Result<String> {
        return AuthRepository.resend2FA(tempToken)
    }

    suspend fun loginWithOAuth(
        provider: String,
        token: String,
        email: String,
        name: String,
        avatarUrl: String? = null
    ): Result<User> {
        val res = AuthRepository.loginWithOAuth(provider, token, email, name, avatarUrl)
        if (res.isSuccess) {
            val user = res.getOrNull()
            showSnackbar("Signed in with ${provider.replaceFirstChar { it.uppercase() }}! Welcome, ${user?.name}")
            user?.id?.let { fetchCartFromBackend(it) }
        }
        return res
    }

    fun logoutUser() {
        AuthRepository.logout()
        _cartItems.value = emptyList()
        showSnackbar("Signed out successfully")
    }

    fun addNewProduct(product: Product) {
        ProductRepository.addProduct(product)
        showSnackbar("Published '${product.title}' to Live Catalog!")
    }

    fun deleteProduct(id: String) {
        ProductRepository.deleteProduct(id)
        showSnackbar("Product removed from catalog")
    }

    fun updateLpgCylinderImage(key: String, url: String) {
        ProductRepository.updateLpgCylinderImage(key, url)
        showSnackbar("Updated LPG Cylinder image for '$key'!")
    }

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
