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
import com.reign.admin.ui.theme.*
import com.reign.admin.ui.viewmodel.AdminViewModel

@Composable
fun OrdersScreen(viewModel: AdminViewModel) {
    val orders by viewModel.orders.collectAsState()
    var selectedStatus by remember { mutableStateOf("ALL") }

    val statuses = listOf("ALL", "PENDING", "PROCESSING", "DISPATCHED", "DELIVERED")

    val filteredOrders = if (selectedStatus == "ALL") {
        orders
    } else {
        orders.filter { it.status.equals(selectedStatus, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkNavyBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Orders & Fulfillment", fontWeight = FontWeight.Black, fontSize = 20.sp, color = TextWhite)
                Text("${orders.size} customer orders in records", fontSize = 12.sp, color = TextMuted)
            }
        }

        // Status Tabs
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(statuses) { st ->
                FilterChip(
                    selected = selectedStatus == st,
                    onClick = { selectedStatus = st },
                    label = { Text(st, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TechOrange,
                        selectedLabelColor = Color.White,
                        containerColor = DarkSurface,
                        labelColor = TextWhite
                    )
                )
            }
        }

        // Orders List
        if (filteredOrders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No orders under status: $selectedStatus", color = TextMuted)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredOrders, key = { it.id }) { ord ->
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Top Row: Order ID, Status, Date
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("#${ord.orderId}", fontWeight = FontWeight.Black, fontSize = 15.sp, color = TextWhite)
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = when (ord.status) {
                                            "DELIVERED" -> SuccessGreen.copy(alpha = 0.2f)
                                            "DISPATCHED" -> TechOrange.copy(alpha = 0.2f)
                                            "PROCESSING" -> TechBlue.copy(alpha = 0.2f)
                                            else -> WarningAmber.copy(alpha = 0.2f)
                                        }
                                    ) {
                                        Text(
                                            text = ord.status,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (ord.status) {
                                                "DELIVERED" -> SuccessGreen
                                                "DISPATCHED" -> TechOrange
                                                "PROCESSING" -> TechBlue
                                                else -> WarningAmber
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(ord.date, fontSize = 11.sp, color = TextMuted)
                            }

                            // Customer & Phone
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(ord.customerName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextWhite)
                                    Text(ord.customerPhone, fontSize = 11.sp, color = TextMuted)
                                    if (ord.deliveryAddress.isNotBlank()) {
                                        Text("📍 ${ord.deliveryAddress}", fontSize = 11.sp, color = TechBlue)
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text("KSh ${ord.total.toInt()}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = EmeraldPrimary)
                                    Text("via ${ord.paymentMethod}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TechOrange)
                                }
                            }

                            // Items List Summary
                            if (ord.items.isNotEmpty()) {
                                HorizontalDivider(color = BorderDark)
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    ord.items.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "${item.quantity}x ${item.name}",
                                                fontSize = 11.sp,
                                                color = TextWhite,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text("KSh ${(item.price * item.quantity).toInt()}", fontSize = 11.sp, color = TextMuted)
                                        }
                                    }
                                }
                            }

                            // Action Progression Buttons
                            HorizontalDivider(color = BorderDark)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                when (ord.status) {
                                    "PENDING" -> {
                                        Button(
                                            onClick = { viewModel.updateOrderStatus(ord.id, "PROCESSING") },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = TechBlue),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("Mark Processing", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                    "PROCESSING" -> {
                                        Button(
                                            onClick = { viewModel.updateOrderStatus(ord.id, "DISPATCHED") },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = TechOrange),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("Mark Dispatched 🏍️", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                    "DISPATCHED" -> {
                                        Button(
                                            onClick = { viewModel.updateOrderStatus(ord.id, "DELIVERED") },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("Mark Delivered ✅", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkNavyBackground)
                                        }
                                    }
                                    else -> {
                                        Text("Completed & Closed", fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.Bold)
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
