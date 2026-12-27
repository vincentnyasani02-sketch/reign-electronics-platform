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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.reign.electronics.ui.theme.*
import com.reign.electronics.util.LocationHelper
import com.reign.electronics.util.MapSearchResult
import kotlin.math.roundToInt

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun UberGasDeliveryMapDialog(
    initialAddress: String,
    onDismiss: () -> Unit,
    onConfirmLocation: (markedAddress: String, scheduledTime: String, instructions: String) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Real coordinates centered on Molo Town Center
    var currentLat by remember { mutableStateOf(-0.2472) }
    var currentLng by remember { mutableStateOf(35.7330) }
    var currentResolvedAddress by remember { mutableStateOf(initialAddress.ifBlank { "Posta Rd, Molo Town Center" }) }
    var isMapMoving by remember { mutableStateOf(false) }
    var isGpsLoading by remember { mutableStateOf(false) }
    var isAddressResolving by remember { mutableStateOf(false) }
    var doorstepNotes by remember { mutableStateOf("") }

    // Search query state
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<MapSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var showSearchResults by remember { mutableStateOf(false) }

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

    // Animated Pin Lift effect when panning
    val pinElevation by animateFloatAsState(
        targetValue = if (isMapMoving) -26f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
        label = "pinElevation"
    )

    fun flyTo(lat: Double, lng: Double, zoom: Int = 17) {
        currentLat = lat
        currentLng = lng
        webViewRef?.evaluateJavascript("flyToLocation($lat, $lng, $zoom);", null)
    }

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
                    flyTo(lat, lng, 18)
                    webViewRef?.evaluateJavascript("showUserGps($lat, $lng);", null)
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
                    flyTo(lat, lng, 18)
                    webViewRef?.evaluateJavascript("showUserGps($lat, $lng);", null)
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

    // HTML5 + Leaflet OpenStreetMap Real Map with smooth touch controls, tap-to-pin & precision crosshairs
    val mapHtml = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <style>
                html, body, #map {
                    height: 100%;
                    width: 100%;
                    margin: 0;
                    padding: 0;
                    background-color: #f2efe9;
                    overflow: hidden;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                }
                .leaflet-control-attribution { display: none !important; }
                .leaflet-control-zoom { display: none !important; }
                
                /* Hub Depot Marker */
                .depot-marker {
                    background: #FF5722;
                    border: 3px solid #FFFFFF;
                    border-radius: 50%;
                    width: 18px;
                    height: 18px;
                    box-shadow: 0 4px 10px rgba(0,0,0,0.4);
                }

                /* User GPS Pulse */
                .user-gps-pulse {
                    background: #0066FF;
                    border: 3px solid #FFFFFF;
                    border-radius: 50%;
                    width: 16px;
                    height: 16px;
                    box-shadow: 0 0 0 6px rgba(0, 102, 255, 0.25);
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
                    zoomAnimation: true,
                    doubleClickZoom: true,
                    touchZoom: true
                }).setView([-0.2472, 35.7330], 16);

                // High-resolution OpenStreetMap tiles
                L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                    maxZoom: 19,
                    subdomains: ['a','b','c']
                }).addTo(map);

                // Central Gas Depot Marker
                var depotIcon = L.divIcon({
                    className: 'depot-marker',
                    iconSize: [18, 18],
                    iconAnchor: [9, 9]
                });
                var depotMarker = L.marker([-0.2472, 35.7330], { icon: depotIcon }).addTo(map);
                depotMarker.bindPopup("<b>Reign Flagship Gas Depot</b><br>Fast Dispatch Center");

                var userGpsMarker = null;

                // 1. Move Start Event
                map.on('movestart', function() {
                    if (window.AndroidBridge) {
                        window.AndroidBridge.onMapMoveStart();
                    }
                });

                // 2. Move End Event (Pin drops on center)
                map.on('moveend', function() {
                    var center = map.getCenter();
                    if (window.AndroidBridge) {
                        window.AndroidBridge.onLocationMoved(center.lat, center.lng);
                    }
                });

                // 3. TAP ANYWHERE ON MAP TO CENTER PIN IMMEDIATELY
                map.on('click', function(e) {
                    map.panTo(e.latlng, {
                        animate: true,
                        duration: 0.4
                    });
                });

                function flyToLocation(lat, lng, zoom) {
                    map.flyTo([lat, lng], zoom || 17, {
                        animate: true,
                        duration: 1.0
                    });
                }

                function showUserGps(lat, lng) {
                    if (userGpsMarker) {
                        map.removeLayer(userGpsMarker);
                    }
                    var gpsIcon = L.divIcon({
                        className: 'user-gps-pulse',
                        iconSize: [16, 16],
                        iconAnchor: [8, 8]
                    });
                    userGpsMarker = L.marker([lat, lng], { icon: gpsIcon }).addTo(map);
                }

                function zoomIn() { map.zoomIn(); }
                function zoomOut() { map.zoomOut(); }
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
                            settings.setSupportZoom(true)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false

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
                                        isAddressResolving = true
                                        LocationHelper.resolveAddress(ctx, lat, lng) { resolved, _ ->
                                            isAddressResolving = false
                                            currentResolvedAddress = resolved
                                        }
                                    }
                                },
                                "AndroidBridge"
                            )

                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    evaluateJavascript("flyToLocation($currentLat, $currentLng, 16);", null)
                                }
                            }

                            loadDataWithBaseURL("https://openstreetmap.org", mapHtml, "text/html", "UTF-8", null)
                            webViewRef = this
                        }
                    }
                )

                // ==========================================
                // 2. MATHEMATICALLY EXACT CENTER RETICLE & PIN
                // ==========================================
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    // Precision Ground Reticle at exact center (0, 0)
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.85f))
                            .border(2.5.dp, ReignOrange, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ReignOrange)
                        )
                    }

                    // Floating Delivery Pin positioned with bottom tip right at (0, 0)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset {
                                // Pin icon is 48dp. Column's bottom tip meets center at 0, with animated lift
                                val baseOffsetPx = with(density) { (-48.dp).toPx() }
                                IntOffset(0, (baseOffsetPx + pinElevation).roundToInt())
                            }
                    ) {
                        // Floating Badge indicating destination
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Slate900.copy(alpha = 0.95f)),
                            shape = RoundedCornerShape(10.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                            modifier = Modifier
                                .border(1.5.dp, ReignOrange, RoundedCornerShape(10.dp))
                                .padding(bottom = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = ReignOrange,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isMapMoving) "Drop pin on exact doorstep..." else "Deliver Here",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Sharp Location Pin Marker
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Delivery Pin",
                            tint = ReignOrange,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                // ==========================================
                // 3. TOP SEARCH BAR & FAST LANDMARK PILLS
                // ==========================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = 28.dp, start = 12.dp, end = 12.dp)
                ) {
                    // Header / Search Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Slate900.copy(alpha = 0.96f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Slate700)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(ReignOrange),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { query ->
                                        searchQuery = query
                                        if (query.isNotBlank()) {
                                            isSearching = true
                                            showSearchResults = true
                                            LocationHelper.searchLocations(query) { list ->
                                                isSearching = false
                                                searchResults = list
                                            }
                                        } else {
                                            showSearchResults = false
                                            searchResults = emptyList()
                                        }
                                    },
                                    placeholder = { Text("Search estate, street, or town...", fontSize = 12.5.sp, color = Slate400) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(Icons.Default.Search, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp))
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = {
                                                searchQuery = ""
                                                showSearchResults = false
                                            }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = Slate400, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Slate800,
                                        unfocusedContainerColor = Slate800,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = ReignOrange,
                                        unfocusedBorderColor = Slate700
                                    )
                                )

                                Spacer(modifier = Modifier.width(6.dp))

                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Slate800)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }

                            // Live Search Autocomplete Dropdown
                            if (showSearchResults && searchResults.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Slate800),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
                                ) {
                                    LazyColumn {
                                        items(searchResults) { result ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        searchQuery = result.name
                                                        showSearchResults = false
                                                        currentLat = result.lat
                                                        currentLng = result.lng
                                                        currentResolvedAddress = "${result.name}, ${result.detail}"
                                                        flyTo(result.lat, result.lng, 17)
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = ReignOrange, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(result.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                    Text(result.detail, color = Slate400, fontSize = 11.sp, maxLines = 1)
                                                }
                                            }
                                            HorizontalDivider(color = Slate700, thickness = 0.5.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Landmark Fast-Jump Pills
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(LocationHelper.PRESET_KENYAN_LANDMARKS.take(7)) { landmark ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Slate900.copy(alpha = 0.94f))
                                    .border(1.dp, Slate700, RoundedCornerShape(20.dp))
                                    .clickable {
                                        currentLat = landmark.lat
                                        currentLng = landmark.lng
                                        currentResolvedAddress = "${landmark.name}, ${landmark.detail}"
                                        flyTo(landmark.lat, landmark.lng, 17)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = ReignOrange, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(landmark.name, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 4. FLOATING MAP CONTROLS (ZOOM & GPS)
                // ==========================================
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 14.dp, bottom = 150.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Zoom In Button (+)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Slate900.copy(alpha = 0.95f))
                            .border(1.dp, Slate700, CircleShape)
                            .clickable { webViewRef?.evaluateJavascript("zoomIn();", null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = Color.White, modifier = Modifier.size(20.dp))
                    }

                    // Zoom Out Button (-)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Slate900.copy(alpha = 0.95f))
                            .border(1.dp, Slate700, CircleShape)
                            .clickable { webViewRef?.evaluateJavascript("zoomOut();", null) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = Color.White, modifier = Modifier.size(20.dp))
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // My Live GPS Button
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, ReignOrange, CircleShape)
                            .clickable { requestGpsPin() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isGpsLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = ReignOrange)
                        } else {
                            Icon(Icons.Default.MyLocation, contentDescription = "My Live GPS", tint = ReignOrange, modifier = Modifier.size(24.dp))
                        }
                    }
                }

                // ==========================================
                // 5. UBER-STYLE BOTTOM CONFIRMATION CARD
                // ==========================================
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate900.copy(alpha = 0.98f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Slate800)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        // Grab handle
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Slate700)
                                .align(Alignment.CenterHorizontally)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Editable Address Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "📍 Selected Doorstep Location",
                                        color = ReignOrange,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isAddressResolving) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        CircularProgressIndicator(modifier = Modifier.size(11.dp), strokeWidth = 1.5.dp, color = ReignOrange)
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                OutlinedTextField(
                                    value = currentResolvedAddress,
                                    onValueChange = { currentResolvedAddress = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Slate800,
                                        unfocusedContainerColor = Slate800,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = ReignOrange,
                                        unfocusedBorderColor = Slate700
                                    ),
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                )

                                Spacer(modifier = Modifier.height(3.dp))

                                Text(
                                    text = "GPS: %.5f, %.5f • Tap map to reposition".format(currentLat, currentLng),
                                    color = EmeraldGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Express ETA Pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(EmeraldGreen.copy(alpha = 0.16f))
                                    .border(1.dp, EmeraldGreen.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ElectricBolt, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("15-25m", color = EmeraldGreen, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Doorstep Notes / Gate instructions
                        OutlinedTextField(
                            value = doorstepNotes,
                            onValueChange = { doorstepNotes = it },
                            placeholder = { Text("Doorstep note: Gate color, House / Plot No., Floor...", fontSize = 11.5.sp, color = Slate400) },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Slate800,
                                unfocusedContainerColor = Slate800,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = ReignOrange,
                                unfocusedBorderColor = Slate700
                            ),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Delivery Time Selector
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(horizontal = 1.dp)
                        ) {
                            items(presetTimeSlots) { slot ->
                                val isSelected = selectedTimeSlot == slot
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) ReignOrange else Slate800)
                                        .border(1.dp, if (isSelected) ReignOrange else Slate700, RoundedCornerShape(8.dp))
                                        .clickable { selectedTimeSlot = slot }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = slot,
                                        color = if (isSelected) Color.White else Slate300,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Confirm Button
                        Button(
                            onClick = {
                                val fullAddressFormatted = buildString {
                                    append(currentResolvedAddress.trim())
                                    if (doorstepNotes.isNotBlank()) {
                                        append(" [Gate/Plot: ${doorstepNotes.trim()}]")
                                    }
                                    append(" (GPS: %.5f, %.5f)".format(currentLat, currentLng))
                                }
                                onConfirmLocation(fullAddressFormatted, selectedTimeSlot, doorstepNotes)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ReignOrange),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Confirm This Exact Location",
                                    color = Color.White,
                                    fontSize = 14.5.sp,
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
