package com.reign.admin

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.reign.admin.ui.components.*
import com.reign.admin.ui.screens.*
import com.reign.admin.ui.theme.*
import com.reign.admin.ui.viewmodel.AdminViewModel
import com.reign.admin.util.AdminNotificationHelper

class MainActivity : ComponentActivity() {

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdminNotificationHelper.init(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            ReignAdminTheme {
                val adminViewModel: AdminViewModel = viewModel()
                val context = LocalContext.current

                LaunchedEffect(Unit) {
                    adminViewModel.initContext(context)
                }

                val isServerConnected by adminViewModel.isServerConnected.collectAsState()
                val currentUser by adminViewModel.currentUser.collectAsState()
                val toastMessage by adminViewModel.toastMessage.collectAsState()

                // Global Modals State
                val showAddProduct by adminViewModel.showAddProductDialog.collectAsState()
                val showEditProduct by adminViewModel.showEditProductDialog.collectAsState()
                val showDeleteProduct by adminViewModel.showDeleteProductDialog.collectAsState()
                val showAddRepair by adminViewModel.showAddRepairDialog.collectAsState()
                val showDispatchOrder by adminViewModel.showDispatchDialog.collectAsState()
                val receiptData by adminViewModel.posReceiptData.collectAsState()
                val posCart by adminViewModel.posCart.collectAsState()
                val riders by adminViewModel.riders.collectAsState()
                val newOrderAlert by adminViewModel.newOrderAlert.collectAsState()

                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: "dashboard"

                var lastBackPressTime by remember { mutableLongStateOf(0L) }

                fun navigateToTab(route: String) {
                    if (route == currentRoute) return
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                // Smooth back navigation
                BackHandler(enabled = currentUser != null) {
                    if (currentRoute != "dashboard") {
                        navigateToTab("dashboard")
                    } else {
                        val now = System.currentTimeMillis()
                        if (now - lastBackPressTime < 2000L) {
                            (context as? android.app.Activity)?.finish()
                        } else {
                            lastBackPressTime = now
                            Toast.makeText(context, "Press back again to exit", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                // Trigger Toast Messages
                LaunchedEffect(toastMessage) {
                    toastMessage?.let { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        adminViewModel.clearToast()
                    }
                }

                // Post system heads-up notification when new order arrives
                LaunchedEffect(newOrderAlert) {
                    newOrderAlert?.let { order ->
                        AdminNotificationHelper.showNewOrderNotification(context, order)
                    }
                }

                // If user is not authenticated, display Staff Login & 2FA Flow
                if (currentUser == null) {
                    AdminAuthScreen(
                        viewModel = adminViewModel,
                        onAuthSuccess = {
                            navigateToTab("dashboard")
                        }
                    )
                } else {
                    Scaffold(
                        topBar = {
                            AdminTopBar(
                                isServerConnected = isServerConnected,
                                onRefresh = { adminViewModel.refreshAll() },
                                onOpenSettings = { navController.navigate("settings") }
                            )
                        },
                        bottomBar = {
                            AnimatedVisibility(
                                visible = currentRoute != "settings",
                                enter = slideInVertically(
                                    initialOffsetY = { it },
                                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(200)),
                                exit = slideOutVertically(
                                    targetOffsetY = { it },
                                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(160))
                            ) {
                                AdminBottomNav(
                                    currentRoute = currentRoute,
                                    onTabSelected = { route -> navigateToTab(route) }
                                )
                            }
                        }
                    ) { paddingValues ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = "dashboard",
                                modifier = Modifier.fillMaxSize(),
                                enterTransition = {
                                    fadeIn(animationSpec = tween(220, easing = LinearOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.985f, animationSpec = tween(220, easing = LinearOutSlowInEasing))
                                },
                                exitTransition = {
                                    fadeOut(animationSpec = tween(160, easing = FastOutLinearInEasing))
                                },
                                popEnterTransition = {
                                    fadeIn(animationSpec = tween(220, easing = LinearOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.985f, animationSpec = tween(220, easing = LinearOutSlowInEasing))
                                },
                                popExitTransition = {
                                    fadeOut(animationSpec = tween(160, easing = FastOutLinearInEasing))
                                }
                            ) {
                                composable("dashboard") {
                                    DashboardScreen(
                                        viewModel = adminViewModel,
                                        onNavigateTab = { route -> navigateToTab(route) }
                                    )
                                }
                                composable("inventory") {
                                    InventoryScreen(viewModel = adminViewModel)
                                }
                                composable("orders") {
                                    OrdersScreen(viewModel = adminViewModel)
                                }
                                composable("repairs") {
                                    RepairsScreen(viewModel = adminViewModel)
                                }
                                composable("pos") {
                                    PosScreen(viewModel = adminViewModel)
                                }
                                composable(
                                    "settings",
                                    enterTransition = {
                                        slideInHorizontally(
                                            initialOffsetX = { (it * 0.25f).toInt() },
                                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                                        ) + fadeIn(animationSpec = tween(220))
                                    },
                                    exitTransition = {
                                        slideOutHorizontally(
                                            targetOffsetX = { (it * 0.25f).toInt() },
                                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                                        ) + fadeOut(animationSpec = tween(200))
                                    }
                                ) {
                                    SettingsScreen(viewModel = adminViewModel)
                                }
                            }

                            // Real-time Floating Order Alert Banner
                            AnimatedVisibility(
                                visible = newOrderAlert != null,
                                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(12.dp)
                            ) {
                                newOrderAlert?.let { alertOrder ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = SurfaceWhite,
                                        shadowElevation = 8.dp,
                                        border = BorderStroke(1.5.dp, BlueVibrant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(BlueLight),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.NotificationsActive,
                                                    contentDescription = "New Order Alert",
                                                    tint = BlueVibrant,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(10.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "🚨 NEW ORDER #${alertOrder.orderId.ifEmpty { alertOrder.id }}",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = BluePrimary,
                                                        fontSize = 13.sp
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "KES ${alertOrder.total.toInt()}",
                                                        fontWeight = FontWeight.Bold,
                                                        color = BlueVibrant,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                                Text(
                                                    text = "Customer: ${if (alertOrder.customerName.isNotBlank()) alertOrder.customerName else if (alertOrder.customerEmail.isNotBlank()) alertOrder.customerEmail else "Direct Client"}",
                                                    color = TextDark,
                                                    fontSize = 11.sp,
                                                    maxLines = 1
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(6.dp))

                                            Button(
                                                onClick = {
                                                    adminViewModel.showDispatchDialog.value = alertOrder
                                                    adminViewModel.dismissNewOrderAlert()
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = BlueVibrant),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "Dispatch 🏍️",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            }

                                            IconButton(
                                                onClick = { adminViewModel.dismissNewOrderAlert() },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Dismiss",
                                                    tint = TextMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // --- Global Modals & Dialogs ---
                    if (showAddProduct) {
                        AddProductDialog(
                            onDismiss = { adminViewModel.showAddProductDialog.value = false },
                            onConfirm = { name, cat, price, stock, img, desc ->
                                adminViewModel.addProduct(name, cat, price, stock, img, desc)
                            }
                        )
                    }

                    showEditProduct?.let { product ->
                        EditProductDialog(
                            product = product,
                            onDismiss = { adminViewModel.showEditProductDialog.value = null },
                            onConfirm = { name, cat, price, stock, img, desc ->
                                adminViewModel.updateProduct(product.id, name, cat, price, stock, img, desc)
                            }
                        )
                    }

                    showDeleteProduct?.let { product ->
                        DeleteProductDialog(
                            product = product,
                            onDismiss = { adminViewModel.showDeleteProductDialog.value = null },
                            onConfirm = {
                                adminViewModel.deleteProduct(product.id)
                            }
                        )
                    }

                    showDispatchOrder?.let { order ->
                        DispatchRiderDialog(
                            order = order,
                            riders = riders,
                            onDismiss = { adminViewModel.showDispatchDialog.value = null },
                            onConfirm = { riderId, fee, returnCylinder, collectCash, cashAmount ->
                                adminViewModel.assignRiderToOrder(order.id, riderId, fee, returnCylinder, collectCash, cashAmount)
                            }
                        )
                    }

                    if (showAddRepair) {
                        AddRepairTicketDialog(
                            onDismiss = { adminViewModel.showAddRepairDialog.value = false },
                            onConfirm = { customer, phone, device, fault, cost, tech, intake, address ->
                                adminViewModel.logRepair(customer, phone, device, fault, cost, tech, intake, address)
                            }
                        )
                    }

                    receiptData?.let { (orderId, total, method) ->
                        PosReceiptDialog(
                            orderId = orderId,
                            customerName = "Walk-in Store Customer",
                            items = posCart,
                            total = total,
                            paymentMethod = method,
                            onDismiss = { adminViewModel.posReceiptData.value = null }
                        )
                    }
                }
            }
        }
    }
}
