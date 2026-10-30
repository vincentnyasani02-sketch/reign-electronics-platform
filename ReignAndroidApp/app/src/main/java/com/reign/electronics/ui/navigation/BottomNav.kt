package com.reign.electronics.ui.navigation

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.electronics.ui.theme.*

@Composable
fun ReignBottomNav(
    currentRoute: String?,
    onNavigate: (Screen) -> Unit,
    cartCount: Int
) {
    NavigationBar(
        containerColor = Color.White,
        contentColor = Slate900,
        tonalElevation = 6.dp
    ) {
        val items = listOf(Screen.Home, Screen.Catalog, Screen.Repairs, Screen.Cart, Screen.Profile)
        items.forEach { screen ->
            val isSelected = currentRoute == screen.route

            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(screen) },
                icon = {
                    val icon = if (isSelected) screen.selectedIcon else screen.unselectedIcon
                    if (screen == Screen.Cart && cartCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = JumiaOrange,
                                    contentColor = Color.White
                                ) {
                                    Text(
                                        text = cartCount.toString(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        ) {
                            if (icon != null) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = screen.title,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    } else {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = screen.title,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                },
                label = {
                    Text(
                        text = when (screen) {
                            Screen.Home -> "Home"
                            Screen.Catalog -> "Categories"
                            Screen.Repairs -> "TechCare"
                            Screen.Cart -> "Cart"
                            Screen.Profile -> "Account"
                            else -> screen.title
                        },
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = JumiaOrange,
                    selectedTextColor = JumiaOrange,
                    indicatorColor = JumiaOrangeLight,
                    unselectedIconColor = Slate500,
                    unselectedTextColor = Slate500
                )
            )
        }
    }
}
