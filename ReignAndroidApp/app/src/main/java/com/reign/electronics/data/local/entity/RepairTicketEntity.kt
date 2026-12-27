package com.reign.electronics.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "repair_tickets")
data class RepairTicketEntity(
    @PrimaryKey
    val ticketId: String,
    val deviceName: String,
    val issueDescription: String,
    val status: String,
    val technicianName: String,
    val estimatedCost: Double,
    val dateSubmitted: String
)
