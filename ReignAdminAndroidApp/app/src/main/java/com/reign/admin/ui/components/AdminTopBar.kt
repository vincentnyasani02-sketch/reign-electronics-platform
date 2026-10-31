package com.reign.admin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.admin.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTopBar(
    isServerConnected: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = DarkNavyBackground
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TechOrange),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "R",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Reign",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = TextWhite
                        )
                        Text(
                            text = "Admin",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = EmeraldPrimary
                        )
                    }
                    Text(
                        text = "STAFF PORTAL",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TechOrangeLight,
                        letterSpacing = 1.sp
                    )
                }
            }
        },
        actions = {
            // Live Server Status Indicator Pill
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isServerConnected) Color(0x2222C55E) else Color(0x22EF4444),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isServerConnected) Color(0x5522C55E) else Color(0x55EF4444)
                ),
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isServerConnected) SuccessGreen else DangerRed)
                    )
                    Text(
                        text = if (isServerConnected) "LIVE" else "OFFLINE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isServerConnected) SuccessGreen else DangerRed
                    )
                }
            }

            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = TextWhite
                )
            }

            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = TextWhite
                )
            }
        }
    )
}
