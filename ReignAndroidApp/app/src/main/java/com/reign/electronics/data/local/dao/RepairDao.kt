package com.reign.electronics.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.reign.electronics.data.local.entity.RepairTicketEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RepairDao {
    @Query("SELECT * FROM repair_tickets")
    fun getRepairTickets(): Flow<List<RepairTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepairTicket(ticket: RepairTicketEntity)

    @Query("SELECT * FROM repair_tickets WHERE ticketId = :ticketId")
    suspend fun getTicketById(ticketId: String): RepairTicketEntity?
}
