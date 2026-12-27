package com.reign.electronics.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.reign.electronics.data.model.Order
import com.reign.electronics.util.ReceiptPrinterHelper
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Map
import coil.compose.AsyncImage
import com.reign.electronics.data.model.CartItem
import com.reign.electronics.data.model.DEFAULT_DELIVERY_POINTS
import com.reign.electronics.data.model.DeliveryPoint
import com.reign.electronics.ui.components.MpesaPaymentDialog
import com.reign.electronics.ui.components.UberGasDeliveryMapDialog
import com.reign.electronics.ui.theme.*
import com.reign.electronics.ui.viewmodel.MainViewModel
import com.reign.electronics.util.LocationHelper
import com.reign.electronics.util.NotificationHelper

@Composable
fun CartScreen(
    viewModel: MainViewModel,
    onNavigateToShop: () -> Unit
) {
    val cartItems by viewModel.cartItems.collectAsState()
    val subtotal by viewModel.cartTotal.collectAsState()
    val user by viewModel.userProfile.collectAsState()

    val context = LocalContext.current
    var promoCode by remember { mutableStateOf("") }
    var promoDiscount by remember { mutableStateOf(0.0) }
    var selectedDeliveryType by remember { mutableStateOf("Doorstep Delivery") }
    var selectedStationId by remember { mutableStateOf("dp-molo-central") }
    var pickupRecipientPhone by remember(user.phone) { mutableStateOf(user.phone) }
    var selectedPayment by remember { mutableStateOf("ReignPay / M-Pesa Mobile Money") }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var showMpesaDialog by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }
    var placedOrderId by remember { mutableStateOf("") }
    var deliveryAddressInput by remember(user.deliveryAddress) { mutableStateOf(user.deliveryAddress) }
    var isFetchingLocation by remember { mutableStateOf(false) }
    var cashChangeOption by remember { mutableStateOf("Exact Cash") }

    val currentStation = DEFAULT_DELIVERY_POINTS.find { it.id == selectedStationId } ?: DEFAULT_DELIVERY_POINTS.first()
    val shippingFee = if (subtotal > 2500.0 || cartItems.isEmpty()) {
        0.0
    } else if (selectedDeliveryType == "Pickup Station") {
        currentStation.fee
    } else {
        150.0
    }
    val finalTotal = (subtotal - promoDiscount + shippingFee).coerceAtLeast(0.0)

    val effectiveDeliveryAddress = if (selectedDeliveryType == "Pickup Station") {
        "Pickup Hub: ${currentStation.name} (${currentStation.address}, ${currentStation.town}) • Tel: ${pickupRecipientPhone.ifBlank { user.phone }}"
    } else {
        deliveryAddressInput.ifBlank { "Doorstep Delivery: Nairobi / Molo CBD" }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                      permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            isFetchingLocation = true
            LocationHelper.fetchLiveLocation(context) { addr, success ->
                isFetchingLocation = false
                if (success) {
                    deliveryAddressInput = addr
                    viewModel.showSnackbar("📍 Live GPS Location Set: $addr")
                } else {
                    viewModel.showSnackbar("Could not detect GPS location. Please enter manually.")
                }
            }
        } else {
            viewModel.showSnackbar("Location permission denied. Please enable in settings.")
        }
    }

    fun requestLiveLocation() {
        if (LocationHelper.hasLocationPermission(context)) {
            isFetchingLocation = true
            LocationHelper.fetchLiveLocation(context) { addr, success ->
                isFetchingLocation = false
                if (success) {
                    deliveryAddressInput = addr
                    viewModel.showSnackbar("📍 Live GPS Location Set: $addr")
                } else {
                    viewModel.showSnackbar("Could not detect GPS location. Please enter manually.")
                }
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    if (showMapPicker) {
        UberGasDeliveryMapDialog(
            initialAddress = deliveryAddressInput,
            onDismiss = { showMapPicker = false },
            onConfirmLocation = { markedAddress, _, instructions ->
                deliveryAddressInput = if (instructions.isNotBlank()) {
                    "$markedAddress ($instructions)"
                } else {
                    markedAddress
                }
                showMapPicker = false
                viewModel.showSnackbar("📍 Delivery Pin Set: $markedAddress")
            }
        )
    }

    if (showMpesaDialog) {
        MpesaPaymentDialog(
            amountKsh = finalTotal,
            initialPhone = user.phone,
            onDismiss = {
                showMpesaDialog = false
                if (placedOrderId.isNotBlank()) {
                    showSuccessDialog = true
                }
            },
            onPaymentSuccess = { ref ->
                placedOrderId = "REG-MPESA-$ref"
                viewModel.recordOrderToBackend(
                    orderId = placedOrderId,
                    total = finalTotal,
                    paymentMethod = "ReignPay / M-Pesa",
                    address = effectiveDeliveryAddress,
                    items = cartItems,
                    deliveryMethod = selectedDeliveryType,
                    deliveryFee = shippingFee,
                    pickupStation = if (selectedDeliveryType == "Pickup Station") currentStation.name else null
                )
                viewModel.clearCart()
            }
        )
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldGreen,
                    modifier = Modifier.size(52.dp)
                )
            },
            title = {
                Text(
                    text = "Order Placed Successfully!",
                    color = Slate900,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp
                )
            },
            text = {
                Column {
                    Text(
                        text = "Your order #$placedOrderId has been verified. You will receive an SMS and push notification once your package leaves the fulfillment center.",
                        color = Slate600,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Jumia Order Progress Stepper
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "ORDER TRACKING TIMELINE",
                                color = JumiaOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OrderTimelineStep(number = "1", label = "Order Placed & Confirmed", isDone = true)
                            OrderTimelineStep(number = "2", label = "Packed by Reign Express", isDone = true)
                            OrderTimelineStep(number = "3", label = "Out with Rider for Delivery", isDone = false)
                            OrderTimelineStep(number = "4", label = "Delivered to $deliveryAddressInput", isDone = false)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Total Paid: KSh %,d via %s".format(finalTotal.toInt(), selectedPayment),
                        color = Slate900,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val order = viewModel.lastPlacedOrder.value ?: Order(
                                orderId = placedOrderId,
                                userId = user.id,
                                customerName = user.name,
                                customerEmail = user.email,
                                customerPhone = user.phone,
                                itemsSummary = if (cartItems.isNotEmpty()) cartItems.joinToString(", ") { "${it.product.title} (${it.quantity}x)" } else "Reign Express Goods",
                                totalAmount = finalTotal,
                                deliveryFee = shippingFee,
                                paymentMethod = selectedPayment,
                                paymentStatus = if (selectedPayment.contains("Delivery", ignoreCase = true)) "Pending" else "Paid",
                                status = "Processing",
                                deliveryAddress = effectiveDeliveryAddress,
                                items = cartItems
                            )
                            ReceiptPrinterHelper.printOrderReceipt(context, order)
                        },
                        modifier = Modifier
                            .weight(1.1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JumiaOrange),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, JumiaOrange)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = "Print",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PRINT RECEIPT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = {
                            showSuccessDialog = false
                            viewModel.clearCart()
                        },
                        modifier = Modifier
                            .weight(0.9f)
                            .height(40.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JumiaOrange),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("DONE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val order = viewModel.lastPlacedOrder.value ?: Order(
                            orderId = placedOrderId,
                            userId = user.id,
                            customerName = user.name,
                            customerEmail = user.email,
                            customerPhone = user.phone,
                            itemsSummary = if (cartItems.isNotEmpty()) cartItems.joinToString(", ") { "${it.product.title} (${it.quantity}x)" } else "Reign Express Goods",
                            totalAmount = finalTotal,
                            deliveryFee = shippingFee,
                            paymentMethod = selectedPayment,
                            paymentStatus = if (selectedPayment.contains("Delivery", ignoreCase = true)) "Pending" else "Paid",
                            status = "Processing",
                            deliveryAddress = effectiveDeliveryAddress,
                            items = cartItems
                        )
                        ReceiptPrinterHelper.shareOrderReceipt(context, order)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        tint = Slate600,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Share Receipt",
                        color = Slate600,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }

    if (cartItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(JumiaBg)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingBag,
                        contentDescription = null,
                        tint = JumiaOrange,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Your Cart is Empty!",
                    color = Slate900,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Explore our top deals and flagship products today.",
                    color = Slate500,
                    fontSize = 13.5.sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onNavigateToShop,
                    colors = ButtonDefaults.buttonColors(containerColor = JumiaOrange),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("START SHOPPING", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(JumiaBg),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 100.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cart (${cartItems.sumOf { it.quantity }} items)",
                    color = Slate900,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Clear All",
                    color = JumiaRed,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { viewModel.clearCart() }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Cart Section Header: Shipped by Jumia Express
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ElectricBolt,
                    contentDescription = null,
                    tint = JumiaOrange,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Shipped by REIGN EXPRESS",
                    color = JumiaOrange,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // Cart Items
        items(cartItems) { item ->
            CartItemRow(
                item = item,
                onIncrease = { viewModel.updateCartQuantity(item.product.id, 1) },
                onDecrease = { viewModel.updateCartQuantity(item.product.id, -1) },
                onRemove = { viewModel.removeFromCart(item.product.id) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Voucher / Promo Code input (Jumia Style)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = promoCode,
                        onValueChange = { promoCode = it },
                        placeholder = { Text("Enter Voucher Code e.g. REIGN10", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JumiaOrange,
                            unfocusedBorderColor = Color(0xFFDDDDDD)
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (promoCode.trim().equals("REIGN10", ignoreCase = true) || promoCode.trim().equals("REIGN5", ignoreCase = true)) {
                                promoDiscount = subtotal * 0.10
                                viewModel.showSnackbar("⚡ Voucher Applied: 10% Discount Saved!")
                            } else {
                                viewModel.showSnackbar("Invalid or expired voucher code")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JumiaOrange),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("APPLY", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Jumia Multi-Step Checkout Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "ORDER SUMMARY",
                        color = Slate500,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    SummaryLine(title = "Subtotal", value = "KSh %,d".format(subtotal.toInt()))
                    if (promoDiscount > 0) {
                        SummaryLine(
                            title = "Voucher Discount (10%)",
                            value = "-KSh %,d".format(promoDiscount.toInt()),
                            valueColor = EmeraldGreen
                        )
                    }
                    SummaryLine(
                        title = if (selectedDeliveryType == "Pickup Station") "Pickup Station Fee" else "Reign Express Delivery",
                        value = if (shippingFee == 0.0) "FREE" else "KSh %,d".format(shippingFee.toInt()),
                        valueColor = if (shippingFee == 0.0) EmeraldGreen else Slate900
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Divider(color = Color(0xFFF1F1F2), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Payable",
                            color = Slate900,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "KSh %,d".format(finalTotal.toInt()),
                            color = JumiaOrange,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Step 1: Delivery Method (Doorstep vs Pickup)
                    Text(
                        text = "1. DELIVERY METHOD",
                        color = Slate500,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .border(
                                    1.dp,
                                    if (selectedDeliveryType == "Doorstep Delivery") JumiaOrange else Color(0xFFDDDDDD),
                                    RoundedCornerShape(6.dp)
                                )
                                .background(if (selectedDeliveryType == "Doorstep Delivery") JumiaOrangeLight else Color.White)
                                .clickable { selectedDeliveryType = "Doorstep Delivery" }
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("Doorstep Delivery", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Slate900)
                                Text("Delivered to home", fontSize = 10.5.sp, color = Slate500)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .border(
                                    1.dp,
                                    if (selectedDeliveryType == "Pickup Station") JumiaOrange else Color(0xFFDDDDDD),
                                    RoundedCornerShape(6.dp)
                                )
                                .background(if (selectedDeliveryType == "Pickup Station") JumiaOrangeLight else Color.White)
                                .clickable { selectedDeliveryType = "Pickup Station" }
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("Pickup Station", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Slate900)
                                Text("Pick up at hub (KSh 80)", fontSize = 10.5.sp, color = Slate500)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Step 2: Pickup Station selection or Doorstep Address
                    if (selectedDeliveryType == "Pickup Station") {
                        Text(
                            text = "2. CHOOSE PICKUP STATION (${DEFAULT_DELIVERY_POINTS.size} HUBS)",
                            color = Slate500,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Collect your package at an official Reign Express Pickup Point. Held safely for up to 7 days.",
                            color = Slate600,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DEFAULT_DELIVERY_POINTS.forEach { station ->
                                val isSelected = selectedStationId == station.id
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedStationId = station.id },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) JumiaOrangeLight else Color(0xFFFAFAFA)
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        if (isSelected) 1.5.dp else 1.dp,
                                        if (isSelected) JumiaOrange else Color(0xFFE2E8F0)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) JumiaOrange else Color(0xFFCCCCCC))
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = station.name,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    color = Slate900
                                                )
                                            }
                                            Surface(
                                                color = if (isSelected) JumiaOrange else Color(0xFFE2E8F0),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = station.town.uppercase(),
                                                    color = if (isSelected) Color.White else Slate700,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Row(verticalAlignment = Alignment.Top) {
                                            Icon(
                                                imageVector = Icons.Default.LocationOn,
                                                contentDescription = null,
                                                tint = JumiaOrange,
                                                modifier = Modifier.size(14.dp).padding(top = 1.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${station.address} • ${station.landmark}",
                                                fontSize = 11.5.sp,
                                                color = Slate700,
                                                lineHeight = 15.sp
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "🕒 ${station.hours}",
                                                fontSize = 10.5.sp,
                                                color = Slate500
                                            )
                                            Text(
                                                text = if (subtotal > 2500.0) "FREE PICKUP" else "KSh %,d".format(station.fee.toInt()),
                                                color = if (subtotal > 2500.0) EmeraldGreen else JumiaOrange,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Recipient / Collector Contact Phone",
                            color = Slate600,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = pickupRecipientPhone,
                            onValueChange = { pickupRecipientPhone = it },
                            placeholder = { Text("e.g. +254 712 345 678", fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(6.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JumiaOrange,
                                unfocusedBorderColor = Color(0xFFDDDDDD)
                            )
                        )
                    } else {
                        // Doorstep Delivery
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "2. DELIVERY ADDRESS",
                                color = Slate500,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { showMapPicker = true },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.Default.Map, contentDescription = null, tint = JumiaOrange, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Pin on Map",
                                        color = JumiaOrange,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(2.dp))
                                TextButton(
                                    onClick = { requestLiveLocation() },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, tint = JumiaOrange, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (isFetchingLocation) "Detecting..." else "Use GPS",
                                        color = JumiaOrange,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = deliveryAddressInput,
                            onValueChange = { deliveryAddressInput = it },
                            placeholder = { Text("e.g. Nairobi CBD, Moi Avenue / Molo Town", fontSize = 12.5.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = JumiaOrange, modifier = Modifier.size(18.dp))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(6.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JumiaOrange,
                                unfocusedBorderColor = Color(0xFFDDDDDD)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Step 3: Payment Method selector
                    Text(
                        text = "3. PAYMENT METHOD",
                        color = Slate500,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val payments = listOf(
                        "ReignPay / M-Pesa Mobile Money",
                        "Pay on Delivery (Cash / Card)",
                        "Airtel Money"
                    )
                    payments.forEach { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selectedPayment == method) JumiaOrangeLight else Color.Transparent)
                                .clickable { selectedPayment = method }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (selectedPayment == method) JumiaOrange else Color(0xFFCCCCCC))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = method,
                                color = Slate900,
                                fontSize = 13.sp,
                                fontWeight = if (selectedPayment == method) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }

                    // Cash on Delivery Note
                    if (selectedPayment.contains("Pay on Delivery")) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Pay upon arrival and doorstep inspection with cash or M-Pesa to courier.",
                                    fontSize = 11.5.sp,
                                    color = Slate600
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Change Needed for Note:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Slate700)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Exact Cash", "KES 500", "KES 1,000", "KES 2,000").forEach { note ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (cashChangeOption == note) JumiaOrange else Color(0xFFEEEEEE))
                                                .clickable { cashChangeOption = note }
                                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                note,
                                                color = if (cashChangeOption == note) Color.White else Slate700,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Jumia Signature Orange Checkout Button
                    Button(
                        onClick = {
                            if (selectedPayment.contains("M-Pesa")) {
                                showMpesaDialog = true
                            } else if (selectedPayment.contains("Pay on Delivery")) {
                                placedOrderId = "REG-COD-${System.currentTimeMillis().toString().takeLast(4)}"
                                viewModel.recordOrderToBackend(
                                    orderId = placedOrderId,
                                    total = finalTotal,
                                    paymentMethod = "Pay on Delivery",
                                    address = effectiveDeliveryAddress,
                                    items = cartItems,
                                    deliveryMethod = selectedDeliveryType,
                                    deliveryFee = shippingFee,
                                    pickupStation = if (selectedDeliveryType == "Pickup Station") currentStation.name else null
                                )
                                NotificationHelper.showOrderDelivered(
                                    context,
                                    placedOrderId,
                                    "Reign Order Confirmed! Destination: $effectiveDeliveryAddress (Change: $cashChangeOption)"
                                )
                                viewModel.clearCart()
                                showSuccessDialog = true
                            } else {
                                placedOrderId = "REG-AIRTEL-${System.currentTimeMillis().toString().takeLast(4)}"
                                viewModel.recordOrderToBackend(
                                    orderId = placedOrderId,
                                    total = finalTotal,
                                    paymentMethod = "Airtel Money",
                                    address = effectiveDeliveryAddress,
                                    items = cartItems,
                                    deliveryMethod = selectedDeliveryType,
                                    deliveryFee = shippingFee,
                                    pickupStation = if (selectedDeliveryType == "Pickup Station") currentStation.name else null
                                )
                                viewModel.clearCart()
                                showSuccessDialog = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JumiaOrange),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "CONFIRM ORDER • KSh %,d".format(finalTotal.toInt()),
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrderTimelineStep(number: String, label: String, isDone: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (isDone) EmeraldGreen else Color(0xFFDDDDDD)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = number, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (isDone) Slate900 else Slate500,
            fontWeight = if (isDone) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun CartItemRow(
    item: CartItem,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            AsyncImage(
                model = item.product.imageUrl,
                contentDescription = item.product.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(6.dp))
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.product.title,
                    color = Slate900,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(JumiaOrange)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text("EXPRESS", color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "KSh %,d".format(item.product.price.toInt()),
                    color = Slate900,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Stepper and Remove
            Column(horizontalAlignment = Alignment.End) {
                IconButton(onClick = onRemove, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove",
                        tint = JumiaRed,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFF1F1F2))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { onDecrease() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "-",
                            tint = Slate900,
                            modifier = Modifier.size(12.dp)
                        )
                    }

                    Text(
                        text = item.quantity.toString(),
                        color = Slate900,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { onIncrease() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "+",
                            tint = Slate900,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryLine(
    title: String,
    value: String,
    valueColor: Color = Slate900
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, color = Slate500, fontSize = 13.sp)
        Text(text = value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
