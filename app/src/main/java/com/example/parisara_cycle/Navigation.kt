package com.example.parisara_cycle

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Welcome : Screen("welcome")
    object Login : Screen("login")
    object Register : Screen("register")
    object Otp : Screen("otp/{mobile}") {
        fun createRoute(mobile: String) = "otp/$mobile"
    }
    object ForgotPassword : Screen("forgot_password")
    object Home : Screen("home")
    object SafeRoute : Screen("safe_route")
    object LiveNavigation : Screen("live_navigation/{lat}/{lng}/{name}/{isSafe}") {
        fun createRoute(lat: Double, lng: Double, name: String, isSafe: Boolean) = 
            "live_navigation/${lat}/${lng}/$name/$isSafe"
    }
    object ReportHazard : Screen("report_hazard")
    object EcoStats : Screen("eco_stats")
    object BuddyRide : Screen("buddy_ride")
    object Chat : Screen("chat")
    object PitStopFinder : Screen("pit_stop_finder")
    object AiAssistant : Screen("ai_assistant")
    object Profile : Screen("profile")
    object Settings : Screen("settings")
}
