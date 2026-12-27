package com.reign.admin.ui.viewmodel

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reign.admin.data.api.AdminAuthResult
import com.reign.admin.data.model.*
import com.reign.admin.data.repository.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminViewModel(
    val repository: AdminRepository = AdminRepository()
) : ViewModel() {

    val isServerConnected = repository.isServerConnected
    val serverUrl = repository.serverUrl
    val products = repository.products
    val orders = repository.orders
    val repairs = repository.repairs
    val riders = repository.riders
    val staffMembers = repository.staffMembers
    val stats = repository.stats
    val isLoading = repository.isLoading
    val currentUser = repository.currentUser

    // Authentication States
    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _active2FaChallenge = MutableStateFlow<TwoFactorChallenge?>(null)
    val active2FaChallenge: StateFlow<TwoFactorChallenge?> = _active2FaChallenge.asStateFlow()

    // UI Feedback Toast message
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // POS Cart State
    private val _posCart = MutableStateFlow<List<PosCartItem>>(emptyList())
    val posCart: StateFlow<List<PosCartItem>> = _posCart.asStateFlow()

    // POS Parked / Held Tickets
    private val _heldTickets = MutableStateFlow<List<PosHeldTicket>>(emptyList())
    val heldTickets: StateFlow<List<PosHeldTicket>> = _heldTickets.asStateFlow()

    // POS Shift Reconciliation
    private val _posShiftSummary = MutableStateFlow(
        PosShiftSummary(
            stationId = "Station #01",
            cashierName = "Staff Register",
            shiftStartedAt = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        )
    )
    val posShiftSummary: StateFlow<PosShiftSummary> = _posShiftSummary.asStateFlow()

    // Dialog & Workflow Visibility States
    val showAddProductDialog = MutableStateFlow(false)
    val showEditProductDialog = MutableStateFlow<AdminProduct?>(null)
    val showDeleteProductDialog = MutableStateFlow<AdminProduct?>(null)
    val showAddRepairDialog = MutableStateFlow(false)
    val showDispatchDialog = MutableStateFlow<AdminOrder?>(null)
    val showAddStaffDialog = MutableStateFlow(false)
    private val _staffActionInProgress = MutableStateFlow(false)
    val staffActionInProgress: StateFlow<Boolean> = _staffActionInProgress.asStateFlow()
    val posReceiptData = MutableStateFlow<Triple<String, Double, String>?>(null)
    val completedSaleDialog = MutableStateFlow<PosCompletedSale?>(null)

    // Real-Time In-App Incoming Order Alert Banner
    val newOrderAlert = MutableStateFlow<AdminOrder?>(null)

    init {
        repository.onNewOrderReceived = { freshOrder ->
            newOrderAlert.value = freshOrder
        }
    }

    fun dismissNewOrderAlert() {
        newOrderAlert.value = null
    }

    fun initContext(context: Context) {
        repository.initPreferences(context)
        repository.refreshAll(viewModelScope)
        startOrderMonitoring()
    }

    private fun startOrderMonitoring() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(20000)
                if (currentUser.value != null && isServerConnected.value) {
                    repository.refreshAll(viewModelScope)
                }
            }
        }
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun refreshAll() {
        repository.refreshAll(viewModelScope)
        showToast("Synchronizing with Reign Backend...")
    }

    fun updateServerUrl(newUrl: String) {
        repository.updateServerUrl(newUrl)
        showToast("Backend endpoint updated to: $newUrl")
    }

    // --- Authentication & 2FA Workflow ---
    fun login(
        identifier: String,
        pass: String,
        require2Fa: Boolean = true,
        onSuccess: () -> Unit
    ) {
        if (identifier.isBlank() || pass.isBlank()) {
            _authError.value = "Please enter both your staff email and password."
            return
        }

        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            val result = repository.login(identifier, pass, require2Fa)
            _isAuthenticating.value = false

            result.onSuccess { authResult ->
                when (authResult) {
                    is AdminAuthResult.Success -> {
                        showToast("Welcome back, ${authResult.user.name}!")
                        onSuccess()
                    }
                    is AdminAuthResult.Requires2Fa -> {
                        _active2FaChallenge.value = authResult.challenge
                        showToast("2-Step Verification required for staff login.")
                    }
                }
            }.onFailure { err ->
                _authError.value = err.message ?: "Authentication failed. Please verify credentials."
            }
        }
    }

    fun verify2Fa(otp: String, onSuccess: () -> Unit) {
        val challenge = _active2FaChallenge.value
        if (challenge == null) {
            _authError.value = "Verification session expired. Please sign in again."
            return
        }

        if (otp.length < 6) {
            _authError.value = "Please enter the complete 6-digit security code."
            return
        }

        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            val res = repository.verify2Fa(challenge.tempToken, otp)
            _isAuthenticating.value = false

            res.onSuccess { user ->
                _active2FaChallenge.value = null
                showToast("Identity verified! Welcome back, ${user.name}")
                onSuccess()
            }.onFailure { err ->
                _authError.value = err.message ?: "Incorrect or expired verification code."
            }
        }
    }

    fun resend2Fa() {
        val challenge = _active2FaChallenge.value ?: return
        viewModelScope.launch {
            val res = repository.resend2Fa(challenge.tempToken)
            res.onSuccess { updated ->
                _active2FaChallenge.value = updated
                showToast("Fresh 6-digit verification code dispatched!")
            }.onFailure {
                showToast("Failed to resend code: ${it.message}")
            }
        }
    }

    fun cancel2Fa() {
        _active2FaChallenge.value = null
        _authError.value = null
    }

    fun logout(onLoggedOut: () -> Unit) {
        repository.logout()
        _active2FaChallenge.value = null
        _posCart.value = emptyList()
        showToast("Signed out of administrative console.")
        onLoggedOut()
    }

    // --- Product / Inventory Operations ---
    fun addProduct(
        name: String,
        category: String,
        price: Double,
        stock: Int,
        image: String,
        description: String
    ) {
        viewModelScope.launch {
            val res = repository.addProduct(name, category, price, stock, image, description)
            if (res.isSuccess) {
                showToast("Product '${res.getOrNull()?.name}' added to inventory!")
            } else {
                showToast("Failed to save product to server.")
            }
            showAddProductDialog.value = false
        }
    }

    fun updateProduct(
        productId: String,
        name: String,
        category: String,
        price: Double,
        stock: Int,
        image: String,
        description: String
    ) {
        viewModelScope.launch {
            val res = repository.updateProduct(productId, name, category, price, stock, image, description)
            if (res.isSuccess) {
                showToast("Product updated successfully!")
            } else {
                showToast("Failed to update product.")
            }
            showEditProductDialog.value = null
        }
    }

    fun adjustStock(productId: String, change: Int) {
        viewModelScope.launch {
            repository.adjustProductStock(productId, change)
        }
    }

    fun toggleProductOffer(productId: String) {
        viewModelScope.launch {
            repository.toggleProductOffer(productId)
            showToast("Product promotion status updated!")
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
            showToast("Product removed from catalog.")
            showDeleteProductDialog.value = null
        }
    }

    // --- Order & Rider Dispatch Operations ---
    fun updateOrderStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus)
            showToast("Order #$orderId moved to $newStatus")
        }
    }

    fun assignRiderToOrder(
        orderId: String,
        riderId: String,
        riderFee: Double = 150.0,
        returnEmptyCylinder: Boolean = false,
        collectCash: Boolean = false,
        cashAmount: Double = 0.0
    ) {
        viewModelScope.launch {
            val res = repository.assignRiderToOrder(
                orderId = orderId,
                riderId = riderId,
                riderFee = riderFee,
                returnEmptyCylinder = returnEmptyCylinder,
                collectCash = collectCash,
                cashAmount = cashAmount
            )
            if (res.isSuccess) {
                showToast("Order #$orderId assigned to rider $riderId 🏍️")
            } else {
                showToast("Failed to assign rider to order.")
            }
            showDispatchDialog.value = null
        }
    }

    // --- Repair Operations ---
    fun logRepair(
        customer: String,
        phone: String,
        device: String,
        fault: String,
        cost: Double,
        technician: String,
        intakeMethod: AdminRepairIntakeMethod,
        pickupAddress: String
    ) {
        viewModelScope.launch {
            val res = repository.logNewRepair(customer, phone, device, fault, cost, technician, intakeMethod, pickupAddress)
            if (res.isSuccess) {
                val t = res.getOrNull()
                showToast("Ticket #${t?.ticketId} logged successfully (${if (intakeMethod == AdminRepairIntakeMethod.RIDER_PICKUP) "Rider Pick-up" else "Station Drop-off"})!")
            } else {
                showToast("Failed to create ticket on server.")
            }
            showAddRepairDialog.value = false
        }
    }

    fun updateRepairStage(ticketId: String, newStage: String) {
        viewModelScope.launch {
            repository.updateRepairStage(ticketId, newStage)
            showToast("Ticket #$ticketId moved to $newStage")
        }
    }

    // --- POS Operations ---
    fun addToPosCart(product: AdminProduct) {
        val current = _posCart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id }
        if (idx != -1) {
            val existing = current[idx]
            current[idx] = existing.copy(quantity = existing.quantity + 1)
        } else {
            current.add(PosCartItem(product, 1))
        }
        _posCart.value = current
    }

    fun removeFromPosCart(productId: String) {
        val current = _posCart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx != -1) {
            val existing = current[idx]
            if (existing.quantity > 1) {
                current[idx] = existing.copy(quantity = existing.quantity - 1)
            } else {
                current.removeAt(idx)
            }
            _posCart.value = current
        }
    }

    fun deleteItemFromPosCart(productId: String) {
        val current = _posCart.value.toMutableList()
        current.removeAll { it.product.id == productId }
        _posCart.value = current
    }

    // Bargaining / Price Negotiation for Walk-in Customers
    fun updateItemBargainedPrice(productId: String, agreedPrice: Double) {
        val current = _posCart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx != -1) {
            val item = current[idx]
            current[idx] = item.copy(bargainedPrice = agreedPrice.coerceAtLeast(0.0))
            _posCart.value = current
            showToast("Bargained price for '${item.product.name}' set to KSh ${agreedPrice.toInt()}")
        }
    }

    fun resetItemBargainedPrice(productId: String) {
        val current = _posCart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx != -1) {
            val item = current[idx]
            current[idx] = item.copy(bargainedPrice = null)
            _posCart.value = current
            showToast("Price reset to original store price (KSh ${item.product.price.toInt()})")
        }
    }

    fun addCustomItemToPos(title: String, price: Double, category: String = "Custom Service") {
        val customId = "CUSTOM-${System.currentTimeMillis() % 10000}"
        val customProd = AdminProduct(
            id = customId,
            name = title.ifBlank { "Custom Store Item" },
            category = category,
            price = price.coerceAtLeast(1.0),
            stock = 999,
            image = "",
            sku = "CUST-" + (100..999).random()
        )
        addToPosCart(customProd)
        showToast("Added '$title' (KSh ${price.toInt()}) to ticket")
    }

    fun clearPosCart() {
        _posCart.value = emptyList()
    }

    // Park / Hold Sales Ticket
    fun parkCurrentTicket(label: String, customerPhone: String = "", discountAmount: Double = 0.0) {
        val currentItems = _posCart.value.toList()
        if (currentItems.isEmpty()) {
            showToast("Ticket is empty — nothing to hold")
            return
        }
        val ticketId = "TKT-${(100..999).random()}"
        val held = PosHeldTicket(
            id = ticketId,
            label = label.ifBlank { "Walk-in Ticket #${_heldTickets.value.size + 1}" },
            customerPhone = customerPhone,
            items = currentItems,
            discountAmount = discountAmount
        )
        _heldTickets.value = _heldTickets.value + held
        _posCart.value = emptyList()
        showToast("Held ticket '${held.label}' saved. Register ready for next customer.")
    }

    fun resumeHeldTicket(ticketId: String) {
        val ticket = _heldTickets.value.find { it.id == ticketId } ?: return
        _posCart.value = ticket.items
        _heldTickets.value = _heldTickets.value.filterNot { it.id == ticketId }
        showToast("Resumed ticket '${ticket.label}'")
    }

    fun discardHeldTicket(ticketId: String) {
        _heldTickets.value = _heldTickets.value.filterNot { it.id == ticketId }
        showToast("Held ticket deleted")
    }

    fun updateShiftOpeningFloat(opening: Double) {
        val current = _posShiftSummary.value
        _posShiftSummary.value = current.copy(openingFloat = opening)
        showToast("Opening float set to KSh ${opening.toInt()}")
    }

    fun completePosSale(
        customerName: String,
        customerPhone: String,
        paymentMethod: String,
        cashTendered: Double = 0.0,
        discountAmount: Double = 0.0,
        mpesaReceiptCode: String = "",
        splitCash: Double = 0.0,
        splitMpesa: Double = 0.0,
        loyaltyRedeemed: Int = 0
    ) {
        viewModelScope.launch {
            val items = _posCart.value.toList()
            if (items.isEmpty()) return@launch

            val grossSubtotal = items.sumOf { it.lineTotal }
            val netPayable = (grossSubtotal - discountAmount).coerceAtLeast(0.0)
            val effectiveTendered = when (paymentMethod) {
                "CASH" -> cashTendered
                "SPLIT" -> splitCash
                else -> netPayable
            }
            val change = if (paymentMethod == "CASH") (cashTendered - netPayable).coerceAtLeast(0.0) else 0.0

            val res = repository.processPosTransaction(
                customerName = customerName,
                customerPhone = customerPhone,
                items = items,
                paymentMethod = paymentMethod,
                total = netPayable,
                discountAmount = discountAmount,
                mpesaReceiptCode = mpesaReceiptCode,
                splitCash = splitCash,
                splitMpesa = splitMpesa,
                loyaltyRedeemed = loyaltyRedeemed
            )
            val orderId = res.getOrNull() ?: "POS-${System.currentTimeMillis() % 100000}"
            posReceiptData.value = Triple(orderId, netPayable, paymentMethod)

            // Calculate estimated loyalty points earned (5%)
            val pointsEarned = (netPayable * 0.05).toInt()

            completedSaleDialog.value = PosCompletedSale(
                orderId = orderId,
                customerName = customerName,
                customerPhone = customerPhone,
                items = items,
                paymentMethod = paymentMethod,
                totalAmount = netPayable,
                cashTendered = effectiveTendered,
                cashChange = change,
                discountAmount = discountAmount,
                mpesaReceiptCode = mpesaReceiptCode,
                splitCash = splitCash,
                splitMpesa = splitMpesa,
                loyaltyPointsEarned = pointsEarned,
                loyaltyPointsRedeemed = loyaltyRedeemed
            )

            // Update local shift summary
            val currentShift = _posShiftSummary.value
            val newCash = currentShift.cashSales + if (paymentMethod == "CASH") netPayable else splitCash
            val newMpesa = currentShift.mpesaSales + if (paymentMethod == "M-PESA") netPayable else splitMpesa
            val newCard = currentShift.cardSales + if (paymentMethod == "CARD") netPayable else 0.0
            _posShiftSummary.value = currentShift.copy(
                cashSales = newCash,
                mpesaSales = newMpesa,
                cardSales = newCard,
                totalSales = currentShift.totalSales + netPayable,
                totalOrdersCount = currentShift.totalOrdersCount + 1
            )

            _posCart.value = emptyList()
            showToast("POS Sale #$orderId recorded successfully!")
        }
    }

    fun dismissCompletedSaleDialog() {
        completedSaleDialog.value = null
    }

    fun setServerUrl(newUrl: String) {
        repository.setServerUrl(newUrl)
        showToast("Server URL updated. Reconnecting...")
        refreshAll()
    }

    fun testServerUrl(newUrl: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = repository.testServerUrl(newUrl)
            onResult(result.first, result.second)
        }
    }

    suspend fun testServerUrlAsync(newUrl: String): Pair<Boolean, String> {
        return repository.testServerUrl(newUrl)
    }

    fun promptCustomerMpesa(
        phone: String,
        amount: Double,
        orderId: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            if (phone.isBlank()) {
                val err = "Customer phone number is required"
                showToast(err)
                onResult(false, err)
                return@launch
            }
            val res = repository.promptCustomerMpesa(phone.trim(), amount, orderId)
            res.fold(
                onSuccess = { msg ->
                    showToast("Prompt sent! Customer handset prompted for PIN.")
                    onResult(true, msg)
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Failed to trigger M-Pesa prompt"
                    showToast("Prompt error: $msg")
                    onResult(false, msg)
                }
            )
        }
    }

    // --- Staff & Admin Management Operations ---
    fun openAddStaffDialog() {
        showAddStaffDialog.value = true
    }

    fun closeAddStaffDialog() {
        showAddStaffDialog.value = false
    }

    fun createStaffMember(
        name: String,
        email: String,
        phone: String,
        role: String,
        pass: String,
        branch: String = "48 Tech Avenue Flagship Hub",
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            _staffActionInProgress.value = true
            val res = repository.createStaffMember(name, email, phone, role, pass, branch)
            _staffActionInProgress.value = false
            if (res.isSuccess) {
                showToast("Staff account for $name created! Credentials dispatched to $email.")
                showAddStaffDialog.value = false
                onComplete(true)
            } else {
                val err = res.exceptionOrNull()?.message ?: "Failed to create staff account"
                showToast("Error: $err")
                onComplete(false)
            }
        }
    }

    fun toggleStaffStatus(staff: StaffMember) {
        if (staff.isSuperAdmin || staff.email.equals("vincentnyasani02@gmail.com", ignoreCase = true)) {
            showToast("Security Alert: Super Admin account cannot be disabled.")
            return
        }

        viewModelScope.launch {
            _staffActionInProgress.value = true
            val targetActive = !staff.isActive
            val res = repository.toggleStaffStatus(staff.id, targetActive)
            _staffActionInProgress.value = false
            if (res.isSuccess) {
                val statusText = if (targetActive) "activated" else "disabled"
                showToast("Account for ${staff.name} has been $statusText.")
            } else {
                val err = res.exceptionOrNull()?.message ?: "Failed to update account status"
                showToast("Error: $err")
            }
        }
    }
}
