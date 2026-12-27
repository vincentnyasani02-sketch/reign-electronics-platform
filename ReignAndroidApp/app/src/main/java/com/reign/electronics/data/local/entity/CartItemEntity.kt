package com.reign.electronics.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey
    val productId: String,
    val title: String,
    val price: Double,
    val image: String,
    val quantity: Int,
    val category: String
)
