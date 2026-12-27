package com.reign.electronics.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.reign.electronics.data.model.RepairIntakeMethod
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import com.reign.electronics.ui.components.RepairProgressCard
import com.reign.electronics.ui.theme.*
import com.reign.electronics.ui.viewmodel.MainViewModel

@Composable
fun RepairsScreen(
    viewModel: MainViewModel
) {
    val tickets by viewModel.repairTickets.collectAsState()
    val searchedTicket by viewModel.searchedTicket.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showBookingForm by remember { mutableStateOf(false) }

    // Form inputs
    var customerName by remember { mutableStateOf("Vincent Nyasani") }
    var customerPhone by remember { mutableStateOf("+254 700 123 456") }
    var deviceModel by remember { mutableStateOf("") }
    var issueDesc by remember { mutableStateOf("") }
    var selectedIntakeMethod by remember { mutableStateOf(RepairIntakeMethod.DROP_OFF) }
    var pickupAddress by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 90.dp)
    ) {
        // 1. Title Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Slate900)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(ReignOrange),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Reign Care & Repair Lab",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Certified technician diagnostics & live tracking",
                                color = Slate400,
                                fontSize = 13.5.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Lookup search bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            viewModel.searchRepairTicket(it)
                        },
                        placeholder = {
                            Text(
                                text = "Track ticket (e.g. REP-102)...",
                                color = Slate400,
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = ReignOrange
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    viewModel.searchRepairTicket("")
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = Slate400
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = ReignOrange,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        singleLine = true
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 2. Searched Ticket Display
        if (searchedTicket != null) {
            item {
                Text(
                    text = "Search Result",
                    color = Slate900,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                RepairProgressCard(ticket = searchedTicket!!)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // 3. Book a Repair Button / Form
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showBookingForm = !showBookingForm },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(ReignOrange.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = ReignOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Book a Device Diagnostic",
                                    color = Slate900,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Free assessment at our 48 Tech Ave Flagship",
                                    color = Slate500,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Text(
                            text = if (showBookingForm) "Close" else "Open Form",
                            color = ReignOrange,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    AnimatedVisibility(visible = showBookingForm) {
                        Column(modifier = Modifier.padding(top = 14.dp)) {
                            OutlinedTextField(
                                value = customerName,
                                onValueChange = { customerName = it },
                                label = { Text("Customer Name") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customerPhone,
                                onValueChange = { customerPhone = it },
                                label = { Text("Contact Phone") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = deviceModel,
                                onValueChange = { deviceModel = it },
                                label = { Text("Device Model (e.g. MacBook Pro, PS5, Galaxy S24)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = issueDesc,
                                onValueChange = { issueDesc = it },
                                label = { Text("Fault / Problem Description") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                maxLines = 3
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Device Intake & Handover Option:",
                                color = Slate900,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Option 1: Drop off at pick up station
                                val isDropOff = selectedIntakeMethod == RepairIntakeMethod.DROP_OFF
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedIntakeMethod = RepairIntakeMethod.DROP_OFF },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isDropOff) Color(0xFFF0FDF4) else Color(0xFFF8FAFC)
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isDropOff) 2.dp else 1.dp,
                                        color = if (isDropOff) Color(0xFF16A34A) else Slate200
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Storefront,
                                                contentDescription = null,
                                                tint = if (isDropOff) Color(0xFF16A34A) else Slate400,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Drop-off Station",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDropOff) Color(0xFF16A34A) else Slate900
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Drop device at 48 Tech Ave Flagship Hub",
                                            fontSize = 11.sp,
                                            color = Slate500,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }

                                // Option 2: Request Rider Pick-up
                                val isRider = selectedIntakeMethod == RepairIntakeMethod.RIDER_PICKUP
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedIntakeMethod = RepairIntakeMethod.RIDER_PICKUP },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isRider) Color(0xFFFFF7ED) else Color(0xFFF8FAFC)
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isRider) 2.dp else 1.dp,
                                        color = if (isRider) ReignOrange else Slate200
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.TwoWheeler,
                                                contentDescription = null,
                                                tint = if (isRider) ReignOrange else Slate400,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Request Rider",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isRider) ReignOrange else Slate900
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Rider dispatched to collect from doorstep",
                                            fontSize = 11.sp,
                                            color = Slate500,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                            }

                            if (selectedIntakeMethod == RepairIntakeMethod.RIDER_PICKUP) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = pickupAddress,
                                    onValueChange = { pickupAddress = it },
                                    label = { Text("Pick-up Location / Building / Estate") },
                                    placeholder = { Text("e.g. Kilimani, Wood Avenue, Flat 4B") },
                                    leadingIcon = {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = ReignOrange)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    singleLine = true
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    if (deviceModel.isNotBlank() && issueDesc.isNotBlank()) {
                                        if (selectedIntakeMethod == RepairIntakeMethod.RIDER_PICKUP && pickupAddress.isBlank()) {
                                            viewModel.showSnackbar("Please enter your doorstep pick-up address.")
                                            return@Button
                                        }
                                        viewModel.bookRepair(
                                            customerName,
                                            customerPhone,
                                            deviceModel,
                                            issueDesc,
                                            selectedIntakeMethod,
                                            if (selectedIntakeMethod == RepairIntakeMethod.RIDER_PICKUP) pickupAddress else "Reign Flagship Center (48 Tech Ave)"
                                        )
                                        deviceModel = ""
                                        issueDesc = ""
                                        pickupAddress = ""
                                        showBookingForm = false
                                    } else {
                                        viewModel.showSnackbar("Please enter device model and fault description.")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = ReignOrange),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (selectedIntakeMethod == RepairIntakeMethod.RIDER_PICKUP) "Request Rider & Submit Ticket" else "Submit Pick-up Station Drop-off Ticket",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // 4. Active Repair Tickets
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "My Registered Tickets (${tickets.size})",
                    color = Slate900,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Updated Live",
                    color = EmeraldGreen,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        items(tickets) { ticket ->
            RepairProgressCard(ticket = ticket)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
