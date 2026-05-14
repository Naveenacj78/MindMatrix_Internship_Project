package com.example.parisara_cycle.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.parisara_cycle.Screen
import com.example.parisara_cycle.ui.theme.PrimaryGreen

@Composable
fun BuddyRideScreen(navController: NavController) {
    Scaffold(
        bottomBar = { BottomNavigationBar(navController, Screen.BuddyRide.route) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { /* Create Group */ },
                containerColor = PrimaryGreen,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Create Group") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text("Buddy Ride", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = PrimaryGreen)
            Text("Find cyclists nearby and ride together", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)

            Spacer(modifier = Modifier.height(24.dp))

            Text("Nearby Riders", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(nearbyRiders) { rider ->
                    RiderItem(rider) { navController.navigate(Screen.Chat.route) }
                }
            }
        }
    }
}

data class Rider(val name: String, val distance: String, val route: String)
val nearbyRiders = listOf(
    Rider("Arjun", "0.8 km away", "On your route"),
    Rider("Sneha", "1.2 km away", "Same destination"),
    Rider("Karthik", "2.5 km away", "On your route"),
    Rider("Priya", "3.1 km away", "Heading to Market")
)

@Composable
fun RiderItem(rider: Rider, onChatClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color.LightGray),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = Color.Gray)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(rider.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                Text(rider.distance, style = MaterialTheme.typography.bodySmall, color = PrimaryGreen)
                Text(rider.route, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            IconButton(onClick = onChatClick) {
                Icon(Icons.Default.Chat, contentDescription = "Chat", tint = PrimaryGreen)
            }
        }
    }
}
