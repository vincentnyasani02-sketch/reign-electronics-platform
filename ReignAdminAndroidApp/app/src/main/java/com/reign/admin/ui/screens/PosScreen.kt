package com.reign.admin.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.reign.admin.data.model.AdminProduct
import com.reign.admin.data.model.PosCartItem
import com.reign.admin.data.model.PosHeldTicket
import com.reign.admin.ui.theme.*
import com.reign.admin.ui.viewmodel.AdminViewModel
import com.reign.admin.util.AdminReceiptPrinterHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(viewModel: AdminViewModel) {
    val products by viewModel.products.collectAsState()
    val cart by viewModel.posCart.collectAsState()
    val heldTickets by viewModel.heldTickets.collectAsState()
    val shiftSummary by viewModel.posShiftSummary.collectAsState()
    val completedSale by viewModel.completedSaleDialog.collectAsState()
    val context = LocalContext.current

    // Catalog & Filter States
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var isCheckingOut by remember { mutableStateOf(false) }

    // Dialog States
    var showBarcodeScannerDialog by remember { mutableStateOf(false) }
    var showCustomItemDialog by remember { mutableStateOf(false) }
    var showHeldTicketsDialog by remember { mutableStateOf(false) }
    var showShiftReportDialog by remember { mutableStateOf(false) }
    var showParkTicketConfirmDialog by remember { mutableStateOf(false) }
    var itemToBargain by remember { mutableStateOf<PosCartItem?>(null) }
    var showBargainRoundOffDialog by remember { mutableStateOf(false) }

    // Checkout Form state
    var customerName by remember { mutableStateOf("Walk-in Customer") }
    var customerPhone by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("CASH") } // CASH, M-PESA, SPLIT, CARD

    // Discount & Pricing
    var selectedDiscountPreset by remember { mutableStateOf("0%") } // 0%, 5%, 10%, 15%, Custom
    var customDiscountInput by remember { mutableStateOf("") }
    var redeemLoyaltyChecked by remember { mutableStateOf(false) }

    // Cash tender states
    var cashTenderedStr by remember { mutableStateOf("") }

    // M-Pesa tender states
    var mpesaMode by remember { mutableStateOf("STK") } // STK or MANUAL
    var mpesaManualCode by remember { mutableStateOf("") }
    var isPromptingMpesa by remember { mutableStateOf(false) }
    var mpesaPromptResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    // Split tender states (Cash + M-Pesa)
    var splitCashStr by remember { mutableStateOf("") }
    var splitMpesaRef by remember { mutableStateOf("") }

    // Real-Time Clock
    var liveClockText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        while (true) {
            liveClockText = sdf.format(Date())
            delay(1000)
        }
    }

    // Categories matching Reign Store
    val categories = listOf(
        "All",
        "Laptops",
        "Smartphones",
        "Audio",
        "Gaming",
        "LPG Gas",
        "Smart Home",
        "Tools",
        "Mali Mali"
    )

    val filteredProducts = products.filter { p ->
        val matchesSearch = p.name.contains(searchQuery, ignoreCase = true) ||
                p.category.contains(searchQuery, ignoreCase = true) ||
                p.sku.contains(searchQuery, ignoreCase = true)
        val matchesCategory = selectedCategory == "All" || p.category.equals(selectedCategory, ignoreCase = true)
        matchesSearch && matchesCategory
    }

    // Calculations
    val grossSubtotal = cart.sumOf { it.lineTotal }
    val totalBargainSavings = cart.sumOf { it.totalSavings }
    val cartItemCount = cart.sumOf { it.quantity }

    val discountAmount: Double = when (selectedDiscountPreset) {
        "5%" -> grossSubtotal * 0.05
        "10%" -> grossSubtotal * 0.10
        "15%" -> grossSubtotal * 0.15
        "Custom" -> customDiscountInput.toDoubleOrNull() ?: 0.0
        else -> 0.0
    }

    val loyaltyRedemptionDiscount = if (redeemLoyaltyChecked && customerPhone.length >= 9) 500.0 else 0.0
    val totalDiscountApplied = (discountAmount + loyaltyRedemptionDiscount).coerceAtMost(grossSubtotal)
    val netPayable = (grossSubtotal - totalDiscountApplied).coerceAtLeast(0.0)

    val cashTendered = cashTenderedStr.toDoubleOrNull() ?: 0.0
    val cashChange = (cashTendered - netPayable).coerceAtLeast(0.0)

    val splitCash = splitCashStr.toDoubleOrNull() ?: 0.0
    val splitMpesaRemaining = (netPayable - splitCash).coerceAtLeast(0.0)

    Box(modifier = Modifier.fillMaxSize().background(DarkNavyBackground)) {
        if (!isCheckingOut) {
            // =========================================================================
            // STEP 1: HIGH-SPEED POS REGISTER & PRODUCT CATALOG
            // =========================================================================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Command & Station Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldPrimary,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("R", fontWeight = FontWeight.Black, fontSize = 18.sp, color = DarkNavyBackground)
                            }
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("ReignPOS", fontWeight = FontWeight.Black, fontSize = 17.sp, color = TextWhite)
                                Surface(
                                    shape = CircleShape,
                                    color = SuccessGreen,
                                    modifier = Modifier.size(7.dp)
                                ) {}
                                Text("Station #01", fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.Bold)
                            }
                            Text(liveClockText, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                        }
                    }

                    // Action Controls: Shift Report, Held Tickets, Reset
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Shift Report (X-Report) Button
                        OutlinedButton(
                            onClick = { showShiftReportDialog = true },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, BorderDark),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = DarkSurface)
                        ) {
                            Icon(Icons.Default.QueryStats, contentDescription = "Shift", tint = TechOrange, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Shift", fontSize = 11.sp, color = TextWhite, fontWeight = FontWeight.Bold)
                        }

                        // Held Tickets Button with Badge
                        OutlinedButton(
                            onClick = { showHeldTicketsDialog = true },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, if (heldTickets.isNotEmpty()) TechOrange else BorderDark),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = DarkSurface)
                        ) {
                            Icon(Icons.Default.PauseCircle, contentDescription = "Parked", tint = if (heldTickets.isNotEmpty()) TechOrange else TextMuted, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Parked (${heldTickets.size})", fontSize = 11.sp, color = if (heldTickets.isNotEmpty()) TechOrange else TextMuted, fontWeight = FontWeight.Bold)
                        }

                        // Reset / Clear Ticket Button
                        if (cart.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.clearPosCart() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear", tint = DangerRed)
                            }
                        }
                    }
                }

                // Barcode / SKU Instant Search Bar + Fast Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Scan SKU / Search product or barcode...", fontSize = 12.sp, color = TextMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = EmeraldPrimary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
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

                    // Quick Barcode / SKU Scanner Button
                    FilledIconButton(
                        onClick = { showBarcodeScannerDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = EmeraldPrimary)
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan SKU Barcode", tint = DarkNavyBackground)
                    }

                    // + Custom Item on the fly Button
                    FilledIconButton(
                        onClick = { showCustomItemDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = DarkSurface)
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = "Custom Item", tint = TechOrange)
                    }
                }

                // Category Scroller Pills
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = DarkNavyBackground,
                                containerColor = DarkSurface,
                                labelColor = TextWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedCategory == cat,
                                borderColor = if (selectedCategory == cat) EmeraldPrimary else BorderDark
                            ),
                            shape = RoundedCornerShape(50.dp)
                        )
                    }
                }

                // Products Touch Grid / List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (filteredProducts.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Inbox, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No products matching filter or SKU", color = TextMuted, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    items(filteredProducts, key = { it.id }) { product ->
                        val cartItem = cart.find { it.product.id == product.id }
                        val inCartQty = cartItem?.quantity ?: 0
                        val isOutOfStock = product.stock <= 0

                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, if (inCartQty > 0) EmeraldPrimary else BorderDark),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isOutOfStock) {
                                    viewModel.addToPosCart(product)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = product.image.ifBlank { "https://images.unsplash.com/photo-1546868871-7041f2a55e12?auto=format&fit=crop&w=200&q=80" },
                                    contentDescription = product.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DarkNavyBackground)
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = TextWhite, maxLines = 1)
                                    if (cartItem != null && cartItem.isBargained) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text("KSh ${cartItem.effectiveUnitPrice.toInt()}", fontWeight = FontWeight.Black, fontSize = 13.5.sp, color = TechOrange)
                                            Text("KSh ${product.price.toInt()}", fontSize = 10.sp, color = TextMuted, style = androidx.compose.ui.text.TextStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = TechOrange.copy(alpha = 0.2f)
                                            ) {
                                                Text("Bargained", fontSize = 8.5.sp, color = TechOrange, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text("KSh ${product.price.toInt()}", fontWeight = FontWeight.Black, fontSize = 13.5.sp, color = EmeraldPrimary)
                                            Text("SKU: ${product.sku}", fontSize = 10.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
                                        }
                                    }
                                    Text(
                                        text = if (isOutOfStock) "Out of Stock" else "In Stock: ${product.stock}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOutOfStock) DangerRed else if (product.stock <= 5) WarningAmber else SuccessGreen
                                    )
                                }

                                if (inCartQty == 0) {
                                    Button(
                                        onClick = { viewModel.addToPosCart(product) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        enabled = !isOutOfStock
                                    ) {
                                        Icon(Icons.Default.AddShoppingCart, contentDescription = "Add", tint = DarkNavyBackground, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Add", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = DarkNavyBackground)
                                    }
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            FilledIconButton(
                                                onClick = { viewModel.removeFromPosCart(product.id) },
                                                modifier = Modifier.size(28.dp),
                                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = DangerRed.copy(alpha = 0.2f))
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "Minus", tint = DangerRed, modifier = Modifier.size(14.dp))
                                            }

                                            Text("$inCartQty", fontWeight = FontWeight.Black, fontSize = 13.sp, color = TextWhite)

                                            FilledIconButton(
                                                onClick = { viewModel.addToPosCart(product) },
                                                modifier = Modifier.size(28.dp),
                                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = EmeraldPrimary.copy(alpha = 0.2f))
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "Plus", tint = EmeraldPrimary, modifier = Modifier.size(14.dp))
                                            }
                                        }

                                        // Bargain Item Action Chip
                                        OutlinedButton(
                                            onClick = { itemToBargain = cartItem },
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, if (cartItem?.isBargained == true) TechOrange else BorderDark),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                                            modifier = Modifier.height(24.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(containerColor = if (cartItem?.isBargained == true) TechOrange.copy(alpha = 0.15f) else DarkSurface)
                                        ) {
                                            Icon(Icons.Default.Handshake, contentDescription = "Bargain", tint = if (cartItem?.isBargained == true) TechOrange else TextMuted, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(if (cartItem?.isBargained == true) "Agreed" else "Bargain", fontSize = 9.5.sp, color = if (cartItem?.isBargained == true) TechOrange else TextMuted, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Sticky Bottom Cart Ticket Checkout Bar
                if (cart.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, EmeraldPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("$cartItemCount items on ticket", fontSize = 11.5.sp, color = TextMuted)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Total: KSh ${grossSubtotal.toInt()}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = EmeraldPrimary)
                                    if (totalBargainSavings > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = TechOrange.copy(alpha = 0.2f)
                                        ) {
                                            Text("Save KSh ${totalBargainSavings.toInt()}", fontSize = 9.sp, color = TechOrange, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Hold / Park Ticket Button
                                OutlinedButton(
                                    onClick = { showParkTicketConfirmDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, TechOrange),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Pause, contentDescription = "Hold", tint = TechOrange, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Hold", fontSize = 12.sp, color = TechOrange, fontWeight = FontWeight.Bold)
                                }

                                // Proceed to Tender Button
                                Button(
                                    onClick = { isCheckingOut = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("Tender & Pay", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DarkNavyBackground)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Tender", tint = DarkNavyBackground, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // =========================================================================
            // STEP 2: POS TENDER, SPLIT PAYMENT, DISCOUNT & CHECKOUT
            // =========================================================================
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    // Header with Back Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { isCheckingOut = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextWhite)
                        }
                        Text("POS Cashier Checkout", fontWeight = FontWeight.Black, fontSize = 17.sp, color = TextWhite)
                        TextButton(onClick = { showParkTicketConfirmDialog = true }) {
                            Text("Hold Ticket", color = TechOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Ticket Items Breakdown
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, BorderDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("TICKET SUMMARY ($cartItemCount ITEMS)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            cart.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${item.quantity}x ${item.product.name}", fontSize = 11.5.sp, color = TextWhite)
                                        if (item.isBargained) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("🤝 Agreed: KSh ${item.effectiveUnitPrice.toInt()}", fontSize = 10.sp, color = TechOrange, fontWeight = FontWeight.Bold)
                                                Text("was ${item.product.price.toInt()}", fontSize = 9.5.sp, color = TextMuted, style = androidx.compose.ui.text.TextStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough))
                                                Text("(Save ${item.totalSavings.toInt()})", fontSize = 9.5.sp, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text("KSh ${item.lineTotal.toInt()}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (item.isBargained) TechOrange else TextWhite)
                                        IconButton(
                                            onClick = { itemToBargain = item },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Handshake, contentDescription = "Bargain", tint = if (item.isBargained) TechOrange else TextMuted, modifier = Modifier.size(14.dp))
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteItemFromPosCart(item.product.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = DangerRed, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = BorderDark)

                            // Subtotal, Discount & Net Payable
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Subtotal:", fontSize = 11.sp, color = TextMuted)
                                Text("KSh ${grossSubtotal.toInt()}", fontSize = 11.sp, color = TextMuted)
                            }

                            if (totalBargainSavings > 0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("🤝 Bargain Item Savings:", fontSize = 11.sp, color = TechOrange)
                                    Text("-KSh ${totalBargainSavings.toInt()}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TechOrange)
                                }
                            }

                            if (totalDiscountApplied > 0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Discount Applied:", fontSize = 11.sp, color = TechOrange)
                                    Text("-KSh ${totalDiscountApplied.toInt()}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TechOrange)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Total Payable:", fontWeight = FontWeight.Black, color = TextWhite, fontSize = 14.sp)
                                Text("KSh ${netPayable.toInt()}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = EmeraldPrimary)
                            }
                        }
                    }
                }

                // Discount Selector Presets & Negotiated Basket Total
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Apply Ticket Discount", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            // Bargain Round-Off Total Shortcut Button
                            OutlinedButton(
                                onClick = { showBargainRoundOffDialog = true },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, TechOrange),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Icon(Icons.Default.Handshake, contentDescription = null, tint = TechOrange, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Negotiate Final Total", fontSize = 10.sp, color = TechOrange, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            listOf("0%", "5%", "10%", "15%", "Custom").forEach { preset ->
                                val isSelected = selectedDiscountPreset == preset
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedDiscountPreset = preset },
                                    label = { Text(preset, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TechOrange,
                                        selectedLabelColor = DarkNavyBackground,
                                        containerColor = DarkSurface,
                                        labelColor = TextWhite
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = if (isSelected) TechOrange else BorderDark
                                    )
                                )
                            }
                        }

                        if (selectedDiscountPreset == "Custom") {
                            OutlinedTextField(
                                value = customDiscountInput,
                                onValueChange = { customDiscountInput = it },
                                placeholder = { Text("Enter discount amount (KSh)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedBorderColor = TechOrange
                                )
                            )
                        }
                    }
                }

                // Customer Name & Phone Input
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("Customer Name", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = EmeraldPrimary
                            )
                        )

                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("Phone / M-Pesa", fontSize = 11.sp) },
                            placeholder = { Text("07XX / 01XX") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = EmeraldPrimary
                            )
                        )
                    }
                }

                // Loyalty Points Checkbox / Banner
                if (customerPhone.length >= 9) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TechOrange.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, TechOrange.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Stars, contentDescription = null, tint = TechOrange, modifier = Modifier.size(18.dp))
                                    Column {
                                        Text("Registered Member Detected", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                                        Text("Earns ${(netPayable * 0.05).toInt()} loyalty pts • Redeem KSh 500", fontSize = 10.sp, color = TextMuted)
                                    }
                                }
                                Checkbox(
                                    checked = redeemLoyaltyChecked,
                                    onCheckedChange = { redeemLoyaltyChecked = it },
                                    colors = CheckboxDefaults.colors(checkedColor = TechOrange)
                                )
                            }
                        }
                    }
                }

                // Payment Method Selector Tabs
                item {
                    Text("Select Payment Tender", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("CASH", "M-PESA", "SPLIT", "CARD").forEach { method ->
                            val isSelected = selectedPaymentMethod == method
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { selectedPaymentMethod = method },
                                color = if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else DarkSurface,
                                border = BorderStroke(1.dp, if (isSelected) EmeraldPrimary else BorderDark)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = method,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) EmeraldPrimary else TextWhite
                                    )
                                }
                            }
                        }
                    }
                }

                // =====================================================================
                // TENDER DETAILS BY PAYMENT METHOD
                // =====================================================================

                // 1. CASH PAYMENT WITH QUICK DENOMINATIONS & CHANGE CALCULATOR
                if (selectedPaymentMethod == "CASH") {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, TechOrange.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Cash Tender Presets (KES):", fontSize = 11.sp, color = TextMuted, fontWeight = FontWeight.Bold)

                                // Quick Kenyan Note Buttons
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item {
                                        Button(
                                            onClick = { cashTenderedStr = netPayable.toInt().toString() },
                                            shape = RoundedCornerShape(6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = DarkNavyBackground),
                                            border = BorderStroke(1.dp, EmeraldPrimary),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("Exact (${netPayable.toInt()})", fontSize = 11.sp, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    items(listOf(50, 100, 200, 500, 1000, 2000, 5000)) { note ->
                                        OutlinedButton(
                                            onClick = {
                                                val current = cashTenderedStr.toDoubleOrNull() ?: 0.0
                                                cashTenderedStr = (current + note).toInt().toString()
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, BorderDark),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("+$note", fontSize = 11.sp, color = TextWhite)
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = cashTenderedStr,
                                    onValueChange = { cashTenderedStr = it },
                                    label = { Text("Cash Tendered (KSh)") },
                                    placeholder = { Text("e.g. ${netPayable.toInt()}") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = TextWhite,
                                        unfocusedTextColor = TextWhite,
                                        focusedBorderColor = TechOrange
                                    )
                                )

                                // Real-Time Change Due Indicator
                                if (cashTendered > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (cashTendered >= netPayable) SuccessGreen.copy(alpha = 0.15f) else DangerRed.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, if (cashTendered >= netPayable) SuccessGreen else DangerRed),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (cashTendered >= netPayable) "Change Due to Customer:" else "Insufficient Tender:",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = TextWhite
                                            )
                                            Text(
                                                text = if (cashTendered >= netPayable) "KSh ${cashChange.toInt()}" else "-KSh ${(netPayable - cashTendered).toInt()}",
                                                fontWeight = FontWeight.Black,
                                                fontSize = 15.sp,
                                                color = if (cashTendered >= netPayable) SuccessGreen else DangerRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. M-PESA PAYMENT (STK PUSH OR MANUAL TILL CODE)
                if (selectedPaymentMethod == "M-PESA") {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = mpesaMode == "STK",
                                        onClick = { mpesaMode = "STK" },
                                        label = { Text("STK Push (Send PIN Prompt)", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldPrimary, selectedLabelColor = DarkNavyBackground)
                                    )
                                    FilterChip(
                                        selected = mpesaMode == "MANUAL",
                                        onClick = { mpesaMode = "MANUAL" },
                                        label = { Text("Manual Reference Code", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldPrimary, selectedLabelColor = DarkNavyBackground)
                                    )
                                }

                                if (mpesaMode == "STK") {
                                    Button(
                                        onClick = {
                                            if (customerPhone.isBlank()) {
                                                viewModel.showToast("Enter customer phone number to prompt")
                                                return@Button
                                            }
                                            isPromptingMpesa = true
                                            mpesaPromptResult = null
                                            viewModel.promptCustomerMpesa(customerPhone, netPayable) { ok, msg ->
                                                isPromptingMpesa = false
                                                mpesaPromptResult = ok to msg
                                            }
                                        },
                                        enabled = !isPromptingMpesa && customerPhone.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkNavyBackground),
                                        border = BorderStroke(1.dp, EmeraldPrimary)
                                    ) {
                                        if (isPromptingMpesa) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = EmeraldPrimary, strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Dispatching STK Prompt...", fontSize = 12.sp, color = EmeraldPrimary)
                                        } else {
                                            Icon(Icons.Default.SendToMobile, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Send M-Pesa Prompt (KSh ${netPayable.toInt()})", fontSize = 12.sp, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    mpesaPromptResult?.let { (success, msg) ->
                                        Text(msg, fontSize = 11.sp, color = if (success) SuccessGreen else DangerRed)
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = mpesaManualCode,
                                        onValueChange = { mpesaManualCode = it.uppercase() },
                                        label = { Text("Customer M-Pesa Reference Code") },
                                        placeholder = { Text("e.g. TI83XYZ912") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(8.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = TextWhite,
                                            unfocusedTextColor = TextWhite,
                                            focusedBorderColor = EmeraldPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. SPLIT TENDER (CASH + M-PESA COMBINED)
                if (selectedPaymentMethod == "SPLIT") {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Split Tender: Customer pays part in Cash, part in M-Pesa", fontSize = 11.sp, color = TextMuted)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = splitCashStr,
                                        onValueChange = { splitCashStr = it },
                                        label = { Text("Cash Portion (KSh)") },
                                        placeholder = { Text("e.g. ${(netPayable / 2).toInt()}") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(8.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = TextWhite,
                                            unfocusedTextColor = TextWhite,
                                            focusedBorderColor = EmeraldPrimary
                                        )
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("M-Pesa Portion:", fontSize = 11.sp, color = TextMuted)
                                        Text("KSh ${splitMpesaRemaining.toInt()}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = EmeraldPrimary)
                                    }
                                }

                                OutlinedTextField(
                                    value = splitMpesaRef,
                                    onValueChange = { splitMpesaRef = it.uppercase() },
                                    label = { Text("M-Pesa Confirmation Code (for KSh ${splitMpesaRemaining.toInt()})") },
                                    placeholder = { Text("e.g. TI82X...") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = TextWhite,
                                        unfocusedTextColor = TextWhite,
                                        focusedBorderColor = EmeraldPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                // Complete Sale Button
                item {
                    val canComplete = when (selectedPaymentMethod) {
                        "CASH" -> cashTendered >= netPayable
                        "SPLIT" -> splitCash + splitMpesaRemaining >= netPayable && splitMpesaRef.isNotBlank()
                        "M-PESA" -> mpesaMode == "STK" || mpesaManualCode.isNotBlank()
                        else -> true
                    }

                    Button(
                        onClick = {
                            viewModel.completePosSale(
                                customerName = customerName,
                                customerPhone = customerPhone,
                                paymentMethod = selectedPaymentMethod,
                                cashTendered = if (selectedPaymentMethod == "CASH") cashTendered else 0.0,
                                discountAmount = totalDiscountApplied,
                                mpesaReceiptCode = if (selectedPaymentMethod == "SPLIT") splitMpesaRef else mpesaManualCode,
                                splitCash = splitCash,
                                splitMpesa = splitMpesaRemaining,
                                loyaltyRedeemed = if (redeemLoyaltyChecked) 500 else 0
                            )
                            isCheckingOut = false
                            customerName = "Walk-in Customer"
                            customerPhone = ""
                            cashTenderedStr = ""
                            splitCashStr = ""
                            splitMpesaRef = ""
                            mpesaManualCode = ""
                            selectedDiscountPreset = "0%"
                            redeemLoyaltyChecked = false
                        },
                        enabled = canComplete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text(
                            text = "Complete Sale (KSh ${netPayable.toInt()})",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = DarkNavyBackground
                        )
                    }
                }
            }
        }
    }

    // =========================================================================
    // MODAL 1: COMPLETED SALE & MASTER THERMAL RECEIPT DIALOG
    // =========================================================================
    completedSale?.let { sale ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissCompletedSaleDialog() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sale Complete!", fontWeight = FontWeight.Black, fontSize = 18.sp, color = TextWhite)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Receipt #${sale.orderId}", fontWeight = FontWeight.Bold, color = TechOrange, fontSize = 13.5.sp)
                    Text("Customer: ${sale.customerName.ifBlank { "Walk-in Customer" }}", color = TextWhite, fontSize = 12.5.sp)
                    Text("Total Paid: KSh ${sale.totalAmount.toInt()}", fontWeight = FontWeight.ExtraBold, color = SuccessGreen, fontSize = 16.sp)
                    Text("Payment: ${sale.paymentMethod} (PAID)", color = TextMuted, fontSize = 11.5.sp)

                    val bargainSavingsOnSale = sale.items.sumOf { it.totalSavings }
                    if (bargainSavingsOnSale > 0) {
                        Text("🤝 Bargain Item Savings: KSh ${bargainSavingsOnSale.toInt()}", color = TechOrange, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                    if (sale.discountAmount > 0) {
                        Text("Ticket Discount Given: KSh ${sale.discountAmount.toInt()}", color = TechOrange, fontSize = 11.5.sp)
                    }
                    if (bargainSavingsOnSale > 0 || sale.discountAmount > 0) {
                        Text("💰 Total Customer Savings: KSh ${(bargainSavingsOnSale + sale.discountAmount).toInt()}", color = SuccessGreen, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                    if (sale.cashTendered > 0 && sale.paymentMethod == "CASH") {
                        Text("Tendered: KSh ${sale.cashTendered.toInt()} • Change: KSh ${sale.cashChange.toInt()}", color = TextMuted, fontSize = 11.5.sp)
                    }
                    if (sale.mpesaReceiptCode.isNotBlank()) {
                        Text("M-Pesa Code: ${sale.mpesaReceiptCode}", color = EmeraldPrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                    if (sale.loyaltyPointsEarned > 0) {
                        Text("⭐ Loyalty Points Earned: +${sale.loyaltyPointsEarned} pts", color = TechOrange, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        AdminReceiptPrinterHelper.printPosReceipt(
                            context = context,
                            orderId = sale.orderId,
                            customerName = sale.customerName,
                            customerPhone = sale.customerPhone,
                            items = sale.items,
                            paymentMethod = sale.paymentMethod,
                            totalAmount = sale.totalAmount,
                            cashTendered = sale.cashTendered,
                            cashChange = sale.cashChange,
                            discountAmount = sale.discountAmount,
                            mpesaReceiptCode = sale.mpesaReceiptCode,
                            splitCash = sale.splitCash,
                            splitMpesa = sale.splitMpesa,
                            loyaltyEarned = sale.loyaltyPointsEarned,
                            loyaltyRedeemed = sale.loyaltyPointsRedeemed
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TechOrange),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PRINT THERMAL", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            AdminReceiptPrinterHelper.sharePosReceipt(
                                context = context,
                                orderId = sale.orderId,
                                customerName = sale.customerName,
                                customerPhone = sale.customerPhone,
                                items = sale.items,
                                paymentMethod = sale.paymentMethod,
                                totalAmount = sale.totalAmount
                            )
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(13.dp), tint = TextWhite)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Share", color = TextWhite, fontSize = 11.5.sp)
                    }

                    TextButton(onClick = { viewModel.dismissCompletedSaleDialog() }) {
                        Text("New Sale", color = TextMuted, fontSize = 11.5.sp)
                    }
                }
            },
            containerColor = DarkSurface
        )
    }

    // =========================================================================
    // MODAL 2: BARCODE / SKU QUICK SCANNER DIALOG
    // =========================================================================
    if (showBarcodeScannerDialog) {
        var scannedSkuInput by remember { mutableStateOf("") }
        var scanFeedback by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showBarcodeScannerDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = EmeraldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan SKU / Barcode", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextWhite)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter or scan SKU barcode (e.g. MBP-16-M3, NOVA-13, APX-60, PS5-PRO):", fontSize = 11.5.sp, color = TextMuted)
                    OutlinedTextField(
                        value = scannedSkuInput,
                        onValueChange = { scannedSkuInput = it },
                        placeholder = { Text("Scan SKU...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = EmeraldPrimary
                        )
                    )

                    scanFeedback?.let {
                        Text(it, fontSize = 11.5.sp, color = if (it.startsWith("Added")) SuccessGreen else DangerRed)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val matched = products.find { it.sku.equals(scannedSkuInput.trim(), ignoreCase = true) || it.name.contains(scannedSkuInput.trim(), ignoreCase = true) }
                        if (matched != null) {
                            viewModel.addToPosCart(matched)
                            scanFeedback = "Added '${matched.name}' to ticket!"
                            scannedSkuInput = ""
                        } else {
                            scanFeedback = "No product found with SKU '$scannedSkuInput'"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Add to Ticket", color = DarkNavyBackground, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBarcodeScannerDialog = false }) {
                    Text("Close", color = TextMuted)
                }
            },
            containerColor = DarkSurface
        )
    }

    // =========================================================================
    // MODAL 3: + CUSTOM OPEN LINE-ITEM DIALOG
    // =========================================================================
    if (showCustomItemDialog) {
        var customTitle by remember { mutableStateOf("") }
        var customPriceStr by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCustomItemDialog = false },
            title = {
                Text("Add Custom Line Item", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextWhite)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add an unlisted service, fee, or item directly to the ticket:", fontSize = 11.5.sp, color = TextMuted)
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("Item / Service Description") },
                        placeholder = { Text("e.g. Tempered Glass Replacement") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = TechOrange
                        )
                    )
                    OutlinedTextField(
                        value = customPriceStr,
                        onValueChange = { customPriceStr = it },
                        label = { Text("Price (KSh)") },
                        placeholder = { Text("e.g. 250") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = TechOrange
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val price = customPriceStr.toDoubleOrNull() ?: 0.0
                        if (customTitle.isNotBlank() && price > 0) {
                            viewModel.addCustomItemToPos(customTitle, price)
                            showCustomItemDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TechOrange)
                ) {
                    Text("Add Line Item", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomItemDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            },
            containerColor = DarkSurface
        )
    }

    // =========================================================================
    // MODAL 4: HELD / PARKED TICKETS DIALOG
    // =========================================================================
    if (showHeldTicketsDialog) {
        AlertDialog(
            onDismissRequest = { showHeldTicketsDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PauseCircle, contentDescription = null, tint = TechOrange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Parked Sales Tickets (${heldTickets.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextWhite)
                }
            },
            text = {
                if (heldTickets.isEmpty()) {
                    Text("No parked tickets at this moment.", color = TextMuted, fontSize = 12.sp)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(heldTickets) { ticket ->
                            val ticketTotal = ticket.items.sumOf { it.product.price * it.quantity }
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkNavyBackground),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(ticket.label, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = TextWhite)
                                        Text("${ticket.items.size} items • KSh ${ticketTotal.toInt()}", fontSize = 11.sp, color = EmeraldPrimary)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Button(
                                            onClick = {
                                                viewModel.resumeHeldTicket(ticket.id)
                                                showHeldTicketsDialog = false
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("Resume", fontSize = 11.sp, color = DarkNavyBackground, fontWeight = FontWeight.Bold)
                                        }
                                        IconButton(
                                            onClick = { viewModel.discardHeldTicket(ticket.id) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Discard", tint = DangerRed, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHeldTicketsDialog = false }) {
                    Text("Close", color = TextMuted)
                }
            },
            containerColor = DarkSurface
        )
    }

    // =========================================================================
    // MODAL 5: HOLD TICKET CONFIRMATION
    // =========================================================================
    if (showParkTicketConfirmDialog) {
        var parkLabel by remember { mutableStateOf("Walk-in Customer #${heldTickets.size + 1}") }

        AlertDialog(
            onDismissRequest = { showParkTicketConfirmDialog = false },
            title = {
                Text("Hold / Suspend Ticket", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextWhite)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Store this customer's ticket temporarily to serve the next customer in queue:", fontSize = 11.5.sp, color = TextMuted)
                    OutlinedTextField(
                        value = parkLabel,
                        onValueChange = { parkLabel = it },
                        label = { Text("Ticket Label / Note") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = TechOrange
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.parkCurrentTicket(parkLabel, customerPhone, totalDiscountApplied)
                        showParkTicketConfirmDialog = false
                        isCheckingOut = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TechOrange)
                ) {
                    Text("Save & Clear Register", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showParkTicketConfirmDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            },
            containerColor = DarkSurface
        )
    }

    // =========================================================================
    // MODAL 6: SHIFT RECONCILIATION & X-REPORT
    // =========================================================================
    if (showShiftReportDialog) {
        var floatInput by remember { mutableStateOf(shiftSummary.openingFloat.toInt().toString()) }

        AlertDialog(
            onDismissRequest = { showShiftReportDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.QueryStats, contentDescription = null, tint = TechOrange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Daily Shift Audit (X-Report)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextWhite)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Station: ${shiftSummary.stationId} • Cashier: ${shiftSummary.cashierName}", fontSize = 11.sp, color = TextMuted)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Opening Cash Float:", fontSize = 12.sp, color = TextWhite)
                        OutlinedTextField(
                            value = floatInput,
                            onValueChange = {
                                floatInput = it
                                val num = it.toDoubleOrNull() ?: 0.0
                                viewModel.updateShiftOpeningFloat(num)
                            },
                            modifier = Modifier.width(110.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = EmeraldPrimary
                            )
                        )
                    }

                    HorizontalDivider(color = BorderDark)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cash Sales Collected:", fontSize = 12.sp, color = TextMuted)
                        Text("KSh ${shiftSummary.cashSales.toInt()}", fontWeight = FontWeight.Bold, color = TextWhite, fontSize = 12.sp)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Expected Cash in Till:", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = SuccessGreen)
                        Text("KSh ${(shiftSummary.openingFloat + shiftSummary.cashSales).toInt()}", fontWeight = FontWeight.Black, color = SuccessGreen, fontSize = 13.sp)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("M-Pesa Digital Collections:", fontSize = 12.sp, color = TextMuted)
                        Text("KSh ${shiftSummary.mpesaSales.toInt()}", fontWeight = FontWeight.Bold, color = EmeraldPrimary, fontSize = 12.sp)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Card Collections:", fontSize = 12.sp, color = TextMuted)
                        Text("KSh ${shiftSummary.cardSales.toInt()}", fontWeight = FontWeight.Bold, color = TextWhite, fontSize = 12.sp)
                    }

                    HorizontalDivider(color = BorderDark)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Transactions:", fontSize = 12.sp, color = TextMuted)
                        Text("${shiftSummary.totalOrdersCount} sales", fontWeight = FontWeight.Bold, color = TextWhite, fontSize = 12.sp)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TOTAL SHIFT REVENUE:", fontWeight = FontWeight.Black, fontSize = 13.sp, color = TextWhite)
                        Text("KSh ${shiftSummary.totalSales.toInt()}", fontWeight = FontWeight.Black, color = TechOrange, fontSize = 15.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        AdminReceiptPrinterHelper.printShiftReport(context, shiftSummary)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TechOrange),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Print X-Report", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = {
                            AdminReceiptPrinterHelper.shareShiftReport(context, shiftSummary)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(13.dp), tint = TextWhite)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Share", color = TextWhite, fontSize = 11.5.sp)
                    }

                    TextButton(onClick = { showShiftReportDialog = false }) {
                        Text("Close", color = TextMuted)
                    }
                }
            },
            containerColor = DarkSurface
        )
    }

    // =========================================================================
    // MODAL 7: BARGAIN / PRICE NEGOTIATION DIALOG (WALK-IN CUSTOMER)
    // =========================================================================
    itemToBargain?.let { item ->
        var agreedPriceInput by remember(item.product.id) {
            mutableStateOf(item.effectiveUnitPrice.toInt().toString())
        }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        val enteredPrice = agreedPriceInput.toDoubleOrNull() ?: item.effectiveUnitPrice
        val unitDiff = item.product.price - enteredPrice
        val totalLineDiff = unitDiff * item.quantity

        AlertDialog(
            onDismissRequest = { itemToBargain = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Handshake, contentDescription = null, tint = TechOrange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bargain / Negotiate Price", fontWeight = FontWeight.Black, fontSize = 16.sp, color = TextWhite)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(item.product.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextWhite)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Catalog Listed Price:", fontSize = 11.5.sp, color = TextMuted)
                        Text("KSh ${item.product.price.toInt()}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextWhite)
                    }

                    // Quick Reduction Presets (-50, -100, -200, -500, -1000)
                    Text("Quick Price Reduction (KES):", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(50, 100, 200, 500, 1000)) { cut ->
                            OutlinedButton(
                                onClick = {
                                    val newP = (item.product.price - cut).coerceAtLeast(1.0)
                                    agreedPriceInput = newP.toInt().toString()
                                },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, TechOrange),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("-$cut", fontSize = 11.sp, color = TechOrange, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = agreedPriceInput,
                        onValueChange = {
                            agreedPriceInput = it
                            errorMsg = null
                        },
                        label = { Text("Agreed Unit Price (KSh)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = TechOrange
                        )
                    )

                    // Real-Time Savings Summary Card
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (unitDiff >= 0) SuccessGreen.copy(alpha = 0.15f) else DangerRed.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, if (unitDiff >= 0) SuccessGreen else DangerRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (unitDiff >= 0) "Customer Saves Per Unit:" else "Price Markup:", fontSize = 11.sp, color = TextWhite)
                                Text("KSh ${Math.abs(unitDiff).toInt()}", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = if (unitDiff >= 0) SuccessGreen else DangerRed)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Line Savings (${item.quantity}x):", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = TextWhite)
                                Text("KSh ${Math.abs(totalLineDiff).toInt()}", fontWeight = FontWeight.Black, fontSize = 12.sp, color = if (unitDiff >= 0) SuccessGreen else DangerRed)
                            }
                        }
                    }

                    errorMsg?.let {
                        Text(it, fontSize = 11.sp, color = DangerRed)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val agreed = agreedPriceInput.toDoubleOrNull()
                        if (agreed == null || agreed <= 0) {
                            errorMsg = "Please enter a valid price"
                            return@Button
                        }
                        viewModel.updateItemBargainedPrice(item.product.id, agreed)
                        itemToBargain = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Apply Agreed Price", color = DarkNavyBackground, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (item.isBargained) {
                        TextButton(
                            onClick = {
                                viewModel.resetItemBargainedPrice(item.product.id)
                                itemToBargain = null
                            }
                        ) {
                            Text("Reset to Listed", color = WarningAmber, fontSize = 11.5.sp)
                        }
                    }
                    TextButton(onClick = { itemToBargain = null }) {
                        Text("Cancel", color = TextMuted)
                    }
                }
            },
            containerColor = DarkSurface
        )
    }

    // =========================================================================
    // MODAL 8: BARGAIN BASKET ROUND-OFF / FINAL NEGOTIATED TOTAL DIALOG
    // =========================================================================
    if (showBargainRoundOffDialog) {
        var roundedTotalInput by remember { mutableStateOf(grossSubtotal.toInt().toString()) }
        val enteredTotal = roundedTotalInput.toDoubleOrNull() ?: grossSubtotal
        val roundOffDiscount = (grossSubtotal - enteredTotal).coerceAtLeast(0.0)

        AlertDialog(
            onDismissRequest = { showBargainRoundOffDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Handshake, contentDescription = null, tint = TechOrange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Round-Off / Negotiated Total", fontWeight = FontWeight.Black, fontSize = 16.sp, color = TextWhite)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Walk-in customer negotiated a flat total for their entire basket (e.g. from KSh 4,320 down to KSh 4,000 flat):", fontSize = 11.5.sp, color = TextMuted)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Current Ticket Subtotal:", fontSize = 11.5.sp, color = TextWhite)
                        Text("KSh ${grossSubtotal.toInt()}", fontWeight = FontWeight.Black, fontSize = 12.5.sp, color = TextWhite)
                    }

                    OutlinedTextField(
                        value = roundedTotalInput,
                        onValueChange = { roundedTotalInput = it },
                        label = { Text("Agreed Flat Total (KSh)") },
                        placeholder = { Text("e.g. 4000") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = TechOrange
                        )
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SuccessGreen.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, SuccessGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Calculated Bargain Savings:", fontSize = 11.5.sp, color = TextWhite)
                            Text("KSh ${roundOffDiscount.toInt()}", fontWeight = FontWeight.Black, fontSize = 13.sp, color = SuccessGreen)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (roundOffDiscount > 0) {
                            selectedDiscountPreset = "Custom"
                            customDiscountInput = roundOffDiscount.toInt().toString()
                        }
                        showBargainRoundOffDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TechOrange)
                ) {
                    Text("Apply Negotiated Total", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBargainRoundOffDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            },
            containerColor = DarkSurface
        )
    }
}
