package com.reign.electronics.data.repository

import android.util.Log
import com.reign.electronics.data.model.RepairStage
import com.reign.electronics.data.model.RepairTicket
import com.reign.electronics.data.network.ApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

object RepairRepository {

    private val sampleTickets = mutableListOf(
        RepairTicket(
            ticketId = "REP-102",
            customerName = "Vincent Nyasani",
            phone = "+254 700 123 456",
            deviceName = "MacBook Pro 16\" (M2 Max)",
            issueDescription = "Liquid splash on keyboard & backlight failure. Full ultrasonic clean and top case replacement.",
            stage = RepairStage.IN_REPAIR,
            technicianName = "Alex Kiprono (Senior Apple Tech)",
            estimatedCost = 18500.00,
            dateCreated = "Oct 22, 2026",
            estimatedCompletionDate = "Oct 26, 2026"
        ),
        RepairTicket(
            ticketId = "REP-105",
            customerName = "Vincent Nyasani",
            phone = "+254 700 123 456",
            deviceName = "Sony WH-1000XM5 Headset",
            issueDescription = "Hinge swivel replacement and Bluetooth audio balance recalibration.",
            stage = RepairStage.READY_FOR_PICKUP,
            technicianName = "Sarah Mwangi (Audio Specialist)",
            estimatedCost = 4500.00,
            dateCreated = "Oct 20, 2026",
            estimatedCompletionDate = "Oct 24, 2026"
        ),
        RepairTicket(
            ticketId = "REP-108",
            customerName = "Customer",
            phone = "+254 711 987 654",
            deviceName = "PlayStation 5 Digital",
            issueDescription = "HDMI port replacement and liquid metal cooling repaste.",
            stage = RepairStage.DIAGNOSTIC,
            technicianName = "Dennis Otieno (Console Tech)",
            estimatedCost = 6500.00,
            dateCreated = "Oct 24, 2026",
            estimatedCompletionDate = "Oct 27, 2026"
        )
    )

    fun init() {
        syncWithBackend()
    }

    fun syncWithBackend() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val res = ApiClient.get("/repairs")
                if (res.isSuccess) {
                    val root = JSONObject(res.getOrThrow())
                    val array = root.optJSONArray("repairs") ?: JSONArray()
                    val remoteTickets = mutableListOf<RepairTicket>()
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val rawStage = obj.optString("rawStage", "DIAGNOSTIC").uppercase()
                        val stageEnum = when (rawStage) {
                            "IN_REPAIR" -> RepairStage.IN_REPAIR
                            "READY_FOR_PICKUP" -> RepairStage.READY_FOR_PICKUP
                            "COMPLETED" -> RepairStage.COMPLETED
                            else -> RepairStage.DIAGNOSTIC
                        }
                        val rawIntake = obj.optString("intakeMethod", "DROP_OFF").uppercase()
                        val intakeEnum = if (rawIntake.contains("RIDER")) {
                            com.reign.electronics.data.model.RepairIntakeMethod.RIDER_PICKUP
                        } else {
                            com.reign.electronics.data.model.RepairIntakeMethod.DROP_OFF
                        }
                        val pickupLoc = obj.optString("pickupAddress", "")

                        remoteTickets.add(
                            RepairTicket(
                                ticketId = obj.optString("ticketId", "REP-100"),
                                customerName = obj.optString("customerName", "Customer"),
                                phone = obj.optString("phone", ""),
                                deviceName = obj.optString("deviceName", "Device"),
                                issueDescription = obj.optString("issueDescription", ""),
                                stage = stageEnum,
                                technicianName = obj.optString("technicianName", "Marcus Vance"),
                                estimatedCost = obj.optDouble("estimatedCost", 0.0),
                                dateCreated = obj.optString("dateCreated", "Today"),
                                estimatedCompletionDate = obj.optString("estimatedCompletionDate", "2-3 Days"),
                                intakeMethod = intakeEnum,
                                pickupAddress = pickupLoc
                            )
                        )
                    }
                    if (remoteTickets.isNotEmpty()) {
                        sampleTickets.clear()
                        sampleTickets.addAll(remoteTickets)
                    }
                }
            } catch (e: Exception) {
                Log.w("RepairRepository", "Deferred repairs sync: ${e.message}")
            }
        }
    }

    fun getUserTickets(): List<RepairTicket> = sampleTickets

    fun findTicket(query: String): RepairTicket? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return null
        return sampleTickets.find {
            it.ticketId.equals(trimmed, ignoreCase = true) ||
                    it.phone.contains(trimmed)
        }
    }

    fun submitNewRepair(
        customerName: String,
        phone: String,
        deviceName: String,
        issueDescription: String,
        intakeMethod: com.reign.electronics.data.model.RepairIntakeMethod = com.reign.electronics.data.model.RepairIntakeMethod.DROP_OFF,
        pickupAddress: String = ""
    ): RepairTicket {
        val newId = "REP-${(100..999).random()}"
        val ticket = RepairTicket(
            ticketId = newId,
            customerName = customerName,
            phone = phone,
            deviceName = deviceName,
            issueDescription = issueDescription,
            stage = RepairStage.DIAGNOSTIC,
            technicianName = "Marcus Vance (Senior Tech)",
            estimatedCost = 3500.00,
            dateCreated = "Today",
            estimatedCompletionDate = "3-4 Business Days",
            intakeMethod = intakeMethod,
            pickupAddress = pickupAddress
        )
        sampleTickets.add(0, ticket)

        // Push asynchronously to Flask backend
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val json = JSONObject().apply {
                    put("ticketId", ticket.ticketId)
                    put("customer", customerName)
                    put("customerName", customerName)
                    put("phone", phone)
                    put("device", deviceName)
                    put("deviceName", deviceName)
                    put("fault", issueDescription)
                    put("issueDescription", issueDescription)
                    put("cost", ticket.estimatedCost)
                    put("estimatedCost", ticket.estimatedCost)
                    put("technician", ticket.technicianName)
                    put("technicianName", ticket.technicianName)
                    put("stage", "DIAGNOSTIC")
                    put("intakeMethod", if (intakeMethod == com.reign.electronics.data.model.RepairIntakeMethod.RIDER_PICKUP) "RIDER_PICKUP" else "DROP_OFF")
                    put("pickupAddress", pickupAddress)
                }
                ApiClient.post("/repairs", json.toString())
            } catch (e: Exception) {
                Log.w("RepairRepository", "Backend repair dispatch deferred: ${e.message}")
            }
        }

        return ticket
    }
}
