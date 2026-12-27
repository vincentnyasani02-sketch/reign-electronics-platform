package com.reign.electronics.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.electronics.data.model.RepairIntakeMethod
import com.reign.electronics.data.model.RepairStage
import com.reign.electronics.data.model.RepairTicket
import com.reign.electronics.ui.theme.*

@Composable
fun RepairProgressCard(
    ticket: RepairTicket,
    modifier: Modifier = Modifier
) {
    val stageColor = when (ticket.stage) {
        RepairStage.DIAGNOSTIC -> AmberGold
        RepairStage.IN_REPAIR -> SkyBlue
        RepairStage.READY_FOR_PICKUP -> EmeraldGreen
        RepairStage.COMPLETED -> Slate500
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Ticket # and Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ticket.ticketId,
                        color = Slate900,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ticket.dateCreated,
                        color = Slate400,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(stageColor.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = ticket.stage.displayName,
                        color = stageColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Device Name
            Text(
                text = ticket.deviceName,
                color = Slate900,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            // Issue Description
            Text(
                text = ticket.issueDescription,
                color = Slate500,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Intake Handover Option Badge
            val isRider = ticket.intakeMethod == RepairIntakeMethod.RIDER_PICKUP
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isRider) Color(0xFFFFF7ED) else Color(0xFFF0FDF4))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isRider) Icons.Default.TwoWheeler else Icons.Default.Storefront,
                    contentDescription = null,
                    tint = if (isRider) ReignOrange else Color(0xFF16A34A),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isRider) {
                        "Rider Pick-up: ${if (ticket.pickupAddress.isNotBlank()) ticket.pickupAddress else "Customer Doorstep"}"
                    } else {
                        "Drop-off at Station (48 Tech Ave Flagship Hub)"
                    },
                    fontSize = 12.sp,
                    color = if (isRider) ReignOrange else Color(0xFF16A34A),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4-Stage Visual Progress Stepper
            val stages = listOf("Diagnostic", "Repair", "Ready", "Done")
            val currentIdx = ticket.stage.stepIndex

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                stages.forEachIndexed { index, title ->
                    val isPassed = index <= currentIdx
                    val isCurrent = index == currentIdx

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCurrent -> stageColor
                                        isPassed -> EmeraldGreen
                                        else -> Slate200
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isPassed && !isCurrent) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Text(
                                    text = (index + 1).toString(),
                                    color = if (isPassed) Color.White else Slate500,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = title,
                            color = if (isPassed) Slate900 else Slate400,
                            fontSize = 11.5.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        )
                    }

                    if (index < stages.lastIndex) {
                        Divider(
                            modifier = Modifier
                                .weight(0.7f)
                                .padding(bottom = 14.dp),
                            color = if (index < currentIdx) EmeraldGreen else Slate200,
                            thickness = 2.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Divider(color = Slate100, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Footer: Technician & Estimate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Assigned Specialist",
                        color = Slate400,
                        fontSize = 12.sp
                    )
                    Text(
                        text = ticket.technicianName,
                        color = Slate900,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Estimate",
                        color = Slate400,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "KSh %,d".format(ticket.estimatedCost.toInt()),
                        color = ReignOrange,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons: Print Receipt & Share
            val context = androidx.compose.ui.platform.LocalContext.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        com.reign.electronics.util.ReceiptPrinterHelper.printRepairReceipt(context, ticket)
                    },
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = ReignOrange
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ReignOrange)
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Storefront,
                        contentDescription = "Print Receipt",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Print Receipt",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                androidx.compose.material3.Button(
                    onClick = {
                        com.reign.electronics.util.ReceiptPrinterHelper.shareRepairTicket(context, ticket)
                    },
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = Slate900
                    )
                ) {
                    Text(
                        text = "Share Ticket",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
