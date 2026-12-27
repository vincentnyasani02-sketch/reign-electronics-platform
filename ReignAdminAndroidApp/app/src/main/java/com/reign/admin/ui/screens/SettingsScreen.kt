package com.reign.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.admin.data.model.StaffMember
import com.reign.admin.ui.theme.*
import com.reign.admin.ui.viewmodel.AdminViewModel

@Composable
fun SettingsScreen(viewModel: AdminViewModel) {
    val isConnected by viewModel.isServerConnected.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val staffMembers by viewModel.staffMembers.collectAsState()
    val showAddStaffDialog by viewModel.showAddStaffDialog.collectAsState()
    val staffActionInProgress by viewModel.staffActionInProgress.collectAsState()
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val currentServerUrl by viewModel.serverUrl.collectAsState()
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var isTestingConnection by remember { mutableStateOf(false) }



    val isSuperAdmin = currentUser?.isSuperAdmin == true ||
        currentUser?.role?.equals("SUPER_ADMIN", ignoreCase = true) == true ||
        currentUser?.email?.equals("vincentnyasani02@gmail.com", ignoreCase = true) == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkNavyBackground)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Column {
            Text("Admin Settings & Security", fontWeight = FontWeight.Black, fontSize = 20.sp, color = TextWhite)
            Text("Backend server endpoints, 2FA credentials & terminal controls", fontSize = 12.sp, color = TextMuted)
        }

        // Active Staff Profile Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(TechOrange.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin", tint = TechOrange, modifier = Modifier.size(32.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentUser?.name ?: "Marcus Vance",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = TextWhite
                        )
                        Text(
                            text = "Role: ${currentUser?.role ?: "SUPER_ADMIN"}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TechOrange
                        )
                        Text(
                            text = currentUser?.email ?: "admin@reignshop.com",
                            fontSize = 11.sp,
                            color = TechBlue
                        )
                        Text(
                            text = currentUser?.branch ?: "48 Tech Avenue Flagship Hub",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }

                HorizontalDivider(color = BorderDark)

                // 2FA Security Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                        Text("2-Step Verification (2FA)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SuccessGreen.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, SuccessGreen)
                    ) {
                        Text(
                            text = "● Enforced via SMTP",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // --- Super Admin Staff & Admin Management Section ---
        if (isSuperAdmin) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, TechOrange.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.SupervisorAccount, contentDescription = null, tint = TechOrange, modifier = Modifier.size(18.dp))
                                Text("STAFF & ADMIN MANAGEMENT", fontSize = 11.sp, fontWeight = FontWeight.Black, color = TechOrange)
                            }
                            Text("Provision accounts & toggle access status", fontSize = 11.sp, color = TextMuted)
                        }

                        Button(
                            onClick = { viewModel.openAddStaffDialog() },
                            colors = ButtonDefaults.buttonColors(containerColor = TechOrange),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ Add Admin", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    HorizontalDivider(color = BorderDark)

                    if (staffMembers.isEmpty()) {
                        Text(
                            text = "No staff members loaded yet. Tap synchronize to fetch from server.",
                            fontSize = 12.sp,
                            color = TextMuted,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            staffMembers.forEach { staff ->
                                StaffMemberCard(
                                    staff = staff,
                                    isActionInProgress = staffActionInProgress,
                                    onToggleStatus = { viewModel.toggleStaffStatus(staff) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // System Cloud Status Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, if (isConnected) SuccessGreen.copy(alpha = 0.5f) else TechOrange.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("REIGN CLOUD INFRASTRUCTURE", fontSize = 11.sp, fontWeight = FontWeight.Black, color = TechOrange)
                        Text("Enterprise Cloudflare Global Edge Gateway", fontSize = 11.sp, color = TextMuted)
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isConnected) SuccessGreen.copy(alpha = 0.2f) else WarningAmber.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, if (isConnected) SuccessGreen else WarningAmber)
                    ) {
                        Text(
                            text = if (isConnected) "● CLOUD CONNECTED" else "● CONNECTING...",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isConnected) SuccessGreen else WarningAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Connection Test Feedback Banner
                testResult?.let { (success, msg) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (success) SuccessGreen.copy(alpha = 0.15f) else DangerRed.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, if (success) SuccessGreen.copy(alpha = 0.5f) else DangerRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (success) "✓ $msg" else "✕ $msg",
                            color = if (success) SuccessGreen else DangerRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Verify Cloud Connectivity Button
                Button(
                    onClick = {
                        if (isTestingConnection) return@Button
                        isTestingConnection = true
                        testResult = null
                        viewModel.testServerUrl(currentServerUrl) { ok, msg ->
                            isTestingConnection = false
                            testResult = ok to ("Cloud Edge: " + msg)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TechOrange)
                ) {
                    if (isTestingConnection) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verify Cloud Edge Connection", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                HorizontalDivider(color = BorderDark)

                Button(
                    onClick = { viewModel.refreshAll() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = DarkNavyBackground, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Synchronize Catalog & Orders Now", fontWeight = FontWeight.Bold, color = DarkNavyBackground)
                }
            }
        }

        // Cache & Database Actions
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("OPERATIONS DATA & SYNC", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)

                Button(
                    onClick = { viewModel.refreshAll() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkNavyBackground),
                    border = BorderStroke(1.dp, BorderDark)
                ) {
                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = EmeraldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Synchronize Catalog & Orders From Backend", fontSize = 12.sp, color = TextWhite)
                }
            }
        }

        // Sign Out Button
        Button(
            onClick = { showLogoutConfirm = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DangerRed.copy(alpha = 0.15f)),
            border = BorderStroke(1.dp, DangerRed)
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = DangerRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out of Administrative Console", fontWeight = FontWeight.Bold, color = DangerRed)
        }

        // Store Information Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("FLAGSHIP WORKSHOP LOCATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                Text("📍 Reign Electronics & Mali Mali", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextWhite)
                Text("48 Tech Avenue Flagship Hub, Nairobi CBD", fontSize = 12.sp, color = TextMuted)
                Text("Operating Hours: Mon - Sat 8:30 AM - 8:30 PM", fontSize = 12.sp, color = TextMuted)
            }
        }

        // App Version
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text("Reign Admin Android App v1.2.0 • Security Enforced", fontSize = 11.sp, color = TextMuted)
        }
    }

    // Logout Confirmation Dialog
    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Sign Out of Admin Console?", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text("You will be returned to the sign-in screen and 2-step verification will be required to re-authenticate.", color = TextMuted) },
            containerColor = DarkSurface,
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        viewModel.logout(onLoggedOut = {})
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showLogoutConfirm = false },
                    border = BorderStroke(1.dp, BorderDark)
                ) {
                    Text("Cancel", color = TextWhite)
                }
            }
        )
    }

    // Add Staff Account Dialog
    AddStaffDialog(
        isOpen = showAddStaffDialog,
        isSubmitting = staffActionInProgress,
        onDismiss = { viewModel.closeAddStaffDialog() },
        onSubmit = { name, email, phone, role, password ->
            viewModel.createStaffMember(name, email, phone, role, password)
        }
    )
}

@Composable
fun StaffMemberCard(
    staff: StaffMember,
    isActionInProgress: Boolean,
    onToggleStatus: () -> Unit
) {
    val isRootSuper = staff.isSuperAdmin || staff.email.equals("vincentnyasani02@gmail.com", ignoreCase = true)

    val roleColor = when (staff.role.uppercase()) {
        "SUPER_ADMIN" -> WarningAmber
        "ADMIN" -> TechBlue
        "MANAGER" -> EmeraldPrimary
        "TECHNICIAN" -> TechOrange
        else -> TextMuted
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkNavyBackground,
        border = BorderStroke(1.dp, if (staff.isActive) BorderDark else DangerRed.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = staff.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextWhite
                        )
                        // Role Chip
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = roleColor.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, roleColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = staff.role.uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = roleColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = staff.email,
                        fontSize = 11.sp,
                        color = TechBlue
                    )
                    if (staff.phone.isNotBlank()) {
                        Text(
                            text = staff.phone,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                }

                // Status Chip
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (staff.isActive) SuccessGreen.copy(alpha = 0.15f) else DangerRed.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, if (staff.isActive) SuccessGreen else DangerRed)
                ) {
                    Text(
                        text = if (staff.isActive) "● Active" else "🔒 Disabled",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (staff.isActive) SuccessGreen else DangerRed,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(color = BorderDark.copy(alpha = 0.5f))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRootSuper) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(12.dp))
                        Text(
                            text = "Root Super Admin (Protected)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WarningAmber
                        )
                    }
                    Text(
                        text = "Cannot be deactivated",
                        fontSize = 9.sp,
                        color = TextMuted
                    )
                } else {
                    Text(
                        text = if (staff.isActive) "Operational Privileges: Enabled" else "Operational Privileges: Blocked",
                        fontSize = 10.sp,
                        color = TextMuted
                    )

                    Button(
                        onClick = onToggleStatus,
                        enabled = !isActionInProgress,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (staff.isActive) DangerRed.copy(alpha = 0.2f) else SuccessGreen.copy(alpha = 0.2f)
                        ),
                        border = BorderStroke(1.dp, if (staff.isActive) DangerRed else SuccessGreen),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = if (staff.isActive) Icons.Default.Block else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (staff.isActive) DangerRed else SuccessGreen,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (staff.isActive) "Disable Account" else "Activate Account",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (staff.isActive) DangerRed else SuccessGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddStaffDialog(
    isOpen: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (name: String, email: String, phone: String, role: String, password: String) -> Unit
) {
    if (!isOpen) return

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("ADMIN") }
    var password by remember { mutableStateOf("Admin@2026!") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val roles = listOf("ADMIN", "MANAGER", "TECHNICIAN", "CASHIER", "INVENTORY_OFFICER")

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = DarkSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = TechOrange)
                Column {
                    Text("Provision New Staff Account", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Credentials dispatched via SMTP", color = TextMuted, fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorMsg != null) {
                    Text(errorMsg!!, color = DangerRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange,
                        unfocusedBorderColor = BorderDark
                    )
                )

                // Email
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address (for 2FA)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange,
                        unfocusedBorderColor = BorderDark
                    )
                )

                // Phone
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number (Optional)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange,
                        unfocusedBorderColor = BorderDark
                    )
                )

                // Role Selector
                Text("Role Assignment", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    roles.take(3).forEach { r ->
                        val isSelected = role == r
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) TechOrange.copy(alpha = 0.25f) else DarkNavyBackground,
                            border = BorderStroke(1.dp, if (isSelected) TechOrange else BorderDark),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { role = r }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = r,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) TechOrange else TextMuted
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    roles.drop(3).forEach { r ->
                        val isSelected = role == r
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) TechOrange.copy(alpha = 0.25f) else DarkNavyBackground,
                            border = BorderStroke(1.dp, if (isSelected) TechOrange else BorderDark),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { role = r }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = r,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) TechOrange else TextMuted
                                )
                            }
                        }
                    }
                }

                // Password
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Initial Password", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = TechOrange,
                        unfocusedBorderColor = BorderDark
                    )
                )

                // 2FA Note
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DarkNavyBackground,
                    border = BorderStroke(1.dp, BorderDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                        Text(
                            text = "2FA via email code will be enforced upon sign-in.",
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || email.isBlank() || !email.contains("@")) {
                        errorMsg = "Please provide a valid name and email address."
                        return@Button
                    }
                    errorMsg = null
                    onSubmit(name.trim(), email.trim(), phone.trim(), role, password.trim())
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = TechOrange)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Provision Account", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                border = BorderStroke(1.dp, BorderDark)
            ) {
                Text("Cancel", color = TextWhite)
            }
        }
    )
}
