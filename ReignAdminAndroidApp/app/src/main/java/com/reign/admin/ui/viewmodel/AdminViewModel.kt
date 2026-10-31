package com.reign.admin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val stats = repository.stats
    val isLoading = repository.isLoading

    // UI Feedback Toast message
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // POS Cart State
    private val _posCart = MutableStateFlow<List<PosCartItem>>(emptyList())
    val posCart: StateFlow<List<PosCartItem>> = _posCart.asStateFlow()

    // Dialog Visibility States
    val showAddProductDialog = MutableStateFlow(false)
    val showAddRepairDialog = MutableStateFlow(false)
    val posReceiptData = MutableStateFlow<Triple<String, Double, String>?>(null)

    init {
        repository.refreshAll(viewModelScope)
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

    fun adjustStock(productId: String, change: Int) {
        viewModelScope.launch {
            repository.adjustProductStock(productId, change)
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
            showToast("Product removed from catalog.")
        }
    }

    // --- Order Operations ---
    fun updateOrderStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus)
            showToast("Order #$orderId moved to $newStatus")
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

    fun clearPosCart() {
        _posCart.value = emptyList()
    }

    fun completePosSale(customerName: String, customerPhone: String, paymentMethod: String) {
        viewModelScope.launch {
            val items = _posCart.value
            if (items.isEmpty()) return@launch

            val total = items.sumOf { it.product.price * it.quantity }
            val res = repository.processPosTransaction(customerName, customerPhone, items, paymentMethod, total)
            if (res.isSuccess) {
                val orderId = res.getOrNull() ?: "POS-REC"
                posReceiptData.value = Triple(orderId, total, paymentMethod)
                _posCart.value = emptyList()
            } else {
                showToast("POS Sale failed to synchronize.")
            }
        }
    }
}
