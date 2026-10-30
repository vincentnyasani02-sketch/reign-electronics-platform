package com.reign.rider.data.model

enum class DeliveryOrderStatus(val stepIndex: Int, val title: String) {
    INCOMING(0, "Incoming Offer"),
    ACCEPTED(1, "Accepted & Heading to Depot"),
    PICKED_UP(2, "Picked Up & En Route to Customer"),
    ARRIVED(3, "Arrived at Doorstep"),
    DELIVERED(4, "Delivered & Payment Cleared")
}

data class DeliveryOrder(
    val id: String,
    val customerName: String,
    val customerPhone: String,
    val pickupLocation: String = "Reign Central Gas Depot • Posta Rd Flagship",
    val deliveryAddress: String,
    val landmarkNotes: String,
    val cylinderDetail: String,
    val orderAmount: Double,
    val deliveryFeePayout: Double,
    val paymentMode: String, // "Cash on Delivery (KES 2,800)" or "M-Pesa STK (Paid)"
    val status: DeliveryOrderStatus = DeliveryOrderStatus.INCOMING,
    val distanceKm: Double = 1.6,
    val estimatedMinutes: Int = 18,
    val scheduledSlot: String = "⚡ Express Now",
    val customerLat: Double = -0.2472,
    val customerLng: Double = 35.7330,
    val returnEmptyCylinder: Boolean = false,
    val collectCash: Boolean = false,
    val cashAmountToCollect: Double = 0.0,
    val proofOfDeliveryUri: String? = null
)
