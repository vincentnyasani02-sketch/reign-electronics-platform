package com.reign.admin

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reign.admin.ui.components.*
import com.reign.admin.ui.screens.*
import com.reign.admin.ui.theme.ReignAdminTheme
import com.reign.admin.ui.viewmodel.AdminViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ReignAdminTheme {
                val adminViewModel: AdminViewModel = viewModel()
                val context = LocalContext.current

                val isServerConnected by adminViewModel.isServerConnected.collectAsState()
                val toastMessage by adminViewModel.toastMessage.collectAsState()

                val showAddProduct by adminViewModel.showAddProductDialog.collectAsState()
                val showAddRepair by adminViewModel.showAddRepairDialog.collectAsState()
                val receiptData by adminViewModel.posReceiptData.collectAsState()
                val posCart by adminViewModel.posCart.collectAsState()

                var currentRoute by remember { mutableStateOf("dashboard") }

                // Trigger Toast Messages
                LaunchedEffect(toastMessage) {
                    toastMessage?.let { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        adminViewModel.clearToast()
                    }
                }

                Scaffold(
                    topBar = {
                        AdminTopBar(
                            isServerConnected = isServerConnected,
                            onRefresh = { adminViewModel.refreshAll() },
                            onOpenSettings = { currentRoute = "settings" }
                        )
                    },
                    bottomBar = {
                        AdminBottomNav(
                            currentRoute = currentRoute,
                            onTabSelected = { route -> currentRoute = route }
                        )
                    }
                ) { paddingValues ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                    ) {
                        when (currentRoute) {
                            "dashboard" -> DashboardScreen(
                                viewModel = adminViewModel,
                                onNavigateTab = { route -> currentRoute = route }
                            )
                            "inventory" -> InventoryScreen(viewModel = adminViewModel)
                            "orders" -> OrdersScreen(viewModel = adminViewModel)
                            "repairs" -> RepairsScreen(viewModel = adminViewModel)
                            "pos" -> PosScreen(viewModel = adminViewModel)
                            "settings" -> SettingsScreen(viewModel = adminViewModel)
                            else -> DashboardScreen(
                                viewModel = adminViewModel,
                                onNavigateTab = { route -> currentRoute = route }
                            )
                        }
                    }
                }

                // Global Modals
                if (showAddProduct) {
                    AddProductDialog(
                        onDismiss = { adminViewModel.showAddProductDialog.value = false },
                        onConfirm = { name, cat, price, stock, img, desc ->
                            adminViewModel.addProduct(name, cat, price, stock, img, desc)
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
