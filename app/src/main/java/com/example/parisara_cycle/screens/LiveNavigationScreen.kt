package com.example.parisara_cycle.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.example.parisara_cycle.data.RetrofitClient
import com.example.parisara_cycle.data.decodePolyline
import com.example.parisara_cycle.ui.theme.PrimaryGreen
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.*
import com.google.maps.android.compose.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@SuppressLint("MissingPermission")
@Composable
fun LiveNavigationScreen(
    navController: NavController,
    lat: Double,
    lng: Double,
    name: String,
    isSafe: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val apiKey = "AIzaSyAOUtAbCaYGKmJCRjEh84umLZzsFrNpaGM"
    
    val decodedName = remember(name) {
        try { URLDecoder.decode(name, StandardCharsets.UTF_8.toString()) } catch (e: Exception) { name }
    }

    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    var userBearing by remember { mutableFloatStateOf(0f) }
    var userSpeed by remember { mutableFloatStateOf(0f) }
    val destination = LatLng(lat, lng)
    
    var hazardZones by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var showHazardWarning by remember { mutableStateOf(false) }
    var isVoiceEnabled by remember { mutableStateOf(true) }
    var isAutoFollowEnabled by remember { mutableStateOf(true) }

    var routePoints by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var navigationInstruction by remember { mutableStateOf("Fetching route...") }
    var nextManeuver by remember { mutableStateOf<String?>(null) }
    var nextStepDistance by remember { mutableStateOf("") }
    
    var remainingDistanceText by remember { mutableStateOf("...") }
    var remainingDurationText by remember { mutableStateOf("...") }
    var etaText by remember { mutableStateOf("...") }
    var distanceInMeters by remember { mutableIntStateOf(0) }
    
    var lastRecalculationLocation by remember { mutableStateOf<LatLng?>(null) }
    var isArrived by remember { mutableStateOf(false) }
    var navigationError by remember { mutableStateOf<String?>(null) }

    var tts: TextToSpeech? by remember { mutableStateOf(null) }
    LaunchedEffect(Unit) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(12.9716, 77.5946), 18f)
    }

    // Detect manual map movement to disable auto-follow
    LaunchedEffect(cameraPositionState.isMoving) {
        if (cameraPositionState.isMoving && cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE) {
            isAutoFollowEnabled = false
        }
    }

    fun fetchRealRoute(origin: LatLng, dest: LatLng) {
        scope.launch {
            try {
                val originStr = "${origin.latitude},${origin.longitude}"
                val destStr = "${dest.latitude},${dest.longitude}"
                val avoidParam = if (isSafe) "highways|tolls|ferries" else null
                
                val response = RetrofitClient.googleMapsApi.getDirections(
                    origin = originStr, 
                    destination = destStr, 
                    mode = "bicycling",
                    avoid = avoidParam,
                    apiKey = apiKey
                )
                
                if (response.isSuccessful) {
                    val body = response.body()
                    when (body?.status) {
                        "OK" -> {
                            navigationError = null
                            val route = body.routes.firstOrNull() ?: return@launch
                            val leg = route.legs.first()
                            
                            routePoints = decodePolyline(route.overview_polyline.points)
                            remainingDistanceText = leg.distance.text
                            remainingDurationText = leg.duration.text
                            distanceInMeters = leg.distance.value
                            
                            val now = Calendar.getInstance()
                            now.add(Calendar.SECOND, leg.duration.value)
                            etaText = SimpleDateFormat("h:mm a", Locale.getDefault()).format(now.time)

                            if (distanceInMeters < 30) {
                                if (!isArrived) {
                                    isArrived = true
                                    navigationInstruction = "You have arrived!"
                                    nextManeuver = "reached"
                                    nextStepDistance = ""
                                    if (isVoiceEnabled) tts?.speak(navigationInstruction, TextToSpeech.QUEUE_FLUSH, null, null)
                                }
                                return@launch
                            }

                            val steps = leg.steps
                            if (steps.isNotEmpty()) {
                                if (steps.size > 1) {
                                    val currentStep = steps[0]
                                    val nextStep = steps[1]
                                    val rawInstruction = nextStep.html_instructions.replace(Regex("<[^>]*>"), "")
                                    val distToManeuver = currentStep.distance.text
                                    nextManeuver = nextStep.maneuver
                                    nextStepDistance = distToManeuver
                                    if (rawInstruction != navigationInstruction) {
                                        navigationInstruction = rawInstruction
                                        if (isVoiceEnabled) tts?.speak("In $distToManeuver, $rawInstruction", TextToSpeech.QUEUE_FLUSH, null, null)
                                    }
                                } else {
                                    val currentStep = steps[0]
                                    navigationInstruction = currentStep.html_instructions.replace(Regex("<[^>]*>"), "")
                                    nextManeuver = currentStep.maneuver
                                    nextStepDistance = currentStep.distance.text
                                }
                            }
                            lastRecalculationLocation = origin
                        }
                        "ZERO_RESULTS" -> {
                            navigationError = "No cycling route found. Note: Directions between different continents (e.g., USA to India) are not possible."
                            navigationInstruction = "Route not available"
                        }
                        else -> {
                            val msg = body?.error_message ?: body?.status ?: "Unknown error"
                            navigationError = "Route Error: $msg"
                            if (body?.status == "REQUEST_DENIED") {
                                navigationError = "Request Denied: Ensure Directions API is enabled and API key is authorized."
                            }
                        }
                    }
                } else {
                    navigationError = "Server Error: ${response.code()}"
                }
            } catch (e: Exception) {
                Log.e("LiveNavigation", "Route fetch error", e)
                navigationError = "Unable to reach Google Maps. Check your internet."
            }
        }
    }

    var locationPermissionGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { locationPermissionGranted = it }

    LaunchedEffect(Unit) {
        if (!locationPermissionGranted) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        firestore.collection("hazards").addSnapshotListener { snapshot, _ ->
            snapshot?.let { sn ->
                hazardZones = sn.documents.mapNotNull { doc ->
                    doc.getGeoPoint("location")?.let { geo -> LatLng(geo.latitude, geo.longitude) }
                }
            }
        }
    }

    DisposableEffect(locationPermissionGranted) {
        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    val pos = LatLng(location.latitude, location.longitude)
                    userLocation = pos
                    userBearing = location.bearing
                    userSpeed = location.speed * 3.6f
                    
                    if (lastRecalculationLocation == null && !isArrived) {
                        fetchRealRoute(pos, destination)
                    } else if (lastRecalculationLocation != null && !isArrived) {
                        val results = FloatArray(1)
                        Location.distanceBetween(pos.latitude, pos.longitude, lastRecalculationLocation!!.latitude, lastRecalculationLocation!!.longitude, results)
                        if (results[0] > 30) fetchRealRoute(pos, destination)
                    }

                    if (isAutoFollowEnabled) {
                        scope.launch {
                            cameraPositionState.animate(
                                update = CameraUpdateFactory.newCameraPosition(
                                    CameraPosition.Builder().target(pos).zoom(19f).bearing(location.bearing).tilt(45f).build()
                                ),
                                durationMs = 1000
                            )
                        }
                    }

                    val nearbyHazard = hazardZones.any { hazard ->
                        val results = FloatArray(1)
                        Location.distanceBetween(pos.latitude, pos.longitude, hazard.latitude, hazard.longitude, results)
                        results[0] < 100
                    }
                    if (nearbyHazard && !showHazardWarning) {
                        showHazardWarning = true
                        if (isVoiceEnabled) tts?.speak("Caution: Hazard reported nearby.", TextToSpeech.QUEUE_FLUSH, null, null)
                    } else if (!nearbyHazard) {
                        showHazardWarning = false
                    }
                }
            }
        }

        if (locationPermissionGranted) {
            val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000)
                .setMinUpdateIntervalMillis(1000)
                .build()
            try {
                fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
            } catch (e: SecurityException) {
                Log.e("LiveNavigation", "Location permission missing", e)
            }
        }

        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
            tts?.stop()
            tts?.shutdown()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false, compassEnabled = true),
            properties = MapProperties(
                isMyLocationEnabled = locationPermissionGranted,
                mapStyleOptions = MapStyleOptions("[{\"featureType\": \"road.highway\", \"stylers\": [{\"visibility\": \"${if(isSafe) "off" else "on"}\"}]}]")
            )
        ) {
            userLocation?.let {
                Marker(
                    state = rememberMarkerState(position = it),
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                    rotation = userBearing,
                    anchor = androidx.compose.ui.geometry.Offset(0.5f, 0.5f),
                    flat = true
                )
            }
            Marker(state = rememberMarkerState(position = destination), title = decodedName, icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
            if (routePoints.isNotEmpty()) {
                Polyline(points = routePoints, color = if (isSafe) Color(0xFF2E7D32) else Color(0xFF1976D2), width = 22f, jointType = JointType.ROUND, startCap = RoundCap(), endCap = RoundCap())
            }
            hazardZones.forEach { hazard ->
                Circle(center = hazard, radius = 80.0, fillColor = Color.Red.copy(alpha = 0.2f), strokeColor = Color.Red, strokeWidth = 2f)
            }
        }

        // Top Info Card
        AnimatedVisibility(visible = navigationError == null, enter = fadeIn(), modifier = Modifier.fillMaxWidth().padding(16.dp).padding(top = 28.dp)) {
            Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = if (showHazardWarning) Color(0xFFB71C1C) else if (isSafe) PrimaryGreen else Color(0xFF212121)), elevation = CardDefaults.cardElevation(12.dp)) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(56.dp).background(Color.White.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(getManeuverIcon(nextManeuver), contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        if (nextStepDistance.isNotEmpty()) Text("In $nextStepDistance", color = Color.White.copy(alpha = 0.9f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(navigationInstruction, color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp, lineHeight = 26.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (navigationError != null) {
            Surface(modifier = Modifier.align(Alignment.Center).padding(32.dp), color = Color.White, shape = RoundedCornerShape(16.dp), shadowElevation = 8.dp) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color.Red, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(navigationError!!, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { userLocation?.let { fetchRealRoute(it, destination) } }) { Text("Retry") }
                }
            }
        }

        // Floating Controls
        Column(modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FloatingActionButton(onClick = { isVoiceEnabled = !isVoiceEnabled }, containerColor = Color.White, shape = CircleShape) {
                Icon(if (isVoiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, tint = PrimaryGreen)
            }
            FloatingActionButton(
                onClick = { 
                    isAutoFollowEnabled = true
                    userLocation?.let { pos -> scope.launch { cameraPositionState.animate(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder().target(pos).zoom(19f).bearing(userBearing).tilt(45f).build())) } }
                }, 
                containerColor = if (isAutoFollowEnabled) PrimaryGreen else Color.White,
                contentColor = if (isAutoFollowEnabled) Color.White else PrimaryGreen,
                shape = CircleShape
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Re-center")
            }
        }

        // Bottom Dashboard
        Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp, start = 16.dp, end = 16.dp)) {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), elevation = CardDefaults.cardElevation(20.dp)) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(remainingDurationText, fontWeight = FontWeight.Black, fontSize = 34.sp, color = if (isSafe) PrimaryGreen else Color.Black)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("($etaText)", color = Color.Gray, fontSize = 16.sp, modifier = Modifier.padding(bottom = 6.dp))
                            }
                            Text(remainingDistanceText, color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        Card(colors = CardDefaults.cardColors(containerColor = PrimaryGreen.copy(alpha = 0.1f)), shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${userSpeed.roundToInt()}", fontWeight = FontWeight.Black, fontSize = 28.sp, color = PrimaryGreen)
                                Text("km/h", fontSize = 12.sp, color = PrimaryGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 20.dp), thickness = 0.5.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatItem(Icons.Default.Shield, if (isSafe) "98%" else "72%", "Safety")
                        StatItem(Icons.Default.Eco, String.format(Locale.US, "%.2f kg", (distanceInMeters / 1000.0) * 0.21), "CO2 Saved")
                        Button(onClick = { navController.popBackStack() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEBEE)), shape = RoundedCornerShape(20.dp)) {
                            Text("Stop", color = Color.Red, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        
        AnimatedVisibility(visible = showHazardWarning, modifier = Modifier.align(Alignment.Center)) {
            Surface(color = Color.Red.copy(alpha = 0.9f), shape = RoundedCornerShape(16.dp)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("HAZARD NEARBY", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StatItem(icon: ImageVector, value: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(value, fontWeight = FontWeight.Black, fontSize = 16.sp)
            Text(label, fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
        }
    }
}

fun getManeuverIcon(maneuver: String?): ImageVector {
    return when (maneuver) {
        "turn-left", "turn-sharp-left", "turn-slight-left" -> Icons.AutoMirrored.Filled.ArrowBack
        "turn-right", "turn-sharp-right", "turn-slight-right" -> Icons.AutoMirrored.Filled.ArrowForward
        "uturn-left", "uturn-right" -> Icons.Default.Refresh
        "straight", "keep-left", "keep-right" -> Icons.Default.ArrowUpward
        "merge", "fork-left", "fork-right" -> Icons.Default.Merge
        "roundabout-left", "roundabout-right" -> Icons.Default.Refresh
        "ramp-left", "ramp-right" -> Icons.Default.NorthEast
        "reached" -> Icons.Default.CheckCircle
        else -> Icons.AutoMirrored.Filled.DirectionsBike
    }
}
