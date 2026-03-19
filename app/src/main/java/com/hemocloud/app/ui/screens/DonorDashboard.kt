package com.hemocloud.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.hemocloud.app.R
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

private val DarkPrimary = Color(0xFF1C2A4D)
private val DarkSecondary = Color(0xFF2A3A6A)
private val AccentColor = Color(0xFFE91E63)
private val TextColor = Color.White
private val TextColorSecondary = Color.White.copy(alpha = 0.7f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonorDashboard(
    onOpenProfile: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenCurrentRequests: () -> Unit,
    onOpenNotifications: () -> Unit,
    onLogout: () -> Unit
) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
    val db = FirebaseFirestore.getInstance()
    val scope = rememberCoroutineScope()

    var bloodGroup by remember { mutableStateOf<String?>(null) }
    var requests by remember { mutableStateOf<List<DocumentSnapshot>>(emptyList()) }
    var loadingRequests by remember { mutableStateOf(true) }


    LaunchedEffect(uid) {
        val snap = db.collection("users").document(uid).get().await()
        bloodGroup = snap.getString("bloodGroup")

        if (bloodGroup != null) {
            try {
                val requestSnap = db.collection("requests")
                    .whereEqualTo("status", "open")
                    .whereEqualTo("bloodGroup", bloodGroup)
                    .limit(3)
                    .get()
                    .await()
                requests = requestSnap.documents.sortedByDescending { doc ->
                    (doc.get("createdAt") as? Timestamp)?.toDate()?.time ?: 0L
                }
            } finally {
                loadingRequests = false
            }
        } else {
            loadingRequests = false
        }
    }

    Scaffold(
        containerColor = DarkPrimary,
        topBar = {
            TopAppBar(
                title = { Text("Donor Hub", color = TextColor, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    Image(
                        painter = painterResource(R.drawable.hemocloud_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                    )
                },
                actions = {
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            AppBottomNavigation(
                onOpenProfile,
                onOpenHistory,
                onOpenMap,
                onOpenNotifications,
                onLogout,
                uid
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            MapCard(onOpenMap = onOpenMap)
            Spacer(Modifier.height(24.dp))
            RequestsSection(loadingRequests, requests, onOpenCurrentRequests)
        }
    }
}

@Composable
private fun MapCard(onOpenMap: () -> Unit) {
    Card(
        onClick = onOpenMap,
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(AccentColor, Color(0xFFC2185B))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Map Icon",
                    tint = Color.White,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Nearby Patients & Hospitals",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp
                )
                Text(
                    text = "Locate patients in need and nearby medical centers",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun RequestsSection(
    loadingRequests: Boolean,
    requests: List<DocumentSnapshot>,
    onOpenCurrentRequests: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Urgent Requests",
            color = TextColor,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )
        TextButton(onClick = onOpenCurrentRequests) {
            Text("View All", color = AccentColor)
        }
    }


    Spacer(Modifier.height(8.dp))

    when {
        loadingRequests -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(
                    color = AccentColor
                )
            }
        }
        requests.isEmpty() -> {
            Text(
                "No open requests for your blood group at the moment.",
                color = TextColorSecondary
            )
        }
        else -> {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(requests, key = { it.id }) { doc ->
                    RequestCardDashboard(doc = doc)
                }
            }
        }
    }
}

@Composable
private fun RequestCardDashboard(doc: DocumentSnapshot) {
    val data = doc.data ?: return
    val bg = data["bloodGroup"] as? String ?: "-"
    val units = (data["unitsRequested"] as? Number)?.toInt() ?: 1
    val type = data["requesterType"] as? String ?: "patient"
    val createdAt = (data["createdAt"] as? Timestamp)?.toDate()
    val sdf = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSecondary),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Blood Group: $bg",
                    fontWeight = FontWeight.Bold,
                    color = TextColor,
                    fontSize = 18.sp
                )
                Text(
                    createdAt?.let { sdf.format(it) } ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextColorSecondary
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "$units unit(s) needed by a $type",
                color = TextColor,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun AppBottomNavigation(
    onOpenProfile: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenNotifications: () -> Unit,
    onLogout: () -> Unit,
    uid: String
) {
    val scope = rememberCoroutineScope()
    NavigationBar(
        containerColor = DarkSecondary,
    ) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
            label = { Text("Home") },
            selected = true,
            onClick = { },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AccentColor,
                unselectedIconColor = TextColorSecondary,
                selectedTextColor = AccentColor,
                unselectedTextColor = TextColorSecondary,
                indicatorColor = DarkPrimary
            )
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Map, contentDescription = "Map") },
            label = { Text("Map") },
            selected = false,
            onClick = onOpenMap,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AccentColor,
                unselectedIconColor = TextColorSecondary,
                selectedTextColor = AccentColor,
                unselectedTextColor = TextColorSecondary,
                indicatorColor = DarkPrimary
            )
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Notifications, contentDescription = "Notifications") },
            label = { Text("Notifications") },
            selected = false,
            onClick = onOpenNotifications,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AccentColor,
                unselectedIconColor = TextColorSecondary,
                selectedTextColor = AccentColor,
                unselectedTextColor = TextColorSecondary,
                indicatorColor = DarkPrimary
            )
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
            label = { Text("Profile") },
            selected = false,
            onClick = onOpenProfile,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AccentColor,
                unselectedIconColor = TextColorSecondary,
                selectedTextColor = AccentColor,
                unselectedTextColor = TextColorSecondary,
                indicatorColor = DarkPrimary
            )
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.History, contentDescription = "History") },
            label = { Text("History") },
            selected = false,
            onClick = onOpenHistory,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AccentColor,
                unselectedIconColor = TextColorSecondary,
                selectedTextColor = AccentColor,
                unselectedTextColor = TextColorSecondary,
                indicatorColor = DarkPrimary
            )
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.ExitToApp, contentDescription = "Logout") },
            label = { Text("Logout") },
            selected = false,
            onClick = {
                scope.launch {
                    onLogout()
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
