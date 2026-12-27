package com.reign.electronics.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.reign.electronics.data.repository.AppConfigRepository
import com.reign.electronics.data.repository.ProductRepository
import com.reign.electronics.util.LocationHelper

// ============================================================================
// WHITE - BLUE - RED DESIGN TOKENS
// ============================================================================
private val ThemeWhite = Color(0xFFFFFFFF)
private val ThemeOffWhite = Color(0xFFF8FAFC)
private val ThemeIceWhite = Color(0xFFF1F5F9)

private val ThemeBluePrimary = Color(0xFF1E3A8A)   // Royal Navy Blue
private val ThemeBlueVibrant = Color(0xFF2563EB)   // Vivid Electric Blue
private val ThemeBlueLight = Color(0xFFEFF6FF)     // Soft Blue Container
private val ThemeBlueBorder = Color(0xFFBFDBFE)    // Subtle Blue Border

private val ThemeRedPrimary = Color(0xFFDC2626)    // Bold Flame Red
private val ThemeRedDark = Color(0xFFB91C1C)       // Deep Crimson Red
private val ThemeRedLight = Color(0xFFFEF2F2)      // Soft Red Container
private val ThemeRedBorder = Color(0xFFFCA5A5)     // Subtle Red Border

private val TextNavy = Color(0xFF0F172A)           // High contrast readable text
private val TextMuted = Color(0xFF475569)          // Secondary slate text
private val TextSubtle = Color(0xFF64748B)         // Micro specs text
private val BorderClean = Color(0xFFE2E8F0)        // Clean divider and card border

data class GasBrand(
    val name: String,
    val brandColor: Color,
    val gradient: List<Color>,
    val certificationTag: String,
    val description: String,
    val defaultImageUrl: String
)

data class GasAccessory(
    val id: String,
    val name: String,
    val price: Double,
    val description: String,
    val icon: ImageVector,
    val imageUrl: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LpgGasSection(
    onOrderGas: (title: String, price: Double, brand: String, size: String, type: String) -> Unit,
    onDirectOrderGas: ((title: String, price: Double, brand: String, size: String, type: String, address: String, payment: String, timeSlot: String, accessoriesSummary: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lpgImages by ProductRepository.lpgCylinderImages.collectAsState()

    // ------------------------------------------------------------------------
    // Sequential Card-Prompting Wizard State:
    // Step 1: Cylinder Size (Cards with high-res images)
    // Step 2: Gas Brand / Company (EPRA Certified brands)
    // Step 3: Order Type (Refill Exchange vs Complete New Set)
    // Step 4: Safety Fittings & Accessories (Regulator, Hose, Clamps, Burner)
    // Step 5: Delivery Location & Dispatch Time (GPS / Pinpoint Map)
    // Step 6: Final Review & Checkout (Express Order / Add to Cart)
    // ------------------------------------------------------------------------
    var currentStep by remember { mutableStateOf(1) }
    var maxStepReached by remember { mutableStateOf(1) }

    fun advanceToStep(step: Int) {
        currentStep = step
        if (step > maxStepReached) {
            maxStepReached = step
        }
    }

    // 1. Order Parameters State
    var selectedSize by remember { mutableStateOf("13kg") } // "6kg", "13kg", "50kg"
    var isRefillOnly by remember { mutableStateOf(true) }   // true: Refill Exchange, false: Complete New Set
    var selectedBrand by remember { mutableStateOf("ProGas") }
    var selectedAccessories by remember { mutableStateOf<Set<String>>(emptySet()) }

    // 2. Delivery & Location State
    var deliveryLocation by remember { mutableStateOf("Molo Posta Rd, Central Molo Hub") }
    var deliveryScheduledTime by remember { mutableStateOf("⚡ Express Now (15-25 mins)") }
    var doorstepNotes by remember { mutableStateOf("") }
    var selectedGasPayment by remember { mutableStateOf("M-Pesa Express") }
    var showUberMapDialog by remember { mutableStateOf(false) }
    var isFetchingLocation by remember { mutableStateOf(false) }

    // 3. Post-Order Live Simulation Dialog
    var showDispatchDialog by remember { mutableStateOf(false) }
    var lastDispatchedOrderTitle by remember { mutableStateOf("") }
    var lastDispatchedOrderPrice by remember { mutableStateOf(0.0) }

    // Dynamic pricing configured live by Web Admin
    val lpgConfigPrices by AppConfigRepository.lpgPrices.collectAsState()
    val price6kg = lpgConfigPrices["6kg"] ?: 1450.0
    val price13kg = lpgConfigPrices["13kg"] ?: 3200.0
    val price50kg = lpgConfigPrices["50kg"] ?: 11500.0

    // Dynamic Gas Configs (Brands, Fittings, Sizes) synced live from Web Admin
    val lpgBrandsConfig by AppConfigRepository.lpgBrands.collectAsState()
    val lpgFittingsConfig by AppConfigRepository.lpgFittings.collectAsState()
    val lpgSizesConfig by AppConfigRepository.lpgSizes.collectAsState()

    // Dynamic Brands mapped with authentic colors and resolved images
    val brands = if (lpgBrandsConfig.isNotEmpty()) {
        lpgBrandsConfig.map { b ->
            val bColor = AppConfigRepository.parseComposeColor(b.brandColor, Color(0xFF00A859))
            GasBrand(
                name = b.name,
                brandColor = bColor,
                gradient = listOf(bColor, bColor.copy(alpha = 0.85f)),
                certificationTag = b.certificationTag,
                description = b.description,
                defaultImageUrl = AppConfigRepository.resolveImageUrl(b.imageUrl)
            )
        }
    } else {
        listOf(
            GasBrand(
                name = "ProGas",
                brandColor = Color(0xFF00A859),
                gradient = listOf(Color(0xFF00A859), Color(0xFF007A40)),
                certificationTag = "EPRA & KEBS Certified • 99.9% Clean Burn",
                description = "Kenya's trusted household gas with signature blue flame efficiency.",
                defaultImageUrl = "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80"
            )
        )
    }

    val currentBrandObj = brands.firstOrNull { it.name == selectedBrand } ?: brands[0]

    // Kenya Gas Safety Accessories mapped dynamically from Web Admin
    val accessoriesList = if (lpgFittingsConfig.isNotEmpty()) {
        lpgFittingsConfig.map { f ->
            val icon = when {
                f.id.contains("regulator", ignoreCase = true) || f.name.contains("regulator", ignoreCase = true) -> Icons.Default.Security
                f.id.contains("hose", ignoreCase = true) || f.name.contains("hose", ignoreCase = true) -> Icons.Default.Build
                f.id.contains("clamp", ignoreCase = true) || f.name.contains("clamp", ignoreCase = true) -> Icons.Default.Verified
                f.id.contains("burner", ignoreCase = true) || f.name.contains("burner", ignoreCase = true) -> Icons.Default.LocalFireDepartment
                else -> Icons.Default.Build
            }
            GasAccessory(
                id = f.id,
                name = f.name,
                price = f.price,
                description = f.description,
                icon = icon,
                imageUrl = AppConfigRepository.resolveImageUrl(f.imageUrl)
            )
        }
    } else {
        listOf(
            GasAccessory(
                id = "regulator",
                name = "EPRA Safety Low-Pressure Regulator",
                price = 850.0,
                description = "Certified 20mm click-on valve with auto safety shut-off",
                icon = Icons.Default.Security,
                imageUrl = lpgImages["regulator"] ?: "https://upload.wikimedia.org/wikipedia/commons/9/92/Regulator%2CLPG%2CTamil_Nadu467.jpg"
            ),
            GasAccessory(
                id = "hose",
                name = "1.5m Reinforced Safety Hose",
                price = 350.0,
                description = "3-layer flame retardant rubber tubing",
                icon = Icons.Default.Build,
                imageUrl = lpgImages["hose"] ?: "https://upload.wikimedia.org/wikipedia/commons/d/d8/Propane_torch_with_handle_and_hose_in_Tuntorp_1.jpg"
            ),
            GasAccessory(
                id = "clamps",
                name = "Steel Butterfly Clamps (2 Pcs)",
                price = 120.0,
                description = "Heavy gauge tight sealing leak-proof clamps",
                icon = Icons.Default.Verified,
                imageUrl = lpgImages["clamps"] ?: "https://upload.wikimedia.org/wikipedia/commons/5/5a/Two_spring_Hose_Clamps_-_small.jpg"
            ),
            GasAccessory(
                id = "burner",
                name = "6kg High-Heat Cast Burner Top",
                price = 650.0,
                description = "Heavy cast iron blue flame burner & pot stand",
                icon = Icons.Default.LocalFireDepartment,
                imageUrl = lpgImages["burner"] ?: "https://upload.wikimedia.org/wikipedia/commons/b/b6/Portable_propane_butane_burner-head-03.jpg"
            )
        )
    }

    // Active size card configuration
    val currentSizeConfig = lpgSizesConfig.firstOrNull { it.size == selectedSize }

    // Base cylinder price calculation from dynamic cards specs
    val baseCylinderPrice = if (currentSizeConfig != null) {
        if (isRefillOnly) currentSizeConfig.priceRefill else currentSizeConfig.priceNewSet
    } else {
        when (selectedSize) {
            "6kg" -> if (isRefillOnly) price6kg else (price6kg + 1800.0)
            "13kg" -> if (isRefillOnly) price13kg else (price13kg + 3500.0)
            else -> if (isRefillOnly) price50kg else (price50kg + 9500.0) // 50kg
        }
    }

    // Accessories cost
    val accessoriesTotal = accessoriesList
        .filter { it.id in selectedAccessories }
        .sumOf { it.price }

    val finalTotal = baseCylinderPrice + accessoriesTotal

    // Dynamic brand color animated transition
    val animatedBrandColor by animateColorAsState(
        targetValue = currentBrandObj.brandColor,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "brandColor"
    )

    // Pulsing flame animation for live delivery badge
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val ok = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                 perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            isFetchingLocation = true
            LocationHelper.fetchLiveLocation(context) { addr, success ->
                isFetchingLocation = false
                if (success && addr.isNotBlank()) {
                    deliveryLocation = addr
                }
            }
        }
    }

    // Leaflet Uber-style map dialog
    if (showUberMapDialog) {
        UberGasDeliveryMapDialog(
            initialAddress = deliveryLocation,
            onDismiss = { showUberMapDialog = false },
            onConfirmLocation = { markedAddr, timeSlot, notes ->
                deliveryLocation = markedAddr
                deliveryScheduledTime = timeSlot
                if (notes.isNotBlank()) doorstepNotes = notes
                showUberMapDialog = false
            }
        )
    }

    // Live Dispatch Simulation Dialog
    if (showDispatchDialog) {
        GasOrderDispatchDialog(
            orderTitle = lastDispatchedOrderTitle,
            totalPrice = lastDispatchedOrderPrice,
            deliveryAddress = deliveryLocation,
            timeSlot = deliveryScheduledTime,
            paymentMode = selectedGasPayment,
            onDismiss = { showDispatchDialog = false }
        )
    }

    // ========================================================================
    // MAIN CONTAINER: White card with crisp Blue border & soft shadow
    // ========================================================================
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = ThemeWhite),
        border = BorderStroke(1.5.dp, ThemeBlueVibrant.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ThemeWhite)
                .padding(10.dp)
        ) {
            // ----------------------------------------------------
            // 1. HEADER BAR: Red Flame + Royal Blue Title + White/Blue Badges (Responsive)
            // ----------------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Pulsing Red Flame Icon Container
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(ThemeRedPrimary, ThemeRedDark)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "LPG Gas Express",
                            tint = ThemeWhite,
                            modifier = Modifier.size((22 * pulseScale).dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Reign Gas Express™",
                                color = ThemeBluePrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            // Bold Red Express Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ThemeRedLight)
                                    .border(1.dp, ThemeRedBorder, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "30-MIN",
                                    color = ThemeRedPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ElectricBolt,
                                contentDescription = null,
                                tint = ThemeBlueVibrant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Doorstep Delivery & Leak Test",
                                color = ThemeBlueVibrant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // 100% Genuine Certified EPRA Badge (Blue & White)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(ThemeBlueLight)
                        .border(1.dp, ThemeBlueBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = ThemeBlueVibrant,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "EPRA Sealed",
                            color = ThemeBluePrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ----------------------------------------------------
            // 2. INTERACTIVE STEP WIZARD PROGRESS BAR (White, Blue, Red)
            // ----------------------------------------------------
            GasWizardProgressBar(
                currentStep = currentStep,
                maxStepReached = maxStepReached,
                onStepClick = { step ->
                    if (step <= maxStepReached) {
                        currentStep = step
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // ----------------------------------------------------
            // 3. COLLAPSED SUMMARY PILLS (PREVIOUSLY PICKED CHOICES)
            // White surface with clean blue borders & red "Change" action
            // ----------------------------------------------------
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Step 1 Pill
                if (currentStep > 1) {
                    val sizePrice = when (selectedSize) {
                        "6kg" -> price6kg
                        "13kg" -> price13kg
                        else -> price50kg
                    }
                    CollapsedStepPill(
                        stepNumber = 1,
                        label = "Size",
                        value = "${selectedSize.uppercase()} • KSh %,d".format(sizePrice.toInt()),
                        icon = Icons.Default.LocalFireDepartment,
                        accentColor = ThemeRedPrimary,
                        onChangeClick = { currentStep = 1 }
                    )
                }

                // Step 2 Pill
                if (currentStep > 2 || (maxStepReached >= 2 && currentStep != 2)) {
                    CollapsedStepPill(
                        stepNumber = 2,
                        label = "Brand",
                        value = selectedBrand,
                        icon = Icons.Default.Verified,
                        accentColor = ThemeBlueVibrant,
                        onChangeClick = { currentStep = 2 }
                    )
                }

                // Step 3 Pill
                if (currentStep > 3 || (maxStepReached >= 3 && currentStep != 3)) {
                    CollapsedStepPill(
                        stepNumber = 3,
                        label = "Type",
                        value = if (isRefillOnly) "Refill Swap" else "New Cylinder Kit",
                        icon = Icons.Default.Refresh,
                        accentColor = ThemeBluePrimary,
                        onChangeClick = { currentStep = 3 }
                    )
                }

                // Step 4 Pill
                if (currentStep > 4 || (maxStepReached >= 4 && currentStep != 4)) {
                    val accSummary = if (selectedAccessories.isNotEmpty()) {
                        "${selectedAccessories.size} Added (+KSh %,d)".format(accessoriesTotal.toInt())
                    } else {
                        "None (Cylinder Only)"
                    }
                    CollapsedStepPill(
                        stepNumber = 4,
                        label = "Fittings",
                        value = accSummary,
                        icon = Icons.Default.Build,
                        accentColor = ThemeBlueVibrant,
                        onChangeClick = { currentStep = 4 }
                    )
                }

                // Step 5 Pill
                if (currentStep > 5 || (maxStepReached >= 5 && currentStep != 5)) {
                    CollapsedStepPill(
                        stepNumber = 5,
                        label = "Delivery",
                        value = deliveryLocation,
                        icon = Icons.Default.LocationOn,
                        accentColor = ThemeRedPrimary,
                        onChangeClick = { currentStep = 5 }
                    )
                }
            }

            if (currentStep != 1) {
                Spacer(modifier = Modifier.height(10.dp))
            }

            // ----------------------------------------------------
            // 4. ACTIVE PROMPT CARDS (CONSEQUENTIAL FLOW)
            // ----------------------------------------------------

            // ====================================================
            // PROMPT STEP 1: SIZE OF THE GAS WITH THEIR IMAGES
            // ====================================================
            AnimatedVisibility(
                visible = currentStep == 1,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PromptHeaderBanner(
                        stepNumber = 1,
                        title = "1. Pick Gas Size",
                        subtitle = "Tap the cylinder size you need:"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val sizeImage6kg = lpgImages["6kg"]
                        ?: "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80"
                    val sizeImage13kg = lpgImages["13kg"]
                        ?: "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80"
                    val sizeImage50kg = lpgImages["50kg"]
                        ?: "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=800&q=80"

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        lpgSizesConfig.forEach { sizeCfg ->
                            val resolvedImg = AppConfigRepository.resolveImageUrl(sizeCfg.imageUrl)
                            val badgeClr = AppConfigRepository.parseComposeColor(sizeCfg.badgeColor, ThemeBlueVibrant)
                            GasSizePromptCard(
                                size = sizeCfg.size,
                                title = sizeCfg.title,
                                profile = sizeCfg.profile,
                                burnTime = sizeCfg.burnTime,
                                tareSpec = sizeCfg.tareSpec,
                                price = sizeCfg.priceRefill,
                                badgeText = sizeCfg.badgeText,
                                badgeColor = badgeClr,
                                imageUrl = resolvedImg,
                                isFeatured = sizeCfg.isFeatured,
                                onClick = {
                                    selectedSize = sizeCfg.size
                                    advanceToStep(2) // Card prompt disappears -> proceeds to brand!
                                }
                            )
                        }                    }

                    if (maxStepReached >= 6) {
                        Spacer(modifier = Modifier.height(12.dp))
                        FastReturnToCheckoutButton(onClick = { currentStep = 6 })
                    }
                }
            }

            // ====================================================
            // PROMPT STEP 2: COMPANY OR TYPE OF BRAND
            // ====================================================
            AnimatedVisibility(
                visible = currentStep == 2,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PromptHeaderBanner(
                        stepNumber = 2,
                        title = "2. Pick Gas Brand",
                        subtitle = "Tap your preferred brand:"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        brands.forEach { brand ->
                            val brandImageUrl = lpgImages[brand.name] ?: brand.defaultImageUrl
                            GasBrandPromptCard(
                                brand = brand,
                                imageUrl = brandImageUrl,
                                onClick = {
                                    selectedBrand = brand.name
                                    advanceToStep(3) // Card prompt disappears -> proceeds to type!
                                }
                            )
                        }
                    }

                    if (maxStepReached >= 6) {
                        Spacer(modifier = Modifier.height(12.dp))
                        FastReturnToCheckoutButton(onClick = { currentStep = 6 })
                    }
                }
            }

            // ====================================================
            // PROMPT STEP 3: ORDER TYPE (REFILL VS NEW SET)
            // ====================================================
            AnimatedVisibility(
                visible = currentStep == 3,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PromptHeaderBanner(
                        stepNumber = 3,
                        title = "3. Refill or New Set?",
                        subtitle = "Do you have an empty cylinder to swap?"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val currentRefillPrice = currentSizeConfig?.priceRefill ?: when (selectedSize) {
                            "6kg" -> price6kg
                            "13kg" -> price13kg
                            else -> price50kg
                        }
                        val kitTotal = currentSizeConfig?.priceNewSet ?: (
                            currentRefillPrice + when (selectedSize) {
                                "6kg" -> 1800.0
                                "13kg" -> 3500.0
                                else -> 9500.0
                            }
                        )

                        // Option A: Refill Exchange (Royal Blue)
                        GasTypePromptCard(
                            title = "🔄 Refill Exchange",
                            subtitle = "I have an empty $selectedSize cylinder to swap",
                            priceLabel = "KSh %,d".format(currentRefillPrice.toInt()),
                            tag = "EMPTY SWAP",
                            accentColor = ThemeBlueVibrant,
                            onClick = {
                                isRefillOnly = true
                                advanceToStep(4)
                            }
                        )

                        // Option B: Complete New Set (Fire Red)
                        GasTypePromptCard(
                            title = "✨ Complete New Cylinder",
                            subtitle = "Brand new $selectedSize cylinder with full gas (Starter Kit)",
                            priceLabel = "KSh %,d".format(kitTotal.toInt()),
                            tag = "NEW SET",
                            accentColor = ThemeRedPrimary,
                            onClick = {
                                isRefillOnly = false
                                advanceToStep(4)
                            }
                        )
                    }

                    if (maxStepReached >= 6) {
                        Spacer(modifier = Modifier.height(12.dp))
                        FastReturnToCheckoutButton(onClick = { currentStep = 6 })
                    }
                }
            }

            // ====================================================
            // PROMPT STEP 4: SAFETY FITTINGS & ACCESSORIES
            // ====================================================
            AnimatedVisibility(
                visible = currentStep == 4,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PromptHeaderBanner(
                        stepNumber = 4,
                        title = "4. Safety Fittings (Optional)",
                        subtitle = "Add any fittings needed, or tap Continue below:"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        accessoriesList.forEach { acc ->
                            val isChecked = acc.id in selectedAccessories
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isChecked) ThemeBlueLight else ThemeWhite)
                                    .border(
                                        width = 1.dp,
                                        color = if (isChecked) ThemeBlueVibrant else BorderClean,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        selectedAccessories = if (isChecked) {
                                            selectedAccessories - acc.id
                                        } else {
                                            selectedAccessories + acc.id
                                        }
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ThemeIceWhite)
                                        .border(
                                            1.dp,
                                            if (isChecked) ThemeBlueVibrant else BorderClean,
                                            RoundedCornerShape(10.dp)
                                        )
                                ) {
                                    AsyncImage(
                                        model = acc.imageUrl,
                                        contentDescription = acc.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.name,
                                        color = if (isChecked) ThemeBluePrimary else TextNavy,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isChecked) "Added to your order" else "Tap to add",
                                        color = if (isChecked) ThemeBlueVibrant else TextMuted,
                                        fontSize = 11.5.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "+KSh %,d".format(acc.price.toInt()),
                                        color = ThemeRedPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(if (isChecked) ThemeBlueVibrant else ThemeWhite)
                                            .border(1.dp, if (isChecked) ThemeBlueVibrant else BorderClean, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isChecked) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = ThemeWhite,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                selectedAccessories = emptySet()
                                advanceToStep(5) // Skip fittings -> proceeds to destination!
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ThemeBlueBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ThemeBluePrimary)
                        ) {
                            Text(
                                text = "Skip Fittings ➔",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = {
                                advanceToStep(5) // Advance with selected fittings!
                            },
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ThemeBlueVibrant)
                        ) {
                            Text(
                                text = if (selectedAccessories.isNotEmpty()) {
                                    "Continue (+KSh %,d) ➔".format(accessoriesTotal.toInt())
                                } else {
                                    "Continue ➔"
                                },
                                color = ThemeWhite,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // ====================================================
            // PROMPT STEP 5: DELIVERY DESTINATION & TIME SLOT
            // ====================================================
            AnimatedVisibility(
                visible = currentStep == 5,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PromptHeaderBanner(
                        stepNumber = 5,
                        title = "5. Delivery Location",
                        subtitle = "Where should we bring your gas?"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, ThemeBlueBorder, RoundedCornerShape(14.dp)),
                        colors = CardDefaults.cardColors(containerColor = ThemeOffWhite)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = ThemeRedPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = deliveryLocation,
                                        color = TextNavy,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Auto-GPS button
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ThemeBlueLight)
                                        .border(1.dp, ThemeBlueBorder, RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (LocationHelper.hasLocationPermission(context)) {
                                                isFetchingLocation = true
                                                LocationHelper.fetchLiveLocation(context) { addr, success ->
                                                    isFetchingLocation = false
                                                    if (success && addr.isNotBlank()) deliveryLocation = addr
                                                }
                                            } else {
                                                locationLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.MyLocation,
                                            contentDescription = "GPS",
                                            tint = ThemeBlueVibrant,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isFetchingLocation) "Locating..." else "GPS",
                                            color = ThemeBluePrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Open Leaflet Live Map Dialog Button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ThemeWhite)
                                    .border(1.5.dp, ThemeBlueVibrant, RoundedCornerShape(10.dp))
                                    .clickable { showUberMapDialog = true }
                                    .padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Map,
                                    contentDescription = null,
                                    tint = ThemeBlueVibrant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "🗺️ Open Uber Pinpoint Map & Route",
                                    color = ThemeBluePrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Quick Neighborhood Chips
                            Text(
                                text = "Popular Molo Drop-off Areas:",
                                color = TextMuted,
                                fontSize = 11.5.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Molo Posta Hub",
                                    "Turi Junction",
                                    "Elburgon Road",
                                    "Molo Bus Park",
                                    "Sub-County Hospital",
                                    "Tayari Area",
                                    "Sachangwan Link"
                                ).forEach { area ->
                                    val isSelected = deliveryLocation.contains(area)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (isSelected) ThemeBlueLight else ThemeWhite)
                                            .border(
                                                1.dp,
                                                if (isSelected) ThemeBlueVibrant else BorderClean,
                                                RoundedCornerShape(16.dp)
                                            )
                                            .clickable {
                                                deliveryLocation = "$area, Molo Delivery Zone"
                                            }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = area,
                                            color = if (isSelected) ThemeBluePrimary else TextMuted,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Doorstep Notes input
                            OutlinedTextField(
                                value = doorstepNotes,
                                onValueChange = { doorstepNotes = it },
                                label = { Text("Doorstep Notes (e.g. Gate color, Floor, Call on arrival)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextNavy,
                                    unfocusedTextColor = TextNavy,
                                    focusedContainerColor = ThemeWhite,
                                    unfocusedContainerColor = ThemeWhite,
                                    focusedBorderColor = ThemeBlueVibrant,
                                    unfocusedBorderColor = BorderClean,
                                    focusedLabelColor = ThemeBluePrimary,
                                    unfocusedLabelColor = TextMuted
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Select Dispatch Schedule:",
                        color = TextNavy,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "⚡ Express Now (15-25 mins)",
                            "Today, 4:30 PM - 5:30 PM",
                            "Today, 6:00 PM - 7:00 PM (Dinner Prep)",
                            "Tomorrow Morning (8:00 AM - 10:00 AM)"
                        ).forEach { slot ->
                            val isSelected = deliveryScheduledTime == slot
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) ThemeBlueLight else ThemeWhite)
                                    .border(
                                        1.dp,
                                        if (isSelected) ThemeBlueVibrant else BorderClean,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { deliveryScheduledTime = slot }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (slot.contains("Express")) Icons.Default.ElectricBolt else Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = if (isSelected) ThemeRedPrimary else TextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = slot,
                                        color = if (isSelected) ThemeBluePrimary else TextMuted,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            advanceToStep(6) // Proceeds to final review & checkout!
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ThemeBlueVibrant)
                    ) {
                        Text(
                            text = "Proceed to Final Checkout ➔",
                            color = ThemeWhite,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ====================================================
            // PROMPT STEP 6: FINAL REVIEW & ONE-TAP CHECKOUT
            // ====================================================
            AnimatedVisibility(
                visible = currentStep == 6,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PromptHeaderBanner(
                        stepNumber = 6,
                        title = "6. Confirm & Order",
                        subtitle = "Check your details and tap to confirm:"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Rich Cylinder Spec Card with Image (White & Blue border)
                    val activeCylinderUrl = currentBrandObj.defaultImageUrl.ifBlank {
                        currentSizeConfig?.let { AppConfigRepository.resolveImageUrl(it.imageUrl) }
                            ?: lpgImages[selectedBrand]
                            ?: lpgImages[selectedSize]
                            ?: ""
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.5.dp,
                                ThemeBlueVibrant.copy(alpha = 0.5f),
                                RoundedCornerShape(16.dp)
                            ),
                        colors = CardDefaults.cardColors(containerColor = ThemeOffWhite)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // High-res Cylinder Photo
                                Box(
                                    modifier = Modifier
                                        .size(78.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ThemeWhite)
                                        .border(1.5.dp, ThemeBlueBorder, RoundedCornerShape(12.dp))
                                ) {
                                    AsyncImage(
                                        model = activeCylinderUrl,
                                        contentDescription = "$selectedBrand $selectedSize cylinder",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(ThemeBluePrimary.copy(alpha = 0.9f))
                                            .padding(vertical = 1.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = selectedSize,
                                            color = ThemeWhite,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "$selectedBrand $selectedSize",
                                            color = ThemeBluePrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(ThemeRedLight)
                                                .border(1.dp, ThemeRedBorder, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = if (isRefillOnly) "EXCHANGE" else "BRAND NEW",
                                                color = ThemeRedPrimary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = currentBrandObj.certificationTag,
                                        color = ThemeBlueVibrant,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "📍 $deliveryLocation",
                                        color = TextNavy,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "⏰ $deliveryScheduledTime",
                                        color = ThemeRedPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = BorderClean, thickness = 1.dp)
                            Spacer(modifier = Modifier.height(8.dp))

                            // 3 Guarantee Pills (White, Blue, Red - Scrollable/Responsive)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GuaranteeMiniBadge("⚖️ Accurate Weight")
                                GuaranteeMiniBadge("🛡️ Sealed Cap")
                                GuaranteeMiniBadge("🔧 Free Fitting")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Payment Method Selection (White & Blue)
                    Text(
                        text = "Choose Payment Method:",
                        color = TextNavy,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("M-Pesa Express", "Cash on Delivery").forEach { mode ->
                            val isChosen = selectedGasPayment == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isChosen) ThemeBlueLight else ThemeWhite)
                                    .border(
                                        width = if (isChosen) 1.5.dp else 1.dp,
                                        color = if (isChosen) ThemeBlueVibrant else BorderClean,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedGasPayment = mode }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (mode.contains("M-Pesa")) Icons.Default.ElectricBolt else Icons.Default.Payments,
                                        contentDescription = null,
                                        tint = if (isChosen) ThemeBlueVibrant else TextMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = mode,
                                        color = if (isChosen) ThemeBluePrimary else TextMuted,
                                        fontSize = 13.sp,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = BorderClean, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Price Breakdown
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$selectedBrand $selectedSize (${if (isRefillOnly) "Refill" else "New Set"})",
                                color = TextMuted,
                                fontSize = 12.5.sp
                            )
                            Text(
                                text = "KSh %,d".format(baseCylinderPrice.toInt()),
                                color = TextNavy,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (selectedAccessories.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Fittings (${selectedAccessories.size} items)",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "+KSh %,d".format(accessoriesTotal.toInt()),
                                    color = ThemeBlueVibrant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Safety Leak Test & Stove Connection",
                                color = ThemeBluePrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "FREE",
                                color = ThemeBlueVibrant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Total Payable Amount",
                                        color = TextMuted,
                                        fontSize = 11.5.sp
                                    )
                                    Text(
                                        text = "KSh %,d".format(finalTotal.toInt()),
                                        color = ThemeRedPrimary,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ThemeBlueLight)
                                        .border(1.dp, ThemeBlueBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.TwoWheeler,
                                            contentDescription = null,
                                            tint = ThemeBlueVibrant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "15-25 min dispatch",
                                            color = ThemeBluePrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Add to Cart button (Outlined Blue)
                                OutlinedButton(
                                    onClick = {
                                        val typeStr = if (isRefillOnly) "Refill Exchange" else "Complete Cylinder Set"
                                        val accSummary = if (selectedAccessories.isNotEmpty()) {
                                            " + " + accessoriesList.filter { it.id in selectedAccessories }.joinToString(", ") { it.name }
                                        } else ""
                                        val title = "$selectedBrand $selectedSize LPG ($typeStr)$accSummary"
                                        onOrderGas(title, finalTotal, selectedBrand, selectedSize, typeStr)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, ThemeBlueVibrant),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ThemeBlueVibrant)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ShoppingBag,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cart", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }

                                // Direct Express Order button (Bold Fire Red)
                                Button(
                                    onClick = {
                                        val typeStr = if (isRefillOnly) "Refill Exchange" else "Complete Cylinder Set"
                                        val accSummary = if (selectedAccessories.isNotEmpty()) {
                                            accessoriesList.filter { it.id in selectedAccessories }.joinToString(", ") { it.name }
                                        } else "No extra fittings"
                                        val title = "$selectedBrand $selectedSize LPG ($typeStr)"

                                        lastDispatchedOrderTitle = "$title • $accSummary"
                                        lastDispatchedOrderPrice = finalTotal

                                        if (onDirectOrderGas != null) {
                                            onDirectOrderGas(
                                                title,
                                                finalTotal,
                                                selectedBrand,
                                                selectedSize,
                                                typeStr,
                                                "$deliveryLocation ${if (doorstepNotes.isNotBlank()) "($doorstepNotes)" else ""}",
                                                selectedGasPayment,
                                                deliveryScheduledTime,
                                                accSummary
                                            )
                                        } else {
                                            onOrderGas(title, finalTotal, selectedBrand, selectedSize, typeStr)
                                        }

                                        showDispatchDialog = true
                                    },
                                    modifier = Modifier.weight(1.4f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ThemeRedPrimary),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TwoWheeler,
                                        contentDescription = null,
                                        tint = ThemeWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Order Gas Now",
                                        color = ThemeWhite,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Start Over Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                currentStep = 1
                                maxStepReached = 1
                            }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = ThemeBlueVibrant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset Wizard / Start Over",
                            color = ThemeBluePrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// HELPER COMPOSABLES: WHITE, BLUE, RED THEMED
// ============================================================================

@Composable
fun GasWizardProgressBar(
    currentStep: Int,
    maxStepReached: Int,
    onStepClick: (Int) -> Unit
) {
    val stepTitles = listOf("Size", "Brand", "Type", "Fittings", "Delivery", "Checkout")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ThemeIceWhite)
            .border(1.dp, BorderClean, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stepTitles.forEachIndexed { index, title ->
            val stepNum = index + 1
            val isActive = currentStep == stepNum
            val isCompleted = currentStep > stepNum
            val isClickable = stepNum <= maxStepReached

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            isActive -> ThemeBlueVibrant
                            isCompleted -> ThemeBlueLight
                            else -> Color.Transparent
                        }
                    )
                    .clickable(enabled = isClickable) { onStepClick(stepNum) }
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = ThemeBlueVibrant,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    Text(
                        text = "$stepNum. $title",
                        color = when {
                            isActive -> ThemeWhite
                            isCompleted -> ThemeBluePrimary
                            isClickable -> TextNavy
                            else -> TextSubtle
                        },
                        fontSize = 10.5.sp,
                        fontWeight = if (isActive) FontWeight.Black else FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun PromptHeaderBanner(
    stepNumber: Int,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ThemeBlueLight)
            .border(1.dp, ThemeBlueBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(ThemeBlueVibrant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$stepNumber",
                color = ThemeWhite,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = ThemeBluePrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CollapsedStepPill(
    stepNumber: Int,
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    onChangeClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ThemeWhite)
            .border(1.dp, ThemeBlueBorder, RoundedCornerShape(10.dp))
            .clickable { onChangeClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(ThemeBlueLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = ThemeBlueVibrant,
                    modifier = Modifier.size(12.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Step $stepNumber • $label",
                    color = TextSubtle,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = value,
                    color = TextNavy,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(ThemeRedLight)
                .border(1.dp, ThemeRedBorder, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit",
                tint = ThemeRedPrimary,
                modifier = Modifier.size(10.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "Change",
                color = ThemeRedPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ----------------------------------------------------------------------------
// STEP 1 CARD: Cylinder Size with Prominent Cylinder Image & Specs
// ----------------------------------------------------------------------------
@Composable
fun GasSizePromptCard(
    size: String,
    title: String,
    profile: String = "",
    burnTime: String = "",
    tareSpec: String = "",
    price: Double,
    badgeText: String = "",
    badgeColor: Color = ThemeBlueVibrant,
    imageUrl: String,
    modifier: Modifier = Modifier,
    isFeatured: Boolean = false,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (isFeatured) 2.dp else 1.dp,
                color = if (isFeatured) ThemeRedPrimary else BorderClean,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = if (isFeatured) ThemeOffWhite else ThemeWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Prominent Cylinder Image (64dp - fits neatly without taking excessive width)
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ThemeWhite)
                    .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "$size LPG cylinder",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(badgeColor)
                        .padding(vertical = 1.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = size.uppercase(),
                        color = ThemeWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Clean, Bold, Simple Info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${size.uppercase()} Cylinder",
                        color = TextNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (badgeText.isNotBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(badgeColor.copy(alpha = 0.15f))
                                .border(1.dp, badgeColor.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeText,
                                color = badgeColor,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                val cleanSubtitle = when (size.lowercase()) {
                    "6kg" -> "Small & Portable • 1-2 People"
                    "13kg" -> "Standard Family Size • Most Popular"
                    "50kg" -> "Commercial Heavy Output"
                    else -> profile.ifBlank { "Certified Cooking Gas" }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = cleanSubtitle,
                    color = TextMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Refill from",
                            color = TextSubtle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "KSh %,d".format(price.toInt()),
                            color = ThemeRedPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ThemeBlueVibrant)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Choose $size",
                            color = ThemeWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = ThemeWhite,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// STEP 2 CARD: Brand / Company Prompt Card (Clean & Simple)
// ----------------------------------------------------------------------------
@Composable
fun GasBrandPromptCard(
    brand: GasBrand,
    imageUrl: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, brand.brandColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = ThemeWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ThemeOffWhite)
                    .border(1.5.dp, brand.brandColor, RoundedCornerShape(10.dp))
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = brand.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = brand.name,
                    color = TextNavy,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = brand.brandColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Genuine EPRA Gas",
                        color = brand.brandColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(ThemeBlueLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = ThemeBlueVibrant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------
// STEP 3 CARD: Order Type (Simple 2 Choices)
// ----------------------------------------------------------------------------
@Composable
fun GasTypePromptCard(
    title: String,
    subtitle: String,
    perks: List<String> = emptyList(),
    priceLabel: String,
    tag: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = ThemeWhite)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = TextNavy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.5.dp)
                ) {
                    Text(
                        text = tag,
                        color = accentColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = subtitle,
                color = TextMuted,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = priceLabel,
                    color = ThemeRedPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Select",
                        color = ThemeWhite,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = null,
                        tint = ThemeWhite,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FastReturnToCheckoutButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ThemeBlueLight)
            .border(1.dp, ThemeBlueVibrant, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Return directly to Checkout (Step 6) ➔",
            color = ThemeBluePrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun GuaranteeMiniBadge(label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ThemeBlueLight)
            .border(1.dp, ThemeBlueBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = ThemeBluePrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun GasOrderDispatchDialog(
    orderTitle: String,
    totalPrice: Double,
    deliveryAddress: String,
    timeSlot: String,
    paymentMode: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ThemeWhite,
            tonalElevation = 10.dp,
            border = BorderStroke(1.5.dp, ThemeBlueBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Red Success Flame / Check Badge
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ThemeRedLight)
                        .border(1.5.dp, ThemeRedBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Success",
                        tint = ThemeRedPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Gas Order Dispatched!",
                    color = ThemeBluePrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black
                )

                Text(
                    text = "Reign Central Gas Depot • Posta Rd",
                    color = ThemeBlueVibrant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Rider Information Card (White & Soft Blue)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ThemeBlueLight),
                    border = BorderStroke(1.dp, ThemeBlueBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ThemeRedLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TwoWheeler,
                                contentDescription = null,
                                tint = ThemeRedPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "David Kiprono (Assigned Rider)",
                                color = TextNavy,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Motorbike: KCQ 421P • Box #04",
                                color = TextMuted,
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = "ETA: 18 Minutes",
                                color = ThemeRedPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(
                            onClick = { /* simulated call */ },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ThemeBlueVibrant.copy(alpha = 0.15f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Call Rider",
                                tint = ThemeBlueVibrant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Order summary breakdown (Off-white with clean border)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ThemeOffWhite)
                        .border(1.dp, BorderClean, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = orderTitle,
                        color = TextNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "📍 $deliveryAddress",
                        color = TextMuted,
                        fontSize = 11.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "⏰ Time Slot: $timeSlot",
                        color = ThemeBlueVibrant,
                        fontSize = 11.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "💳 Payment: $paymentMode (KSh %,d)".format(totalPrice.toInt()),
                        color = ThemeRedPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "⚖️ Rider carries certified digital scale. Cylinder will be weighed in front of you before payment.",
                    color = TextSubtle,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ThemeRedPrimary)
                ) {
                    Text(
                        text = "Track Delivery & Close",
                        color = ThemeWhite,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
