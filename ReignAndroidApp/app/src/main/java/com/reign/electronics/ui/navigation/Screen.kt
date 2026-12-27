package com.reign.electronics.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
sealed interface ScreenRoute {
    @Serializable data object Home : ScreenRoute
    @Serializable data object Catalog : ScreenRoute
    @Serializable data object Repairs : ScreenRoute
    @Serializable data object Cart : ScreenRoute
    @Serializable data object Profile : ScreenRoute
    @Serializable data class ProductDetail(val productId: String) : ScreenRoute
    @Serializable data object Auth : ScreenRoute
    @Serializable data object Orders : ScreenRoute
}

sealed class Screen(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null
) {
    object Home : Screen(
        route = "home",
        title = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    )

    object Catalog : Screen(
        route = "catalog",
        title = "Shop",
        selectedIcon = Icons.Filled.ShoppingBag,
        unselectedIcon = Icons.Outlined.ShoppingBag
    )

    object Repairs : Screen(
        route = "repairs",
        title = "Repairs",
        selectedIcon = Icons.Filled.Build,
        unselectedIcon = Icons.Outlined.Build
    )

    object Cart : Screen(
        route = "cart",
        title = "Cart",
        selectedIcon = Icons.Filled.ShoppingCart,
        unselectedIcon = Icons.Outlined.ShoppingCart
    )

    object Profile : Screen(
        route = "profile",
        title = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person
    )

    object ProductDetail : Screen(
        route = "product_detail/{productId}",
        title = "Product Details"
    ) {
        fun createRoute(productId: String) = "product_detail/$productId"
    }

    object Auth : Screen(
        route = "auth",
        title = "Authentication"
    )

    object Orders : Screen(
        route = "orders",
        title = "My Orders & Receipts"
    )

    companion object {
        val bottomNavItems: List<Screen>
            get() = listOf(Home, Catalog, Repairs, Cart, Profile)
    }
}
