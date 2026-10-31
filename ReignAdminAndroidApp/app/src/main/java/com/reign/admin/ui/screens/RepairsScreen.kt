package com.reign.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.admin.data.model.AdminRepairIntakeMethod
import com.reign.admin.ui.theme.*
import com.reign.admin.ui.viewmodel.AdminViewModel

@Composable
fun RepairsScreen(viewModel: AdminViewModel) {
    val repairs by viewModel.repairs.collectAsState()
    var selectedStage by remember { mutableStateOf("Diagnostic") }

    val stages = listOf("Diagnostic", "In Repair", "Ready for Pickup", "Completed")

    val filteredRepairs = repairs.filter { r ->
        r.stage.equals(selectedStage, ignoreCase = true) ||
                (selectedStage == "Ready for Pickup" && r.stage.contains("Ready", ignoreCase = true))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkNavyBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with "+ Log Ticket" button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Diagnostic & Repairs", fontWeight = FontWeight.Black, fontSize = 20.sp, color = TextWhite)
                Text("Kanban engineering repair tickets", fontSize = 12.sp, color = TextMuted)
            }

            Button(
                onClick = { viewModel.showAddRepairDialog.value = true },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TechOrange),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Log Ticket", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
            }
        }

        // Kanban Stage Tabs
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stages) { st ->
                val count = repairs.count { r ->
                    r.stage.equals(st, ignoreCase = true) ||
                            (st == "Ready for Pickup" && r.stage.contains("Ready", ignoreCase = true))
                }
                FilterChip(
                    selected = selectedStage == st,
                    onClick = { selectedStage = st },
                    label = { Text("$st ($count)", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TechOrange,
                        selectedLabelColor = Color.White,
                        containerColor = DarkSurface,
                        labelColor = TextWhite
                    )
                )
            }
        }

        // Repair Cards List
        if (filteredRepairs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No tickets in stage: $selectedStage", color = TextMuted)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredRepairs, key = { it.ticketId }) { r ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, BorderDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Header: Ticket ID & Date
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#${r.ticketId}", fontWeight = FontWeight.Black, fontSize = 15.sp, color = TechOrange)
                                Text(r.date, fontSize = 11.sp, color = TextMuted)
                            }

                            // Device & Fault
                            Text(r.device, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextWhite)
                            Text(r.fault, fontSize = 12.sp, color = TextMuted)

                            // INTAKE HANDOVER BADGE (Station Drop-off vs. Rider Pick-up)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (r.intakeMethod == AdminRepairIntakeMethod.RIDER_PICKUP || r.notes.contains("Rider Pick-up")) {
                                    WarningAmber.copy(alpha = 0.15f)
                                } else {
                                    DarkSurfaceLight
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (r.intakeMethod == AdminRepairIntakeMethod.RIDER_PICKUP || r.notes.contains("Rider Pick-up")) {
                                        WarningAmber.copy(alpha = 0.5f)
                                    } else {
                                        BorderDark
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (r.intakeMethod == AdminRepairIntakeMethod.RIDER_PICKUP || r.notes.contains("Rider Pick-up")) {
                                        Text("🏍️ Rider Pick-up: ${r.pickupAddress.ifBlank { "Doorstep Pickup" }}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WarningAmber)
                                    } else {
                                        Text("🏢 Station Drop-off (48 Tech Ave Flagship)", fontSize = 11.sp, color = TextMuted)
                                    }
                                }
                            }

                            HorizontalDivider(color = BorderDark)

                            // Customer, Cost, Tech & Stage Transition
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(r.customer, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                                    Text("Tech: ${r.technician}", fontSize = 11.sp, color = TechBlue)
                                }

                                Text("KSh ${r.cost.toInt()}", fontWeight = FontWeight.Black, fontSize = 14.sp, color = EmeraldPrimary)
                            }

                            // Move to next stage buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                when (selectedStage) {
                                    "Diagnostic" -> {
                                        Button(
                                            onClick = { viewModel.updateRepairStage(r.ticketId, "In Repair") },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = TechOrange),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text("Start Repair →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                    "In Repair" -> {
                                        Button(
                                            onClick = { viewModel.updateRepairStage(r.ticketId, "Ready for Pickup") },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = TechBlue),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text("Mark Ready →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                    "Ready for Pickup" -> {
                                        Button(
                                            onClick = { viewModel.updateRepairStage(r.ticketId, "Completed") },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text("Handover / Complete ✅", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkNavyBackground)
                                        }
                                    }
                                    else -> {
                                        Text("Closed & Warranty Active", fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
