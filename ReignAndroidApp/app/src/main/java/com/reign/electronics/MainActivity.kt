package com.reign.electronics

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.reign.electronics.data.repository.AuthRepository
import com.reign.electronics.data.repository.ProductRepository
import com.reign.electronics.ui.components.ReignTopBar
import com.reign.electronics.ui.navigation.ReignBottomNav
import com.reign.electronics.ui.navigation.Screen
import com.reign.electronics.ui.screens.AuthScreen
import com.reign.electronics.ui.screens.CartScreen
import com.reign.electronics.ui.screens.CatalogScreen
import com.reign.electronics.ui.screens.HomeScreen
import com.reign.electronics.ui.screens.ProductDetailScreen
import com.reign.electronics.ui.screens.ProfileScreen
import com.reign.electronics.ui.screens.RepairsScreen
import com.reign.electronics.ui.theme.ReignTheme
import com.reign.electronics.ui.viewmodel.MainViewModel
import com.reign.electronics.util.NotificationHelper

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            // Android 13+ Notification permission result
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize singletons with application context
        com.reign.electronics.util.NetworkMonitor.init(applicationContext)
        AuthRepository.init(applicationContext)
        ProductRepository.init(applicationContext)
        com.reign.electronics.data.repository.AppConfigRepository.init(applicationContext)
        com.reign.electronics.data.repository.RepairRepository.init()
        NotificationHelper.init(applicationContext)

        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            ReignTheme {
                ReignAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Automatically sync latest catalog & settings whenever user returns to the app
        viewModel.syncAll(showFeedback = false)
    }
}

@Composable
fun ReignAppRoot(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val user by viewModel.userProfile.collectAsState()
    val cartCount by viewModel.cartCount.collectAsState()
    val wishlistIds by viewModel.wishlistIds.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val snackbarMsg by viewModel.snackbarMessage.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(
                message = it,
                duration = SnackbarDuration.Short
            )
            viewModel.clearSnackbar()
        }
    }

    val isTopLevelScreen = currentRoute in listOf(
        Screen.Home.route,
        Screen.Catalog.route,
        Screen.Repairs.route,
        Screen.Cart.route,
        Screen.Profile.route
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (isTopLevelScreen && currentRoute != Screen.Cart.route) {
                ReignTopBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { newQuery ->
                        viewModel.setSearchQuery(newQuery)
                        if (newQuery.isNotBlank() && currentRoute != Screen.Catalog.route) {
                            navController.navigate(Screen.Catalog.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onSearchClick = {
                        if (currentRoute != Screen.Catalog.route) {
                            navController.navigate(Screen.Catalog.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onCartClick = {
                        navController.navigate(Screen.Cart.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    cartCount = cartCount,
                    wishlistCount = wishlistIds.size,
                    isSyncing = isSyncing,
                    onRefreshClick = {
                        viewModel.syncAll(showFeedback = true)
                    }
                )
            }
        },
        bottomBar = {
            if (isTopLevelScreen) {
                ReignBottomNav(
                    currentRoute = currentRoute,
                    onNavigate = { screen ->
                        navController.navigate(screen.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    cartCount = cartCount
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (user.isLoggedIn) Screen.Home.route else Screen.Auth.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                if (!isOnline) {
                    com.reign.electronics.ui.components.OfflineScreen(
                        onRetry = { viewModel.syncAll(showFeedback = true) }
                    )
                } else {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigateToCatalog = {
                            navController.navigate(Screen.Catalog.route)
                        },
                        onNavigateToRepairs = {
                            navController.navigate(Screen.Repairs.route)
                        },
                        onProductClick = { productId ->
                            navController.navigate(Screen.ProductDetail.createRoute(productId))
                        }
                    )
                }
            }

            composable(Screen.Catalog.route) {
                if (!isOnline) {
                    com.reign.electronics.ui.components.OfflineScreen(
                        onRetry = { viewModel.syncAll(showFeedback = true) }
                    )
                } else {
                    CatalogScreen(
                        viewModel = viewModel,
                        onProductClick = { productId ->
                            navController.navigate(Screen.ProductDetail.createRoute(productId))
                        }
                    )
                }
            }

            composable(Screen.Repairs.route) {
                RepairsScreen(viewModel = viewModel)
            }

            composable(Screen.Cart.route) {
                CartScreen(
                    viewModel = viewModel,
                    onNavigateToShop = {
                        navController.navigate(Screen.Catalog.route)
                    }
                )
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    viewModel = viewModel,
                    onNavigateToRepairs = {
                        navController.navigate(Screen.Repairs.route)
                    },
                    onNavigateToCart = {
                        navController.navigate(Screen.Cart.route)
                    },
                    onNavigateToAuth = {
                        navController.navigate(Screen.Auth.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Screen.ProductDetail.route,
                arguments = listOf(navArgument("productId") { type = NavType.StringType })
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId") ?: ""
                if (!isOnline) {
                    com.reign.electronics.ui.components.OfflineScreen(
                        onRetry = { viewModel.syncAll(showFeedback = true) }
                    )
                } else {
                    ProductDetailScreen(
                        productId = productId,
                        viewModel = viewModel,
                        onBackClick = { navController.popBackStack() },
                        onCartClick = { navController.navigate(Screen.Cart.route) }
                    )
                }
            }

            composable(Screen.Auth.route) {
                AuthScreen(
                    viewModel = viewModel,
                    onAuthSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Auth.route) { inclusive = true }
                        }
                    },
                    onBackClick = {
                        if (user.isLoggedIn) {
                            navController.popBackStack()
                        }
                    }
                )
            }


        }
    }
}
