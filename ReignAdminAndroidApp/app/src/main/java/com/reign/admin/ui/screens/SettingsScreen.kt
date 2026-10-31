package com.reign.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
fun SettingsScreen(viewModel: AdminViewModel) {
    val currentUrl by viewModel.serverUrl.collectAsState()
    val isConnected by viewModel.isServerConnected.collectAsState()
    var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkNavyBackground)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Column {
            Text("Admin Settings", fontWeight = FontWeight.Black, fontSize = 20.sp, color = TextWhite)
            Text("Backend server endpoints & terminal configuration", fontSize = 12.sp, color = TextMuted)
        }

        // Active Staff Profile Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TechOrange.copy(alpha = 0.2f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin", tint = TechOrange, modifier = Modifier.size(28.dp))
                    }
                }

                Column {
                    Text("Marcus Vance (Lead Engineer)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextWhite)
                    Text("Role: SUPER_ADMIN • Store Flagship Hub", fontSize = 12.sp, color = TextMuted)
                    Text("marcus@reignshop.com", fontSize = 11.sp, color = TechBlue)
                }
            }
        }

        // Backend Server Endpoint Configuration
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("BACKEND API SERVER URL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isConnected) SuccessGreen.copy(alpha = 0.2f) else DangerRed.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = if (isConnected) "CONNECTED" else "UNREACHABLE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isConnected) SuccessGreen else DangerRed,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("API Base URL") },
                    placeholder = { Text("http://10.0.2.2:5000/api") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = EmeraldPrimary
                    )
                )

                Text(
                    text = "Tip: Use 'http://10.0.2.2:5000/api' for Android Emulator, or your LAN IP (e.g. 'http://192.168.1.50:5000/api') or public Ngrok tunnel for physical devices.",
                    fontSize = 11.sp,
                    color = TextMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.updateServerUrl(urlInput) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Save & Connect", fontWeight = FontWeight.Bold, color = DarkNavyBackground)
                    }

                    OutlinedButton(
                        onClick = { viewModel.refreshAll() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BorderDark)
                    ) {
                        Text("Test Ping", color = TextWhite)
                    }
                }
            }
        }

        // Store Information Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("STORE & WORKSHOP LOCATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                Text("📍 Reign Electronics & Mali Mali", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextWhite)
                Text("48 Tech Avenue Flagship Hub, Nairobi CBD", fontSize = 12.sp, color = TextMuted)
                Text("Operating Hours: Mon - Sat 8:30 AM - 8:30 PM", fontSize = 12.sp, color = TextMuted)
                Text("Workshop Queue: 4 Technicians on Duty", fontSize = 12.sp, color = TechOrange)
            }
        }

        // App Version
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text("Reign Admin Android App v1.0.0 (Production Build)", fontSize = 11.sp, color = TextMuted)
        }
    }
}
