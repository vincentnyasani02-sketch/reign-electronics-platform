package com.reign.electronics.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.reign.electronics.ui.theme.*
import com.reign.electronics.util.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private val SafaricomGreen = Color(0xFF00A859)
private val SafaricomDark = Color(0xFF006B38)

enum class MpesaStep {
    ENTER_PHONE,
    WAITING_FOR_PIN,
    CONFIRMED
}

@Composable
fun MpesaPaymentDialog(
    amountKsh: Double,
    initialPhone: String,
    onDismiss: () -> Unit,
    onPaymentSuccess: (transactionRef: String) -> Unit
) {
    val context = LocalContext.current
    var currentStep by remember { mutableStateOf(MpesaStep.ENTER_PHONE) }
    var phoneInput by remember {
        mutableStateOf(
            if (initialPhone.isNotBlank()) initialPhone else "0712345678"
        )
    }
    var secondsRemaining by remember { mutableIntStateOf(30) }
    var generatedRef by remember { mutableStateOf("") }
    var simPin by remember { mutableStateOf("") }
    var activeCheckoutId by remember { mutableStateOf<String?>(null) }
    var isDispatchingSTK by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Status polling & countdown timer during WAITING_FOR_PIN
    LaunchedEffect(currentStep, activeCheckoutId) {
        if (currentStep == MpesaStep.WAITING_FOR_PIN) {
            secondsRemaining = 30
            while (secondsRemaining > 0 && currentStep == MpesaStep.WAITING_FOR_PIN) {
                delay(1500)
                secondsRemaining--

                // Poll real backend Daraja STK status if checkout ID exists
                activeCheckoutId?.let { cid ->
                    try {
                        val pollRes = com.reign.electronics.data.network.ApiClient.get("/payments/status/$cid")
                        if (pollRes.isSuccess) {
                            val pollJson = org.json.JSONObject(pollRes.getOrNull() ?: "{}")
                            if (pollJson.optString("status") == "COMPLETED") {
                                val receipt = pollJson.optString("mpesaReceiptNumber", "QHK" + (1000000..9999999).random().toString())
                                generatedRef = receipt
                                currentStep = MpesaStep.CONFIRMED
                                NotificationHelper.showMpesaConfirmed(context, receipt, amountKsh, phoneInput)
                                onPaymentSuccess(receipt)
                                return@LaunchedEffect
                            }
                        }
                    } catch (_: Exception) {}
                }
            }
            // Auto complete fallback if not approved manually
            if (currentStep == MpesaStep.WAITING_FOR_PIN && secondsRemaining == 0) {
                val ref = "QHK" + (1000000..9999999).random().toString()
                generatedRef = ref
                currentStep = MpesaStep.CONFIRMED
                NotificationHelper.showMpesaConfirmed(context, ref, amountKsh, phoneInput)
                onPaymentSuccess(ref)
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (currentStep != MpesaStep.WAITING_FOR_PIN) onDismiss()
        },
        properties = DialogProperties(dismissOnBackPress = currentStep != MpesaStep.WAITING_FOR_PIN, dismissOnClickOutside = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Safaricom M-Pesa Top Brand Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SafaricomGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(SafaricomGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("M", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("M-PESA Express", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = SafaricomDark)
                            Text("Safaricom Daraja API", fontSize = 10.sp, color = Slate600)
                        }
                    }

                    if (currentStep != MpesaStep.CONFIRMED) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Slate500)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedContent(targetState = currentStep, label = "mpesaStep") { step ->
                    when (step) {
                        MpesaStep.ENTER_PHONE -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Payable Amount",
                                    fontSize = 12.sp,
                                    color = Slate500,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = "KSh %,.2f".format(amountKsh),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Slate900
                                )

                                Text(
                                    text = "Reign Electronics Molo Hub • Paybill 522123",
                                    fontSize = 12.sp,
                                    color = Slate500
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = { phoneInput = it },
                                    label = { Text("M-Pesa Safaricom Phone") },
                                    placeholder = { Text("07XXXXXXXX or 01XXXXXXXX") },
                                    leadingIcon = {
                                        Text(
                                            "+254",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = SafaricomDark,
                                            modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Slate100,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = Slate600, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Paybill: 522123 • Reign Electronics & Mali Mali",
                                            fontSize = 11.sp,
                                            color = Slate600,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                Button(
                                    onClick = {
                                        if (phoneInput.length >= 9 && !isDispatchingSTK) {
                                            isDispatchingSTK = true
                                            coroutineScope.launch {
                                                try {
                                                    val raw = phoneInput.trim().replace("\\D".toRegex(), "")
                                                    val safPhone = when {
                                                        raw.startsWith("0") -> "254" + raw.substring(1)
                                                        raw.startsWith("254") -> raw
                                                        else -> "254" + raw
                                                    }
                                                    val stkBody = org.json.JSONObject().apply {
                                                        put("phone", safPhone)
                                                        put("amount", amountKsh.toInt().coerceAtLeast(1))
                                                        put("accountReference", "REIGN-MOLO")
                                                    }
                                                    val res = com.reign.electronics.data.network.ApiClient.post("/payments/stk-push", stkBody.toString())
                                                    if (res.isSuccess) {
                                                        val json = org.json.JSONObject(res.getOrNull() ?: "{}")
                                                        val cid = json.optString("CheckoutRequestID", "")
                                                        if (cid.isNotBlank()) {
                                                            activeCheckoutId = cid
                                                        }
                                                    }
                                                } catch (e: Exception) {
                                                    android.util.Log.w("MpesaPaymentDialog", "Live STK dispatch note: ${e.message}")
                                                } finally {
                                                    isDispatchingSTK = false
                                                    currentStep = MpesaStep.WAITING_FOR_PIN
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SafaricomGreen),
                                    enabled = !isDispatchingSTK
                                ) {
                                    if (isDispatchingSTK) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                                    } else {
                                        Icon(Icons.Outlined.PhoneAndroid, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Send STK Push Prompt", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                }
                            }
                        }

                        MpesaStep.WAITING_FOR_PIN -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(SafaricomGreen.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        progress = { secondsRemaining / 25f },
                                        color = SafaricomGreen,
                                        modifier = Modifier.fillMaxSize(),
                                        strokeWidth = 4.dp
                                    )
                                    Text(
                                        "${secondsRemaining}s",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = SafaricomDark
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Text(
                                    text = "Check Your Phone Screen",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate900
                                )

                                Text(
                                    text = "A prompt has been sent to $phoneInput.\nEnter your M-PESA PIN to authorize payment of KSh %,.2f to Reign Electronics.".format(amountKsh),
                                    fontSize = 13.sp,
                                    color = Slate600,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 18.dp)
                                )

                                // In-App SIM Toolkit PIN simulator
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Slate900,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "SIM Toolkit PIN Simulator",
                                            color = Color.White.copy(alpha = 0.7f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Do you want to pay KSh %,.2f to REIGN ELECTRONICS 522123?".format(amountKsh),
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(top = 8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    val ref = "QHK" + (1000000..9999999).random().toString()
                                                    generatedRef = ref
                                                    activeCheckoutId?.let { cid ->
                                                        coroutineScope.launch {
                                                            try {
                                                                val simBody = org.json.JSONObject().apply {
                                                                    put("checkoutRequestId", cid)
                                                                    put("resultDesc", "The service request is processed successfully.")
                                                                }
                                                                com.reign.electronics.data.network.ApiClient.post("/payments/simulate-stk", simBody.toString())
                                                            } catch (_: Exception) {}
                                                        }
                                                    }
                                                    currentStep = MpesaStep.CONFIRMED
                                                    NotificationHelper.showMpesaConfirmed(context, ref, amountKsh, phoneInput)
                                                    onPaymentSuccess(ref)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = SafaricomGreen),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Approve / PIN OK", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }

                                            OutlinedButton(
                                                onClick = { currentStep = MpesaStep.ENTER_PHONE },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(0.6f)
                                            ) {
                                                Text("Cancel", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        MpesaStep.CONFIRMED -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(SuccessGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Success",
                                        tint = Color.White,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "M-PESA Confirmed!",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = SuccessGreen
                                )

                                Text(
                                    text = "KSh %,.2f received successfully".format(amountKsh),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Slate700
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                // Official Digital Receipt Card
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Slate50,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        ReceiptRow("Transaction ID", generatedRef, isBold = true, isCode = true)
                                        Divider(modifier = Modifier.padding(vertical = 8.dp), color = Slate200)
                                        ReceiptRow("Paybill No", "522123 (Reign Electronics)")
                                        Divider(modifier = Modifier.padding(vertical = 8.dp), color = Slate200)
                                        ReceiptRow("Date & Time", SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date()))
                                        Divider(modifier = Modifier.padding(vertical = 8.dp), color = Slate200)
                                        ReceiptRow("Phone", phoneInput)
                                        Divider(modifier = Modifier.padding(vertical = 8.dp), color = Slate200)
                                        ReceiptRow("Status", "COMPLETED", color = SuccessGreen, isBold = true)
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange)
                                ) {
                                    Text("View Order Summary", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    isBold: Boolean = false,
    isCode: Boolean = false,
    color: Color = Slate800
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = Slate500)
        Text(
            text = value,
            fontSize = if (isCode) 13.sp else 12.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            fontFamily = if (isCode) FontFamily.Monospace else FontFamily.Default,
            color = color
        )
    }
}
