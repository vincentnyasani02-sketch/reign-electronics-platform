package com.reign.electronics.data.model

data class User(
    val id: String = "USR-001",
    val name: String = "Vincent Nyasani",
    val email: String = "vincent@reignshop.com",
    val phone: String = "+254712345678",
    val password: String = "password123",
    val deliveryAddress: String = "Posta Road, Molo Town, Nakuru County, Kenya",
    val totalOrders: Int = 5,
    val activeRepairs: Int = 1,
    val loyaltyPoints: Int = 450,
    val isLoggedIn: Boolean = true,
    val role: String = "customer", // "customer" or "admin"
    val oauthProvider: String? = null,
    val avatarUrl: String? = null
) {
    val isAdmin: Boolean
        get() = role.equals("admin", ignoreCase = true) || email.contains("admin", ignoreCase = true)
}

