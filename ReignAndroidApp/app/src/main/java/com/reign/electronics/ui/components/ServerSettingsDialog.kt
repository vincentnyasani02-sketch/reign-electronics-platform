package com.reign.electronics.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reign.electronics.data.network.ApiClient
import com.reign.electronics.ui.theme.*
import com.reign.electronics.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun ServerSettingsDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeUrl by ApiClient.activeBaseUrlFlow.collectAsState()

    var inputUrl by remember { mutableStateOf(activeUrl) }
    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(JumiaOrangeLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = JumiaOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Backend Server Connection",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Slate900
                    )
                    Text(
                        text = "Configure Cloud Host / Local Wi-Fi API",
                        fontSize = 11.5.sp,
                        color = Slate500
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Active Server Endpoint:",
                    fontSize = 11.5.sp,
                    color = Slate600,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Text(
                        text = activeUrl,
                        fontSize = 11.5.sp,
                        color = Slate900,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Quick Presets:",
                    fontSize = 11.5.sp,
                    color = Slate600,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetChip(
                        title = "Cloud Host",
                        url = ApiClient.CLOUD_HOST_DEFAULT_URL,
                        isSelected = inputUrl == ApiClient.CLOUD_HOST_DEFAULT_URL,
                        onClick = {
                            inputUrl = ApiClient.CLOUD_HOST_DEFAULT_URL
                            testResult = null
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                    PresetChip(
                        title = "Local Wi-Fi",
                        url = ApiClient.LAN_URL,
                        isSelected = inputUrl == ApiClient.LAN_URL,
                        onClick = {
                            inputUrl = ApiClient.LAN_URL
                            testResult = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PresetChip(
                        title = "Emulator",
                        url = ApiClient.EMULATOR_URL,
                        isSelected = inputUrl == ApiClient.EMULATOR_URL,
                        onClick = {
                            inputUrl = ApiClient.EMULATOR_URL
                            testResult = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Server URL / Cloud Host HTTPS Domain:",
                    fontSize = 11.5.sp,
                    color = Slate600,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = inputUrl,
                    onValueChange = {
                        inputUrl = it
                        testResult = null
                    },
                    placeholder = { Text("e.g. https://xxxx.trycloudflare.com", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = JumiaOrange,
                        unfocusedBorderColor = Color(0xFFDDDDDD)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Test Connection Button
                OutlinedButton(
                    onClick = {
                        if (isTesting || inputUrl.isBlank()) return@OutlinedButton
                        isTesting = true
                        testResult = null
                        scope.launch {
                            val result = ApiClient.testConnection(inputUrl)
                            isTesting = false
                            testResult = result
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate800),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCCCCCC))
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = JumiaOrange)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Testing ping...", fontSize = 11.5.sp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("TEST CONNECTION", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Test Result Feedback
                testResult?.let { (success, message) ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (success) Color(0xFFECFDF5) else Color(0xFFFEF2F2))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (success) Icons.Default.CheckCircle else Icons.Default.Error,
                            contentDescription = null,
                            tint = if (success) EmeraldGreen else JumiaRed,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = message,
                            fontSize = 11.sp,
                            color = if (success) Color(0xFF065F46) else Color(0xFF991B1B),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (inputUrl.isNotBlank()) {
                        ApiClient.setBaseUrl(context, inputUrl)
                        viewModel.syncAll(showFeedback = true)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = JumiaOrange),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("SAVE & CONNECT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Slate600, fontSize = 12.sp)
            }
        }
    )
}

@Composable
private fun PresetChip(
    title: String,
    url: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .border(
                1.dp,
                if (isSelected) JumiaOrange else Color(0xFFDDDDDD),
                RoundedCornerShape(6.dp)
            )
            .background(if (isSelected) JumiaOrangeLight else Color.White)
            .clickable { onClick() }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) JumiaOrange else Slate700
        )
    }
}
