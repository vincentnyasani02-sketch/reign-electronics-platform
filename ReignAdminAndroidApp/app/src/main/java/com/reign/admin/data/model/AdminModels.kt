package com.reign.admin.data.model

data class AdminUser(
    val id: String = "",
    val name: String = "Marcus Vance",
    val email: String = "admin@reignshop.com",
    val phone: String = "+254 700 000 000",
    val role: String = "SUPER_ADMIN", // 'SUPER_ADMIN', 'ADMIN', 'MANAGER', 'TECHNICIAN'
    val isSuperAdmin: Boolean = true,
    val token: String = "",
    val avatar: String = "",
    val branch: String = "48 Tech Avenue Flagship Hub"
)

data class StaffMember(
    val id: String,
    val name: String,
    val email: String,
    val phone: String = "",
    val role: String = "ADMIN", // 'SUPER_ADMIN', 'ADMIN', 'MANAGER', 'TECHNICIAN', 'CASHIER'
    val status: String = "ACTIVE", // 'ACTIVE', 'DISABLED'
    val isActive: Boolean = true,
    val isSuperAdmin: Boolean = false,
    val createdAt: String = ""
)

data class TwoFactorChallenge(
    val tempToken: String,
    val email: String,
    val maskedIdentifier: String,
    val message: String = "",
    val devOtp: String? = null,
    val expiresIn: Int = 300,
    val emailDispatched: Boolean = false,
    val emailStatus: String? = null
)

data class AdminRider(
    val id: String,
    val name: String,
    val phone: String,
    val vehicleType: String = "Motorcycle",
    val vehiclePlate: String = "KMDF 492X",
    val rating: Double = 5.0,
    val completedTrips: Int = 0,
    val isOnline: Boolean = true,
    val depotBase: String = "Molo Central Depot"
)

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
    val sku: String = "",
    val isOnOffer: Boolean = false,
    val originalPrice: Double? = null,
    val badge: String = ""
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
    val deliveryAddress: String = "",
    val orderType: String = "ecommerce",
    val riderId: String? = null,
    val riderStatus: String? = null,
    val deliveryFee: Double = 150.0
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
    val lowStockCount: Int = 0,
    val ridersOnlineCount: Int = 0,
    val branchesCount: Int = 1
)

data class PosCartItem(
    val product: AdminProduct,
    var quantity: Int,
    var bargainedPrice: Double? = null
) {
    val effectiveUnitPrice: Double
        get() = bargainedPrice ?: product.price

    val lineTotal: Double
        get() = effectiveUnitPrice * quantity

    val isBargained: Boolean
        get() = bargainedPrice != null && bargainedPrice != product.price

    val unitSavings: Double
        get() = if (isBargained) (product.price - effectiveUnitPrice).coerceAtLeast(0.0) else 0.0

    val totalSavings: Double
        get() = unitSavings * quantity
}

data class PosHeldTicket(
    val id: String,
    val label: String,
    val customerPhone: String,
    val items: List<PosCartItem>,
    val discountPercent: Double = 0.0,
    val discountAmount: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis()
)

data class PosCompletedSale(
    val orderId: String,
    val customerName: String,
    val customerPhone: String,
    val items: List<PosCartItem>,
    val paymentMethod: String,
    val totalAmount: Double,
    val cashTendered: Double = 0.0,
    val cashChange: Double = 0.0,
    val discountAmount: Double = 0.0,
    val mpesaReceiptCode: String = "",
    val splitCash: Double = 0.0,
    val splitMpesa: Double = 0.0,
    val loyaltyPointsEarned: Int = 0,
    val loyaltyPointsRedeemed: Int = 0
)

data class PosShiftSummary(
    val stationId: String = "Station #01",
    val cashierName: String = "Staff Register",
    val openingFloat: Double = 0.0,
    val cashSales: Double = 0.0,
    val mpesaSales: Double = 0.0,
    val cardSales: Double = 0.0,
    val totalSales: Double = 0.0,
    val totalOrdersCount: Int = 0,
    val shiftStartedAt: String = ""
)

