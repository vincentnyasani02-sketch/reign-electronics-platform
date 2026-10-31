package com.reign.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
fun InventoryScreen(viewModel: AdminViewModel) {
    val products by viewModel.products.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val categories = listOf("All", "Smartphones", "Audio", "Gaming", "Laptops", "Smart Home", "Accessories")

    val filteredProducts = products.filter { p ->
        val matchesSearch = p.name.contains(searchQuery, ignoreCase = true) ||
                p.category.contains(searchQuery, ignoreCase = true) ||
                p.sku.contains(searchQuery, ignoreCase = true)
        val matchesCategory = selectedCategory == "All" || p.category.equals(selectedCategory, ignoreCase = true)
        matchesSearch && matchesCategory
    }

    Box(modifier = Modifier.fillMaxSize().background(DarkNavyBackground)) {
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
                    Text("Inventory Catalog", fontWeight = FontWeight.Black, fontSize = 20.sp, color = TextWhite)
                    Text("${products.size} active products registered", fontSize = 12.sp, color = TextMuted)
                }

                Button(
                    onClick = { viewModel.showAddProductDialog.value = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add", tint = DarkNavyBackground, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Product", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DarkNavyBackground)
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by name, SKU, or category...", color = TextMuted) },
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

            // Category Filter Chips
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

            // Products List
            if (filteredProducts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No products match your search.", color = TextMuted)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredProducts, key = { it.id }) { prod ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, BorderDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Product Image
                                AsyncImage(
                                    model = prod.image.ifBlank { "https://images.unsplash.com/photo-1546868871-7041f2a55e12?auto=format&fit=crop&w=600&q=80" },
                                    contentDescription = prod.name,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(DarkNavyBackground),
                                    contentScale = ContentScale.Crop
                                )

                                // Details
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = prod.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = TextWhite,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${prod.category} • SKU: ${prod.sku}",
                                        fontSize = 11.sp,
                                        color = TextMuted
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "KSh ${prod.price.toInt()}",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = EmeraldPrimary
                                        )

                                        // Stock status badge
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = when {
                                                prod.stock <= 0 -> DangerRed.copy(alpha = 0.2f)
                                                prod.stock <= 5 -> WarningAmber.copy(alpha = 0.2f)
                                                else -> SuccessGreen.copy(alpha = 0.2f)
                                            }
                                        ) {
                                            Text(
                                                text = when {
                                                    prod.stock <= 0 -> "OUT OF STOCK"
                                                    prod.stock <= 5 -> "LOW: ${prod.stock}"
                                                    else -> "${prod.stock} IN STOCK"
                                                },
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    prod.stock <= 0 -> DangerRed
                                                    prod.stock <= 5 -> WarningAmber
                                                    else -> SuccessGreen
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                // Quick Stock Adjust Buttons
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilledIconButton(
                                        onClick = { viewModel.adjustStock(prod.id, -1) },
                                        modifier = Modifier.size(30.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = DarkSurfaceLight)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrement", tint = TextWhite, modifier = Modifier.size(14.dp))
                                    }

                                    FilledIconButton(
                                        onClick = { viewModel.adjustStock(prod.id, 1) },
                                        modifier = Modifier.size(30.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = TechOrange)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Increment", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }

                                    IconButton(
                                        onClick = { viewModel.deleteProduct(prod.id) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = DangerRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
