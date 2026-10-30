package com.reign.rider.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.reign.rider.data.model.DeliveryOrderStatus
import com.reign.rider.ui.theme.*
import com.reign.rider.ui.viewmodel.RiderViewModel

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RiderActiveDeliveryScreen(
    viewModel: RiderViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEarnings: () -> Unit
) {
    val context = LocalContext.current
    val activeOrder by viewModel.activeOrder.collectAsState()

    var sealVerified by remember { mutableStateOf(false) }
    var leakTestDone by remember { mutableStateOf(false) }
    var cashCollectedConfirmed by remember { mutableStateOf(false) }
    var photoTaken by remember { mutableStateOf(false) }
    var showCompletionDialog by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            photoTaken = true
        }
    }

    if (activeOrder == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RiderDarkBg)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.DirectionsBike,
                    contentDescription = null,
                    tint = Slate500,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No Active Delivery",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Accept incoming gas orders from your Dashboard.",
                    color = Slate400,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onNavigateBack,
                    colors = ButtonDefaults.buttonColors(containerColor = ReignOrange)
                ) {
                    Text("Return to Dashboard", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val order = activeOrder!!

    // Success Completion Dialog
    if (showCompletionDialog) {
        AlertDialog(
            onDismissRequest = {
                showCompletionDialog = false
                onNavigateToEarnings()
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = OnlineGreen, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delivery Completed!", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            text = {
                Column {
                    Text(
                        "Cylinder successfully delivered to ${order.customerName}. Payment verified and delivery fee credited.",
                        color = Slate300,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = RiderSurface),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Rider Payout Credited: + KSh %,d".format(order.deliveryFeePayout.toInt()), color = OnlineGreen, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Text("Payment: ${order.paymentMode}", color = Slate400, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCompletionDialog = false
                        viewModel.completeDelivery()
                        onNavigateToEarnings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OnlineGreen)
                ) {
                    Text("View My Earnings", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            containerColor = RiderCardBg
        )
    }

    val mapHtml = remember(order.customerLat, order.customerLng) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <style>
                html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; }
                .leaflet-control-attribution { display: none !important; }
                .rider-bike {
                    background: #10B981;
                    border: 3px solid #FFFFFF;
                    border-radius: 50%;
                    width: 22px;
                    height: 22px;
                    box-shadow: 0 4px 12px rgba(0,0,0,0.5);
                }
                .customer-pin {
                    background: #FF5722;
                    border: 3px solid #FFFFFF;
                    border-radius: 50%;
                    width: 24px;
                    height: 24px;
                    box-shadow: 0 4px 12px rgba(0,0,0,0.5);
                }
            </style>
        </head>
        <body>
            <div id="map"></div>
            <script>
                var riderLat = -0.2472;
                var riderLng = 35.7330;
                var targetLat = ${order.customerLat};
                var targetLng = ${order.customerLng};

                var map = L.map('map', { zoomControl: false }).setView([riderLat, riderLng], 15);
                L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19 }).addTo(map);

                // Rider Marker
                var riderIcon = L.divIcon({ className: 'rider-bike', iconSize: [22, 22], iconAnchor: [11, 11] });
                L.marker([riderLat, riderLng], { icon: riderIcon }).addTo(map).bindPopup("<b>You (Reign Rider)</b>");

                // Customer Target Pin
                var custIcon = L.divIcon({ className: 'customer-pin', iconSize: [24, 24], iconAnchor: [12, 12] });
                L.marker([targetLat, targetLng], { icon: custIcon }).addTo(map).bindPopup("<b>${order.customerName} Doorstep</b>");

                // Glowing GPS navigation polyline
                var latlngs = [
                    [riderLat, riderLng],
                    [-0.2460, 35.7340],
                    [targetLat, targetLng]
                ];
                L.polyline(latlngs, { color: '#0EA5E9', weight: 6, opacity: 0.85 }).addTo(map);
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RiderDarkBg)
    ) {
        // Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(RiderCardBg)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ORDER #${order.id}",
                    color = ReignOrange,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = order.status.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Open in External Google Maps
            IconButton(
                onClick = {
                    val gmmIntentUri = Uri.parse("google.navigation:q=${order.customerLat},${order.customerLng}&mode=d")
                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                    mapIntent.setPackage("com.google.android.apps.maps")
                    try {
                        context.startActivity(mapIntent)
                    } catch (e: Exception) {
                        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${order.customerLat},${order.customerLng}"))
                        context.startActivity(browserIntent)
                    }
                },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(RiderCardBg)
            ) {
                Icon(Icons.Default.Directions, contentDescription = "External Map", tint = NavBlue)
            }
        }

        // ==========================================
        // 1. LIVE TURN-BY-TURN INSTRUCTION BANNER
        // ==========================================
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = NavBlue)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (order.status == DeliveryOrderStatus.ACCEPTED) "Head to Reign Depot on Posta Rd" else "In 200m, Arrive at Customer Doorstep",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${order.distanceKm} km remaining • Est: ${order.estimatedMinutes} mins",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp
                    )
                }
            }
        }

        // ==========================================
        // 2. REAL STREET NAVIGATION MAP
        // ==========================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Slate700, RoundedCornerShape(16.dp))
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        webViewClient = WebViewClient()
                        loadDataWithBaseURL("https://openstreetmap.org", mapHtml, "text/html", "UTF-8", null)
                    }
                }
            )
        }

        // ==========================================
        // 3. CUSTOMER CONTACT & DELIVERY CHECKLIST
        // ==========================================
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Customer Details Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RiderCardBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(order.customerName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text(order.customerPhone, color = Slate400, fontSize = 13.sp)
                            }

                            // 1-Tap Call Customer
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.customerPhone}"))
                                        context.startActivity(intent)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = OnlineGreen),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Call", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "📍 ${order.deliveryAddress}",
                            color = Slate200,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (order.landmarkNotes.isNotBlank()) {
                            Text(
                                text = "Gate/Notes: ${order.landmarkNotes}",
                                color = AlertAmber,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Cylinder & Payment Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RiderCardBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = ReignOrange, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(order.cylinderDetail, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }

                            Text(
                                text = "KSh %,d".format(order.orderAmount.toInt()),
                                color = ReignOrange,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Payment: ${order.paymentMode}",
                                color = if (order.paymentMode.contains("Cash")) AlertAmber else OnlineGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Rider Payout: KSh %,d".format(order.deliveryFeePayout.toInt()),
                                color = OnlineGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        if (order.returnEmptyCylinder) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AlertAmber.copy(alpha = 0.15f))
                                    .border(1.dp, AlertAmber.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("🔄", fontSize = 15.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "Return Empty Gas Cylinder Required",
                                            color = AlertAmber,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Collect empty cylinder from customer & return to depot",
                                            color = Slate300,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        if (order.collectCash || order.cashAmountToCollect > 0.0) {
                            val cashAmount = if (order.cashAmountToCollect > 0.0) order.cashAmountToCollect else order.orderAmount
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(OnlineGreen.copy(alpha = 0.15f))
                                    .border(1.dp, OnlineGreen.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("💵", fontSize = 15.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "Collect Cash: KSh %,d".format(cashAmount.toInt()),
                                            color = OnlineGreen,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Collect exact cash payment before releasing cylinder",
                                            color = Slate300,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Proof of Delivery & Safety Checklist (Once arrived)
            if (order.status == DeliveryOrderStatus.ARRIVED) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RiderCardBg)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Delivery Verification & Proof", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))

                            // Checkbox 1: Seal
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = sealVerified,
                                    onCheckedChange = { sealVerified = it },
                                    colors = CheckboxDefaults.colors(checkedColor = OnlineGreen)
                                )
                                Text("Anti-Tamper Genuine Seal Intact", color = Slate200, fontSize = 13.sp)
                            }

                            // Checkbox 2: Leak Test
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = leakTestDone,
                                    onCheckedChange = { leakTestDone = it },
                                    colors = CheckboxDefaults.colors(checkedColor = OnlineGreen)
                                )
                                Text("Safety Gas Leak Test Passed", color = Slate200, fontSize = 13.sp)
                            }

                            // Checkbox 3: Cash Collected
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = cashCollectedConfirmed,
                                    onCheckedChange = { cashCollectedConfirmed = it },
                                    colors = CheckboxDefaults.colors(checkedColor = OnlineGreen)
                                )
                                Text("Collected KSh %,d from Customer".format(order.orderAmount.toInt()), color = Slate200, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Camera Photo Capture for Proof of Delivery
                            OutlinedButton(
                                onClick = { cameraLauncher.launch(null) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = if (photoTaken) OnlineGreen else ReignOrange)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (photoTaken) "Proof Photo Captured \u2713" else "Take Doorstep Proof Photo",
                                    color = if (photoTaken) OnlineGreen else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // ==========================================
            // 4. ACTION STEPPER BUTTON
            // ==========================================
            item {
                when (order.status) {
                    DeliveryOrderStatus.ACCEPTED -> {
                        Button(
                            onClick = { viewModel.markPickedUpFromDepot() },
                            colors = ButtonDefaults.buttonColors(containerColor = ReignOrange),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text("Confirm Cylinder Picked Up from Depot", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    DeliveryOrderStatus.PICKED_UP -> {
                        Button(
                            onClick = { viewModel.markArrivedAtDoorstep() },
                            colors = ButtonDefaults.buttonColors(containerColor = NavBlue),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Arrived at Customer Doorstep", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    DeliveryOrderStatus.ARRIVED -> {
                        Button(
                            onClick = { showCompletionDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = OnlineGreen),
                            shape = RoundedCornerShape(14.dp),
                            enabled = sealVerified && cashCollectedConfirmed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Complete Handover & Earn Payout", fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}
