package com.reign.electronics.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Reviews
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.electronics.data.repository.AuthRepository
import com.reign.electronics.ui.theme.*
import com.reign.electronics.ui.viewmodel.MainViewModel

import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Public
import com.reign.electronics.ui.components.ServerSettingsDialog

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    onNavigateToRepairs: () -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToOrders: () -> Unit = {},
    onNavigateToAuth: () -> Unit
) {
    val user by viewModel.userProfile.collectAsState()
    val wishlistIds by viewModel.wishlistIds.collectAsState()
    val orders by viewModel.orders.collectAsState()
    var showServerConfig by remember { mutableStateOf(false) }

    if (showServerConfig) {
        ServerSettingsDialog(
            viewModel = viewModel,
            onDismiss = { showServerConfig = false }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(JumiaBg),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        // 1. Signature Jumia Orange Account Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JumiaOrange)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                if (user.isLoggedIn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val initials = if (user.name.isNotBlank()) {
                            user.name.trim().split(" ").filter { it.isNotBlank() }.map { it.first() }.take(2).joinToString("").uppercase()
                        } else "R"

                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                color = JumiaOrange,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Welcome, ${user.name}",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = user.email,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color.White.copy(alpha = 0.25f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "REIGN VIP MEMBER",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Welcome to Reign Electronics",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Sign in or create an account to view orders & earn 150 points",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onNavigateToAuth,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                            ) {
                                Text("SIGN IN", color = JumiaOrange, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = onNavigateToAuth,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = BorderStroke(1.5.dp, Color.White)
                            ) {
                                Text("CREATE ACCOUNT", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }

        // 2. Quick Account Stats Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProfileStatItem(count = orders.size.toString(), label = "Orders")
                    ProfileStatItem(count = wishlistIds.size.toString(), label = "Wishlist")
                    ProfileStatItem(count = "${user.loyaltyPoints}", label = "Reign Points")
                    ProfileStatItem(count = user.activeRepairs.toString(), label = "Repairs")
                }
            }
        }

        // 3. Section: MY JUMIA ACCOUNT
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column {
                    Text(
                        text = "MY REIGN ACCOUNT",
                        color = Slate500,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )

                    ProfileMenuRow(
                        icon = Icons.Default.ShoppingBag,
                        iconTint = JumiaOrange,
                        title = "Orders & Receipts",
                        subtitle = "${orders.size} orders recorded • View & print receipts",
                        onClick = onNavigateToOrders
                    )
                    Divider(color = Color(0xFFF1F1F2))

                    ProfileMenuRow(
                        icon = Icons.Default.Mail,
                        iconTint = JumiaBlue,
                        title = "Inbox",
                        subtitle = "Messages and shipping notifications",
                        onClick = { viewModel.showSnackbar("No unread messages") }
                    )
                    Divider(color = Color(0xFFF1F1F2))

                    ProfileMenuRow(
                        icon = Icons.Default.Favorite,
                        iconTint = JumiaRed,
                        title = "Saved Items (Wishlist)",
                        subtitle = "${wishlistIds.size} items in your wishlist",
                        onClick = { viewModel.showSnackbar("Viewing ${wishlistIds.size} saved items") }
                    )
                    Divider(color = Color(0xFFF1F1F2))

                    ProfileMenuRow(
                        icon = Icons.Default.CardGiftcard,
                        iconTint = AmberGold,
                        title = "Voucher & Coupons",
                        subtitle = "Apply promo codes for extra discounts",
                        onClick = onNavigateToCart
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // 4. Section: SERVICES & SETTINGS
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column {
                    Text(
                        text = "SERVICES & SETTINGS",
                        color = Slate500,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )

                    ProfileMenuRow(
                        icon = Icons.Default.Build,
                        iconTint = JumiaOrange,
                        title = "TechCare Repair Diagnostic",
                        subtitle = "Book technicians or check repair status",
                        onClick = onNavigateToRepairs
                    )
                    Divider(color = Color(0xFFF1F1F2))

                    ProfileMenuRow(
                        icon = Icons.Default.Receipt,
                        iconTint = Slate900,
                        title = "Thermal Receipts & Tax Invoices",
                        subtitle = "Print ESC/POS, Bluetooth, or PDF receipts",
                        onClick = onNavigateToOrders
                    )
                    Divider(color = Color(0xFFF1F1F2))

                    ProfileMenuRow(
                        icon = Icons.Default.LocationOn,
                        iconTint = EmeraldGreen,
                        title = "Address Book",
                        subtitle = user.deliveryAddress,
                        onClick = { viewModel.showSnackbar("Address: ${user.deliveryAddress}") }
                    )
                    Divider(color = Color(0xFFF1F1F2))

                    ProfileMenuRow(
                        icon = Icons.Default.Phone,
                        iconTint = Slate700,
                        title = "Customer Support & Hotline",
                        subtitle = "Molo Store: +254 712 345 678",
                        onClick = { viewModel.showSnackbar("Reign Support Hotline: +254 712 345 678") }
                    )
                    Divider(color = Color(0xFFF1F1F2))

                    ProfileMenuRow(
                        icon = Icons.Default.Public,
                        iconTint = JumiaOrange,
                        title = "Cloud Host & Server Settings",
                        subtitle = "Configure Cloud Host / Local Wi-Fi API",
                        onClick = { showServerConfig = true }
                    )
                    Divider(color = Color(0xFFF1F1F2))

                    ProfileMenuRow(
                        icon = Icons.Default.HelpOutline,
                        iconTint = JumiaOrange,
                        title = "Warranty & Return Policy",
                        subtitle = "7-Day Easy Returns & Genuine 1-Year Warranty",
                        onClick = { viewModel.showSnackbar("All items backed by genuine Reign Store warranty.") }
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 5. Auth Action Button
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (user.isLoggedIn) {
                    Button(
                        onClick = {
                            viewModel.logoutUser()
                            onNavigateToAuth()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ExitToApp,
                            contentDescription = "LOG OUT",
                            tint = JumiaRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LOG OUT",
                            color = JumiaRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = onNavigateToAuth,
                        colors = ButtonDefaults.buttonColors(containerColor = JumiaOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "SIGN IN",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SIGN IN / CREATE ACCOUNT",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ProfileStatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            color = Slate900,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black
        )
        Text(
            text = label,
            color = Slate500,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun ProfileMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = title,
                    color = Slate900,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = Slate500,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color(0xFFCCCCCC),
            modifier = Modifier.size(16.dp)
        )
    }
}
