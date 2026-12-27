package com.reign.electronics.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val price: Double,
    val originalPrice: Double?,
    val category: String,
    val image: String,
    val rating: Double,
    val reviewCount: Int,
    val isFlashSale: Boolean,
    val discountPercent: Int?,
    val description: String,
    val inStock: Boolean,
    val specsJson: String // Serialized specs or comma separated
)
