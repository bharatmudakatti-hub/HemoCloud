package com.hemocloud.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.hemocloud.app.viewmodel.AdminViewModel

private val DarkPrimary = Color(0xFF1C2A4D)
private val DarkSecondary = Color(0xFF2A3A6A)
private val AccentColor = Color(0xFFE91E63)
private val TextColor = Color.White
private val TextColorSecondary = Color.White.copy(alpha = 0.7f)

sealed class AdminScreen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Home : AdminScreen("admin_home", "Home", Icons.Default.Home)
    object Users : AdminScreen("admin_users", "Users", Icons.Default.People)
    object Requests : AdminScreen("admin_requests", "Requests", Icons.Default.RequestPage)
    object Inventory : AdminScreen("admin_inventory", "Inventory", Icons.Default.Inventory)
    object Reports : AdminScreen("admin_reports", "Reports", Icons.Default.Assessment)
    object Map : AdminScreen("admin_map", "Map", Icons.Default.Map)
}

private val adminScreens = listOf(
    AdminScreen.Home,
    AdminScreen.Users,
    AdminScreen.Requests,
    AdminScreen.Inventory,
    AdminScreen.Reports,
    AdminScreen.Map
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboard(
    onLogout: () -> Unit,
    onNavigateToAllNotifications: () -> Unit
) {
    val navController = rememberNavController()

    Scaffold(
        containerColor = DarkPrimary,
        bottomBar = {
            NavigationBar(
                containerColor = DarkSecondary,
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                adminScreens.forEach { screen ->
                    val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = selected,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentColor,
                            unselectedIconColor = TextColorSecondary,
                            selectedTextColor = AccentColor,
                            unselectedTextColor = TextColorSecondary,
                            indicatorColor = DarkPrimary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = AdminScreen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {

            composable(AdminScreen.Home.route) {
                AdminHomeScreen(
                    onLogout = onLogout,
                    onNavigateToAllNotifications = onNavigateToAllNotifications
                )
            }

            composable(AdminScreen.Users.route) {
                AdminUsersScreen(onBack = { navController.popBackStack() })
            }

            composable(AdminScreen.Requests.route) {
                AdminRequestsScreen(onBack = { navController.popBackStack() })
            }

            composable(AdminScreen.Inventory.route) {
                AdminInventoryScreen(onBack = { navController.popBackStack() })
            }

            composable(AdminScreen.Reports.route) {
                AdminReportsScreen(onBack = { navController.popBackStack() })
            }

            composable(AdminScreen.Map.route) {
                AdminMapScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHomeScreen(
    onLogout: () -> Unit,
    onNavigateToAllNotifications: () -> Unit,
    viewModel: AdminViewModel = viewModel()
) {
    val reportData by viewModel.reportData.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.fetchReportData()
    }

    Scaffold(
        containerColor = DarkPrimary,
        topBar = {
            TopAppBar(
                title = { Text("Admin Panel", color = TextColor, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onNavigateToAllNotifications) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = TextColor
                        )
                    }
                    IconButton(onClick = onLogout) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Logout",
                            tint = TextColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {

            Text(
                text = "System Overview",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = TextColor
            )

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DashboardCard(
                    title = "Total Users",
                    value = reportData.totalUsers.toString(),
                    icon = Icons.Default.People
                )
                DashboardCard(
                    title = "Open Requests",
                    value = reportData.totalRequests.toString(),
                    icon = Icons.Default.Bloodtype
                )
                DashboardCard(
                    title = "Total Inventory",
                    value = reportData.totalInventory.toString(),
                    icon = Icons.Default.Inventory
                )
            }
        }
    }
}

@Composable
fun DashboardCard(
    title: String,
    value: String,
    icon: ImageVector
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSecondary),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextColorSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = value,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AccentColor
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AccentColor.copy(alpha = 0.2f),
                modifier = Modifier.size(64.dp)
            )
        }
    }
}
