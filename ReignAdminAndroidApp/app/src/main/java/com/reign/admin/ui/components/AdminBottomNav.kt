package com.reign.admin.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.reign.admin.ui.theme.*

sealed class AdminTab(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : AdminTab("dashboard", "Dashboard", Icons.Default.Dashboard)
    object Inventory : AdminTab("inventory", "Inventory", Icons.Default.Inventory2)
    object Orders : AdminTab("orders", "Orders", Icons.Default.ShoppingBag)
    object Repairs : AdminTab("repairs", "Repairs", Icons.Default.Build)
    object Pos : AdminTab("pos", "POS", Icons.Default.PointOfSale)
}

@Composable
fun AdminBottomNav(
    currentRoute: String,
    onTabSelected: (String) -> Unit
) {
    val tabs = listOf(
        AdminTab.Dashboard,
        AdminTab.Inventory,
        AdminTab.Orders,
        AdminTab.Repairs,
        AdminTab.Pos
    )

    NavigationBar(
        containerColor = DarkSurface,
        tonalElevation = 8.dp
    ) {
        tabs.forEach { tab ->
            val isSelected = currentRoute == tab.route
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(tab.route) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.title,
                        tint = if (isSelected) EmeraldPrimary else TextMuted
                    )
                },
                label = {
                    Text(
                        text = tab.title,
                        color = if (isSelected) EmeraldPrimary else TextMuted
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = DarkSurfaceLight
                )
            )
        }
    }
}
