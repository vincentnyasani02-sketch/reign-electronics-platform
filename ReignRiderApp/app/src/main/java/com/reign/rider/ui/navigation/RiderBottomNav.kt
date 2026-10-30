package com.reign.rider.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.rider.ui.theme.*

sealed class RiderScreen(val route: String, val title: String, val icon: ImageVector) {
    data object Auth : RiderScreen("auth", "Account", Icons.Default.DirectionsBike)
    data object Dashboard : RiderScreen("dashboard", "Orders & Duty", Icons.Default.DirectionsBike)
    data object ActiveDelivery : RiderScreen("active_delivery", "Live Nav", Icons.Default.Navigation)
    data object Earnings : RiderScreen("earnings", "Wallet & Shift", Icons.Default.AccountBalanceWallet)
}

@Composable
fun RiderBottomNav(
    currentRoute: String,
    hasActiveOrder: Boolean,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        RiderScreen.Dashboard,
        RiderScreen.ActiveDelivery,
        RiderScreen.Earnings
    )

    Surface(
        color = RiderDarkBg,
        shadowElevation = 16.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = currentRoute == item.route
                val tint = if (isSelected) ReignOrange else Slate400

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onNavigate(item.route) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Box {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = tint,
                            modifier = Modifier.size(24.dp)
                        )
                        // Active badge dot for ActiveDelivery tab
                        if (item == RiderScreen.ActiveDelivery && hasActiveOrder) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(OnlineGreen)
                                    .align(Alignment.TopEnd)
                            )
                        }
                    }

                    Text(
                        text = item.title,
                        color = tint,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
