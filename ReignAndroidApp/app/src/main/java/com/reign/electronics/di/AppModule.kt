package com.reign.electronics.di

import android.content.Context
import androidx.room.Room
import com.reign.electronics.data.local.ReignDatabase
import com.reign.electronics.data.local.dao.CartDao
import com.reign.electronics.data.local.dao.ProductDao
import com.reign.electronics.data.local.dao.RepairDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideReignDatabase(
        @ApplicationContext context: Context
    ): ReignDatabase {
        return Room.databaseBuilder(
            context,
            ReignDatabase::class.java,
            ReignDatabase.DATABASE_NAME
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideProductDao(database: ReignDatabase): ProductDao {
        return database.productDao()
    }

    @Provides
    fun provideCartDao(database: ReignDatabase): CartDao {
        return database.cartDao()
    }

    @Provides
    fun provideRepairDao(database: ReignDatabase): RepairDao {
        return database.repairDao()
    }
}
