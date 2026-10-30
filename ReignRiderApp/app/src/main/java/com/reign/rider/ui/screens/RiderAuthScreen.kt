package com.reign.rider.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.rider.ui.theme.*
import com.reign.rider.ui.viewmodel.RiderViewModel

@Composable
fun RiderAuthScreen(
    viewModel: RiderViewModel,
    onAuthSuccess: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Register, 1 = Login

    // Register Form Fields
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var nationalId by remember { mutableStateOf("") }
    var vehiclePlate by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf("Motorcycle") }
    var depotBase by remember { mutableStateOf("Molo Central Depot") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    // Login Form Fields
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }

    val isAuthenticating by viewModel.isAuthenticating.collectAsState()
    val authError by viewModel.authError.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = RiderDarkBg
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Logo & Badge
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(ReignOrange, RiderOrangeGlow)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsBike,
                        contentDescription = "Reign Rider",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "REIGN RIDER DISPATCH",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Slate100,
                    letterSpacing = 1.sp
                )

                Text(
                    text = "Official Delivery Fleet & LPG Express Partner",
                    fontSize = 12.5.sp,
                    color = Slate400,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Mode Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(RiderCardBg)
                        .border(1.dp, RiderSurface, RoundedCornerShape(30.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Create Account Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(25.dp))
                            .background(if (selectedTab == 0) ReignOrange else Color.Transparent)
                            .clickable {
                                selectedTab = 0
                                viewModel.clearAuthError()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Create Rider Account",
                            color = if (selectedTab == 0) Color.White else Slate400,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Sign In Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(25.dp))
                            .background(if (selectedTab == 1) ReignOrange else Color.Transparent)
                            .clickable {
                                selectedTab = 1
                                viewModel.clearAuthError()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Rider Sign In",
                            color = if (selectedTab == 1) Color.White else Slate400,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Error Banner
            if (authError != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF451A1A)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = OfflineRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = authError ?: "",
                                color = Color(0xFFFCA5A5),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Tab 0: Create Rider Account Form
            if (selectedTab == 0) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = RiderCardBg),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, RiderSurface)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Rider Driver Onboarding",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate100
                            )

                            // 1. Full Name
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Full Name (e.g. Samuel Kimani)") },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = ReignOrange)
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = getRiderTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            // 2. Phone
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Mobile Phone (0712 345 678)") },
                                leadingIcon = {
                                    Icon(Icons.Default.Phone, contentDescription = null, tint = ReignOrange)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = getRiderTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            // 3. National ID
                            OutlinedTextField(
                                value = nationalId,
                                onValueChange = { nationalId = it },
                                label = { Text("National ID / Passport No.") },
                                leadingIcon = {
                                    Icon(Icons.Default.Badge, contentDescription = null, tint = Slate400)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = getRiderTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            // 4. Vehicle Type Selection
                            Column {
                                Text(
                                    text = "Vehicle Category",
                                    fontSize = 12.sp,
                                    color = Slate400,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Motorcycle", "Tuk-Tuk", "Pickup").forEach { type ->
                                        val isSelected = vehicleType == type
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) ReignOrange.copy(alpha = 0.2f) else RiderSurface)
                                                .border(
                                                    1.dp,
                                                    if (isSelected) ReignOrange else Color.Transparent,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable { vehicleType = type }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = type,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) ReignOrange else Slate300
                                            )
                                        }
                                    }
                                }
                            }

                            // 5. Vehicle Number Plate
                            OutlinedTextField(
                                value = vehiclePlate,
                                onValueChange = { vehiclePlate = it.uppercase() },
                                label = { Text("Vehicle Plate (e.g. KMDF 492X)") },
                                leadingIcon = {
                                    Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = Slate400)
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = getRiderTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            // 6. Depot Base
                            OutlinedTextField(
                                value = depotBase,
                                onValueChange = { depotBase = it },
                                label = { Text("Home Depot (e.g. Molo Central Depot)") },
                                leadingIcon = {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Slate400)
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = getRiderTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            // 7. Security PIN / Password
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Create 4-Digit PIN or Password") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = ReignOrange)
                                },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = null,
                                            tint = Slate400
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = getRiderTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Submit Button
                            Button(
                                onClick = {
                                    viewModel.registerRider(
                                        name = name,
                                        phone = phone,
                                        password = password,
                                        vehiclePlate = vehiclePlate,
                                        vehicleType = vehicleType,
                                        nationalId = nationalId,
                                        depotBase = depotBase,
                                        onSuccess = onAuthSuccess
                                    )
                                },
                                enabled = !isAuthenticating && name.isNotBlank() && phone.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ReignOrange),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isAuthenticating) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = "Register as Reign Rider",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tab 1: Rider Sign In Form
            if (selectedTab == 1) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = RiderCardBg),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, RiderSurface)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Sign In to Dispatch Terminal",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate100
                            )

                            OutlinedTextField(
                                value = loginIdentifier,
                                onValueChange = { loginIdentifier = it },
                                label = { Text("Phone Number or Rider ID (e.g. RDR-801)") },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = ReignOrange)
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = getRiderTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            OutlinedTextField(
                                value = loginPassword,
                                onValueChange = { loginPassword = it },
                                label = { Text("Security PIN / Password") },
                                leadingIcon = {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = ReignOrange)
                                },
                                trailingIcon = {
                                    IconButton(onClick = { showLoginPassword = !showLoginPassword }) {
                                        Icon(
                                            imageVector = if (showLoginPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = null,
                                            tint = Slate400
                                        )
                                    }
                                },
                                visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = getRiderTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Button(
                                onClick = {
                                    viewModel.loginRider(
                                        identifier = loginIdentifier,
                                        password = loginPassword,
                                        onSuccess = onAuthSuccess
                                    )
                                },
                                enabled = !isAuthenticating && loginIdentifier.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ReignOrange),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isAuthenticating) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = "Sign In & Go Online",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color.White
                                    )
                                }
                            }

                            // Quick Demo Access button
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RiderSurface)
                                    .clickable {
                                        viewModel.loginRider(
                                            identifier = "RDR-801",
                                            password = "password123",
                                            onSuccess = onAuthSuccess
                                        )
                                    }
                                    .padding(vertical = 12.dp, horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "⚡ Instant Sign In as Samson Kimani (RDR-801)",
                                    fontSize = 12.sp,
                                    color = OnlineGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                Text(
                    text = "Reign Electronics & Mali Mali Dispatch System • v1.0",
                    fontSize = 11.sp,
                    color = Slate500
                )
            }
        }
    }
}

@Composable
private fun getRiderTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = RiderDarkBg,
    unfocusedContainerColor = RiderDarkBg,
    focusedBorderColor = ReignOrange,
    unfocusedBorderColor = RiderSurface,
    focusedTextColor = Slate100,
    unfocusedTextColor = Slate100,
    focusedLabelColor = ReignOrange,
    unfocusedLabelColor = Slate400,
    cursorColor = ReignOrange
)
