package com.reign.rider.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.rider.ui.theme.*
import com.reign.rider.ui.viewmodel.RiderViewModel

@Composable
fun RiderEarningsScreen(
    viewModel: RiderViewModel
) {
    val rider by viewModel.riderProfile.collectAsState()
    val completedOrders by viewModel.completedOrders.collectAsState()

    var showWithdrawDialog by remember { mutableStateOf(false) }
    var withdrawPhone by remember { mutableStateOf(rider.phone) }
    var withdrawSuccess by remember { mutableStateOf(false) }

    if (showWithdrawDialog) {
        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = OnlineGreen, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("M-Pesa Instant Cashout", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            text = {
                Column {
                    Text(
                        "Withdraw your delivery payouts and fuel allowance instantly to your Safaricom M-Pesa line.",
                        color = Slate400,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Available Balance: KSh %,d".format((rider.todayEarningsKsh + rider.fuelAllowanceKsh).toInt()),
                        color = OnlineGreen,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = withdrawPhone,
                        onValueChange = { withdrawPhone = it },
                        label = { Text("M-Pesa Phone Number") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWithdrawDialog = false
                        withdrawSuccess = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OnlineGreen)
                ) {
                    Text("Confirm Withdraw", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWithdrawDialog = false }) {
                    Text("Cancel", color = Slate400)
                }
            },
            containerColor = RiderCardBg
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RiderDarkBg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Text(
                text = "Rider Wallet & Earnings",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Molo Hub Delivery Dispatch Account",
                color = Slate400,
                fontSize = 13.5.sp
            )
        }

        // Total Balance Hero Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = RiderCardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Total Available Balance", color = Slate400, fontSize = 13.5.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "KSh %,d".format((rider.todayEarningsKsh + rider.fuelAllowanceKsh).toInt()),
                        color = OnlineGreen,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• Delivery Payouts: KSh %,d".format(rider.todayEarningsKsh.toInt()), color = Slate300, fontSize = 13.sp)
                        Text("• Fuel Subsidy: KSh %,d".format(rider.fuelAllowanceKsh.toInt()), color = SkyBlue, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { showWithdrawDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = OnlineGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Withdraw to M-Pesa", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }

        // Shift Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = RiderCardBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Trips Today", color = Slate400, fontSize = 12.sp)
                        Text("${rider.completedTripsToday}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("100% on time", color = OnlineGreen, fontSize = 11.5.sp)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = RiderCardBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Avg. Fee / Trip", color = Slate400, fontSize = 12.sp)
                        Text("KSh 260", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Express tier", color = ReignOrange, fontSize = 11.5.sp)
                    }
                }
            }
        }

        // Completed Trips History
        item {
            Text(
                text = "Completed Trips History (${completedOrders.size})",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        items(completedOrders) { order ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = RiderCardBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(OnlineGreen.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = OnlineGreen, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(order.cylinderDetail, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Text("To: ${order.customerName} • ${order.deliveryAddress}", color = Slate400, fontSize = 12.sp, maxLines = 1)
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text("+ KSh %,d".format(order.deliveryFeePayout.toInt()), color = OnlineGreen, fontSize = 15.sp, fontWeight = FontWeight.Black)
                        Text("Cleared", color = Slate500, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
