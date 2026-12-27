package com.reign.admin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.reign.admin.data.model.*
import com.reign.admin.ui.theme.*

@Composable
fun AddProductDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, category: String, price: Double, stock: Int, image: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Smartphones") }
    var priceStr by remember { mutableStateOf("") }
    var stockStr by remember { mutableStateOf("10") }
    var image by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    val categories = listOf("Smartphones", "Audio", "Gaming", "Laptops", "Smart Home", "Accessories")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add New Product", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name / Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = EmeraldPrimary
                    )
                )

                Text("Category", fontSize = 12.sp, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.take(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.drop(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Price (KSh / $)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = EmeraldPrimary
                        )
                    )
                    OutlinedTextField(
                        value = stockStr,
                        onValueChange = { stockStr = it },
                        label = { Text("Stock Qty") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = EmeraldPrimary
                        )
                    )
                }

                OutlinedTextField(
                    value = image,
                    onValueChange = { image = it },
                    label = { Text("Image URL (Unsplash or CDN)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = EmeraldPrimary
                    )
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / Specs") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = EmeraldPrimary
                    )
                )

                Button(
                    onClick = {
                        val p = priceStr.toDoubleOrNull() ?: 0.0
                        val s = stockStr.toIntOrNull() ?: 10
                        if (name.isNotBlank() && p > 0) {
                            onConfirm(name, category, p, s, image, description)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Save Product to Catalog", fontWeight = FontWeight.Bold, color = DarkNavyBackground)
                }
            }
        }
    }
}

@Composable
fun EditProductDialog(
    product: AdminProduct,
    onDismiss: () -> Unit,
    onConfirm: (name: String, category: String, price: Double, stock: Int, image: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf(product.name) }
    var category by remember { mutableStateOf(product.category) }
    var priceStr by remember { mutableStateOf(product.price.toInt().toString()) }
    var stockStr by remember { mutableStateOf(product.stock.toString()) }
    var image by remember { mutableStateOf(product.image) }
    var description by remember { mutableStateOf(product.description) }

    val categories = listOf("Smartphones", "Audio", "Gaming", "Laptops", "Smart Home", "Accessories")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, TechOrange),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Edit Product Details", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange
                    )
                )

                Text("Category", fontSize = 12.sp, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.take(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.drop(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Price (KSh)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = TechOrange
                        )
                    )
                    OutlinedTextField(
                        value = stockStr,
                        onValueChange = { stockStr = it },
                        label = { Text("Stock Level") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = TechOrange
                        )
                    )
                }

                OutlinedTextField(
                    value = image,
                    onValueChange = { image = it },
                    label = { Text("Image URL") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange
                    )
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange
                    )
                )

                Button(
                    onClick = {
                        val p = priceStr.toDoubleOrNull() ?: product.price
                        val s = stockStr.toIntOrNull() ?: product.stock
                        if (name.isNotBlank()) {
                            onConfirm(name, category, p, s, image, description)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TechOrange)
                ) {
                    Text("Update Product", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun DeleteProductDialog(
    product: AdminProduct,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, DangerRed),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(DangerRed.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = DangerRed, modifier = Modifier.size(28.dp))
                }

                Text("Delete Product?", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextWhite)

                Text(
                    text = "Are you sure you want to remove '${product.name}' (SKU: ${product.sku}) from catalog? This action cannot be undone.",
                    fontSize = 12.sp,
                    color = TextMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderDark)
                    ) {
                        Text("Cancel", color = TextWhite)
                    }

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                    ) {
                        Text("Delete", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun DispatchRiderDialog(
    order: AdminOrder,
    riders: List<AdminRider>,
    onDismiss: () -> Unit,
    onConfirm: (riderId: String, riderFee: Double, returnEmptyCylinder: Boolean, collectCash: Boolean, cashAmount: Double) -> Unit
) {
    var selectedRiderId by remember { mutableStateOf(riders.firstOrNull()?.id ?: "RDR-801") }
    var riderFeeStr by remember { mutableStateOf(order.deliveryFee.toInt().toString()) }
    var returnCylinder by remember { mutableStateOf(false) }
    var collectCash by remember { mutableStateOf(order.paymentMethod.equals("CASH", ignoreCase = true)) }
    var cashAmountStr by remember { mutableStateOf(order.total.toInt().toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, TechOrange),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Dispatch Delivery Rider", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextWhite)
                        Text("Order #${order.orderId} • ${order.customerName}", fontSize = 12.sp, color = TechOrange)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkNavyBackground,
                    border = BorderStroke(1.dp, BorderDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = TechOrange, modifier = Modifier.size(18.dp))
                        Text(
                            text = order.deliveryAddress.ifBlank { "Doorstep Customer Delivery" },
                            fontSize = 12.sp,
                            color = TextWhite
                        )
                    }
                }

                Text("Select Online Rider", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextWhite)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    riders.forEach { r ->
                        val isSelected = selectedRiderId == r.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedRiderId = r.id },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) TechOrange.copy(alpha = 0.15f) else DarkNavyBackground,
                            border = BorderStroke(1.dp, if (isSelected) TechOrange else BorderDark)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(10.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TwoWheeler,
                                        contentDescription = null,
                                        tint = if (isSelected) TechOrange else TextMuted
                                    )
                                    Column {
                                        Text(r.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextWhite)
                                        Text("${r.vehiclePlate} • ${r.depotBase}", fontSize = 11.sp, color = TextMuted)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (r.isOnline) SuccessGreen.copy(alpha = 0.2f) else DangerRed.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = if (r.isOnline) "● Online" else "Offline",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (r.isOnline) SuccessGreen else DangerRed,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = riderFeeStr,
                    onValueChange = { riderFeeStr = it },
                    label = { Text("Rider Payout Fee (KSh)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = returnCylinder,
                        onCheckedChange = { returnCylinder = it },
                        colors = CheckboxDefaults.colors(checkedColor = TechOrange)
                    )
                    Text("Collect & return empty LPG cylinder", fontSize = 12.sp, color = TextWhite)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = collectCash,
                        onCheckedChange = { collectCash = it },
                        colors = CheckboxDefaults.colors(checkedColor = TechOrange)
                    )
                    Text("Collect Cash on Delivery (COD)", fontSize = 12.sp, color = TextWhite)
                }

                if (collectCash) {
                    OutlinedTextField(
                        value = cashAmountStr,
                        onValueChange = { cashAmountStr = it },
                        label = { Text("Cash Amount to Collect (KSh)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = TechOrange
                        )
                    )
                }

                Button(
                    onClick = {
                        val fee = riderFeeStr.toDoubleOrNull() ?: 150.0
                        val cash = cashAmountStr.toDoubleOrNull() ?: order.total
                        onConfirm(selectedRiderId, fee, returnCylinder, collectCash, cash)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TechOrange)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.DirectionsBike, contentDescription = null, tint = Color.White)
                        Text("Confirm & Dispatch Rider", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun AddRepairTicketDialog(
    onDismiss: () -> Unit,
    onConfirm: (customer: String, phone: String, device: String, fault: String, cost: Double, technician: String, intakeMethod: AdminRepairIntakeMethod, pickupAddress: String) -> Unit
) {
    var customer by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var device by remember { mutableStateOf("") }
    var fault by remember { mutableStateOf("") }
    var costStr by remember { mutableStateOf("") }
    var technician by remember { mutableStateOf("Marcus Vance") }
    var intakeMethod by remember { mutableStateOf(AdminRepairIntakeMethod.DROP_OFF) }
    var pickupAddress by remember { mutableStateOf("") }

    val techOptions = listOf("Marcus Vance", "David Chen", "Vincent Nyasani")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Log Diagnostic Ticket", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                    }
                }

                OutlinedTextField(
                    value = customer,
                    onValueChange = { customer = it },
                    label = { Text("Customer Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange
                    )
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Customer Phone Number") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange
                    )
                )

                OutlinedTextField(
                    value = device,
                    onValueChange = { device = it },
                    label = { Text("Device Model / Brand (e.g. MacBook Pro 16)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange
                    )
                )

                OutlinedTextField(
                    value = fault,
                    onValueChange = { fault = it },
                    label = { Text("Reported Symptom / Diagnostic Fault") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange
                    )
                )

                OutlinedTextField(
                    value = costStr,
                    onValueChange = { costStr = it },
                    label = { Text("Estimated Repair Cost (KSh)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange
                    )
                )

                Text("Assigned Lead Technician", fontSize = 12.sp, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    techOptions.forEach { t ->
                        FilterChip(
                            selected = technician == t,
                            onClick = { technician = t },
                            label = { Text(t, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Intake Method", fontSize = 12.sp, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = intakeMethod == AdminRepairIntakeMethod.DROP_OFF,
                        onClick = { intakeMethod = AdminRepairIntakeMethod.DROP_OFF },
                        label = { Text("Station Drop-off") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = intakeMethod == AdminRepairIntakeMethod.RIDER_PICKUP,
                        onClick = { intakeMethod = AdminRepairIntakeMethod.RIDER_PICKUP },
                        label = { Text("Rider Pick-up") },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (intakeMethod == AdminRepairIntakeMethod.RIDER_PICKUP) {
                    OutlinedTextField(
                        value = pickupAddress,
                        onValueChange = { pickupAddress = it },
                        label = { Text("Doorstep Pick-up Address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = WarningAmber
                        )
                    )
                }

                Button(
                    onClick = {
                        val c = costStr.toDoubleOrNull() ?: 0.0
                        if (customer.isNotBlank() && device.isNotBlank()) {
                            onConfirm(customer, phone, device, fault, c, technician, intakeMethod, pickupAddress)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TechOrange)
                ) {
                    Text("Register Diagnostic Ticket", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun PosReceiptDialog(
    orderId: String,
    customerName: String,
    items: List<PosCartItem>,
    total: Double,
    paymentMethod: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, EmeraldPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(EmeraldPrimary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Success", tint = EmeraldPrimary, modifier = Modifier.size(32.dp))
                }

                Text("Sale Completed!", fontWeight = FontWeight.Black, fontSize = 20.sp, color = TextWhite)
                Text("Receipt #$orderId", fontSize = 12.sp, color = TextMuted)

                HorizontalDivider(color = BorderDark)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items.forEach { itm ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${itm.quantity}x ${itm.product.name}", fontSize = 12.sp, color = TextWhite, modifier = Modifier.weight(1f))
                            Text("KSh ${(itm.product.price * itm.quantity).toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                        }
                    }
                }

                HorizontalDivider(color = BorderDark)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Paid:", fontWeight = FontWeight.Bold, color = TextWhite)
                    Text("KSh ${total.toInt()}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = EmeraldPrimary)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Payment Method:", fontSize = 12.sp, color = TextMuted)
                    Text(paymentMethod, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TechOrange)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Customer:", fontSize = 12.sp, color = TextMuted)
                    Text(customerName.ifBlank { "Walk-in Store Customer" }, fontSize = 12.sp, color = TextWhite)
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Done / Next Sale", fontWeight = FontWeight.Bold, color = DarkNavyBackground)
                }
            }
        }
    }
}
