package com.reign.admin.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val haptic = LocalHapticFeedback.current
    val tabs = listOf(
        AdminTab.Dashboard,
        AdminTab.Inventory,
        AdminTab.Orders,
        AdminTab.Repairs,
        AdminTab.Pos
    )

    NavigationBar(
        containerColor = Color.White,
        tonalElevation = 8.dp
    ) {
        tabs.forEach { tab ->
            val isSelected = currentRoute == tab.route
            val iconScale by animateFloatAsState(
                targetValue = if (isSelected) 1.15f else 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "adminTabScale"
            )

            NavigationBarItem(
                selected = isSelected,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTabSelected(tab.route)
                },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.title,
                        tint = if (isSelected) BlueVibrant else TextMuted,
                        modifier = Modifier
                            .size(24.dp)
                            .scale(iconScale)
                    )
                },
                label = {
                    Text(
                        text = tab.title,
                        color = if (isSelected) BlueVibrant else TextMuted,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.5.sp
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = BlueLight,
                    selectedIconColor = BlueVibrant,
                    selectedTextColor = BlueVibrant,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                )
            )
        }
    }
}
