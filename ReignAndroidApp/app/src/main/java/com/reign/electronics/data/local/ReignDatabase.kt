package com.reign.electronics.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.reign.electronics.data.local.dao.CartDao
import com.reign.electronics.data.local.dao.ProductDao
import com.reign.electronics.data.local.dao.RepairDao
import com.reign.electronics.data.local.entity.CartItemEntity
import com.reign.electronics.data.local.entity.ProductEntity
import com.reign.electronics.data.local.entity.RepairTicketEntity

@Database(
    entities = [ProductEntity::class, CartItemEntity::class, RepairTicketEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ReignDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun cartDao(): CartDao
    abstract fun repairDao(): RepairDao

    companion object {
        const val DATABASE_NAME = "reign_electronics_db"
    }
}
