package com.reign.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.reign.admin.data.model.AdminProduct
import com.reign.admin.ui.theme.*
import com.reign.admin.ui.viewmodel.AdminViewModel

@Composable
fun InventoryScreen(viewModel: AdminViewModel) {
    val products by viewModel.products.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var viewMode by remember { mutableStateOf(ViewMode.GRID) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ─── Header Row ───────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Catalog",
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = TextWhite
                    )
                    Text(
                        text = "${products.size} products registered",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Grid / List toggle
                    FilledIconButton(
                        onClick = { viewMode = if (viewMode == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID },
                        modifier = Modifier.size(36.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (viewMode == ViewMode.GRID) EmeraldPrimary.copy(alpha = 0.2f) else DarkSurface
                        )
                    ) {
                        Icon(
                            imageVector = if (viewMode == ViewMode.GRID) Icons.Default.GridView else Icons.Default.ViewList,
                            contentDescription = "Toggle View",
                            tint = if (viewMode == ViewMode.GRID) EmeraldPrimary else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Button(
                        onClick = { viewModel.showAddProductDialog.value = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add", tint = DarkNavyBackground, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Product", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DarkNavyBackground)
                    }
                }
            }

            // ─── Search Bar ───────────────────────────────────────────
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name, SKU or category…", color = TextMuted, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(16.dp))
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

            // ─── Category Chips ───────────────────────────────────────
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                lazyItems(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = DarkNavyBackground,
                            containerColor = DarkSurface,
                            labelColor = TextWhite
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCategory == cat,
                            selectedBorderColor = EmeraldPrimary,
                            borderColor = BorderDark
                        )
                    )
                }
            }

            // ─── Product Tiles / List ─────────────────────────────────
            if (filteredProducts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                        Text("No products match your search.", color = TextMuted, fontSize = 14.sp)
                    }
                }
            } else {
                if (viewMode == ViewMode.GRID) {
                    // ── 2-column Grid Tiles ──────────────────────────
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        gridItems(filteredProducts, key = { it.id }) { p ->
                            ProductTileCard(
                                product = p,
                                onEdit = { viewModel.showEditProductDialog.value = p },
                                onDelete = { viewModel.showDeleteProductDialog.value = p },
                                onToggleOffer = { viewModel.toggleProductOffer(p.id) },
                                onAdjustStock = { delta -> viewModel.adjustStock(p.id, delta) }
                            )
                        }
                    }
                } else {
                    // ── Compact List Rows ────────────────────────────
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        lazyItems(filteredProducts, key = { it.id }) { p ->
                            ProductListRow(
                                product = p,
                                onEdit = { viewModel.showEditProductDialog.value = p },
                                onDelete = { viewModel.showDeleteProductDialog.value = p },
                                onToggleOffer = { viewModel.toggleProductOffer(p.id) },
                                onAdjustStock = { delta -> viewModel.adjustStock(p.id, delta) }
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class ViewMode { GRID, LIST }

// ─────────────────────────────────────────────────────────────────────────────
// GRID TILE CARD  –  Matches web catalog card style
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ProductTileCard(
    product: AdminProduct,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleOffer: () -> Unit,
    onAdjustStock: (Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(
            1.dp,
            if (product.isOnOffer) TechOrange.copy(alpha = 0.6f) else BorderDark
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            // ── Product Image ─────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                AsyncImage(
                    model = product.image.ifBlank {
                        "https://images.unsplash.com/photo-1546868871-7041f2a55e12?auto=format&fit=crop&w=400&q=80"
                    },
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                )

                // Gradient overlay at bottom of image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, DarkSurface)
                            )
                        )
                )

                // Flash Sale badge
                if (product.isOnOffer) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 0.dp, bottomEnd = 8.dp),
                        color = TechOrange,
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "🔥 SALE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                // Stock badge top-right
                Surface(
                    shape = RoundedCornerShape(topStart = 0.dp, bottomStart = 8.dp, topEnd = 16.dp, bottomEnd = 0.dp),
                    color = when {
                        product.stock <= 0 -> DangerRed.copy(alpha = 0.85f)
                        product.stock <= 5 -> WarningAmber.copy(alpha = 0.85f)
                        else -> SuccessGreen.copy(alpha = 0.85f)
                    },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = when {
                            product.stock <= 0 -> "OUT"
                            product.stock <= 5 -> "LOW ${product.stock}"
                            else -> "✓ ${product.stock}"
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            // ── Content ───────────────────────────────────────────────
            Column(
                modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )

                Text(
                    text = product.category,
                    fontSize = 10.sp,
                    color = TechBlue
                )

                // Price row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "KSh ${product.price.toInt()}",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = EmeraldPrimary
                    )
                    if (product.isOnOffer && product.originalPrice != null) {
                        Text(
                            text = "KSh ${product.originalPrice.toInt()}",
                            fontSize = 10.sp,
                            color = TextMuted,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }

                HorizontalDivider(color = BorderDark, thickness = 0.5.dp)

                // ── Quick Stock Adjust ────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilledIconButton(
                            onClick = { onAdjustStock(-1) },
                            modifier = Modifier.size(26.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = DangerRed.copy(alpha = 0.18f))
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "-1", tint = DangerRed, modifier = Modifier.size(13.dp))
                        }
                        Text(
                            text = "${product.stock}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = TextWhite
                        )
                        FilledIconButton(
                            onClick = { onAdjustStock(+1) },
                            modifier = Modifier.size(26.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = EmeraldPrimary.copy(alpha = 0.18f))
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "+1", tint = EmeraldPrimary, modifier = Modifier.size(13.dp))
                        }
                    }

                    // Edit & Delete icons
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilledIconButton(
                            onClick = onEdit,
                            modifier = Modifier.size(26.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = TechOrange.copy(alpha = 0.18f))
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = TechOrange, modifier = Modifier.size(13.dp))
                        }
                        FilledIconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(26.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = DangerRed.copy(alpha = 0.18f))
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed, modifier = Modifier.size(13.dp))
                        }
                    }
                }

                // Flash Sale toggle
                OutlinedButton(
                    onClick = onToggleOffer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (product.isOnOffer) TechOrange else BorderDark),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                ) {
                    Icon(
                        Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (product.isOnOffer) TechOrange else TextMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (product.isOnOffer) "On Flash Sale" else "Set Flash Sale",
                        fontSize = 10.sp,
                        color = if (product.isOnOffer) TechOrange else TextMuted
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPACT LIST ROW  –  Restored horizontal row style for List mode
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ProductListRow(
    product: AdminProduct,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleOffer: () -> Unit,
    onAdjustStock: (Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, if (product.isOnOffer) TechOrange.copy(alpha = 0.5f) else BorderDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail
                AsyncImage(
                    model = product.image.ifBlank { "https://images.unsplash.com/photo-1546868871-7041f2a55e12?auto=format&fit=crop&w=400&q=80" },
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DarkNavyBackground)
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(product.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SKU: ${product.sku}", fontSize = 11.sp, color = TextMuted)
                        Text("•", fontSize = 11.sp, color = TextMuted)
                        Text(product.category, fontSize = 11.sp, color = TechBlue)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("KSh ${product.price.toInt()}", fontWeight = FontWeight.Black, fontSize = 15.sp, color = EmeraldPrimary)
                        if (product.isOnOffer && product.originalPrice != null) {
                            Text("KSh ${product.originalPrice.toInt()}", fontSize = 11.sp, color = TextMuted, textDecoration = TextDecoration.LineThrough)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = when {
                            product.stock <= 0 -> DangerRed.copy(alpha = 0.2f)
                            product.stock <= 5 -> WarningAmber.copy(alpha = 0.2f)
                            else -> SuccessGreen.copy(alpha = 0.2f)
                        }
                    ) {
                        Text(
                            text = when {
                                product.stock <= 0 -> "Out of Stock"
                                product.stock <= 5 -> "Low: ${product.stock} left"
                                else -> "In Stock: ${product.stock}"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                product.stock <= 0 -> DangerRed
                                product.stock <= 5 -> WarningAmber
                                else -> SuccessGreen
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledIconButton(onClick = { onAdjustStock(+1) }, modifier = Modifier.size(26.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = EmeraldPrimary.copy(alpha = 0.2f))) {
                        Icon(Icons.Default.Add, contentDescription = "+1", tint = EmeraldPrimary, modifier = Modifier.size(14.dp))
                    }
                    Text("${product.stock}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextWhite)
                    FilledIconButton(onClick = { onAdjustStock(-1) }, modifier = Modifier.size(26.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = DangerRed.copy(alpha = 0.2f))) {
                        Icon(Icons.Default.Remove, contentDescription = "-1", tint = DangerRed, modifier = Modifier.size(14.dp))
                    }
                }
            }

            HorizontalDivider(color = BorderDark)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onToggleOffer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (product.isOnOffer) TechOrange else BorderDark),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = if (product.isOnOffer) TechOrange else TextMuted, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = if (product.isOnOffer) "On Offer" else "Flash Sale", fontSize = 11.sp, color = if (product.isOnOffer) TechOrange else TextMuted)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderDark), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp), modifier = Modifier.height(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = TextWhite, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", fontSize = 11.sp, color = TextWhite)
                    }
                    FilledIconButton(onClick = onDelete, shape = RoundedCornerShape(8.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = DangerRed.copy(alpha = 0.15f)), modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
