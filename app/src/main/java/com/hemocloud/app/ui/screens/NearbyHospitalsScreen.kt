package com.hemocloud.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.hemocloud.app.data.Donor
import com.hemocloud.app.data.DonorRepository
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyHospitalsScreen(
    onBack: () -> Unit = {},
    onShowOnMap: (Double, Double) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val auth = Firebase.auth
    val db = Firebase.firestore
    val uid = auth.currentUser?.uid ?: return

    val repo = remember { DonorRepository(db) }

    var hospitals by remember { mutableStateOf<List<Donor>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try {
            val userDoc = db.collection("users").document(uid).get().await()

            val loc = userDoc.get("location") as? Map<*, *>
            val lat = (loc?.get("lat") as? Number)?.toDouble()
            val lng = (loc?.get("lng") as? Number)?.toDouble()

            if (lat != null && lng != null) {
                hospitals = repo.queryNearbyUsers(
                    lat = lat,
                    lng = lng,
                    filterRole = "hospital"
                )
            } else {
                Toast.makeText(
                    context,
                    "Your location is not available",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Failed loading hospitals: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        } finally {
            loading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nearby Hospitals") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp)
        ) {
            when {
                loading -> CircularProgressIndicator()
                hospitals.isEmpty() -> Text("No hospitals found nearby.")
                else -> {
                    LazyColumn {
                        items(hospitals) { h ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp)
                                    .clickable {
                                        onShowOnMap(h.lat, h.lng)
                                    }
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(h.name ?: "Hospital")
                                    Text(
                                        "${"%.2f".format(h.distanceMeters / 1000)} km away",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
