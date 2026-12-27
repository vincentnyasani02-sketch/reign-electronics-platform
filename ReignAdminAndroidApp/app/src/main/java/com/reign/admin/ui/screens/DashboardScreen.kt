package com.reign.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.admin.ui.components.StatCard
import com.reign.admin.ui.theme.*
import com.reign.admin.ui.viewmodel.AdminViewModel

@Composable
fun DashboardScreen(
    viewModel: AdminViewModel,
    onNavigateTab: (String) -> Unit
) {
    val stats by viewModel.stats.collectAsState()
    val orders by viewModel.orders.collectAsState()
    val products by viewModel.products.collectAsState()
    val riders by viewModel.riders.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val isConnected by viewModel.isServerConnected.collectAsState()

    val lowStockProducts = products.filter { it.stock in 1..5 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkNavyBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header & Connection Banner
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, BorderDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Admin Dashboard",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = TextWhite
                        )
                        Text(
                            text = "${currentUser?.name ?: "Marcus Vance"} (${currentUser?.role ?: "SUPER_ADMIN"})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TechOrange
                        )
                        Text(
                            text = "Hub: ${currentUser?.branch ?: "48 Tech Ave Flagship"}",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isConnected) SuccessGreen.copy(alpha = 0.15f) else DangerRed.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, if (isConnected) SuccessGreen else DangerRed)
                    ) {
                        Text(
                            text = if (isConnected) "● Server Live" else "● Server Offline",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isConnected) SuccessGreen else DangerRed,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // 4 KPI Stat Cards (2x2 Grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Gross Revenue",
                        value = "KSh ${stats.totalRevenue.toInt()}",
                        subtitle = "Online & store gross",
                        icon = Icons.Default.Payments,
                        accentColor = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Customer Orders",
                        value = "${stats.totalOrdersCount}",
                        subtitle = "${orders.count { it.status == "PENDING" }} pending dispatch",
                        icon = Icons.Default.ShoppingBag,
                        accentColor = TechOrange,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Diagnostic Repairs",
                        value = "${stats.activeRepairsCount}",
                        subtitle = "Active in lab queue",
                        icon = Icons.Default.Build,
                        accentColor = TechBlue,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Low Stock Alerts",
                        value = "${lowStockProducts.size}",
                        subtitle = "Items $\\le$ 5 units",
                        icon = Icons.Default.Warning,
                        accentColor = DangerRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Action Bar
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, BorderDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "QUICK OPERATIONS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionButton(
                            icon = Icons.Default.PointOfSale,
                            label = "POS Register",
                            color = EmeraldPrimary,
                            modifier = Modifier.weight(1f)
                        ) {
                            onNavigateTab("pos")
                        }

                        QuickActionButton(
                            icon = Icons.Default.AddBox,
                            label = "New Product",
                            color = TechOrange,
                            modifier = Modifier.weight(1f)
                        ) {
                            viewModel.showAddProductDialog.value = true
                        }

                        QuickActionButton(
                            icon = Icons.Default.Handyman,
                            label = "Log Ticket",
                            color = TechBlue,
                            modifier = Modifier.weight(1f)
                        ) {
                            viewModel.showAddRepairDialog.value = true
                        }

                        QuickActionButton(
                            icon = Icons.Default.Sync,
                            label = "Sync Cloud",
                            color = WarningAmber,
                            modifier = Modifier.weight(1f)
                        ) {
                            viewModel.refreshAll()
                        }
                    }
                }
            }
        }

        // Online Rider Fleet Section
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, BorderDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.DirectionsBike, contentDescription = null, tint = TechOrange)
                            Text("Delivery Fleet & Couriers", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextWhite)
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SuccessGreen.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "${riders.count { it.isOnline }} Online",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        riders.forEach { r ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DarkNavyBackground,
                                border = BorderStroke(1.dp, BorderDark),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(if (r.isOnline) SuccessGreen else DangerRed)
                                        )
                                        Column {
                                            Text(r.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextWhite)
                                            Text("${r.vehiclePlate} • Base: ${r.depotBase}", fontSize = 11.sp, color = TextMuted)
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = TechOrange, modifier = Modifier.size(14.dp))
                                        Text("${r.rating}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextWhite)
                                        Text("(${r.completedTrips} trips)", fontSize = 10.sp, color = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Warehouse Low Stock Stream
        if (lowStockProducts.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Warehouse Low Stock Alerts",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = DangerRed
                    )
                    Text(
                        text = "View Catalog →",
                        fontSize = 12.sp,
                        color = TextMuted,
                        modifier = Modifier.clickable { onNavigateTab("inventory") }
                    )
                }
            }

            items(lowStockProducts) { p ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(p.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextWhite)
                            Text("SKU: ${p.sku} • Stock remaining: ${p.stock}", fontSize = 11.sp, color = DangerRed)
                        }

                        Button(
                            onClick = { viewModel.adjustStock(p.id, +10) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("+10 Restock", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        // Recent Orders Feed
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Orders Stream",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextWhite
                )
                Text(
                    text = "See All (${orders.size}) →",
                    fontSize = 12.sp,
                    color = TechOrange,
                    modifier = Modifier.clickable { onNavigateTab("orders") }
                )
            }
        }

        items(orders.take(4)) { ord ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, BorderDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("#${ord.orderId}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextWhite)
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = when (ord.status) {
                                    "DELIVERED" -> SuccessGreen.copy(alpha = 0.2f)
                                    "DISPATCHED" -> TechOrange.copy(alpha = 0.2f)
                                    else -> WarningAmber.copy(alpha = 0.2f)
                                }
                            ) {
                                Text(
                                    text = ord.status,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (ord.status) {
                                        "DELIVERED" -> SuccessGreen
                                        "DISPATCHED" -> TechOrange
                                        else -> WarningAmber
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(ord.customerName, fontSize = 12.sp, color = TextMuted)
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text("KSh ${ord.total.toInt()}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EmeraldPrimary)
                        Text(ord.paymentMethod, fontSize = 10.sp, color = TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun QuickActionButton(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
        }
    }
}
