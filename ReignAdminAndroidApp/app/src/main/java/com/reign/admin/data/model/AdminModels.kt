package com.reign.admin.data.model

data class AdminProduct(
    val id: String,
    val name: String,
    val category: String,
    val price: Double,
    val stock: Int,
    val image: String,
    val rating: Double = 4.8,
    val description: String = "",
    val brand: String = "",
    val sku: String = ""
)

data class AdminOrderItem(
    val productId: String,
    val name: String,
    val price: Double,
    val quantity: Int
)

data class AdminOrder(
    val id: String,
    val orderId: String,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String = "",
    val items: List<AdminOrderItem> = emptyList(),
    val total: Double,
    val paymentMethod: String, // 'M-PESA', 'CARD', 'CASH'
    val paymentStatus: String = "PAID",
    val status: String, // 'PENDING', 'PROCESSING', 'DISPATCHED', 'DELIVERED', 'CANCELLED'
    val date: String,
    val deliveryAddress: String = ""
)

enum class AdminRepairIntakeMethod {
    DROP_OFF,
    RIDER_PICKUP
}

data class AdminRepairTicket(
    val ticketId: String,
    val customer: String,
    val phone: String,
    val device: String,
    val fault: String,
    val technician: String = "Marcus Vance",
    val stage: String = "Diagnostic", // 'Diagnostic', 'In Repair', 'Ready for Pickup', 'Completed'
    val cost: Double = 0.0,
    val intakeMethod: AdminRepairIntakeMethod = AdminRepairIntakeMethod.DROP_OFF,
    val pickupAddress: String = "",
    val date: String = "",
    val notes: String = ""
)

data class DashboardStats(
    val totalRevenue: Double = 0.0,
    val totalOrdersCount: Int = 0,
    val activeRepairsCount: Int = 0,
    val lowStockCount: Int = 0
)

data class PosCartItem(
    val product: AdminProduct,
    var quantity: Int
)
