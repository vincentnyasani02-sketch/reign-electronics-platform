package com.reign.electronics.data.model

enum class RepairStage(val displayName: String, val stepIndex: Int) {
    DIAGNOSTIC("Diagnostic & Assessment", 0),
    IN_REPAIR("In Repair", 1),
    READY_FOR_PICKUP("Ready for Pickup", 2),
    COMPLETED("Completed & Handed Over", 3)
}

enum class RepairIntakeMethod(val displayName: String, val badge: String, val description: String) {
    DROP_OFF(
        "Drop off at Pick-up Station",
        "Station Drop-off",
        "Self drop-off at Reign Flagship Center (48 Tech Ave Flagship Hub)"
    ),
    RIDER_PICKUP(
        "Request Rider Pick-up",
        "Rider Pick-up",
        "A certified Reign Rider will come collect your device from your doorstep"
    )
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
    val estimatedCompletionDate: String,
    val intakeMethod: RepairIntakeMethod = RepairIntakeMethod.DROP_OFF,
    val pickupAddress: String = ""
)
