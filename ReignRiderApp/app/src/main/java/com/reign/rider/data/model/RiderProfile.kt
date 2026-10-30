package com.reign.rider.data.model

data class RiderProfile(
    val id: String = "RDR-801",
    val name: String = "Samson Kimani",
    val phone: String = "+254 712 900 800",
    val email: String = "samson@reignrider.com",
    val vehicleModel: String = "Bajaj Boxer 150 HD",
    val vehicleReg: String = "KMDF 492X",
    val vehicleType: String = "Motorcycle",
    val nationalId: String = "",
    val depotBase: String = "Molo Central Depot",
    val isOnline: Boolean = true,
    val rating: Double = 4.9,
    val completedTripsToday: Int = 0,
    val todayEarningsKsh: Double = 0.0,
    val fuelAllowanceKsh: Double = 500.0,
    val safetyBadgeVerified: Boolean = true
)
