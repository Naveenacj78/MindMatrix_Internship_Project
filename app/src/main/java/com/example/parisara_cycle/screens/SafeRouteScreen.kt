package com.example.parisara_cycle.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Looper
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.example.parisara_cycle.Screen
import com.example.parisara_cycle.data.RetrofitClient
import com.example.parisara_cycle.data.decodePolyline
import com.example.parisara_cycle.ui.theme.PrimaryGreen
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.*
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.RectangularBounds
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.maps.android.compose.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafeRouteScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val apiKey = "AIzaSyAOUtAbCaYGKmJCRjEh84umLZzsFrNpaGM"
    
    val placesClient = remember { 
        if (!Places.isInitialized()) {
            Places.initialize(context, apiKey)
        }
        Places.createClient(context)
    }

    var sessionToken by remember { mutableStateOf(AutocompleteSessionToken.newInstance()) }

    var startLocationName by remember { mutableStateOf("Detecting location...") }
    var destinationName by remember { mutableStateOf("") }
    var currentLatLng by remember { mutableStateOf(LatLng(12.9716, 77.5946)) }
    var destLatLng by remember { mutableStateOf<LatLng?>(null) }
    
    var hazardZones by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var suggestions by remember { mutableStateOf<List<AutocompletePrediction>>(emptyList()) }
    var isSearchingPlaces by remember { mutableStateOf(false) }
    var showNoResults by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    var selectedRouteType by remember { mutableStateOf("Safest") }
    var routeDistance by remember { mutableStateOf("") }
    var routeDuration by remember { mutableStateOf("") }
    var routeDistanceMeters by remember { mutableStateOf(0) }
    var routePoints by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var isLoadingRoute by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var isMockLocation by remember { mutableStateOf(false) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(currentLatLng, 15f)
    }

    fun getAddressFromLocation(latLng: LatLng) {
        scope.launch {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    val addressText = address.getAddressLine(0) ?: "My Location"
                    startLocationName = addressText
                } else {
                    startLocationName = "My Location"
                }
            } catch (e: Exception) {
                Log.e("Geocoder", "Failed to fetch address", e)
                startLocationName = "My Location"
            }
        }
    }

    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    if (location.isFromMockProvider) {
                        isMockLocation = true
                        return@let
                    } else {
                        isMockLocation = false
                    }

                    val newLatLng = LatLng(location.latitude, location.longitude)
                    if (startLocationName == "Detecting location...") {
                        cameraPositionState.position = CameraPosition.fromLatLngZoom(newLatLng, 15f)
                        getAddressFromLocation(newLatLng)
                    }
                    currentLatLng = newLatLng
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            // Permission granted, handled by checkAndStartLocationUpdates logic if needed
        }
    }

    fun checkAndStartLocationUpdates() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            
            val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
                .setMinUpdateIntervalMillis(2000)
                .build()
            
            try {
                fusedLocationClient.requestLocationUpdates(
                    locationRequest,
                    locationCallback,
                    Looper.getMainLooper()
                )
            } catch (e: SecurityException) {
                Log.e("SafeRoute", "Location permission missing", e)
            }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(Unit) {
        checkAndStartLocationUpdates()
        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    LaunchedEffect(Unit) {
        firestore.collection("hazards").addSnapshotListener { snapshot, _ ->
            snapshot?.let {
                hazardZones = it.documents.mapNotNull { doc ->
                    val geo = doc.getGeoPoint("location")
                    geo?.let { LatLng(it.latitude, it.longitude) }
                }
            }
        }
    }

    fun fetchRoute(origin: LatLng, destination: LatLng, type: String) {
        scope.launch {
            isLoadingRoute = true
            searchError = null
            try {
                val originStr = "${origin.latitude},${origin.longitude}"
                val destStr = "${destination.latitude},${destination.longitude}"
                val avoidParam = if (type == "Safest") "highways|tolls|ferries" else null
                
                val response = RetrofitClient.googleMapsApi.getDirections(
                    origin = originStr,
                    destination = destStr,
                    avoid = avoidParam,
                    apiKey = apiKey
                )
                
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body?.status == "OK") {
                        val route = body.routes.firstOrNull()
                        if (route != null) {
                            val leg = route.legs.first()
                            routeDistance = leg.distance.text
                            routeDuration = leg.duration.text
                            routeDistanceMeters = leg.distance.value
                            routePoints = decodePolyline(route.overview_polyline.points)

                            val boundsBuilder = LatLngBounds.builder()
                            routePoints.forEach { boundsBuilder.include(it) }
                            cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 120))
                        } else {
                            searchError = "No bicycle path found."
                        }
                    } else {
                        // Display the specific error message from Google if available
                        val msg = body?.error_message ?: body?.status ?: "Unknown error"
                        searchError = "Route Error: $msg"
                        if (body?.status == "REQUEST_DENIED") {
                            searchError = "Request Denied: Ensure Directions API is enabled in Google Console."
                        }
                    }
                } else {
                    searchError = "Server returned error: ${response.code()}"
                }
            } catch (e: Exception) {
                searchError = "Connectivity issue. Check your internet."
                Log.e("SafeRoute", "Route fetch error", e)
            } finally {
                isLoadingRoute = false
            }
        }
    }

    fun performPlacesSearch(query: String) {
        searchJob?.cancel()
        showNoResults = false
        searchError = null
        if (query.isBlank() || query.trim().length < 2) {
            suggestions = emptyList()
            isSearchingPlaces = false
            return
        }

        searchJob = scope.launch {
            delay(400)
            isSearchingPlaces = true

            val bias = RectangularBounds.newInstance(
                LatLng(currentLatLng.latitude - 0.5, currentLatLng.longitude - 0.5),
                LatLng(currentLatLng.latitude + 0.5, currentLatLng.longitude + 0.5)
            )

            val request = FindAutocompletePredictionsRequest.builder()
                .setQuery(query)
                .setLocationBias(bias)
                .setCountries("IN")
                .setSessionToken(sessionToken)
                .build()

            placesClient.findAutocompletePredictions(request)
                .addOnSuccessListener { response ->
                    suggestions = response.autocompletePredictions
                    showNoResults = suggestions.isEmpty()
                    isSearchingPlaces = false
                }
                .addOnFailureListener { e ->
                    if (e is ApiException && e.status.statusCode == 9011) {
                         searchError = "Places API Request Denied. Check Google Console."
                    } else {
                         searchError = "Search unavailable. Check internet."
                    }
                    isSearchingPlaces = false
                }
        }
    }

    fun onLocationSelected(prediction: AutocompletePrediction) {
        focusManager.clearFocus()
        keyboardController?.hide()
        destinationName = prediction.getFullText(null).toString()
        suggestions = emptyList()
        isSearchingPlaces = false

        val placeFields = listOf(Place.Field.ID, Place.Field.NAME, Place.Field.LAT_LNG)
        val request = FetchPlaceRequest.builder(prediction.placeId, placeFields)
            .setSessionToken(sessionToken)
            .build()

        isLoadingRoute = true
        placesClient.fetchPlace(request).addOnSuccessListener { response ->
            val place = response.place
            destLatLng = place.latLng
            destLatLng?.let { dest ->
                scope.launch {
                    cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(dest, 16f))
                }
                fetchRoute(currentLatLng, dest, selectedRouteType)
            }
            sessionToken = AutocompleteSessionToken.newInstance()
        }.addOnFailureListener {
            searchError = "Could not fetch destination details."
            isLoadingRoute = false
        }
    }

    Scaffold { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false, compassEnabled = true),
                properties = MapProperties(isMyLocationEnabled = true)
            ) {
                if (routePoints.isNotEmpty()) {
                    Polyline(
                        points = routePoints,
                        color = if (selectedRouteType == "Safest") Color(0xFF2E7D32) else Color(0xFF455A64),
                        width = 16f,
                        jointType = JointType.ROUND,
                        startCap = RoundCap(),
                        endCap = RoundCap()
                    )
                }

                destLatLng?.let {
                    Marker(
                        state = rememberMarkerState(position = it),
                        title = destinationName,
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                    )
                }

                Marker(
                    state = rememberMarkerState(position = currentLatLng),
                    title = "My Location",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                    alpha = 0.9f,
                    flat = true
                )

                hazardZones.forEach { hazard ->
                    Circle(
                        center = hazard,
                        radius = 100.0,
                        fillColor = Color.Red.copy(alpha = 0.2f),
                        strokeColor = Color.Red,
                        strokeWidth = 2f
                    )
                }
            }

            // Real-time GPS Data Card
            Card(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 135.dp, start = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
                elevation = CardDefaults.cardElevation(10.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.GpsFixed,
                            contentDescription = null,
                            tint = if (isMockLocation) Color.Red else PrimaryGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            if (isMockLocation) "FAKE GPS DETECTED" else "REAL-TIME GPS",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = if (isMockLocation) Color.Red else PrimaryGreen
                        )
                    }
                }
            }

            FloatingActionButton(
                onClick = {
                    checkAndStartLocationUpdates()
                    scope.launch {
                        cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(currentLatLng, 17f), 1000)
                    }
                    getAddressFromLocation(currentLatLng)
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = if (destLatLng != null) 320.dp else 120.dp, end = 20.dp),
                containerColor = Color.White,
                contentColor = PrimaryGreen,
                shape = CircleShape
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Center", modifier = Modifier.size(28.dp))
            }

            Column(modifier = Modifier.fillMaxWidth().padding(16.dp).zIndex(5f)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 15.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                startLocationName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 44.dp, vertical = 4.dp), thickness = 0.5.dp)

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                            TextField(
                                value = destinationName,
                                onValueChange = {
                                    destinationName = it
                                    performPlacesSearch(it)
                                },
                                placeholder = { Text("Search destination") },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Place, contentDescription = null, tint = Color.Red) },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                            )
                            if (destinationName.isNotEmpty() || isSearchingPlaces) {
                                if (isSearchingPlaces) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = PrimaryGreen)
                                } else {
                                    IconButton(onClick = {
                                        destinationName = ""
                                        suggestions = emptyList()
                                        destLatLng = null
                                        routePoints = emptyList()
                                        searchError = null
                                        showNoResults = false
                                        sessionToken = AutocompleteSessionToken.newInstance()
                                    }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = (suggestions.isNotEmpty() || showNoResults) && !isLoadingRoute,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        shadowElevation = 20.dp
                    ) {
                        if (showNoResults) {
                            Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("No locations found.", color = Color.Gray)
                            }
                        } else {
                            LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                                items(suggestions) { prediction ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onLocationSelected(prediction) }
                                            .padding(20.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.History, contentDescription = null, tint = Color.LightGray)
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Column {
                                            Text(prediction.getPrimaryText(null).toString(), fontWeight = FontWeight.Bold)
                                            Text(prediction.getSecondaryText(null).toString(), fontSize = 12.sp, color = Color.Gray)
                                        }
                                    }
                                    HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray.copy(alpha = 0.3f))
                                }
                            }
                        }
                    }
                }
            }

            if (destLatLng != null && !isLoadingRoute && suggestions.isEmpty() && !showNoResults) {
                Box(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(32.dp),
                        color = Color.White,
                        shadowElevation = 30.dp
                    ) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(routeDuration, fontWeight = FontWeight.Black, fontSize = 36.sp, color = if (selectedRouteType == "Safest") PrimaryGreen else Color.Black)
                                    Text(routeDistance, color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                                Row(
                                    modifier = Modifier.background(Color.LightGray.copy(alpha = 0.15f), CircleShape).padding(6.dp)
                                ) {
                                    RouteChipSmall("Safest", selectedRouteType == "Safest") {
                                        selectedRouteType = "Safest"
                                        destLatLng?.let { fetchRoute(currentLatLng, it, "Safest") }
                                    }
                                    RouteChipSmall("Fastest", selectedRouteType == "Fastest") {
                                        selectedRouteType = "Fastest"
                                        destLatLng?.let { fetchRoute(currentLatLng, it, "Fastest") }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(28.dp))

                            Button(
                                onClick = {
                                    destLatLng?.let {
                                        val encodedName = try { URLEncoder.encode(destinationName, StandardCharsets.UTF_8.toString()) } catch (e: Exception) { destinationName }
                                        navController.navigate(Screen.LiveNavigation.createRoute(it.latitude, it.longitude, encodedName, selectedRouteType == "Safest"))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(60.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                shape = RoundedCornerShape(30.dp)
                            ) {
                                Icon(Icons.Default.Navigation, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Start Navigation", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            if (isLoadingRoute) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }

            searchError?.let {
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (destLatLng != null) 260.dp else 120.dp, start = 16.dp, end = 16.dp),
                    color = Color(0xFFC62828),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 10.dp
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(it, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun RouteChipSmall(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        color = if (isSelected) PrimaryGreen else Color.Transparent,
        shape = CircleShape
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = if (isSelected) Color.White else Color.Gray,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}
