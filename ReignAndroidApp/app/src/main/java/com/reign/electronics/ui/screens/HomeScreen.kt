package com.reign.electronics.ui.screens







import androidx.compose.animation.core.FastOutSlowInEasing



import androidx.compose.animation.core.animateFloatAsState



import androidx.compose.animation.core.tween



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



import androidx.compose.foundation.lazy.LazyRow



import androidx.compose.foundation.lazy.items



import androidx.compose.foundation.lazy.rememberLazyListState



import androidx.compose.foundation.shape.CircleShape



import androidx.compose.foundation.shape.RoundedCornerShape



import androidx.compose.material.icons.Icons



import androidx.compose.material.icons.filled.ArrowForward



import androidx.compose.material.icons.filled.Build



import androidx.compose.material.icons.filled.Call



import androidx.compose.material.icons.filled.ChevronRight



import androidx.compose.material.icons.filled.CloudOff



import androidx.compose.material.icons.filled.ElectricBolt



import androidx.compose.material.icons.filled.FlashOn



import androidx.compose.material.icons.filled.Inventory



import androidx.compose.material.icons.filled.LocalFireDepartment



import androidx.compose.material.icons.filled.LocalShipping



import androidx.compose.material.icons.filled.Payments



import androidx.compose.material.icons.filled.PhoneAndroid



import androidx.compose.material.icons.filled.Refresh



import androidx.compose.material.icons.filled.Store



import androidx.compose.material.icons.filled.Timer



import androidx.compose.material.icons.filled.Tv



import androidx.compose.material.icons.filled.Verified



import androidx.compose.material3.Button



import androidx.compose.material3.ButtonDefaults



import androidx.compose.material3.Card



import androidx.compose.material3.CardDefaults



import androidx.compose.material3.Icon



import androidx.compose.material3.LinearProgressIndicator



import androidx.compose.material3.Text



import androidx.compose.runtime.Composable



import androidx.compose.runtime.LaunchedEffect



import androidx.compose.runtime.collectAsState



import androidx.compose.runtime.getValue



import androidx.compose.runtime.mutableIntStateOf



import androidx.compose.runtime.mutableLongStateOf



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



import androidx.compose.ui.text.font.FontWeight



import androidx.compose.ui.text.style.TextAlign



import androidx.compose.ui.text.style.TextDecoration



import androidx.compose.ui.text.style.TextOverflow



import androidx.compose.ui.unit.dp



import androidx.compose.ui.unit.sp



import coil.compose.AsyncImage



import com.reign.electronics.data.model.Product



import com.reign.electronics.ui.components.CategoryChip



import com.reign.electronics.ui.components.LpgGasSection



import com.reign.electronics.ui.components.ProductCard



import com.reign.electronics.ui.theme.*



import com.reign.electronics.ui.viewmodel.MainViewModel



import kotlinx.coroutines.delay



import kotlinx.coroutines.launch



import androidx.compose.runtime.rememberCoroutineScope







@Composable



fun HomeScreen(



    viewModel: MainViewModel,



    onNavigateToCatalog: () -> Unit,



    onNavigateToRepairs: () -> Unit,



    onProductClick: (String) -> Unit



) {



    val selectedCat by viewModel.selectedCategory.collectAsState()



    val products by viewModel.filteredProducts.collectAsState()



    val wishlistIds by viewModel.wishlistIds.collectAsState()







    // Dynamic Promotional Carousel Data (Controlled Live from Web Admin)



    val banners by com.reign.electronics.data.repository.AppConfigRepository.banners.collectAsState()



    val flashSaleTitle by com.reign.electronics.data.repository.AppConfigRepository.flashSaleTitle.collectAsState()



    val flashSaleHours by com.reign.electronics.data.repository.AppConfigRepository.flashSaleHours.collectAsState()



    val flashSaleMinutes by com.reign.electronics.data.repository.AppConfigRepository.flashSaleMinutes.collectAsState()



    val flashSaleEndTimeMillis by com.reign.electronics.data.repository.AppConfigRepository.flashSaleEndTimeMillis.collectAsState()



    val flashSaleEnabled by com.reign.electronics.data.repository.AppConfigRepository.flashSaleEnabled.collectAsState()



    val dealProductIds by com.reign.electronics.data.repository.AppConfigRepository.dealProductIds.collectAsState()



    val announcementText by com.reign.electronics.data.repository.AppConfigRepository.announcement.collectAsState()



    val isSyncing by viewModel.isSyncing.collectAsState()



    val lastSyncedTime by viewModel.lastSyncedTime.collectAsState()







    var currentBannerIdx by remember { mutableIntStateOf(0) }



    LaunchedEffect(banners) {



        if (banners.isEmpty()) return@LaunchedEffect



        while (true) {



            delay(4000)



            currentBannerIdx = if (banners.isNotEmpty()) (currentBannerIdx + 1) % banners.size else 0



        }



    }







    // Dynamic Deals Countdown Timer (Synchronized Live with Web Admin Target End-Time)



    var remainingSeconds by remember { mutableLongStateOf(0L) }



    LaunchedEffect(flashSaleEndTimeMillis, flashSaleHours, flashSaleMinutes) {



        while (true) {



            val now = System.currentTimeMillis()



            val diff = if (flashSaleEndTimeMillis > 0L) {



                (flashSaleEndTimeMillis - now) / 1000L



            } else {



                ((flashSaleHours * 3600L) + (flashSaleMinutes * 60L))



            }



            remainingSeconds = if (diff > 0L) diff else 0L



            delay(1000)



        }



    }



    val hours = remainingSeconds / 3600



    val minutes = (remainingSeconds % 3600) / 60



    val seconds = remainingSeconds % 60



    val timeFormatted = if (remainingSeconds > 0) {



        "%02dh : %02dm : %02ds".format(hours, minutes, seconds)



    } else {



        "00h : 00m : 00s (Ended)"



    }







    val listState = rememberLazyListState()



    val coroutineScope = rememberCoroutineScope()







    LazyColumn(



        state = listState,



        modifier = Modifier



            .fillMaxSize()



            .background(JumiaBg),



        contentPadding = PaddingValues(bottom = 90.dp)



    ) {



        // 0. Live Store Sync Status Indicator (Tap to Refresh)



        item {



            Row(



                modifier = Modifier



                    .fillMaxWidth()



                    .padding(horizontal = 14.dp, vertical = 5.dp),



                horizontalArrangement = Arrangement.SpaceBetween,



                verticalAlignment = Alignment.CenterVertically



            ) {



                Row(



                    verticalAlignment = Alignment.CenterVertically,



                    modifier = Modifier



                        .clip(RoundedCornerShape(20.dp))



                        .background(if (isSyncing) Color(0xFFFFF3E0) else Color(0xFFE8F5E9))



                        .clickable { viewModel.syncAll(showFeedback = true) }



                        .padding(horizontal = 10.dp, vertical = 4.dp)



                ) {



                    Box(



                        modifier = Modifier



                            .size(7.dp)



                            .clip(CircleShape)



                            .background(if (isSyncing) Color(0xFFF57C00) else Color(0xFF2E7D32))



                    )



                    Spacer(modifier = Modifier.width(6.dp))



                    Text(



                        text = if (isSyncing) "Syncing store updates..." else "Live Sync • Tap to refresh",



                        fontSize = 11.sp,



                        fontWeight = FontWeight.Medium,



                        color = if (isSyncing) Color(0xFFE65100) else Color(0xFF1B5E20)



                    )



                }







                Text(



                    text = "Refreshed: $lastSyncedTime",



                    fontSize = 10.5.sp,



                    color = Color.Gray



                )



            }



        }







        // 0.1 Live Admin Announcement Ticker



        if (announcementText.isNotBlank()) {



            item {



                Box(



                    modifier = Modifier



                        .fillMaxWidth()



                        .background(Color(0xFFFEF3C7))

                        .padding(horizontal = 14.dp, vertical = 7.dp)



                ) {



                    Row(



                        modifier = Modifier.fillMaxWidth(),



                        verticalAlignment = Alignment.CenterVertically



                    ) {



                        Icon(



                            imageVector = Icons.Default.ElectricBolt,



                            contentDescription = null,



                            tint = Color(0xFFD97706),



                            modifier = Modifier.size(17.dp)



                        )



                        Spacer(modifier = Modifier.width(6.dp))



                        Text(



                            text = announcementText,



                            color = Color(0xFF92400E),



                            fontSize = 11.5.sp,



                            fontWeight = FontWeight.SemiBold,



                            maxLines = 1,



                            overflow = TextOverflow.Ellipsis



                        )



                    }



                }



            }



        }







        // 1. Jumia Hero Promotional Slider



        item {



            val banner = if (banners.isNotEmpty()) {



                banners[currentBannerIdx.coerceIn(0, banners.size - 1)]



            } else {



                com.reign.electronics.data.repository.AppConfigRepository.defaultBanners[0]



            }



            Card(



                modifier = Modifier



                    .fillMaxWidth()



                    .padding(horizontal = 12.dp, vertical = 8.dp)



                    .clickable { onNavigateToCatalog() },



                shape = RoundedCornerShape(10.dp),



                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)



            ) {



                Box(



                    modifier = Modifier



                        .fillMaxWidth()



                        .background(Brush.horizontalGradient(banner.bgGradient))



                        .padding(18.dp)



                ) {



                    Column {



                        Box(



                            modifier = Modifier



                                .clip(RoundedCornerShape(4.dp))



                                .background(Color.White.copy(alpha = 0.25f))



                                .padding(horizontal = 7.dp, vertical = 2.dp)



                        ) {



                            Text(



                                text = banner.tag,



                                color = Color.White,



                                fontSize = 10.sp,



                                fontWeight = FontWeight.Black,



                                letterSpacing = 0.8.sp



                            )



                        }







                        Spacer(modifier = Modifier.height(8.dp))







                        Text(



                            text = banner.title,



                            color = Color.White,



                            fontSize = 20.sp,



                            fontWeight = FontWeight.Black



                        )







                        Spacer(modifier = Modifier.height(4.dp))







                        Text(



                            text = banner.subtitle,



                            color = Color.White.copy(alpha = 0.9f),



                            fontSize = 12.5.sp,



                            lineHeight = 16.sp



                        )







                        Spacer(modifier = Modifier.height(12.dp))







                        Row(



                            verticalAlignment = Alignment.CenterVertically,



                            modifier = Modifier



                                .clip(RoundedCornerShape(20.dp))

                                .background(Color.White)

                                .padding(horizontal = 14.dp, vertical = 6.dp)



                        ) {



                            Text(



                                text = banner.actionText,



                                color = JumiaDark,



                                fontSize = 12.sp,



                                fontWeight = FontWeight.Bold



                            )



                            Spacer(modifier = Modifier.width(4.dp))



                            Icon(



                                imageVector = Icons.Default.ChevronRight,



                                contentDescription = null,



                                tint = JumiaDark,



                                modifier = Modifier.size(14.dp)



                            )



                        }



                    }



                }



            }







            // Slider Dots Indicator



            Row(



                modifier = Modifier



                    .fillMaxWidth()



                    .padding(bottom = 6.dp),



                horizontalArrangement = Arrangement.Center



            ) {



                banners.indices.forEach { idx ->



                    Box(



                        modifier = Modifier



                            .padding(horizontal = 3.dp)



                            .size(if (idx == currentBannerIdx) 16.dp else 6.dp, 6.dp)



                            .clip(RoundedCornerShape(3.dp))



                            .background(if (idx == currentBannerIdx) JumiaOrange else Color(0xFFCCCCCC))



                    )



                }



            }



        }







        // 2. Jumia Quick Service Shortcuts Grid (Horizontal Circles)



        item {



            Card(



                modifier = Modifier



                    .fillMaxWidth()



                    .padding(horizontal = 12.dp, vertical = 6.dp),



                shape = RoundedCornerShape(8.dp),



                colors = CardDefaults.cardColors(containerColor = Color.White),



                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)



            ) {



                Column(modifier = Modifier.padding(vertical = 12.dp)) {



                    val shortcuts = listOf(



                        ServiceShortcut("Flash Sales", Icons.Default.FlashOn, JumiaRed) { onNavigateToCatalog() },



                        ServiceShortcut("Reign Express", Icons.Default.LocalShipping, JumiaOrange) { onNavigateToCatalog() },



                        ServiceShortcut("Official Stores", Icons.Default.Verified, JumiaBlue) { onNavigateToCatalog() },



                        ServiceShortcut("LPG Gas 30-Min", Icons.Default.LocalFireDepartment, Color(0xFFE65100)) {



                            coroutineScope.launch {



                                listState.animateScrollToItem(5)



                            }



                        },



                        ServiceShortcut("TechCare Repairs", Icons.Default.Build, Color(0xFF37474F)) { onNavigateToRepairs() },



                        ServiceShortcut("ReignPay", Icons.Default.Payments, EmeraldGreen) { onNavigateToCatalog() }



                    )







                    LazyRow(



                        horizontalArrangement = Arrangement.spacedBy(16.dp),



                        contentPadding = PaddingValues(horizontal = 14.dp)



                    ) {



                        items(shortcuts) { sc ->



                            Column(



                                horizontalAlignment = Alignment.CenterHorizontally,



                                modifier = Modifier



                                    .clickable { sc.onClick() }



                                    .width(68.dp)



                            ) {



                                Box(



                                    modifier = Modifier



                                        .size(46.dp)



                                        .clip(CircleShape)



                                        .background(sc.color.copy(alpha = 0.12f)),



                                    contentAlignment = Alignment.Center



                                ) {



                                    Icon(



                                        imageVector = sc.icon,



                                        contentDescription = sc.label,



                                        tint = sc.color,



                                        modifier = Modifier.size(24.dp)



                                    )



                                }



                                Spacer(modifier = Modifier.height(6.dp))



                                Text(



                                    text = sc.label,



                                    color = Slate900,



                                    fontSize = 10.5.sp,



                                    fontWeight = FontWeight.SemiBold,



                                    maxLines = 2,



                                    lineHeight = 13.sp,



                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center



                                )



                            }



                        }



                    }



                }



            }



            Spacer(modifier = Modifier.height(6.dp))



        }







        // 3. JUMIA FLASH SALES Live Section



        if (flashSaleEnabled) {

        item {



            Card(



                modifier = Modifier



                    .fillMaxWidth()



                    .padding(horizontal = 12.dp, vertical = 6.dp),



                shape = RoundedCornerShape(8.dp),



                colors = CardDefaults.cardColors(containerColor = Color.White),



                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)



            ) {



                Column {



                    // Flash Sale Red Header



                    Box(



                        modifier = Modifier



                            .fillMaxWidth()



                            .background(JumiaRed)



                            .padding(horizontal = 12.dp, vertical = 9.dp)



                    ) {



                        Row(



                            modifier = Modifier.fillMaxWidth(),



                            verticalAlignment = Alignment.CenterVertically,



                            horizontalArrangement = Arrangement.SpaceBetween



                        ) {



                            Row(verticalAlignment = Alignment.CenterVertically) {



                                Icon(



                                    imageVector = Icons.Default.FlashOn,



                                    contentDescription = null,



                                    tint = JumiaYellow,



                                    modifier = Modifier.size(20.dp)



                                )



                                Spacer(modifier = Modifier.width(4.dp))



                                Text(



                                    text = flashSaleTitle,



                                    color = Color.White,



                                    fontSize = 14.sp,



                                    fontWeight = FontWeight.Black,



                                    letterSpacing = 0.5.sp



                                )



                                Spacer(modifier = Modifier.width(8.dp))



                                Text(



                                    text = "Time Left: $timeFormatted",



                                    color = Color.White.copy(alpha = 0.95f),



                                    fontSize = 11.sp,



                                    fontWeight = FontWeight.Bold



                                )



                            }







                            Row(



                                verticalAlignment = Alignment.CenterVertically,



                                modifier = Modifier.clickable { onNavigateToCatalog() }



                            ) {



                                Text(



                                    text = "SEE ALL",



                                    color = Color.White,



                                    fontSize = 11.5.sp,



                                    fontWeight = FontWeight.Bold



                                )



                                Icon(



                                    imageVector = Icons.Default.ChevronRight,



                                    contentDescription = null,



                                    tint = Color.White,



                                    modifier = Modifier.size(14.dp)



                                )



                            }



                        }



                    }







                    // Flash Sale Products (Strictly synchronized with Admin Placed Goods & Active Offers)



                    val dealGoods = products.filter { p ->



                        dealProductIds.contains(p.id) || p.isDealOfDay



                    }



                    val flashItems = if (dealGoods.isNotEmpty()) {



                        dealGoods



                    } else {



                        val offerItems = products.filter { it.isOffer }



                        if (offerItems.isNotEmpty()) offerItems else products.take(6)



                    }



                    LazyRow(



                        modifier = Modifier



                            .fillMaxWidth()



                            .padding(vertical = 10.dp),



                        contentPadding = PaddingValues(horizontal = 10.dp),



                        horizontalArrangement = Arrangement.spacedBy(10.dp)



                    ) {



                        items(flashItems) { prod ->



                            val discount = prod.discountPercentage.coerceAtLeast(15)







                            Column(



                                modifier = Modifier



                                    .width(135.dp)



                                    .clickable { onProductClick(prod.id) }



                            ) {



                                Box(



                                    modifier = Modifier



                                        .fillMaxWidth()



                                        .height(120.dp)



                                        .clip(RoundedCornerShape(6.dp))



                                        .background(Color(0xFFF8F8F8))



                                ) {



                                    AsyncImage(



                                        model = prod.imageUrl,



                                        contentDescription = prod.title,



                                        contentScale = ContentScale.Crop,



                                        modifier = Modifier.fillMaxSize()



                                    )







                                    // Discount pill



                                    Box(



                                        modifier = Modifier



                                            .align(Alignment.TopStart)



                                            .padding(4.dp)



                                            .clip(RoundedCornerShape(3.dp))



                                            .background(JumiaRed)



                                            .padding(horizontal = 5.dp, vertical = 2.dp)



                                    ) {



                                        Text(



                                            text = "-$discount%",



                                            color = Color.White,



                                            fontSize = 10.sp,



                                            fontWeight = FontWeight.Black



                                        )



                                    }



                                }







                                Spacer(modifier = Modifier.height(4.dp))







                                Text(



                                    text = prod.title,



                                    color = Slate900,



                                    fontSize = 12.sp,



                                    fontWeight = FontWeight.Medium,



                                    maxLines = 1,



                                    overflow = TextOverflow.Ellipsis



                                )







                                Text(



                                    text = "KSh %,d".format(prod.price.toInt()),



                                    color = Slate900,



                                    fontSize = 14.sp,



                                    fontWeight = FontWeight.Black



                                )







                                if (prod.originalPrice != null) {



                                    Text(



                                        text = "KSh %,d".format(prod.originalPrice.toInt()),



                                        color = Slate400,



                                        fontSize = 10.5.sp,



                                        textDecoration = TextDecoration.LineThrough



                                    )



                                }







                                Spacer(modifier = Modifier.height(4.dp))







                                // Items left progress bar



                                LinearProgressIndicator(



                                    progress = { 0.75f },



                                    modifier = Modifier



                                        .fillMaxWidth()



                                        .height(4.dp)



                                        .clip(RoundedCornerShape(2.dp)),



                                    color = JumiaRed,



                                    trackColor = Color(0xFFFFE0DC)



                                )



                                Spacer(modifier = Modifier.height(2.dp))



                                Text(



                                    text = "${prod.stockCount} items left",



                                    color = JumiaRed,



                                    fontSize = 9.sp,



                                    fontWeight = FontWeight.Bold



                                )



                            }



                        }



                    }



                }



            }



            Spacer(modifier = Modifier.height(6.dp))



        }

        }







        // 4. Official Brand Stores Carousel



        item {



            Card(



                modifier = Modifier



                    .fillMaxWidth()



                    .padding(horizontal = 12.dp, vertical = 6.dp),



                shape = RoundedCornerShape(8.dp),



                colors = CardDefaults.cardColors(containerColor = Color.White),



                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)



            ) {



                Column(modifier = Modifier.padding(12.dp)) {



                    Row(



                        modifier = Modifier.fillMaxWidth(),



                        verticalAlignment = Alignment.CenterVertically,



                        horizontalArrangement = Arrangement.SpaceBetween



                    ) {



                        Row(verticalAlignment = Alignment.CenterVertically) {



                            Icon(



                                imageVector = Icons.Default.Store,



                                contentDescription = null,



                                tint = JumiaBlue,



                                modifier = Modifier.size(18.dp)



                            )



                            Spacer(modifier = Modifier.width(6.dp))



                            Text(



                                text = "Official Stores",



                                color = Slate900,



                                fontSize = 14.5.sp,



                                fontWeight = FontWeight.Bold



                            )



                        }



                        Text(



                            text = "SEE ALL >",



                            color = JumiaOrange,



                            fontSize = 11.5.sp,



                            fontWeight = FontWeight.Bold,



                            modifier = Modifier.clickable { onNavigateToCatalog() }



                        )



                    }







                    Spacer(modifier = Modifier.height(10.dp))







                    val brands = listOf("Apple", "Samsung", "Sony", "Ramtons", "HP Official", "TotalEnergies", "Rubis")



                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {



                        items(brands) { b ->



                            Box(



                                modifier = Modifier



                                    .clip(RoundedCornerShape(6.dp))



                                    .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(6.dp))



                                    .background(Color(0xFFFAFAFA))



                                    .clickable { onNavigateToCatalog() }



                                    .padding(horizontal = 14.dp, vertical = 8.dp)



                            ) {



                                Text(



                                    text = b,



                                    color = Slate900,



                                    fontSize = 12.sp,



                                    fontWeight = FontWeight.Bold



                                )



                            }



                        }



                    }



                }



            }



            Spacer(modifier = Modifier.height(6.dp))



        }







        // 5. LPG Gas Express Order & Delivery Section



        item {



            LpgGasSection(



                onOrderGas = { title, price, brand, size, type ->



                    val gasProduct = Product(



                        id = "GAS-${(1000..9999).random()}",



                        title = title,



                        category = "lpg_gas",



                        price = price,



                        originalPrice = price + 300.0,



                        rating = 4.9,



                        reviewsCount = 420,



                        imageUrl = "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",



                        inStock = true,



                        stockCount = 45,



                        badge = "REIGN EXPRESS",



                        shortDescription = "$brand $size ($type) with safety valve test & doorstep installation.",



                        fullDescription = "Factory sealed $brand $size cylinder. Express dispatch directly to your doorstep in 30-45 minutes."



                    )



                    viewModel.addToCart(gasProduct, 1)



                    viewModel.showSnackbar("⚡ $title added to Cart! 30-Min Dispatch Scheduled.")



                },



                onDirectOrderGas = { title, price, brand, size, type, address, payment, timeSlot, accSummary ->



                    val gasProduct = Product(



                        id = "GAS-${(1000..9999).random()}",



                        title = title,



                        category = "lpg_gas",



                        price = price,



                        originalPrice = price + 300.0,



                        rating = 4.9,



                        reviewsCount = 420,



                        imageUrl = "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",



                        inStock = true,



                        stockCount = 45,



                        badge = "REIGN EXPRESS",



                        shortDescription = "$brand $size ($type) with safety valve test & doorstep installation.",



                        fullDescription = "Factory sealed $brand $size cylinder. Express dispatch directly to your doorstep in 30-45 minutes."



                    )



                    val cartItem = com.reign.electronics.data.model.CartItem(



                        product = gasProduct,



                        quantity = 1



                    )



                    val orderId = "REG-GAS-${(1000..9999).random()}"



                    viewModel.recordOrderToBackend(



                        orderId = orderId,



                        items = listOf(cartItem),



                        total = price,



                        paymentMethod = payment,



                        address = address,



                        deliveryMethod = "LPG Express ($timeSlot)"



                    )



                    viewModel.showSnackbar("⚡ Gas Order #$orderId Dispatched! Rider en route.")



                }



            )



            Spacer(modifier = Modifier.height(8.dp))



        }







        // 6. Category Filter Chips



        item {



            Card(



                modifier = Modifier



                    .fillMaxWidth()



                    .padding(horizontal = 12.dp, vertical = 6.dp),



                shape = RoundedCornerShape(8.dp),



                colors = CardDefaults.cardColors(containerColor = Color.White),



                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)



            ) {



                Column(modifier = Modifier.padding(12.dp)) {



                    Row(



                        modifier = Modifier.fillMaxWidth(),



                        horizontalArrangement = Arrangement.SpaceBetween,



                        verticalAlignment = Alignment.CenterVertically



                    ) {



                        Text(



                            text = "Browse Categories",



                            color = Slate900,



                            fontSize = 14.5.sp,



                            fontWeight = FontWeight.Bold



                        )



                        Text(



                            text = "View All",



                            color = JumiaOrange,



                            fontSize = 12.sp,



                            fontWeight = FontWeight.Bold,



                            modifier = Modifier.clickable { onNavigateToCatalog() }



                        )



                    }







                    Spacer(modifier = Modifier.height(10.dp))







                    LazyRow(



                        horizontalArrangement = Arrangement.spacedBy(8.dp),



                        contentPadding = PaddingValues(end = 8.dp)



                    ) {



                        items(viewModel.categories) { cat ->



                            CategoryChip(



                                category = cat,



                                isSelected = selectedCat == cat.id,



                                onClick = { viewModel.selectCategory(cat.id) }



                            )



                        }



                    }



                }



            }



            Spacer(modifier = Modifier.height(6.dp))



        }







        // 7. TechCare Repairs Card



        item {



            Card(



                modifier = Modifier



                    .fillMaxWidth()



                    .padding(horizontal = 12.dp, vertical = 6.dp)



                    .clickable { onNavigateToRepairs() },



                shape = RoundedCornerShape(8.dp),



                colors = CardDefaults.cardColors(containerColor = Color.White),



                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)



            ) {



                Row(



                    modifier = Modifier



                        .fillMaxWidth()



                        .padding(12.dp),



                    verticalAlignment = Alignment.CenterVertically,



                    horizontalArrangement = Arrangement.SpaceBetween



                ) {



                    Row(



                        verticalAlignment = Alignment.CenterVertically,



                        modifier = Modifier.weight(1f)



                    ) {



                        Box(



                            modifier = Modifier



                                .size(40.dp)



                                .clip(CircleShape)



                                .background(JumiaOrange.copy(alpha = 0.12f)),



                            contentAlignment = Alignment.Center



                        ) {



                            Icon(



                                imageVector = Icons.Default.Build,



                                contentDescription = null,



                                tint = JumiaOrange,



                                modifier = Modifier.size(20.dp)



                            )



                        }







                        Spacer(modifier = Modifier.width(12.dp))







                        Column {



                            Text(



                                text = "TechCare Device Repair",



                                color = Slate900,



                                fontSize = 14.sp,



                                fontWeight = FontWeight.Bold



                            )



                            Text(



                                text = "Book certified repair technician or track status",



                                color = Slate500,



                                fontSize = 11.5.sp



                            )



                        }



                    }







                    Icon(



                        imageVector = Icons.Default.ChevronRight,



                        contentDescription = "Go to repairs",



                        tint = JumiaOrange,



                        modifier = Modifier.size(20.dp)



                    )



                }



            }



            Spacer(modifier = Modifier.height(10.dp))



        }







        // 8. Daily Deals / Top Picks Title



        item {



            Row(



                modifier = Modifier



                    .fillMaxWidth()



                    .padding(horizontal = 14.dp, vertical = 4.dp),



                horizontalArrangement = Arrangement.SpaceBetween,



                verticalAlignment = Alignment.CenterVertically



            ) {



                Text(



                    text = "Daily Deals & Top Picks",



                    color = Slate900,



                    fontSize = 15.sp,



                    fontWeight = FontWeight.Bold



                )







                Text(



                    text = "${products.size} Products",



                    color = Slate500,



                    fontSize = 12.sp,



                    fontWeight = FontWeight.Medium



                )



            }



            Spacer(modifier = Modifier.height(6.dp))



        }







        // 9. Two-column Product Grid or Server Offline State



        if (products.isEmpty()) {



            item {



                Card(



                    modifier = Modifier



                        .fillMaxWidth()



                        .padding(horizontal = 14.dp, vertical = 12.dp),



                    shape = RoundedCornerShape(16.dp),



                    colors = CardDefaults.cardColors(containerColor = Color.White),



                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)



                ) {



                    Column(



                        modifier = Modifier



                            .fillMaxWidth()



                            .padding(24.dp),



                        horizontalAlignment = Alignment.CenterHorizontally



                    ) {



                        Box(



                            modifier = Modifier



                                .size(56.dp)



                                .clip(CircleShape)



                                .background(Color(0xFFFEE2E2)),



                            contentAlignment = Alignment.Center



                        ) {



                            Icon(



                                imageVector = Icons.Default.CloudOff,



                                contentDescription = null,



                                tint = Color(0xFFDC2626),



                                modifier = Modifier.size(28.dp)



                            )



                        }



                        Spacer(modifier = Modifier.height(12.dp))



                        Text(



                            text = "Server Offline or Unreachable",



                            fontSize = 16.sp,



                            fontWeight = FontWeight.Bold,



                            color = Slate900



                        )



                        Spacer(modifier = Modifier.height(6.dp))



                        Text(



                            text = "Live products are hidden because the backend server is currently offline or unreachable. Please start your server to access the live catalog.",



                            fontSize = 13.sp,



                            color = Slate500,



                            textAlign = TextAlign.Center,



                            lineHeight = 18.sp



                        )



                        Spacer(modifier = Modifier.height(14.dp))



                        Button(



                            onClick = { viewModel.syncAll(showFeedback = true) },



                            colors = ButtonDefaults.buttonColors(containerColor = ReignOrange),



                            shape = RoundedCornerShape(10.dp)



                        ) {



                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))



                            Spacer(modifier = Modifier.width(6.dp))



                            Text("Retry Connection", color = Color.White, fontWeight = FontWeight.Bold)



                        }



                    }



                }



            }



        } else {



            val chunkedProducts = products.chunked(2)



            items(chunkedProducts) { rowItems ->



                Row(



                    modifier = Modifier



                        .fillMaxWidth()



                        .padding(horizontal = 12.dp, vertical = 4.dp),



                    horizontalArrangement = Arrangement.spacedBy(10.dp)



                ) {



                    for (prod in rowItems) {



                        Box(modifier = Modifier.weight(1f)) {



                            ProductCard(



                                product = prod,



                                isWishlisted = wishlistIds.contains(prod.id),



                                onProductClick = { onProductClick(prod.id) },



                                onAddToCartClick = { viewModel.addToCart(prod) },



                                onWishlistToggle = { viewModel.toggleWishlist(prod.id) }



                            )



                        }



                    }



                    if (rowItems.size == 1) {



                        Spacer(modifier = Modifier.weight(1f))



                    }



                }



            }



        }



    }



}







data class PromoBanner(



    val tag: String,



    val title: String,



    val subtitle: String,



    val bgGradient: List<Color>,



    val actionText: String



)







data class ServiceShortcut(



    val label: String,



    val icon: ImageVector,



    val color: Color,



    val onClick: () -> Unit



)



