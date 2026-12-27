package com.reign.electronics

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.reign.electronics.ui.screens.OrdersScreen
import com.reign.electronics.ui.screens.ProductDetailScreen
import com.reign.electronics.ui.screens.ProfileScreen
import com.reign.electronics.ui.screens.RepairsScreen
import com.reign.electronics.ui.theme.ReignTheme
import com.reign.electronics.ui.viewmodel.MainViewModel
import com.reign.electronics.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Initialize singletons with application context
        com.reign.electronics.data.network.ApiClient.init(applicationContext)
        com.reign.electronics.util.NetworkMonitor.init(applicationContext)
        AuthRepository.init(applicationContext)
        ProductRepository.init(applicationContext)
        com.reign.electronics.data.repository.AppConfigRepository.init(applicationContext)
        com.reign.electronics.data.repository.RepairRepository.init()
        NotificationHelper.init(applicationContext)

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

    val context = LocalContext.current
    var lastBackPressTime by remember { mutableLongStateOf(0L) }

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

    fun navigateToTab(screenRoute: String) {
        if (screenRoute == currentRoute) return
        navController.navigate(screenRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Top-tier store app BackHandler
    BackHandler(enabled = true) {
        if (!isTopLevelScreen) {
            navController.popBackStack()
        } else if (currentRoute != Screen.Home.route) {
            navigateToTab(Screen.Home.route)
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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AnimatedVisibility(
                visible = isTopLevelScreen && currentRoute != Screen.Cart.route,
                enter = slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(200)),
                exit = slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(160))
            ) {
                ReignTopBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { newQuery ->
                        viewModel.setSearchQuery(newQuery)
                        if (newQuery.isNotBlank() && currentRoute != Screen.Catalog.route) {
                            navigateToTab(Screen.Catalog.route)
                        }
                    },
                    onSearchClick = {
                        if (currentRoute != Screen.Catalog.route) {
                            navigateToTab(Screen.Catalog.route)
                        }
                    },
                    onCartClick = {
                        navigateToTab(Screen.Cart.route)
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
            AnimatedVisibility(
                visible = isTopLevelScreen,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(200)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(160))
            ) {
                ReignBottomNav(
                    currentRoute = currentRoute,
                    onNavigate = { screen -> navigateToTab(screen.route) },
                    cartCount = cartCount
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (user.isLoggedIn) Screen.Home.route else Screen.Auth.route,
            modifier = Modifier.padding(innerPadding),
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
            composable(Screen.Home.route) {
                if (!isOnline) {
                    com.reign.electronics.ui.components.OfflineScreen(
                        viewModel = viewModel,
                        onRetry = { viewModel.syncAll(showFeedback = true) }
                    )
                } else {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigateToCatalog = { navigateToTab(Screen.Catalog.route) },
                        onNavigateToRepairs = { navigateToTab(Screen.Repairs.route) },
                        onProductClick = { productId ->
                            navController.navigate(Screen.ProductDetail.createRoute(productId))
                        }
                    )
                }
            }

            composable(Screen.Catalog.route) {
                if (!isOnline) {
                    com.reign.electronics.ui.components.OfflineScreen(
                        viewModel = viewModel,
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
                    onNavigateToShop = { navigateToTab(Screen.Catalog.route) }
                )
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    viewModel = viewModel,
                    onNavigateToRepairs = { navigateToTab(Screen.Repairs.route) },
                    onNavigateToCart = { navigateToTab(Screen.Cart.route) },
                    onNavigateToOrders = { navController.navigate(Screen.Orders.route) },
                    onNavigateToAuth = {
                        navController.navigate(Screen.Auth.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Screen.Orders.route,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(240))
                },
                exitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(180))
                },
                popEnterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { -it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(200))
                }
            ) {
                OrdersScreen(
                    viewModel = viewModel,
                    onBackClick = { navController.popBackStack() },
                    onNavigateToShop = { navigateToTab(Screen.Catalog.route) }
                )
            }

            composable(
                route = Screen.ProductDetail.route,
                arguments = listOf(navArgument("productId") { type = NavType.StringType }),
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(320, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(250))
                },
                exitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(180))
                },
                popEnterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { -it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(320, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId") ?: ""
                if (!isOnline) {
                    com.reign.electronics.ui.components.OfflineScreen(
                        viewModel = viewModel,
                        onRetry = { viewModel.syncAll(showFeedback = true) }
                    )
                } else {
                    ProductDetailScreen(
                        productId = productId,
                        viewModel = viewModel,
                        onBackClick = { navController.popBackStack() },
                        onCartClick = { navigateToTab(Screen.Cart.route) }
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
