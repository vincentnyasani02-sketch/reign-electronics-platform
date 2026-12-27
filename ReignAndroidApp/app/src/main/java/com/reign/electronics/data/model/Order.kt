package com.reign.electronics.data.model

data class Order(
    val orderId: String,
    val userId: String,
    val customerName: String,
    val customerEmail: String,
    val customerPhone: String,
    val itemsSummary: String,
    val totalAmount: Double,
    val deliveryFee: Double = 0.0,
    val paymentMethod: String = "ReignPay / M-Pesa",
    val paymentStatus: String = "Paid",
    val status: String = "Processing",
    val deliveryAddress: String = "",
    val deliveryMethod: String = "Doorstep Delivery",
    val pickupStation: String? = null,
    val orderType: String = "ecommerce",
    val dateCreated: String = "",
    val items: List<CartItem> = emptyList()
)
