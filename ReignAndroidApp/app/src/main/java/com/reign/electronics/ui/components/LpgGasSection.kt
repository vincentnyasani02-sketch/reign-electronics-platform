package com.reign.electronics.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import com.reign.electronics.util.LocationHelper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.reign.electronics.data.repository.ProductRepository
import com.reign.electronics.data.model.Product
import com.reign.electronics.ui.theme.*

data class GasBrand(val name: String, val brandColor: Color)

@Composable
fun LpgGasSection(
    onOrderGas: (title: String, price: Double, brand: String, size: String, type: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lpgImages by ProductRepository.lpgCylinderImages.collectAsState()
    val context = LocalContext.current

    var selectedSize by remember { mutableStateOf("13kg") } // "6kg", "13kg", "50kg"
    var isRefillOnly by remember { mutableStateOf(true) } // true: refill, false: complete cylinder
    var selectedBrand by remember { mutableStateOf("ProGas") }
    var deliveryLocation by remember { mutableStateOf("Molo Posta Rd, Central Molo Hub") }
    var deliveryScheduledTime by remember { mutableStateOf("⚡ Express Now (15-25 mins)") }
    var showUberMapDialog by remember { mutableStateOf(false) }
    var isFetchingLocation by remember { mutableStateOf(false) }
    var selectedGasPayment by remember { mutableStateOf("Cash on Delivery") }

    if (showUberMapDialog) {
        UberGasDeliveryMapDialog(
            initialAddress = deliveryLocation,
            onDismiss = { showUberMapDialog = false },
            onConfirmLocation = { markedAddr, timeSlot, _ ->
                deliveryLocation = markedAddr
                deliveryScheduledTime = timeSlot
                showUberMapDialog = false
            }
        )
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val ok = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                 perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            isFetchingLocation = true
            LocationHelper.fetchLiveLocation(context) { addr, success ->
                isFetchingLocation = false
                if (success) deliveryLocation = addr
            }
        }
    }

    val brands = listOf(
        GasBrand("ProGas", EmeraldGreen),
        GasBrand("K-Gas", AmberGold),
        GasBrand("TotalEnergies", RoseRed),
        GasBrand("Afrigas", SkyBlue)
    )

    // Dynamic pricing based on selections configured live by Web Admin
    val lpgConfigPrices by com.reign.electronics.data.repository.AppConfigRepository.lpgPrices.collectAsState()
    val price6kg = lpgConfigPrices["6kg"] ?: 1450.0
    val price13kg = lpgConfigPrices["13kg"] ?: 3200.0
    val price50kg = lpgConfigPrices["50kg"] ?: 11500.0

    val price = when (selectedSize) {
        "6kg" -> if (isRefillOnly) price6kg else (price6kg + 1800.0)
        "13kg" -> if (isRefillOnly) price13kg else (price13kg + 3500.0)
        else -> if (isRefillOnly) price50kg else (price50kg + 9500.0) // 50kg
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Slate900)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Slate900, Color(0xFF1A1C29), Slate900)
                    )
                )
                .padding(16.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ReignOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "LPG Gas",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "LPG Gas Express Delivery",
                                color = Color.White,
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ElectricBolt,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "15-Min Doorstep Dispatch in Molo & Surroundings",
                                color = AmberGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Safety Seal Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(EmeraldGreen.copy(alpha = 0.18f))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "100% Sealed",
                        color = EmeraldGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1. Order Type Switcher (Refill Exchange vs New Complete Set)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Slate800)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isRefillOnly) ReignOrange else Color.Transparent)
                        .clickable { isRefillOnly = true }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "\uD83D\uDD04 Refill Exchange",
                        color = if (isRefillOnly) Color.White else Slate400,
                        fontSize = 14.sp,
                        fontWeight = if (isRefillOnly) FontWeight.Bold else FontWeight.Medium
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (!isRefillOnly) ReignOrange else Color.Transparent)
                        .clickable { isRefillOnly = false }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "\uD83C\uDD95 Complete Cylinder Set",
                        color = if (!isRefillOnly) Color.White else Slate400,
                        fontSize = 14.sp,
                        fontWeight = if (!isRefillOnly) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Cylinder Sizes Selection
            Text(
                text = "Choose Cylinder Size:",
                color = Slate200,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GasSizeOption(
                    size = "6kg",
                    label = "Compact / Meeko",
                    subLabel = if (isRefillOnly) "KSh 1,200" else "KSh 3,200",
                    isSelected = selectedSize == "6kg",
                    onClick = { selectedSize = "6kg" },
                    modifier = Modifier.weight(1f)
                )

                GasSizeOption(
                    size = "13kg",
                    label = "Home Standard",
                    subLabel = if (isRefillOnly) "KSh 2,800" else "KSh 6,500",
                    isSelected = selectedSize == "13kg",
                    onClick = { selectedSize = "13kg" },
                    modifier = Modifier.weight(1.1f)
                )

                GasSizeOption(
                    size = "50kg",
                    label = "Commercial",
                    subLabel = if (isRefillOnly) "KSh 11,500" else "KSh 22,000",
                    isSelected = selectedSize == "50kg",
                    onClick = { selectedSize = "50kg" },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Brand Selector
            Text(
                text = "Select Gas Brand:",
                color = Slate200,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                brands.forEach { b ->
                    val isChosen = selectedBrand == b.name
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isChosen) b.brandColor.copy(alpha = 0.25f) else Slate800)
                            .border(
                                width = if (isChosen) 1.5.dp else 1.dp,
                                color = if (isChosen) b.brandColor else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedBrand = b.name }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = b.name,
                            color = if (isChosen) Color.White else Slate300,
                            fontSize = 13.sp,
                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Admin-Uploaded Live Cylinder Photo Preview
            val activeCylinderUrl = lpgImages[selectedBrand]
                ?: lpgImages[selectedSize]
                ?: "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80"

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Slate800.copy(alpha = 0.7f))
                    .border(1.dp, Slate700, RoundedCornerShape(12.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = activeCylinderUrl,
                    contentDescription = "$selectedBrand $selectedSize cylinder",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$selectedBrand $selectedSize Verified Cylinder",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Official Admin Upload • Anti-Tamper Hologram",
                        color = EmeraldGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Slate700)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text("Genuine", color = AmberGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Uber Maps Live Pin & Delivery Time Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showUberMapDialog = true },
                colors = CardDefaults.cardColors(containerColor = Slate800.copy(alpha = 0.85f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Slate700)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(ReignOrange.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Navigation,
                                    contentDescription = null,
                                    tint = ReignOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Uber Maps Live Pinpoint",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Time badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(EmeraldGreen.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(11.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (deliveryScheduledTime.contains("Express")) "15-25 Mins" else "Scheduled",
                                    color = EmeraldGreen,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Address Line & Landmark
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = ReignOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = deliveryLocation,
                            color = Slate200,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Scheduled Delivery Time Detail Line
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = SkyBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Delivery Time: $deliveryScheduledTime",
                            color = SkyBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Call-to-action button to open Uber Map
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Slate900)
                            .border(1.dp, ReignOrange.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = null,
                            tint = ReignOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "🗺️ Mark Live Location & Set Gas Time",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Payment Mode selector (Cash on Delivery vs M-Pesa)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Cash on Delivery", "M-Pesa Express").forEach { mode ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedGasPayment == mode) Slate800 else Slate900)
                            .border(
                                width = 1.dp,
                                color = if (selectedGasPayment == mode) ReignOrange else Slate800,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedGasPayment = mode }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (mode.contains("Cash")) Icons.Default.Payments else Icons.Default.ElectricBolt,
                                contentDescription = null,
                                tint = if (selectedGasPayment == mode) ReignOrange else Slate400,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = mode,
                                color = if (selectedGasPayment == mode) Color.White else Slate400,
                                fontSize = 13.5.sp,
                                fontWeight = if (selectedGasPayment == mode) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Price & Order CTA Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isRefillOnly) "Refill Total" else "Complete Set Total",
                        color = Slate300,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "KSh %,d".format(price.toInt()),
                        color = ReignOrange,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Button(
                    onClick = {
                        val typeStr = if (isRefillOnly) "Refill Exchange" else "Complete Cylinder Set"
                        val title = "$selectedBrand $selectedSize LPG ($typeStr) • $deliveryScheduledTime • $selectedGasPayment"
                        onOrderGas(title, price, selectedBrand, selectedSize, typeStr)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ReignOrange),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (selectedGasPayment == "Cash on Delivery") Icons.Default.Payments else Icons.Default.ShoppingBag,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedGasPayment == "Cash on Delivery") "Order with Cash" else "Order Express Gas",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun GasSizeOption(
    size: String,
    label: String,
    subLabel: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) ReignOrange.copy(alpha = 0.2f) else Slate800)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) ReignOrange else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = size,
                color = if (isSelected) Color.White else Slate200,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                color = if (isSelected) ReignOrangeLight else Slate400,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subLabel,
                color = if (isSelected) ReignOrange else Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
