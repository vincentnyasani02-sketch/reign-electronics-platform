package com.reign.admin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.reign.admin.data.model.AdminRepairIntakeMethod
import com.reign.admin.data.model.PosCartItem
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
                        val s = stockStr.toIntOrNull() ?: 0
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
                    Text("Save to Catalog", fontWeight = FontWeight.Bold, color = DarkNavyBackground)
                }
            }
        }
    }
}

@Composable
fun AddRepairTicketDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        customer: String,
        phone: String,
        device: String,
        fault: String,
        cost: Double,
        technician: String,
        intakeMethod: AdminRepairIntakeMethod,
        pickupAddress: String
    ) -> Unit
) {
    var customer by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var device by remember { mutableStateOf("") }
    var fault by remember { mutableStateOf("") }
    var costStr by remember { mutableStateOf("1500") }
    var technician by remember { mutableStateOf("Marcus Vance") }
    var intakeMethod by remember { mutableStateOf(AdminRepairIntakeMethod.DROP_OFF) }
    var pickupAddress by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    label = { Text("Phone Number (WhatsApp)") },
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
                    label = { Text("Device Model (e.g. MacBook Pro M2)") },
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
                    label = { Text("Reported Fault / Symptoms") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange
                    )
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = costStr,
                        onValueChange = { costStr = it },
                        label = { Text("Est. Cost (KSh)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = TechOrange
                        )
                    )
                    OutlinedTextField(
                        value = technician,
                        onValueChange = { technician = it },
                        label = { Text("Lead Tech") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = TechOrange
                        )
                    )
                }

                // INTAKE HANDOVER OPTIONS
                Text("Device Handover Option", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { intakeMethod = AdminRepairIntakeMethod.DROP_OFF },
                        color = if (intakeMethod == AdminRepairIntakeMethod.DROP_OFF) EmeraldPrimary.copy(alpha = 0.15f) else DarkSurfaceLight,
                        border = BorderStroke(
                            1.dp,
                            if (intakeMethod == AdminRepairIntakeMethod.DROP_OFF) EmeraldPrimary else BorderDark
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("🏢 Station Drop-off", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                            Text("48 Tech Ave Flagship", fontSize = 10.sp, color = TextMuted)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { intakeMethod = AdminRepairIntakeMethod.RIDER_PICKUP },
                        color = if (intakeMethod == AdminRepairIntakeMethod.RIDER_PICKUP) WarningAmber.copy(alpha = 0.15f) else DarkSurfaceLight,
                        border = BorderStroke(
                            1.dp,
                            if (intakeMethod == AdminRepairIntakeMethod.RIDER_PICKUP) WarningAmber else BorderDark
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("🏍️ Request a Rider", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                            Text("Doorstep courier", fontSize = 10.sp, color = TextMuted)
                        }
                    }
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
