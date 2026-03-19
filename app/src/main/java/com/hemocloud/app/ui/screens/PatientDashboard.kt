package com.hemocloud.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.firebase.Timestamp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.hemocloud.app.R
import com.hemocloud.app.data.Donor
import com.hemocloud.app.data.DonorRepository
import com.hemocloud.app.util.getCurrentLocationSuspend
import com.hemocloud.app.util.getFusedClient
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.maplibre.android.geometry.LatLng
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDashboard(
    onOpenProfile: () -> Unit,
    onOpenRequests: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCreateRequest: () -> Unit,
    onOpenNearbyDonors: () -> Unit,
    onLogout: () -> Unit
) {

    val ctx = LocalContext.current
    val uid = Firebase.auth.currentUser?.uid ?: return
    val db = Firebase.firestore

    val repo = remember { DonorRepository(db) }
    val fused = remember { getFusedClient(ctx) }
    val scope = rememberCoroutineScope()

    var myLocation by remember { mutableStateOf<LatLng?>(null) }
    var nearbyDonors by remember { mutableStateOf<List<Donor>>(emptyList()) }
    var bloodGroup by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var openRequests by remember { mutableStateOf<List<DocumentSnapshot>>(emptyList()) }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(
                ctx,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    LaunchedEffect(Unit) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { snap ->
                bloodGroup = snap.getString("bloodGroup")
            }
    }

    LaunchedEffect(bloodGroup) {
        if (bloodGroup == null) return@LaunchedEffect
        loading = true
        try {
            val loc = fused.getCurrentLocationSuspend()
            if (loc != null) {
                myLocation = LatLng(loc.latitude, loc.longitude)
                repo.updateUserLocation(uid, loc.latitude, loc.longitude)
                nearbyDonors = repo.queryNearbyUsers(
                    lat = loc.latitude,
                    lng = loc.longitude,
                    filterRole = "donor",
                    filterBloodGroup = bloodGroup!!
                )
            }
        } catch (e: Exception) {
            Toast.makeText(ctx, "Location error", Toast.LENGTH_SHORT).show()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        try {
            val requestSnap = db.collection("requests")
                .whereEqualTo("requesterId", uid)
                .whereIn("status", listOf("open", "assigned"))
                .get()
                .await()
            openRequests = requestSnap.documents.sortedByDescending { doc ->
                (doc.get("createdAt") as? Timestamp)?.toDate()?.time ?: 0L
            }
        } finally {
            loading = false
        }
    }

    val bg = Brush.linearGradient(
        listOf(Color(0xFF4A0D3A), Color(0xFF102A43), Color(0xFF071A2D))
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Patient Hub", color = Color.White) },
                navigationIcon = {
                    Image(
                        painter = painterResource(R.drawable.hemocloud_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                    )
                },
                actions = {
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenCreateRequest,
                containerColor = Color(0xFFE91E63),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Request")
            }
        },
        bottomBar = {
            BottomAppBar(containerColor = Color(0xFF0B1D33)) {
                BottomNav("Home", Icons.Default.Home, true) {}
                BottomNav("Donors", Icons.Default.People) { onOpenNearbyDonors() }
                BottomNav("Notifications", Icons.Default.Notifications) { onOpenNotifications() }
                BottomNav("Requests", Icons.AutoMirrored.Filled.ListAlt) { onOpenRequests() }
                BottomNav("Profile", Icons.Default.Person) { onOpenProfile() }
                BottomNav("Logout", Icons.AutoMirrored.Filled.ExitToApp) {
                    scope.launch {
                        onLogout()
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .background(bg)
                .padding(padding)
                .padding(16.dp)
        ) {
            Card(
                onClick = onOpenNearbyDonors,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2540))
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = "Map Icon",
                            tint = Color.White,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Nearby Donors",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "View nearby donors on the map",
                            color = Color.LightGray,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "My Open Requests",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )

            Spacer(Modifier.height(8.dp))

            if (loading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else if (openRequests.isEmpty()) {
                Text("You have no active requests.", color = Color.Gray)
            } else {
                LazyColumn {
                    items(openRequests, key = { it.id }) { doc ->
                        OpenRequestCard(doc = doc)
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenRequestCard(doc: DocumentSnapshot) {
    val data = doc.data ?: return
    val bg = data["bloodGroup"] ?: "-"
    val units = (data["unitsRequested"] as? Number)?.toInt() ?: 1
    val status = data["status"] ?: "Unknown"
    val createdAt = (data["createdAt"] as? Timestamp)?.toDate()
    val sdf = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A3A5A))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Blood Group: $bg", fontWeight = FontWeight.Bold, color = Color.White)
            Text("$units unit(s) requested", color = Color.LightGray)
            Spacer(Modifier.height(8.dp))
            Text("Status: $status", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                createdAt?.let { sdf.format(it) } ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
    }
}

@Composable
private fun RowScope.BottomNav(
    label: String,
    icon: ImageVector,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        Modifier
            .weight(1f)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = if (selected) Color.Red else Color.Gray)
        Text(label, fontSize = 11.sp, color = if (selected) Color.Red else Color.Gray)
    }
}
