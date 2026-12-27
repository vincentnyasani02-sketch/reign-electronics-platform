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
import androidx.compose.material.icons.automirrored.filled.*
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
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedStatus by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    val statuses = listOf("ALL", "PENDING", "PROCESSING", "DISPATCHED", "DELIVERED")

    val filteredOrders = orders.filter { ord ->
        val matchesStatus = selectedStatus == "ALL" || ord.status.equals(selectedStatus, ignoreCase = true)
        val matchesSearch = searchQuery.isBlank() ||
                ord.orderId.contains(searchQuery, ignoreCase = true) ||
                ord.customerName.contains(searchQuery, ignoreCase = true) ||
                ord.customerPhone.contains(searchQuery, ignoreCase = true) ||
                ord.deliveryAddress.contains(searchQuery, ignoreCase = true)
        matchesStatus && matchesSearch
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

            IconButton(onClick = { viewModel.refreshAll() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = TechOrange)
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by Order ID, customer, phone, location...", color = TextMuted, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = TextMuted) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                focusedContainerColor = DarkSurface,
                unfocusedContainerColor = DarkSurface,
                focusedBorderColor = TechOrange,
                unfocusedBorderColor = BorderDark
            )
        )

        // Status Tabs
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(statuses) { st ->
                val count = if (st == "ALL") orders.size else orders.count { it.status.equals(st, ignoreCase = true) }
                FilterChip(
                    selected = selectedStatus == st,
                    onClick = { selectedStatus = st },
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

        // Orders List
        if (filteredOrders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No orders match filter ($selectedStatus)", color = TextMuted)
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
                            // Top Row: Order ID, Order Type, Status, Date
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
                                        color = if (ord.orderType == "pos") TechBlue.copy(alpha = 0.2f) else EmeraldPrimary.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = if (ord.orderType == "pos") "POS" else "Online",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ord.orderType == "pos") TechBlue else EmeraldPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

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

                            // Customer & Contact Details
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(ord.customerName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextWhite)
                                    if (ord.customerPhone.isNotBlank()) {
                                        Text(ord.customerPhone, fontSize = 12.sp, color = TextMuted)
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text("KSh ${ord.total.toInt()}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = EmeraldPrimary)
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = EmeraldPrimary.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "${ord.paymentMethod} • ${ord.paymentStatus}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Address Row
                            if (ord.deliveryAddress.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = TechOrange, modifier = Modifier.size(15.dp))
                                    Text(ord.deliveryAddress, fontSize = 12.sp, color = TextMuted)
                                }
                            }

                            // Items breakdown
                            if (ord.items.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DarkNavyBackground, RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ord.items.forEach { itm ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("• ${itm.name} (x${itm.quantity})", fontSize = 11.sp, color = TextWhite, modifier = Modifier.weight(1f))
                                            Text("KSh ${(itm.price * itm.quantity).toInt()}", fontSize = 11.sp, color = TextMuted)
                                        }
                                    }
                                }
                            }

                            // Rider Assignment Status Badge (if dispatched/rider assigned)
                            if (ord.riderId != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = TechOrange.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, TechOrange.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.DirectionsBike, contentDescription = null, tint = TechOrange, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Assigned Rider: ${ord.riderId} • Fee: KSh ${ord.deliveryFee.toInt()}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextWhite
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = BorderDark)

                            // Print / Share Official Tax Invoice Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        com.reign.admin.util.AdminReceiptPrinterHelper.printOrderInvoice(context, ord)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, TechOrange),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Print, contentDescription = null, tint = TechOrange, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Print Invoice", color = TechOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        com.reign.admin.util.AdminReceiptPrinterHelper.shareOrderInvoice(context, ord)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, BorderDark),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = TextWhite, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Share Invoice", color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            // Prompt Customer Section (M-Pesa STK Push or Instant WhatsApp/SMS prompt)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.promptCustomerMpesa(ord.customerPhone, ord.total, ord.id) { _, _ -> }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, SuccessGreen),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.SendToMobile, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Prompt STK Push", color = SuccessGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_TEXT, "Hello ${ord.customerName}, this is Reign Electronics regarding your Order #${ord.id} of KSh ${ord.total.toInt()}. Status: ${ord.status}. Total Due: KSh ${ord.total.toInt()}. We are processing your request!")
                                        }
                                        context.startActivity(android.content.Intent.createChooser(intent, "Prompt Customer"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, TechBlue),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Chat, contentDescription = null, tint = TechBlue, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Prompt WhatsApp/SMS", color = TechBlue, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            // Action Workflow Progression
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (ord.status.equals("PENDING", ignoreCase = true)) {
                                    Button(
                                        onClick = { viewModel.updateOrderStatus(ord.id, "PROCESSING") },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TechBlue),
                                        contentPadding = PaddingValues(vertical = 4.dp)
                                    ) {
                                        Text("Mark Processing", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }

                                if (ord.status.equals("PROCESSING", ignoreCase = true) || ord.status.equals("PENDING", ignoreCase = true)) {
                                    Button(
                                        onClick = { viewModel.showDispatchDialog.value = ord },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TechOrange),
                                        contentPadding = PaddingValues(vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.TwoWheeler, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Assign Rider 🏍️", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }

                                if (ord.status.equals("DISPATCHED", ignoreCase = true)) {
                                    Button(
                                        onClick = { viewModel.updateOrderStatus(ord.id, "DELIVERED") },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                        contentPadding = PaddingValues(vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp), tint = DarkNavyBackground)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Mark Delivered ✅", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkNavyBackground)
                                    }
                                }

                                if (ord.status.equals("DELIVERED", ignoreCase = true)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SuccessGreen.copy(alpha = 0.15f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Completed & Fulfilled", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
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
}
