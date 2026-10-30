package com.reign.rider.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reign.rider.data.model.DeliveryOrder
import com.reign.rider.data.model.DeliveryOrderStatus
import com.reign.rider.data.model.RiderProfile
import com.reign.rider.data.repository.RiderOrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RiderViewModel : ViewModel() {

    val isLoggedIn: StateFlow<Boolean> = RiderOrderRepository.isLoggedIn
    val riderProfile: StateFlow<RiderProfile> = RiderOrderRepository.riderProfile
    val incomingOrder: StateFlow<DeliveryOrder?> = RiderOrderRepository.incomingOrder
    val activeOrder: StateFlow<DeliveryOrder?> = RiderOrderRepository.activeOrder
    val completedOrders: StateFlow<List<DeliveryOrder>> = RiderOrderRepository.completedOrders

    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    fun clearAuthError() {
        _authError.value = null
    }

    fun registerRider(
        name: String,
        phone: String,
        password: String,
        vehiclePlate: String,
        vehicleType: String,
        nationalId: String,
        depotBase: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            val result = RiderOrderRepository.registerRider(
                name = name,
                phone = phone,
                password = password,
                vehiclePlate = vehiclePlate,
                vehicleType = vehicleType,
                nationalId = nationalId,
                depotBase = depotBase
            )
            _isAuthenticating.value = false
            if (result.isSuccess) {
                onSuccess()
            } else {
                _authError.value = result.exceptionOrNull()?.message ?: "Registration failed"
            }
        }
    }

    fun loginRider(
        identifier: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            val result = RiderOrderRepository.loginRider(identifier, password)
            _isAuthenticating.value = false
            if (result.isSuccess) {
                onSuccess()
            } else {
                _authError.value = result.exceptionOrNull()?.message ?: "Login failed"
            }
        }
    }

    fun logout() {
        RiderOrderRepository.logout()
    }

    fun toggleDutyStatus() {
        RiderOrderRepository.toggleDutyStatus()
    }

    fun acceptIncomingOrder() {
        RiderOrderRepository.acceptIncomingOrder()
    }

    fun declineIncomingOrder() {
        RiderOrderRepository.declineIncomingOrder()
    }

    fun markPickedUpFromDepot() {
        RiderOrderRepository.markPickedUpFromDepot()
    }

    fun markArrivedAtDoorstep() {
        RiderOrderRepository.markArrivedAtDoorstep()
    }

    fun completeDelivery(proofUri: String? = null) {
        RiderOrderRepository.completeDelivery(proofUri)
    }

    fun simulateNewOrder() {
        RiderOrderRepository.simulateNewIncomingOrder()
    }
}
