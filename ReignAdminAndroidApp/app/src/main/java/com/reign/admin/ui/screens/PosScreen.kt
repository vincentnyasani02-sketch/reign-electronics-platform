package com.reign.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.reign.admin.ui.theme.*
import com.reign.admin.ui.viewmodel.AdminViewModel

@Composable
fun PosScreen(viewModel: AdminViewModel) {
    val products by viewModel.products.collectAsState()
    val cart by viewModel.posCart.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var isCheckingOut by remember { mutableStateOf(false) }

    // Checkout Form state
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("M-PESA") }

    val categories = listOf("All", "Smartphones", "Audio", "Gaming", "Laptops", "Smart Home")

    val filteredProducts = products.filter { p ->
        val matchesSearch = p.name.contains(searchQuery, ignoreCase = true) ||
                p.category.contains(searchQuery, ignoreCase = true)
        val matchesCategory = selectedCategory == "All" || p.category.equals(selectedCategory, ignoreCase = true)
        matchesSearch && matchesCategory
    }

    val cartTotal = cart.sumOf { it.product.price * it.quantity }
    val cartItemCount = cart.sumOf { it.quantity }

    Box(modifier = Modifier.fillMaxSize().background(DarkNavyBackground)) {
        if (!isCheckingOut) {
            // STEP 1: PRODUCT SELECTION & CART BUILDING
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Staff POS Terminal", fontWeight = FontWeight.Black, fontSize = 20.sp, color = TextWhite)
                        Text("Fast over-the-counter sales register", fontSize = 12.sp, color = TextMuted)
                    }

                    if (cart.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearPosCart() }) {
                            Text("Clear Cart", color = DangerRed, fontSize = 12.sp)
                        }
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search products for sale...", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = TextMuted) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = BorderDark
                    )
                )

                // Category Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = DarkNavyBackground,
                                containerColor = DarkSurface,
                                labelColor = TextWhite
                            )
                        )
                    }
                }

                // Catalog Grid List
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(filteredProducts, key = { it.id }) { prod ->
                        val cartQty = cart.firstOrNull { it.product.id == prod.id }?.quantity ?: 0
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, if (cartQty > 0) EmeraldPrimary else BorderDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AsyncImage(
                                    model = prod.image.ifBlank { "https://images.unsplash.com/photo-1546868871-7041f2a55e12?auto=format&fit=crop&w=600&q=80" },
                                    contentDescription = prod.name,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DarkNavyBackground),
                                    contentScale = ContentScale.Crop
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextWhite, maxLines = 1)
                                    Text("Stock: ${prod.stock} left", fontSize = 11.sp, color = if (prod.stock <= 5) WarningAmber else TextMuted)
                                    Text("KSh ${prod.price.toInt()}", fontWeight = FontWeight.Black, fontSize = 14.sp, color = EmeraldPrimary)
                                }

                                if (cartQty > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilledIconButton(
                                            onClick = { viewModel.removeFromPosCart(prod.id) },
                                            modifier = Modifier.size(32.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = DarkSurfaceLight)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Minus", tint = TextWhite, modifier = Modifier.size(16.dp))
                                        }

                                        Text("$cartQty", fontWeight = FontWeight.Black, fontSize = 14.sp, color = TextWhite)

                                        FilledIconButton(
                                            onClick = { viewModel.addToPosCart(prod) },
                                            modifier = Modifier.size(32.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = EmeraldPrimary)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Plus", tint = DarkNavyBackground, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.addToPosCart(prod) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("+ Add", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DarkNavyBackground)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Cart Summary Bar
                if (cart.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isCheckingOut = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("$cartItemCount items in cart", fontSize = 12.sp, color = TextMuted)
                                Text("Total: KSh ${cartTotal.toInt()}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = EmeraldPrimary)
                            }

                            Button(
                                onClick = { isCheckingOut = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Proceed to Checkout", fontWeight = FontWeight.Bold, color = DarkNavyBackground)
                                    Icon(Icons.Default.ArrowForward, contentDescription = "Checkout", tint = DarkNavyBackground, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // STEP 2: POS CHECKOUT DRAWER / SUMMARY
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { isCheckingOut = false }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextWhite)
                    }
                    Text("Checkout & Payment", fontWeight = FontWeight.Black, fontSize = 18.sp, color = TextWhite)
                    Spacer(modifier = Modifier.width(48.dp))
                }

                // Cart Items Review
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, BorderDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("ORDER SUMMARY ($cartItemCount ITEMS)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        cart.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${item.quantity}x ${item.product.name}", fontSize = 12.sp, color = TextWhite, modifier = Modifier.weight(1f))
                                Text("KSh ${(item.product.price * item.quantity).toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                            }
                        }
                        HorizontalDivider(color = BorderDark)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Payable:", fontWeight = FontWeight.Bold, color = TextWhite)
                            Text("KSh ${cartTotal.toInt()}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = EmeraldPrimary)
                        }
                    }
                }

                // Customer Details (Optional)
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Customer Name (Walk-in or Member)") },
                    placeholder = { Text("e.g. Dennis Mutua") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = EmeraldPrimary
                    )
                )

                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Phone Number (for SMS Receipt)") },
                    placeholder = { Text("+254 712 345 678") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = EmeraldPrimary
                    )
                )

                // Payment Method Selector
                Text("Select Payment Method", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val methods = listOf("M-PESA", "CASH", "CARD")
                    methods.forEach { method ->
                        val isSelected = selectedPaymentMethod == method
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedPaymentMethod = method },
                            color = if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else DarkSurface,
                            border = BorderStroke(1.dp, if (isSelected) EmeraldPrimary else BorderDark)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = method,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) EmeraldPrimary else TextWhite
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        viewModel.completePosSale(customerName, customerPhone, selectedPaymentMethod)
                        isCheckingOut = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Complete Sale (KSh ${cartTotal.toInt()})", fontWeight = FontWeight.Black, fontSize = 16.sp, color = DarkNavyBackground)
                }
            }
        }
    }
}
