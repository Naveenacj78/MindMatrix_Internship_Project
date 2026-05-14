package com.example.parisara_cycle.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.parisara_cycle.Screen
import com.example.parisara_cycle.ui.theme.PrimaryGreen
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PitStopFinderScreen(navController: NavController) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val filteredStops = remember(searchQuery, selectedCategory) {
        pitStops.filter { stop ->
            (selectedCategory == "All" || stop.type == selectedCategory) &&
            (searchQuery.isBlank() || stop.name.contains(searchQuery, ignoreCase = true) || stop.address.contains(searchQuery, ignoreCase = true))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pit Stop Finder", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color.Black
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search repair, water, medical...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PrimaryGreen) },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGreen,
                    unfocusedBorderColor = Color.LightGray
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val categories = listOf("All", "Repair", "Water", "Medical")
                categories.forEach { category ->
                    PitCategoryChip(category, selectedCategory == category) { selectedCategory = category }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (filteredStops.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No pit stops found.", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredStops) { stop ->
                        PitStopItem(stop, navController)
                    }
                }
            }
        }
    }
}

data class PitStop(
    val name: String,
    val type: String,
    val distance: String,
    val address: String,
    val icon: ImageVector,
    val lat: Double,
    val lng: Double
)

val pitStops = listOf(
    PitStop("Cycle Fix Hub", "Repair", "0.8 km", "Main Road, Near Bus Stand", Icons.Default.Build, 12.9716, 77.5946),
    PitStop("Green Water Point", "Water", "1.2 km", "Park Entrance", Icons.Default.WaterDrop, 12.9750, 77.5900),
    PitStop("Rider's Workshop", "Repair", "1.5 km", "Opposite College Gate", Icons.Default.Build, 12.9650, 77.5990),
    PitStop("City First Aid", "Medical", "2.1 km", "Hospital Road", Icons.Default.MedicalServices, 12.9800, 77.5850),
    PitStop("Pro Biker Repair", "Repair", "2.8 km", "Near MG Road", Icons.Default.Build, 12.9740, 77.6100),
    PitStop("Community Tap", "Water", "3.0 km", "Commercial Street", Icons.Default.WaterDrop, 12.9820, 77.6080),
    PitStop("Emergency Clinic", "Medical", "3.5 km", "Indiranagar 100ft Rd", Icons.Default.MedicalServices, 12.9620, 77.6380),
    PitStop("Hydro Hub", "Water", "0.5 km", "Residency Road", Icons.Default.WaterDrop, 12.9680, 77.6000),
    PitStop("Mountain Gear Shop", "Repair", "4.2 km", "Koramangala 4th Block", Icons.Default.Build, 12.9300, 77.6200),
    PitStop("Pharmacy Plus", "Medical", "1.0 km", "Lavelle Road", Icons.Default.MedicalServices, 12.9710, 77.5980),
    PitStop("Blue Water Station", "Water", "1.8 km", "Cubbon Park", Icons.Default.WaterDrop, 12.9760, 77.5930),
    PitStop("Express Cycle Care", "Repair", "0.9 km", "Richmond Town", Icons.Default.Build, 12.9600, 77.5950),
    PitStop("Red Cross Medical", "Medical", "5.0 km", "Basavanagudi", Icons.Default.MedicalServices, 12.9400, 77.5750)
)

@Composable
fun PitStopItem(stop: PitStop, navController: NavController) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(PrimaryGreen.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(stop.icon, contentDescription = null, tint = PrimaryGreen)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stop.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                Text(stop.type, style = MaterialTheme.typography.bodySmall, color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                Text(stop.address, style = MaterialTheme.typography.bodySmall, color = Color.Gray, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(stop.distance, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row {
                    // Internal Navigation
                    IconButton(onClick = {
                        val encodedName = URLEncoder.encode(stop.name, StandardCharsets.UTF_8.toString())
                        navController.navigate(Screen.LiveNavigation.createRoute(stop.lat, stop.lng, encodedName, true))
                    }) {
                        Icon(Icons.Default.Navigation, contentDescription = "App Navigate", tint = PrimaryGreen)
                    }
                    // Google Maps External
                    IconButton(onClick = {
                        val gmmIntentUri = Uri.parse("google.navigation:q=${stop.lat},${stop.lng}&mode=b")
                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                        mapIntent.setPackage("com.google.android.apps.maps")
                        context.startActivity(mapIntent)
                    }) {
                        Icon(Icons.Default.Directions, contentDescription = "Google Maps", tint = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun PitCategoryChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = PrimaryGreen,
            selectedLabelColor = Color.White,
            containerColor = Color.White,
            labelColor = Color.Gray
        ),
        border = FilterChipDefaults.filterChipBorder(
            borderColor = if (isSelected) PrimaryGreen else Color.LightGray,
            enabled = true,
            selected = isSelected
        )
    )
}
