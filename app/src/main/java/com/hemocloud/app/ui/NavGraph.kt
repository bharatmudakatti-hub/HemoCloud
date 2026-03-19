package com.hemocloud.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hemocloud.app.ui.screens.*

@Composable
fun NavGraph(
    navController: NavHostController = rememberNavController(),
    startDestination: String = "splash"
) {

    val navigateToDashboard: (String, String) -> Unit = { role, email ->
        val route = when (role) {
            "donor" -> "donor_dashboard/$email"
            "patient" -> "patient_dashboard/$email"
            "hospital" -> "hospital_dashboard/$email"
            "admin" -> "admin_dashboard"
            else -> "login"
        }
        navController.navigate(route) {
            popUpTo("login") { inclusive = true }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {

        composable("splash") {
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate("login") {
                        popUpTo("splash") { inclusive = true }
                    }
                },
                onNavigateToHome = { role, email ->
                    val route = when (role) {
                        "donor" -> "donor_dashboard/$email"
                        "patient" -> "patient_dashboard/$email"
                        "hospital" -> "hospital_dashboard/$email"
                        "admin" -> "admin_dashboard"
                        else -> "login"
                    }
                    navController.navigate(route) {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }

        composable("login") {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate("register")
                },
                onNavigateToRole = navigateToDashboard,
                onNavigateToForgotPassword = {
                    navController.navigate("forgot_password")
                }
            )
        }

        composable("register") {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onRegisteredAndNavigate = navigateToDashboard
            )
        }

        composable(
            route = "donor_dashboard/{email}",
            arguments = listOf(navArgument("email") { type = NavType.StringType })
        ) {
            DonorDashboard(
                onOpenProfile = { navController.navigate("manage_profile") },
                onOpenHistory = { navController.navigate("donation_history") },
                onOpenCurrentRequests = { navController.navigate("current_requests") },
                onOpenMap = { navController.navigate("map") },
                onOpenNotifications = { navController.navigate("notifications") },
                onLogout = {
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "request_details/{requestId}/{type}",
            arguments = listOf(
                navArgument("requestId") { type = NavType.StringType },
                navArgument("type") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
            val type = backStackEntry.arguments?.getString("type") ?: ""
            RequestDetailsScreen(
                requestId = requestId,
                type = type,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "patient_dashboard/{email}",
            arguments = listOf(navArgument("email") { type = NavType.StringType })
        ) {
            PatientDashboard(
                onOpenProfile = { navController.navigate("manage_profile") },
                onOpenRequests = { navController.navigate("patient_requests") },
                onOpenMap = { navController.navigate("map") },
                onOpenNotifications = { navController.navigate("notifications") },
                onLogout = {
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onOpenCreateRequest = { navController.navigate("create_request") },
                onOpenNearbyDonors = { navController.navigate("map") }
            )
        }

        composable("create_request") {
            CreateRequestScreen(onBack = { navController.popBackStack() })
        }

        composable("patient_requests") {
            PatientRequestsScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = "hospital_dashboard/{email}",
            arguments = listOf(navArgument("email") { type = NavType.StringType })
        ) {
            HospitalDashboard(
                onCreateRequest = { navController.navigate("hospital_create_request") },
                onViewRequests = { navController.navigate("hospital_requests") },
                onProfile = { navController.navigate("hospital_profile") },
                onOpenMap = { navController.navigate("map") },
                onOpenNotifications = { navController.navigate("notifications") },
                onLogout = {
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable("hospital_create_request") {
            HospitalCreateRequest(onSuccess = { navController.popBackStack() })
        }

        composable("hospital_requests") {
            HospitalRequestsScreen(onBack = { navController.popBackStack() })
        }

        composable("nearby_donors") {
            NearbyDonorsScreen(onBack = { navController.popBackStack() })
        }

        composable("hospital_profile") {
            HospitalProfileScreen(onBack = { navController.popBackStack() })
        }

        composable("admin_dashboard") {
            AdminDashboard(
                onLogout = {
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToAllNotifications = { navController.navigate("all_notifications") }
            )
        }

        composable("all_notifications") {
            AllNotificationsScreen(onBack = { navController.popBackStack() })
        }

        composable("donation_history") {
            DonationHistoryScreen(onBack = { navController.popBackStack() })
        }

        composable("manage_profile") {
            ManageProfileScreen(onBack = { navController.popBackStack() })
        }

        composable("current_requests") {
            CurrentRequestsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToDetails = { requestId, type ->
                    navController.navigate("request_details/$requestId/$type")
                }
            )
        }

        composable("forgot_password") {
            ForgotPasswordScreen(onBack = { navController.popBackStack() })
        }

        composable("support") {
            SupportScreen(onBack = { navController.popBackStack() })
        }

        composable("messages") {
            MessagesScreen(onBack = { navController.popBackStack() })
        }

        composable("notifications") {
            NotificationsScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = "map?lat={lat}&lng={lng}",
            arguments = listOf(
                navArgument("lat") {
                    type = NavType.FloatType
                    defaultValue = -1f
                },
                navArgument("lng") {
                    type = NavType.FloatType
                    defaultValue = -1f
                }
            )
        ) {
            val lat = it.arguments?.getFloat("lat")
            val lng = it.arguments?.getFloat("lng")
            UnifiedMapScreen(
                lat = if (lat == -1f) null else lat?.toDouble(),
                lng = if (lng == -1f) null else lng?.toDouble()
            )
        }
    }
}
