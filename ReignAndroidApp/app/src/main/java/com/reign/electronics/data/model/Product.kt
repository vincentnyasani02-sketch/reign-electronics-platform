package com.reign.electronics.data.model

data class Product(
    val id: String,
    val title: String,
    val category: String,
    val price: Double,
    val originalPrice: Double? = null,
    val rating: Double = 4.8,
    val reviewsCount: Int = 89,
    val imageUrl: String,
    val inStock: Boolean = true,
    val stockCount: Int = 12,
    val badge: String? = null,
    val isDealOfDay: Boolean = false,
    val shortDescription: String,
    val fullDescription: String,
    val specs: Map<String, String> = emptyMap()
) {
    val isOffer: Boolean
        get() = isDealOfDay || (originalPrice != null && originalPrice > price) ||
                (badge?.contains("OFF", ignoreCase = true) == true) ||
                (badge?.equals("Flash Sale", ignoreCase = true) == true)

    val discountPercentage: Int
        get() = if (originalPrice != null && originalPrice > price) {
            (((originalPrice - price) / originalPrice) * 100).toInt()
        } else if (isDealOfDay) 20 else 0
}
