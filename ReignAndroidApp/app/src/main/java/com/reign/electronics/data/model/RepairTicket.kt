package com.reign.electronics.data.model

enum class RepairStage(val displayName: String, val stepIndex: Int) {
    DIAGNOSTIC("Diagnostic & Assessment", 0),
    IN_REPAIR("In Repair", 1),
    READY_FOR_PICKUP("Ready for Pickup", 2),
    COMPLETED("Completed & Handed Over", 3)
}

data class RepairTicket(
    val ticketId: String,
    val customerName: String,
    val phone: String,
    val deviceName: String,
    val issueDescription: String,
    val stage: RepairStage,
    val technicianName: String,
    val estimatedCost: Double,
    val dateCreated: String,
    val estimatedCompletionDate: String
)
