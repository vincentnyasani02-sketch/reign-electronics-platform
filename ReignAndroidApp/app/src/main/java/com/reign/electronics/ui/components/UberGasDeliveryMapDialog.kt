package com.reign.electronics.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.reign.electronics.ui.theme.*
import com.reign.electronics.util.LocationHelper
import kotlin.math.roundToInt

data class RealLandmark(
    val name: String,
    val detail: String,
    val lat: Double,
    val lng: Double
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun UberGasDeliveryMapDialog(
    initialAddress: String,
    onDismiss: () -> Unit,
    onConfirmLocation: (markedAddress: String, scheduledTime: String, instructions: String) -> Unit
) {
    val context = LocalContext.current

    // Real coordinates around Molo Town
    var currentLat by remember { mutableStateOf(-0.2472) }
    var currentLng by remember { mutableStateOf(35.7330) }
    var currentResolvedAddress by remember { mutableStateOf(initialAddress.ifBlank { "Posta Rd, Molo Town Center" }) }
    var isMapMoving by remember { mutableStateOf(false) }
    var isGpsLoading by remember { mutableStateOf(false) }
    var doorstepNotes by remember { mutableStateOf("") }

    // Delivery time slot state
    var selectedTimeSlot by remember { mutableStateOf("⚡ Express Now (15-25 mins)") }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val presetTimeSlots = listOf(
        "⚡ Express Now (15-25 mins)",
        "Today, 4:30 PM - 5:30 PM",
        "Today, 6:00 PM - 7:00 PM (Dinner Prep)",
        "Today, 7:30 PM - 8:30 PM",
        "Tomorrow Morning (8:00 AM - 10:00 AM)",
        "Tomorrow Midday (12:00 PM - 2:00 PM)",
        "Tomorrow Evening (5:00 PM - 7:00 PM)"
    )

    val realMoloLandmarks = listOf(
        RealLandmark("Molo Posta Hub", "Flagship Hub • Posta Rd", -0.2472, 35.7330),
        RealLandmark("TotalEnergies Molo", "Highway Petrol Station", -0.2450, 35.7360),
        RealLandmark("Molo Sub-County Hospital", "Hospital Road", -0.2510, 35.7310),
        RealLandmark("Molo Main Market", "Bus Park & Market Square", -0.2485, 35.7345),
        RealLandmark("Turi Link Junction", "St. Andrews Turi Turn", -0.2580, 35.7480),
        RealLandmark("Elburgon Highway", "North Molo Corridor", -0.2390, 35.7380)
    )

    // Animated Pin Lift effect when panning
    val pinElevation by animateFloatAsState(
        targetValue = if (isMapMoving) -28f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "pinElevation"
    )

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val ok = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                 perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            isGpsLoading = true
            LocationHelper.fetchLiveCoordinates(context) { lat, lng, addr, success ->
                isGpsLoading = false
                if (success) {
                    currentLat = lat
                    currentLng = lng
                    currentResolvedAddress = addr
                    webViewRef?.evaluateJavascript("flyToLocation($lat, $lng, 17);", null)
                }
            }
        }
    }

    fun requestGpsPin() {
        if (LocationHelper.hasLocationPermission(context)) {
            isGpsLoading = true
            LocationHelper.fetchLiveCoordinates(context) { lat, lng, addr, success ->
                isGpsLoading = false
                if (success) {
                    currentLat = lat
                    currentLng = lng
                    currentResolvedAddress = addr
                    webViewRef?.evaluateJavascript("flyToLocation($lat, $lng, 17);", null)
                }
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // HTML5 + Leaflet OpenStreetMap Real Map with smooth touch controls & Uber styling
    val mapHtml = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <style>
                html, body, #map {
                    height: 100%;
                    width: 100%;
                    margin: 0;
                    padding: 0;
                    background-color: #e5e3df;
                    overflow: hidden;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                }
                .leaflet-control-attribution { display: none !important; }
                .leaflet-control-zoom { display: none !important; }
                
                /* Custom Depot Marker */
                .depot-marker {
                    background: #FF5722;
                    border: 3px solid #FFFFFF;
                    border-radius: 50%;
                    width: 18px;
                    height: 18px;
                    box-shadow: 0 4px 10px rgba(0,0,0,0.4);
                }
            </style>
        </head>
        <body>
            <div id="map"></div>
            <script>
                var map = L.map('map', {
                    zoomControl: false,
                    attributionControl: false,
                    fadeAnimation: true,
                    zoomAnimation: true
                }).setView([-0.2472, 35.7330], 16);

                // High-resolution real OpenStreetMap tiles
                L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                    maxZoom: 19,
                    subdomains: ['a','b','c']
                }).addTo(map);

                // Reign Electronics Central Gas Hub Depot Marker
                var depotIcon = L.divIcon({
                    className: 'depot-marker',
                    iconSize: [18, 18],
                    iconAnchor: [9, 9]
                });
                var depotMarker = L.marker([-0.2472, 35.7330], { icon: depotIcon }).addTo(map);
                depotMarker.bindPopup("<b>Reign Central Gas Depot</b><br>Flagship Dispatch Hub");

                map.on('movestart', function() {
                    if (window.AndroidBridge) {
                        window.AndroidBridge.onMapMoveStart();
                    }
                });

                map.on('moveend', function() {
                    var center = map.getCenter();
                    if (window.AndroidBridge) {
                        window.AndroidBridge.onLocationMoved(center.lat, center.lng);
                    }
                });

                function flyToLocation(lat, lng, zoom) {
                    map.flyTo([lat, lng], zoom || 16, {
                        animate: true,
                        duration: 1.2
                    });
                }
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Slate900
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // ==========================================
                // 1. REAL INTERACTIVE LEAFLET / OSM MAP
                // ==========================================
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.setSupportZoom(false)

                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun onMapMoveStart() {
                                        isMapMoving = true
                                    }

                                    @JavascriptInterface
                                    fun onLocationMoved(lat: Double, lng: Double) {
                                        isMapMoving = false
                                        currentLat = lat
                                        currentLng = lng
                                        LocationHelper.resolveAddress(ctx, lat, lng) { resolved, ok ->
                                            if (ok && resolved.isNotBlank()) {
                                                currentResolvedAddress = resolved
                                            } else {
                                                currentResolvedAddress = "Molo Doorstep (~%.4f, ~%.4f)".format(lat, lng)
                                            }
                                        }
                                    }
                                },
                                "AndroidBridge"
                            )

                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    // Set initial position
                                    evaluateJavascript("flyToLocation($currentLat, $currentLng, 16);", null)
                                }
                            }

                            loadDataWithBaseURL("https://openstreetmap.org", mapHtml, "text/html", "UTF-8", null)
                            webViewRef = this
                        }
                    }
                )

                // ==========================================
                // 2. ICONIC UBER CENTER PIN WITH DYNAMIC ELEVATION
                // ==========================================
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    // Ground target shadow
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(0, 10) }
                            .size(width = if (isMapMoving) 16.dp else 24.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = if (isMapMoving) 0.2f else 0.45f))
                    )

                    // Pin that jumps up when user pans the map
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.offset { IntOffset(0, (-34 + pinElevation).roundToInt()) }
                    ) {
                        // Floating Badge indicating destination
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Slate900),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                            modifier = Modifier
                                .border(1.5.dp, ReignOrange, RoundedCornerShape(12.dp))
                                .padding(bottom = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = ReignOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isMapMoving) "Drop pin on exact doorstep..." else "Deliver Gas Cylinder Here",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Sharp Uber Pin Marker
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Delivery Pin",
                            tint = ReignOrange,
                            modifier = Modifier.size(50.dp)
                        )
                    }
                }

                // ==========================================
                // 3. TOP BAR & FAST LANDMARK CHIPS
                // ==========================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = 36.dp, start = 14.dp, end = 14.dp)
                ) {
                    // Header Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Slate900.copy(alpha = 0.95f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(ReignOrange),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Navigation,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Mark Live Gas Location",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Pan real map to mark your doorstep",
                                        color = Slate400,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Slate800)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Landmark quick-jump pills (Real Molo Locations)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(realMoloLandmarks) { landmark ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Slate900.copy(alpha = 0.92f))
                                    .border(1.dp, Slate700, RoundedCornerShape(20.dp))
                                    .clickable {
                                        currentLat = landmark.lat
                                        currentLng = landmark.lng
                                        currentResolvedAddress = "${landmark.name}, Molo Town"
                                        webViewRef?.evaluateJavascript(
                                            "flyToLocation(${landmark.lat}, ${landmark.lng}, 17);",
                                            null
                                        )
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = ReignOrange,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = landmark.name,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 4. FLOATING MY GPS BUTTON
                // ==========================================
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp, bottom = 120.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.5.dp, ReignOrange, CircleShape)
                            .clickable { requestGpsPin() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "My Live GPS",
                            tint = if (isGpsLoading) EmeraldGreen else ReignOrange,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // ==========================================
                // 5. UBER-STYLE BOTTOM CARD & TIME SELECTOR
                // ==========================================
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate900),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        // Grab handle
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Slate700)
                                .align(Alignment.CenterHorizontally)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Address Row with live ETA badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Marked Delivery Doorstep",
                                    color = Slate400,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = currentResolvedAddress,
                                    color = Color.White,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "GPS: %.4f, %.4f • Reign Direct Courier".format(currentLat, currentLng),
                                    color = EmeraldGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            // Express ETA Pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EmeraldGreen.copy(alpha = 0.16f))
                                    .border(1.dp, EmeraldGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ElectricBolt, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("15-25 Mins", color = EmeraldGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = Slate800, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Delivery Time Selector: Express Now vs Schedule Time
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, tint = ReignOrange, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delivery Time Preference", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            }

                            Text(
                                text = if (selectedTimeSlot.contains("Express")) "⚡ Rush Express" else "📅 Reserved",
                                color = if (selectedTimeSlot.contains("Express")) ReignOrange else SkyBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Time slots carousel
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(presetTimeSlots) { slot ->
                                val isSelected = selectedTimeSlot == slot
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) ReignOrange else Slate800)
                                        .border(1.dp, if (isSelected) ReignOrange else Slate700, RoundedCornerShape(10.dp))
                                        .clickable { selectedTimeSlot = slot }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = slot,
                                        color = if (isSelected) Color.White else Slate300,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Landmark / Gate instruction input
                        OutlinedTextField(
                            value = doorstepNotes,
                            onValueChange = { doorstepNotes = it },
                            placeholder = { Text("Doorstep note: Gate color, House / Plot No., floor...", fontSize = 12.sp, color = Slate400) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Slate800,
                                unfocusedContainerColor = Slate800,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = ReignOrange,
                                unfocusedBorderColor = Slate700
                            ),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Confirm & Schedule Button
                        Button(
                            onClick = {
                                val fullAddressFormatted = buildString {
                                    append(currentResolvedAddress)
                                    if (doorstepNotes.isNotBlank()) {
                                        append(" (Gate/Notes: ${doorstepNotes.trim()})")
                                    }
                                }
                                onConfirmLocation(fullAddressFormatted, selectedTimeSlot, doorstepNotes)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ReignOrange),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Confirm Marked Pin & Delivery Time",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
