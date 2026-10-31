package com.reign.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
    val isConnected by viewModel.isServerConnected.collectAsState()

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
                            text = "Flagship Store & Workshop Operations",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isConnected) SuccessGreen.copy(alpha = 0.15f) else DangerRed.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, if (isConnected) SuccessGreen else DangerRed)
                    ) {
                        Text(
                            text = if (isConnected) "● Server Online" else "● Server Offline",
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
                        subtitle = "+14.2% vs last week",
                        icon = Icons.Default.Payments,
                        accentColor = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Customer Orders",
                        value = "${stats.totalOrdersCount}",
                        subtitle = "Online & POS orders",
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
                        title = "Active Repairs",
                        value = "${stats.activeRepairsCount}",
                        subtitle = "Diagnostic & Work bench",
                        icon = Icons.Default.Build,
                        accentColor = TechBlue,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Low Stock Alerts",
                        value = "${stats.lowStockCount}",
                        subtitle = "Need warehouse re-order",
                        icon = Icons.Default.Warning,
                        accentColor = DangerRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Action Shortcuts Bar
        item {
            Text(
                text = "QUICK ACTIONS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionButton(
                    title = "New POS Sale",
                    icon = Icons.Default.PointOfSale,
                    color = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    onNavigateTab("pos")
                }

                QuickActionButton(
                    title = "Add Product",
                    icon = Icons.Default.AddCircle,
                    color = TechOrange,
                    modifier = Modifier.weight(1f)
                ) {
                    viewModel.showAddProductDialog.value = true
                }

                QuickActionButton(
                    title = "Log Repair",
                    icon = Icons.Default.Handyman,
                    color = TechBlue,
                    modifier = Modifier.weight(1f)
                ) {
                    viewModel.showAddRepairDialog.value = true
                }

                QuickActionButton(
                    title = "Sync DB",
                    icon = Icons.Default.Sync,
                    color = TextMuted,
                    modifier = Modifier.weight(1f)
                ) {
                    viewModel.refreshAll()
                }
            }
        }

        // Recent Orders Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT ORDERS & DISPATCH",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "View All →",
                    fontSize = 12.sp,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateTab("orders") }
                )
            }
        }

        val recentOrders = orders.take(4)
        if (recentOrders.isEmpty()) {
            item {
                Text("No recent orders recorded.", color = TextMuted, fontSize = 13.sp)
            }
        } else {
            items(recentOrders) { ord ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("#${ord.orderId}", fontWeight = FontWeight.Bold, color = TextWhite)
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
                            Text(ord.customerName, fontSize = 12.sp, color = TextMuted)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("KSh ${ord.total.toInt()}", fontWeight = FontWeight.Black, color = EmeraldPrimary, fontSize = 15.sp)
                            Text(ord.paymentMethod, fontSize = 10.sp, color = TextMuted)
                        }
                    }
                }
            }
        }

        // Low Stock Items Warning
        val lowStockProducts = products.filter { it.stock in 1..5 }.take(3)
        if (lowStockProducts.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "LOW STOCK WARNINGS (NEED REORDER)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DangerRed,
                    letterSpacing = 1.sp
                )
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
                            Text("Category: ${p.category} | SKU: ${p.sku}", fontSize = 11.sp, color = TextMuted)
                        }
                        Button(
                            onClick = { viewModel.adjustStock(p.id, 10) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TechOrange),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("+10 Stock", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickActionButton(
    title: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, BorderDark),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .padding(10.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite,
                maxLines = 1
            )
        }
    }
}
