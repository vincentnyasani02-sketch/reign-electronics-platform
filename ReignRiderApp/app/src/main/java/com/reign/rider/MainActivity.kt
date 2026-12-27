package com.reign.rider

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.reign.rider.ui.navigation.RiderBottomNav
import com.reign.rider.ui.navigation.RiderScreen
import com.reign.rider.ui.screens.RiderActiveDeliveryScreen
import com.reign.rider.ui.screens.RiderAuthScreen
import com.reign.rider.ui.screens.RiderDashboardScreen
import com.reign.rider.ui.screens.RiderEarningsScreen
import com.reign.rider.ui.theme.ReignRiderTheme
import com.reign.rider.ui.theme.RiderDarkBg
import com.reign.rider.ui.viewmodel.RiderViewModel

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.reign.rider.util.RiderNotificationHelper

class MainActivity : ComponentActivity() {

    private val viewModel: RiderViewModel by viewModels()

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RiderNotificationHelper.init(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        com.reign.rider.data.repository.RiderOrderRepository.init(applicationContext)
        setContent {
            ReignRiderTheme {
                val navController = rememberNavController()
                val isLoggedIn by viewModel.isLoggedIn.collectAsState()
                val activeOrder by viewModel.activeOrder.collectAsState()

                var currentRoute by remember(isLoggedIn) {
                    mutableStateOf(if (isLoggedIn) RiderScreen.Dashboard.route else RiderScreen.Auth.route)
                }

                androidx.compose.runtime.LaunchedEffect(isLoggedIn) {
                    if (!isLoggedIn) {
                        currentRoute = RiderScreen.Auth.route
                        navController.navigate(RiderScreen.Auth.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }

                Scaffold(
                    bottomBar = {
                        if (isLoggedIn && currentRoute != RiderScreen.Auth.route) {
                            RiderBottomNav(
                                currentRoute = currentRoute,
                                hasActiveOrder = activeOrder != null,
                                onNavigate = { route ->
                                    currentRoute = route
                                    navController.navigate(route) {
                                        popUpTo(RiderScreen.Dashboard.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    },
                    containerColor = RiderDarkBg
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = if (isLoggedIn) RiderScreen.Dashboard.route else RiderScreen.Auth.route
                        ) {
                            composable(RiderScreen.Auth.route) {
                                currentRoute = RiderScreen.Auth.route
                                RiderAuthScreen(
                                    viewModel = viewModel,
                                    onAuthSuccess = {
                                        currentRoute = RiderScreen.Dashboard.route
                                        navController.navigate(RiderScreen.Dashboard.route) {
                                            popUpTo(RiderScreen.Auth.route) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(RiderScreen.Dashboard.route) {
                                currentRoute = RiderScreen.Dashboard.route
                                RiderDashboardScreen(
                                    viewModel = viewModel,
                                    onNavigateToActiveDelivery = {
                                        currentRoute = RiderScreen.ActiveDelivery.route
                                        navController.navigate(RiderScreen.ActiveDelivery.route)
                                    },
                                    onNavigateToEarnings = {
                                        currentRoute = RiderScreen.Earnings.route
                                        navController.navigate(RiderScreen.Earnings.route)
                                    },
                                    onLogout = {
                                        viewModel.logout()
                                        currentRoute = RiderScreen.Auth.route
                                        navController.navigate(RiderScreen.Auth.route) {
                                            popUpTo(0)
                                        }
                                    }
                                )
                            }

                            composable(RiderScreen.ActiveDelivery.route) {
                                currentRoute = RiderScreen.ActiveDelivery.route
                                RiderActiveDeliveryScreen(
                                    viewModel = viewModel,
                                    onNavigateBack = {
                                        currentRoute = RiderScreen.Dashboard.route
                                        navController.navigate(RiderScreen.Dashboard.route)
                                    },
                                    onNavigateToEarnings = {
                                        currentRoute = RiderScreen.Earnings.route
                                        navController.navigate(RiderScreen.Earnings.route)
                                    }
                                )
                            }

                            composable(RiderScreen.Earnings.route) {
                                currentRoute = RiderScreen.Earnings.route
                                RiderEarningsScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
