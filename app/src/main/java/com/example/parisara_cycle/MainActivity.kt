package com.example.parisara_cycle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.parisara_cycle.screens.*
import com.example.parisara_cycle.ui.theme.ParisaraCycleTheme
import com.google.android.gms.maps.MapsInitializer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize the latest Google Maps renderer
        MapsInitializer.initialize(applicationContext, MapsInitializer.Renderer.LATEST) {
            // Renderer initialized
        }

        enableEdgeToEdge()
        setContent {
            ParisaraCycleTheme {
                ParisaraCycleApp()
            }
        }
    }
}

@Composable
fun ParisaraCycleApp() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Screen.Splash.route) {
        composable(Screen.Splash.route) { SplashScreen(navController) }
        composable(Screen.Welcome.route) { WelcomeScreen(navController) }
        composable(Screen.Login.route) { LoginScreen(navController) }
        composable(Screen.Register.route) { RegisterScreen(navController) }
        composable(
            route = Screen.Otp.route,
            arguments = listOf(navArgument("mobile") { 
                type = NavType.StringType
                defaultValue = ""
            })
        ) { backStackEntry ->
            val mobile = backStackEntry.arguments?.getString("mobile") ?: ""
            OtpScreen(navController, mobile)
        }
        composable(Screen.ForgotPassword.route) { ForgotPasswordScreen(navController) }
        composable(Screen.Home.route) { HomeScreen(navController) }
        composable(Screen.SafeRoute.route) { SafeRouteScreen(navController) }
        composable(
            route = Screen.LiveNavigation.route,
            arguments = listOf(
                navArgument("lat") { type = NavType.StringType },
                navArgument("lng") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType },
                navArgument("isSafe") { type = NavType.BoolType }
            )
        ) { backStackEntry ->
            val lat = backStackEntry.arguments?.getString("lat")?.toDoubleOrNull() ?: 0.0
            val lng = backStackEntry.arguments?.getString("lng")?.toDoubleOrNull() ?: 0.0
            val name = backStackEntry.arguments?.getString("name") ?: "Destination"
            val isSafe = backStackEntry.arguments?.getBoolean("isSafe") ?: true
            LiveNavigationScreen(navController, lat, lng, name, isSafe)
        }
        composable(Screen.ReportHazard.route) { ReportHazardScreen(navController) }
        composable(Screen.EcoStats.route) { EcoStatsScreen(navController) }
        composable(Screen.BuddyRide.route) { BuddyRideScreen(navController) }
        composable(Screen.Chat.route) { ChatScreen(navController) }
        composable(Screen.PitStopFinder.route) { PitStopFinderScreen(navController) }
        composable(Screen.AiAssistant.route) { AiAssistantScreen(navController) }
        composable(Screen.Profile.route) { ProfileScreen(navController) }
        composable(Screen.Settings.route) { SettingsScreen(navController) }
    }
}
