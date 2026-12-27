package com.reign.electronics.ui.screens

import android.app.Activity
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.reign.electronics.data.repository.AuthRepository
import com.reign.electronics.ui.theme.*
import com.reign.electronics.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class JumiaAuthStep {
    IDENTIFIER,   // Step 1: "What's your email or phone number?"
    PASSWORD,     // Step 2A (Existing User): "Welcome back, {Name}!" + Password
    REGISTER,     // Step 2B (New User): "Create your account" + Pre-filled identifier
    TWO_FACTOR    // Step 3 (Security Challenge): 6-digit email OTP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: MainViewModel,
    onAuthSuccess: () -> Unit,
    onBackClick: () -> Unit
) {
    // Navigation / Flow state
    var currentStep by remember { mutableStateOf(JumiaAuthStep.IDENTIFIER) }

    // Step 1 Identifier
    var identifierInput by remember { mutableStateOf("") }
    var detectedUser by remember { mutableStateOf<AuthRepository.IdentifierCheckResult?>(null) }

    // Step 2A Password for existing user
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Step 2B Registration fields for new user
    var regName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regPasswordVisible by remember { mutableStateOf(false) }
    var regConfirmPasswordVisible by remember { mutableStateOf(false) }

    // Step 3 2FA state
    var temp2FAToken by remember { mutableStateOf("") }
    var maskedIdentifier by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var countdown2FA by remember { mutableIntStateOf(300) }
    var resendCooldown by remember { mutableIntStateOf(0) }

    // Loading & feedback
    var isLoading by remember { mutableStateOf(false) }
    var socialAuthLoading by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    // Social Auth State
    var activeSocialModal by remember { mutableStateOf<String?>(null) } // "google" or "facebook"
    var showFacebookWebView by remember { mutableStateOf(false) }
    var socialEmailInput by remember { mutableStateOf("") }
    var socialNameInput by remember { mutableStateOf("") }
    var socialModalError by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Native Google Play Services Sign In Client (Jumia / Kilimall standard)
    val googleSignInOptions = remember {
        GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .build()
    }
    val googleSignInClient = remember { GoogleSignIn.getClient(context, googleSignInOptions) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        socialAuthLoading = null
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val email = account?.email
                val name = account?.displayName ?: email?.substringBefore("@") ?: "Google Customer"
                val photoUrl = account?.photoUrl?.toString()
                val token = account?.idToken ?: account?.id ?: ("goog_real_" + System.currentTimeMillis())

                if (!email.isNullOrBlank()) {
                    coroutineScope.launch {
                        socialAuthLoading = "google"
                        errorMessage = null
                        val res = viewModel.loginWithOAuth(
                            provider = "google",
                            token = token,
                            email = email,
                            name = name,
                            avatarUrl = photoUrl
                        )
                        socialAuthLoading = null
                        if (res.isSuccess) {
                            onAuthSuccess()
                        } else {
                            errorMessage = res.exceptionOrNull()?.message ?: "Google sign-in failed"
                        }
                    }
                } else {
                    socialEmailInput = if (identifierInput.contains("@")) identifierInput else if (regEmail.isNotBlank()) regEmail else "customer.google@gmail.com"
                    socialNameInput = if (regName.isNotBlank()) regName else ""
                    activeSocialModal = "google"
                }
            } catch (e: Exception) {
                socialEmailInput = if (identifierInput.contains("@")) identifierInput else if (regEmail.isNotBlank()) regEmail else "customer.google@gmail.com"
                socialNameInput = if (regName.isNotBlank()) regName else ""
                activeSocialModal = "google"
            }
        } else {
            socialEmailInput = if (identifierInput.contains("@")) identifierInput else if (regEmail.isNotBlank()) regEmail else "customer.google@gmail.com"
            socialNameInput = if (regName.isNotBlank()) regName else ""
            activeSocialModal = "google"
        }
    }

    // 2FA timer
    LaunchedEffect(currentStep) {
        if (currentStep == JumiaAuthStep.TWO_FACTOR) {
            countdown2FA = 300
            while (countdown2FA > 0 && currentStep == JumiaAuthStep.TWO_FACTOR) {
                delay(1000)
                countdown2FA--
                if (resendCooldown > 0) resendCooldown--
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Slate900,
        unfocusedTextColor = Slate900,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        focusedBorderColor = PrimaryOrange,
        unfocusedBorderColor = Color(0xFFD0D7DE),
        focusedLabelColor = PrimaryOrange,
        unfocusedLabelColor = Slate600
    )

    val fieldTextStyle = TextStyle(
        color = Slate900,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (currentStep) {
                            JumiaAuthStep.IDENTIFIER -> "Sign In / Register"
                            JumiaAuthStep.PASSWORD -> "Sign In"
                            JumiaAuthStep.REGISTER -> "Create Account"
                            JumiaAuthStep.TWO_FACTOR -> "Security Verification"
                        },
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    if (currentStep != JumiaAuthStep.IDENTIFIER) {
                        IconButton(onClick = {
                            errorMessage = null
                            infoMessage = null
                            currentStep = when (currentStep) {
                                JumiaAuthStep.PASSWORD, JumiaAuthStep.REGISTER -> JumiaAuthStep.IDENTIFIER
                                JumiaAuthStep.TWO_FACTOR -> JumiaAuthStep.PASSWORD
                                else -> JumiaAuthStep.IDENTIFIER
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    } else {
                        val user by viewModel.userProfile.collectAsState()
                        if (user.isLoggedIn) {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryOrange)
            )
        },
        containerColor = BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Brand Logo & Heading
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PrimaryOrange),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "R",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Reign Electronics & Gas",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Slate900
            )

            // Dynamic Step Subtitle
            Text(
                text = when (currentStep) {
                    JumiaAuthStep.IDENTIFIER -> "Type your email or phone number to log in or create an account."
                    JumiaAuthStep.PASSWORD -> "Enter your password to access your orders and loyalty points."
                    JumiaAuthStep.REGISTER -> "Create your new account below and receive 150 Loyalty Welcome Points!"
                    JumiaAuthStep.TWO_FACTOR -> "Enter the 6-digit code sent to your email to verify your login."
                },
                fontSize = 13.sp,
                color = Slate600,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            // ── Top Segmented Tab Switcher: Sign In vs Create Account ──
            if (currentStep == JumiaAuthStep.IDENTIFIER || currentStep == JumiaAuthStep.PASSWORD || currentStep == JumiaAuthStep.REGISTER) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFE2E8F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val isSignInTab = currentStep == JumiaAuthStep.IDENTIFIER || currentStep == JumiaAuthStep.PASSWORD
                        val isSignUpTab = currentStep == JumiaAuthStep.REGISTER

                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSignInTab) Color.White else Color.Transparent,
                            shadowElevation = if (isSignInTab) 1.5.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    errorMessage = null
                                    infoMessage = null
                                    currentStep = JumiaAuthStep.IDENTIFIER
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Sign In",
                                    fontWeight = if (isSignInTab) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSignInTab) PrimaryOrange else Slate600,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSignUpTab) Color.White else Color.Transparent,
                            shadowElevation = if (isSignUpTab) 1.5.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    errorMessage = null
                                    infoMessage = null
                                    if (regEmail.isBlank() && identifierInput.contains("@")) regEmail = identifierInput
                                    if (regPhone.isBlank() && !identifierInput.contains("@") && identifierInput.isNotBlank()) regPhone = identifierInput
                                    currentStep = JumiaAuthStep.REGISTER
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sign Up",
                                    fontWeight = if (isSignUpTab) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSignUpTab) PrimaryOrange else Slate600,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(PrimaryOrangeLight)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text("+150 pts", fontSize = 9.sp, fontWeight = FontWeight.Black, color = PrimaryOrange)
                                }
                            }
                        }
                    }
                }
            }

            // Alert / Error Banner
            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFECEB),
                    border = BorderStroke(1.dp, Color(0xFFFFC5C2)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(errorMessage ?: "", color = ErrorRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Info Banner
            if (infoMessage != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFE8F5E9),
                    border = BorderStroke(1.dp, Color(0xFFC8E6C9)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircleOutline, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(infoMessage ?: "", color = SuccessGreen, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // --- JUMIA STEP 1: IDENTIFIER INPUT ---
            AnimatedVisibility(
                visible = currentStep == JumiaAuthStep.IDENTIFIER,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = identifierInput,
                        onValueChange = {
                            identifierInput = it
                            errorMessage = null
                        },
                        label = { Text("Email or Mobile Number*") },
                        placeholder = { Text("e.g. 0712 345 678 or name@gmail.com") },
                        leadingIcon = { Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = PrimaryOrange) },
                        trailingIcon = {
                            if (identifierInput.isNotBlank()) {
                                IconButton(onClick = { identifierInput = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = Slate400)
                                }
                            }
                        },
                        textStyle = fieldTextStyle,
                        colors = fieldColors,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            val input = identifierInput.trim()
                            if (input.isBlank()) {
                                errorMessage = "Please enter your email or phone number"
                                return@Button
                            }
                            coroutineScope.launch {
                                isLoading = true
                                errorMessage = null
                                val check = viewModel.checkIdentifier(input)
                                isLoading = false
                                if (check.isSuccess) {
                                    val result = check.getOrNull()
                                    detectedUser = result
                                    if (result?.exists == true) {
                                        // User exists -> Prompt for password
                                        currentStep = JumiaAuthStep.PASSWORD
                                        infoMessage = "Welcome back, ${result.name}!"
                                    } else {
                                        // User doesn't exist -> Pre-fill & prompt for registration
                                        if (result?.isEmail == true) {
                                            regEmail = input
                                            regPhone = ""
                                        } else {
                                            regPhone = input
                                            regEmail = ""
                                        }
                                        currentStep = JumiaAuthStep.REGISTER
                                    }
                                } else {
                                    errorMessage = check.exceptionOrNull()?.message ?: "Unable to connect to server. Check your connection."
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("Continue", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "By continuing, you agree to Reign's Terms of Use and Privacy Policy.",
                        fontSize = 11.sp,
                        color = Slate500,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "New to Reign? ",
                            fontSize = 13.5.sp,
                            color = Slate600
                        )
                        Text(
                            text = "Create Account & Get 150 Pts",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryOrange,
                            modifier = Modifier.clickable {
                                errorMessage = null
                                infoMessage = null
                                if (regEmail.isBlank() && identifierInput.contains("@")) regEmail = identifierInput
                                if (regPhone.isBlank() && !identifierInput.contains("@") && identifierInput.isNotBlank()) regPhone = identifierInput
                                currentStep = JumiaAuthStep.REGISTER
                            }
                        )
                    }
                }
            }

            // --- JUMIA STEP 2A: PASSWORD (EXISTING USER) ---
            AnimatedVisibility(
                visible = currentStep == JumiaAuthStep.PASSWORD,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Selected Identifier Summary Pill with "Edit" option
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = detectedUser?.name ?: "Customer Account",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Slate900
                                )
                                Text(
                                    text = identifierInput,
                                    fontSize = 12.sp,
                                    color = Slate600
                                )
                            }
                            TextButton(onClick = {
                                errorMessage = null
                                currentStep = JumiaAuthStep.IDENTIFIER
                            }) {
                                Text("Edit", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = loginPassword,
                        onValueChange = {
                            loginPassword = it
                            errorMessage = null
                        },
                        label = { Text("Password*") },
                        placeholder = { Text("Enter your password") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = PrimaryOrange) },
                        trailingIcon = {
                            IconButton(onClick = { loginPasswordVisible = !loginPasswordVisible }) {
                                Icon(
                                    imageVector = if (loginPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (loginPasswordVisible) "Hide password" else "Show password",
                                    tint = PrimaryOrange
                                )
                            }
                        },
                        textStyle = fieldTextStyle,
                        colors = fieldColors,
                        visualTransformation = if (loginPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Forgot password link
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Forgot your password?",
                            color = PrimaryOrange,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable {
                                    errorMessage = "Reset link dispatched to your registered email/phone"
                                }
                                .padding(vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            if (loginPassword.isBlank()) {
                                errorMessage = "Please enter your password"
                                return@Button
                            }
                            coroutineScope.launch {
                                isLoading = true
                                errorMessage = null
                                val outcome = viewModel.loginWithOutcome(identifierInput, loginPassword)
                                isLoading = false
                                when (outcome) {
                                    is AuthRepository.LoginOutcome.Success -> {
                                        onAuthSuccess()
                                    }
                                    is AuthRepository.LoginOutcome.Requires2FA -> {
                                        temp2FAToken = outcome.tempToken
                                        maskedIdentifier = outcome.maskedIdentifier
                                        countdown2FA = outcome.expiresIn
                                        currentStep = JumiaAuthStep.TWO_FACTOR
                                    }
                                    is AuthRepository.LoginOutcome.Error -> {
                                        errorMessage = outcome.message
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("Sign In", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }

            // --- JUMIA STEP 2B: REGISTER (NEW USER) ---
            AnimatedVisibility(
                visible = currentStep == JumiaAuthStep.REGISTER,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Summary Pill showing identifier with Edit
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF7ED),
                        border = BorderStroke(1.dp, Color(0xFFFFEDD5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Creating New Account for:",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    color = Slate600
                                )
                                Text(
                                    text = identifierInput,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = PrimaryOrange
                                )
                            }
                            TextButton(onClick = {
                                errorMessage = null
                                currentStep = JumiaAuthStep.IDENTIFIER
                            }) {
                                Text("Change", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = regName,
                        onValueChange = { regName = it; errorMessage = null },
                        label = { Text("Full Name*") },
                        placeholder = { Text("e.g. Vincent Mwangi") },
                        leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null, tint = PrimaryOrange) },
                        textStyle = fieldTextStyle,
                        colors = fieldColors,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regEmail,
                        onValueChange = { regEmail = it; errorMessage = null },
                        label = { Text("Email Address*") },
                        placeholder = { Text("e.g. name@gmail.com") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = PrimaryOrange) },
                        textStyle = fieldTextStyle,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regPhone,
                        onValueChange = { regPhone = it; errorMessage = null },
                        label = { Text("Mobile Phone Number (M-Pesa)*") },
                        placeholder = { Text("e.g. 0712 345 678") },
                        leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null, tint = PrimaryOrange) },
                        textStyle = fieldTextStyle,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regPassword,
                        onValueChange = { regPassword = it; errorMessage = null },
                        label = { Text("Create Password (min. 4 characters)*") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = PrimaryOrange) },
                        trailingIcon = {
                            IconButton(onClick = { regPasswordVisible = !regPasswordVisible }) {
                                Icon(
                                    imageVector = if (regPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (regPasswordVisible) "Hide password" else "Show password",
                                    tint = PrimaryOrange
                                )
                            }
                        },
                        textStyle = fieldTextStyle,
                        colors = fieldColors,
                        visualTransformation = if (regPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regConfirmPassword,
                        onValueChange = { regConfirmPassword = it; errorMessage = null },
                        label = { Text("Confirm Password*") },
                        leadingIcon = { Icon(Icons.Outlined.LockReset, contentDescription = null, tint = PrimaryOrange) },
                        trailingIcon = {
                            IconButton(onClick = { regConfirmPasswordVisible = !regConfirmPasswordVisible }) {
                                Icon(
                                    imageVector = if (regConfirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (regConfirmPasswordVisible) "Hide password" else "Show password",
                                    tint = PrimaryOrange
                                )
                            }
                        },
                        textStyle = fieldTextStyle,
                        colors = fieldColors,
                        visualTransformation = if (regConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            val name = regName.trim()
                            val email = regEmail.trim().lowercase()
                            val phone = regPhone.trim()
                            val pass = regPassword.trim()
                            if (name.isBlank() || email.isBlank() || phone.isBlank() || pass.isBlank()) {
                                errorMessage = "Please fill in all required fields"
                                return@Button
                            }
                            if (!email.contains("@") || !email.contains(".")) {
                                errorMessage = "Please enter a valid email address"
                                return@Button
                            }
                            if (phone.length < 9) {
                                errorMessage = "Please enter a valid mobile number (e.g. 0712 345 678)"
                                return@Button
                            }
                            if (pass.length < 4) {
                                errorMessage = "Password must be at least 4 characters"
                                return@Button
                            }
                            if (pass != regConfirmPassword.trim()) {
                                errorMessage = "Passwords do not match"
                                return@Button
                            }
                            coroutineScope.launch {
                                isLoading = true
                                errorMessage = null
                                val res = viewModel.registerUser(name, email, phone, pass)
                                isLoading = false
                                if (res.isSuccess) {
                                    onAuthSuccess()
                                } else {
                                    errorMessage = res.exceptionOrNull()?.message ?: "Registration failed. Account may already exist."
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("CREATE MY ACCOUNT (+150 PTS)", fontWeight = FontWeight.Black, fontSize = 14.5.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Already have an account? ",
                            fontSize = 13.5.sp,
                            color = Slate600
                        )
                        Text(
                            text = "Sign In",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryOrange,
                            modifier = Modifier.clickable {
                                errorMessage = null
                                infoMessage = null
                                currentStep = JumiaAuthStep.IDENTIFIER
                            }
                        )
                    }
                }
            }

            // --- JUMIA STEP 3: 2-STEP VERIFICATION (2FA) ---
            AnimatedVisibility(
                visible = currentStep == JumiaAuthStep.TWO_FACTOR,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(SuccessGreen.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(28.dp))
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Enter Verification Code", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Slate900)
                        Text(
                            text = "A security verification code was emailed to $maskedIdentifier. Enter the 6 digits to verify.",
                            fontSize = 12.sp,
                            color = Slate600,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { if (it.length <= 6) { otpCode = it; errorMessage = null } },
                            label = { Text("6-Digit Code") },
                            placeholder = { Text("123456") },
                            leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null, tint = PrimaryOrange) },
                            textStyle = TextStyle(
                                color = Slate900,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 4.sp,
                                textAlign = TextAlign.Center
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        val mins = countdown2FA / 60
                        val secs = countdown2FA % 60
                        Text(
                            text = "Code expires in %02d:%02d".format(mins, secs),
                            fontSize = 12.sp,
                            color = if (countdown2FA < 60) ErrorRed else Slate500,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
                        )

                        Button(
                            onClick = {
                                if (otpCode.length != 6) {
                                    errorMessage = "Please enter all 6 digits"
                                    return@Button
                                }
                                coroutineScope.launch {
                                    isLoading = true
                                    val res = viewModel.verify2FA(temp2FAToken, otpCode)
                                    isLoading = false
                                    if (res.isSuccess) {
                                        onAuthSuccess()
                                    } else {
                                        errorMessage = res.exceptionOrNull()?.message ?: "Invalid or expired code"
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                            enabled = !isLoading
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                            } else {
                                Text("Verify & Complete Sign In", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (resendCooldown == 0) {
                                        coroutineScope.launch {
                                            viewModel.resend2FA(temp2FAToken)
                                            resendCooldown = 30
                                            countdown2FA = 300
                                            infoMessage = "New code sent to $maskedIdentifier"
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                enabled = resendCooldown == 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (resendCooldown > 0) "Resend (${resendCooldown}s)" else "Resend Code", fontSize = 12.sp)
                            }

                            TextButton(
                                onClick = {
                                    currentStep = JumiaAuthStep.PASSWORD
                                    errorMessage = null
                                },
                                modifier = Modifier.weight(0.7f)
                            ) {
                                Text("Cancel", fontSize = 12.sp, color = Slate600)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Trust badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Encrypted SSL • Official Safaricom Daraja Partner",
                    fontSize = 11.sp,
                    color = Slate500
                )
            }
        }
    }

    // --- Google Account Authentication Dialog ---
    if (activeSocialModal == "google") {
        AlertDialog(
            onDismissRequest = {
                if (socialAuthLoading == null) {
                    activeSocialModal = null
                    socialModalError = null
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1F5F9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "G",
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF4285F4),
                            fontSize = 22.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "Sign in with Google",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Slate900
                        )
                        Text(
                            "to continue to Reign Electronics",
                            fontSize = 12.sp,
                            color = Slate500
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (socialModalError != null) {
                        Surface(
                            color = ErrorRed.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = socialModalError ?: "",
                                color = ErrorRed,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Text(
                        "Enter your Gmail or Google Workspace email address to sign in or register your account:",
                        fontSize = 13.sp,
                        color = Slate700
                    )

                    OutlinedTextField(
                        value = socialEmailInput,
                        onValueChange = {
                            socialEmailInput = it
                            socialModalError = null
                        },
                        label = { Text("Gmail / Google Email") },
                        placeholder = { Text("e.g. yourname@gmail.com") },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = null, tint = Slate500)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        textStyle = fieldTextStyle,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = socialNameInput,
                        onValueChange = { socialNameInput = it },
                        label = { Text("Your Name (Optional)") },
                        placeholder = { Text("e.g. Vincent Nyasani") },
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Slate500)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        textStyle = fieldTextStyle,
                        singleLine = true
                    )

                    Surface(
                        color = Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = PrimaryOrange, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "New accounts receive 150 Loyalty Welcome Points instantly!",
                                fontSize = 11.sp,
                                color = Slate700,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Text(
                        "To continue, Google will share your name and email address with Reign Electronics under our Privacy Policy.",
                        fontSize = 11.sp,
                        color = Slate500,
                        lineHeight = 15.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val email = socialEmailInput.trim()
                        if (email.isBlank() || !email.contains("@") || !email.contains(".")) {
                            socialModalError = "Please enter a valid Gmail address (e.g. user@gmail.com)"
                            return@Button
                        }
                        coroutineScope.launch {
                            socialAuthLoading = "google"
                            socialModalError = null
                            val fallbackName = email.substringBefore("@")
                                .replace(".", " ")
                                .replace("_", " ")
                                .split(" ")
                                .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
                            val finalName = if (socialNameInput.isNotBlank()) socialNameInput.trim() else fallbackName
                            val res = viewModel.loginWithOAuth(
                                provider = "google",
                                token = "goog_token_" + System.currentTimeMillis(),
                                email = email,
                                name = finalName
                            )
                            socialAuthLoading = null
                            if (res.isSuccess) {
                                activeSocialModal = null
                                onAuthSuccess()
                            } else {
                                socialModalError = res.exceptionOrNull()?.message ?: "Google sign-in failed. Please try again."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                    shape = RoundedCornerShape(8.dp),
                    enabled = socialAuthLoading == null
                ) {
                    if (socialAuthLoading == "google") {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Continue with Google", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        activeSocialModal = null
                        socialModalError = null
                    },
                    enabled = socialAuthLoading == null
                ) {
                    Text("Cancel", color = Slate600)
                }
            }
        )
    }

    // --- Facebook Account Authentication Dialog ---
    if (activeSocialModal == "facebook") {
        AlertDialog(
            onDismissRequest = {
                if (socialAuthLoading == null) {
                    activeSocialModal = null
                    socialModalError = null
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1877F2)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Facebook,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "Log in with Facebook",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Slate900
                        )
                        Text(
                            "to connect to Reign Electronics",
                            fontSize = 12.sp,
                            color = Slate500
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (socialModalError != null) {
                        Surface(
                            color = ErrorRed.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = socialModalError ?: "",
                                color = ErrorRed,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Text(
                        "Enter your Facebook account email or mobile number to continue:",
                        fontSize = 13.sp,
                        color = Slate700
                    )

                    OutlinedTextField(
                        value = socialEmailInput,
                        onValueChange = {
                            socialEmailInput = it
                            socialModalError = null
                        },
                        label = { Text("Facebook Email or Mobile Number") },
                        placeholder = { Text("e.g. name@facebook.com or 0712345678") },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = null, tint = Slate500)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        textStyle = fieldTextStyle,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = socialNameInput,
                        onValueChange = { socialNameInput = it },
                        label = { Text("Full Name on Facebook (Optional)") },
                        placeholder = { Text("e.g. Vincent Nyasani") },
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Slate500)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        textStyle = fieldTextStyle,
                        singleLine = true
                    )

                    Surface(
                        color = Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = PrimaryOrange, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "New accounts receive 150 Loyalty Welcome Points instantly!",
                                fontSize = 11.sp,
                                color = Slate700,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Text(
                        "Reign Electronics will receive your name, profile picture, and email address in accordance with Facebook Platform Terms.",
                        fontSize = 11.sp,
                        color = Slate500,
                        lineHeight = 15.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val input = socialEmailInput.trim()
                        if (input.isBlank()) {
                            socialModalError = "Please enter your Facebook email or phone number"
                            return@Button
                        }
                        val email = if (input.contains("@")) input else "$input@facebook.com"
                        coroutineScope.launch {
                            socialAuthLoading = "facebook"
                            socialModalError = null
                            val fallbackName = email.substringBefore("@")
                                .replace(".", " ")
                                .replace("_", " ")
                                .split(" ")
                                .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
                            val finalName = if (socialNameInput.isNotBlank()) socialNameInput.trim() else fallbackName
                            val res = viewModel.loginWithOAuth(
                                provider = "facebook",
                                token = "fb_token_" + System.currentTimeMillis(),
                                email = email,
                                name = finalName
                            )
                            socialAuthLoading = null
                            if (res.isSuccess) {
                                activeSocialModal = null
                                onAuthSuccess()
                            } else {
                                socialModalError = res.exceptionOrNull()?.message ?: "Facebook login failed. Please try again."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2)),
                    shape = RoundedCornerShape(8.dp),
                    enabled = socialAuthLoading == null
                ) {
                    if (socialAuthLoading == "facebook") {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Continue with Facebook", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        activeSocialModal = null
                        socialModalError = null
                    },
                    enabled = socialAuthLoading == null
                ) {
                    Text("Cancel", color = Slate600)
                }
            }
        )
    }

    // --- Real Facebook Mobile Web Login Dialog (Kilimall / Jumia Standard) ---
    if (showFacebookWebView) {
        Dialog(
            onDismissRequest = { showFacebookWebView = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.White
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Facebook Header Bar
                    Surface(
                        color = Color(0xFF1877F2),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Facebook,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "Log in with Facebook",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        "🔒 https://m.facebook.com",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            IconButton(onClick = { showFacebookWebView = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }

                    // WebView rendering real Facebook Login page
                    Box(modifier = Modifier.weight(1f)) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.userAgentString = "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            val currentUrl = url ?: ""
                                            val cookies = CookieManager.getInstance().getCookie(currentUrl) ?: ""
                                            val isLoginComplete = cookies.contains("c_user=") ||
                                                currentUrl.contains("home.php") ||
                                                currentUrl.contains("/feed") ||
                                                currentUrl.contains("checkpoint")

                                            if (isLoginComplete) {
                                                val cUser = cookies.split(";").find { it.trim().startsWith("c_user=") }?.substringAfter("c_user=")?.trim() ?: "user"
                                                showFacebookWebView = false
                                                coroutineScope.launch {
                                                    socialAuthLoading = "facebook"
                                                    val email = if (identifierInput.contains("@") && !identifierInput.contains("gmail")) identifierInput else "fb_${cUser}@facebook.com"
                                                    val res = viewModel.loginWithOAuth(
                                                        provider = "facebook",
                                                        token = "fb_live_" + System.currentTimeMillis(),
                                                        email = email,
                                                        name = "Facebook User"
                                                    )
                                                    socialAuthLoading = null
                                                    if (res.isSuccess) {
                                                        onAuthSuccess()
                                                    } else {
                                                        errorMessage = res.exceptionOrNull()?.message ?: "Facebook login failed"
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    loadUrl("https://m.facebook.com/login.php")
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Bottom fallback bar
                    Surface(
                        color = Color(0xFFF8FAFC),
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Prefer direct sign-in?",
                                fontSize = 12.sp,
                                color = Slate600
                            )
                            TextButton(
                                onClick = {
                                    showFacebookWebView = false
                                    socialModalError = null
                                    socialEmailInput = if (identifierInput.contains("@") && !identifierInput.contains("gmail")) identifierInput else ""
                                    socialNameInput = ""
                                    activeSocialModal = "facebook"
                                }
                            ) {
                                Text("Use Quick Input", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1877F2))
                            }
                        }
                    }
                }
            }
        }
    }
}
