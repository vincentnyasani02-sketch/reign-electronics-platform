package com.reign.admin.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.admin.ui.theme.*
import com.reign.admin.ui.viewmodel.AdminViewModel
import kotlinx.coroutines.delay

@Composable
fun AdminAuthScreen(
    viewModel: AdminViewModel,
    onAuthSuccess: () -> Unit
) {
    val activeChallenge by viewModel.active2FaChallenge.collectAsState()
    val isAuthenticating by viewModel.isAuthenticating.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val isConnected by viewModel.isServerConnected.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()

    // Form inputs
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DarkNavyBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DarkNavyBackground,
                            DarkSurface,
                            DarkNavyBackground
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                // Top Brand Header
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(BluePrimary, BlueVibrant)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Reign Shield",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "REIGN ELECTRONICS",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = BluePrimary
                )

                Text(
                    text = "Administrative Suite & Backoffice Terminal",
                    fontSize = 12.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )

    // High-Availability Cloud Connection Indicator
    Spacer(modifier = Modifier.height(14.dp))
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isConnected) SuccessGreen.copy(alpha = 0.12f) else TechOrange.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, if (isConnected) SuccessGreen.copy(alpha = 0.4f) else TechOrange.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isConnected) SuccessGreen else TechOrange)
            )
            Text(
                text = if (isConnected) "Reign Cloud Connected" else "Connecting to Reign Cloud...",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (isConnected) SuccessGreen else TechOrange
            )
        }
    }

                Spacer(modifier = Modifier.height(24.dp))

                // Error Banner
                AnimatedVisibility(
                    visible = authError != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, DangerRed)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = DangerRed)
                            Text(
                                text = authError ?: "",
                                color = TextWhite,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Authentication Flow: Step 1 vs Step 2 (2FA)
                if (activeChallenge == null) {
                    // STEP 1: Staff Credentials Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, BorderDark)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Sign In to Backoffice Console",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )

                            // Email or Phone Field
                            OutlinedTextField(
                                value = identifier,
                                onValueChange = { identifier = it },
                                label = { Text("Staff Email or Phone") },
                                leadingIcon = {
                                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = TechOrange)
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = getAdminTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                )
                            )

                            // Password Field
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Master Password") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = EmeraldPrimary)
                                },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = null,
                                            tint = TextMuted
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = getAdminTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        viewModel.login(identifier, password, require2Fa = true, onSuccess = onAuthSuccess)
                                    }
                                )
                            )



                            // Submit Button
                            Button(
                                onClick = {
                                    viewModel.login(

                                        identifier = identifier,
                                        pass = password,
                                        require2Fa = true,
                                        onSuccess = onAuthSuccess
                                    )
                                },
                                enabled = !isAuthenticating && identifier.isNotBlank() && password.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (isAuthenticating) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Authenticate & Proceed",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color.White
                                        )
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = DarkNavyBackground,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // STEP 2: Two-Factor Authentication (2FA) Card
                    val challenge = activeChallenge!!
                    TwoFactorScreenCard(
                        challenge = challenge,
                        isAuthenticating = isAuthenticating,
                        onVerify = { otp ->
                            viewModel.verify2Fa(otp, onAuthSuccess)
                        },
                        onResend = {
                            viewModel.resend2Fa()
                        },
                        onCancel = {
                            viewModel.cancel2Fa()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))
                Text(
                    text = "Reign Operations Engine • 2-Step Auth Protected",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
fun TwoFactorScreenCard(
    challenge: com.reign.admin.data.model.TwoFactorChallenge,
    isAuthenticating: Boolean,
    onVerify: (String) -> Unit,
    onResend: () -> Unit,
    onCancel: () -> Unit
) {
    var otpCode by remember { mutableStateOf("") }
    var secondsRemaining by remember { mutableIntStateOf(challenge.expiresIn) }

    // Countdown Timer
    LaunchedEffect(challenge.tempToken) {
        secondsRemaining = challenge.expiresIn
        while (secondsRemaining > 0) {
            delay(1000)
            secondsRemaining -= 1
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon Badge
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(EmeraldPrimary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = "2FA Key",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = "Two-Step Verification",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = TextWhite
            )

            Text(
                text = "A secure 6-digit administrative verification code was dispatched to:",
                fontSize = 12.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = DarkNavyBackground,
                border = BorderStroke(1.dp, BorderDark)
            ) {
                Text(
                    text = challenge.maskedIdentifier.ifBlank { challenge.email },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TechOrange,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            // SMTP status pill
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (challenge.emailDispatched) SuccessGreen.copy(alpha = 0.15f) else TechBlue.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, if (challenge.emailDispatched) SuccessGreen else TechBlue)
            ) {
                Text(
                    text = if (challenge.emailDispatched) "● Security Code Dispatched via SMTP" else "● 2FA Security Token Active",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (challenge.emailDispatched) SuccessGreen else TechBlue,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            // OTP Input Field
            OutlinedTextField(
                value = otpCode,
                onValueChange = {
                    val digits = it.filter { char -> char.isDigit() }.take(6)
                    otpCode = digits
                    if (digits.length == 6) {
                        onVerify(digits)
                    }
                },
                label = { Text("Enter 6-Digit Security Code") },
                placeholder = { Text("e.g. 123456") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = getAdminTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 6.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Monospace
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (otpCode.length == 6) onVerify(otpCode)
                    }
                )
            )

            // Countdown Timer Display
            val mins = secondsRemaining / 60
            val secs = secondsRemaining % 60
            Text(
                text = "Code expires in: %02d:%02d".format(mins, secs),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (secondsRemaining < 60) DangerRed else TextMuted
            )

            // Verify Button
            Button(
                onClick = { onVerify(otpCode) },
                enabled = !isAuthenticating && otpCode.length == 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isAuthenticating) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Verify & Access Console",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                }
            }

            // Resend & Back Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onResend,
                    enabled = !isAuthenticating
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Resend Code", fontSize = 12.sp, color = TechOrange)
                }

                TextButton(onClick = onCancel) {
                    Text("Sign In With Another Account", fontSize = 12.sp, color = TextMuted)
                }
            }
        }
    }
}



@Composable
fun getAdminTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextDark,
    unfocusedTextColor = TextDark,
    focusedContainerColor = SurfaceWhite,
    unfocusedContainerColor = SurfaceWhite,
    focusedBorderColor = BlueVibrant,
    unfocusedBorderColor = BorderLight,
    focusedLabelColor = BlueVibrant,
    unfocusedLabelColor = TextMuted,
    cursorColor = BlueVibrant
)


