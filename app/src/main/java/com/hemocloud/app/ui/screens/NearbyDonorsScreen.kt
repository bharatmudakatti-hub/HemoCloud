package com.hemocloud.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.hemocloud.app.data.Donor
import com.hemocloud.app.data.DonorRepository
import kotlinx.coroutines.tasks.await
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyDonorsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = Firebase.firestore
    val auth = Firebase.auth
    val uid = auth.currentUser?.uid
    val donorRepo = remember { DonorRepository(db) }

    var donors by remember { mutableStateOf<List<Donor>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var hospitalLocation by remember { mutableStateOf<LatLng?>(null) }
    var hospitalName by remember { mutableStateOf("Your Hospital") }

    LaunchedEffect(uid) {
        if (uid == null) {
            isLoading = false
            return@LaunchedEffect
        }

        isLoading = true
        try {
            val hospitalDoc = db.collection("users").document(uid).get().await()
            val loc = hospitalDoc.get("location") as? Map<*, *>
            hospitalName = hospitalDoc.getString("name") ?: "Your Hospital"

            val lat = (loc?.get("lat") as? Number)?.toDouble()
            val lng = (loc?.get("lng") as? Number)?.toDouble()

            if (lat != null && lng != null) {
                hospitalLocation = LatLng(lat, lng)
                donors = donorRepo.getRecommendedDonors(lat = lat, lng = lng, bloodGroup = "O+")
            } else {
                Toast.makeText(ctx, "Hospital location not set", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(ctx, e.message ?: "Error loading donors", Toast.LENGTH_LONG).show()
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nearby Donors", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF102A43)
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFF071A2D))
        ) {
            if (isLoading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else if (hospitalLocation != null) {
                AndroidView(
                    factory = { context ->
                        MapView(context).apply {
                            getMapAsync { maplibreMap ->
                                maplibreMap.setStyle(Style.getPredefinedStyle("Streets"))

                                hospitalLocation?.let {
                                    maplibreMap.moveCamera(CameraUpdateFactory.newLatLngZoom(it, 12.0))
                                    maplibreMap.addMarker(
                                        MarkerOptions()
                                            .position(it)
                                            .title(hospitalName)
                                            .snippet("Your Location")
                                    )
                                }

                                donors.forEach { donor ->
                                    val distanceKm = donor.distanceMeters / 1000
                                    maplibreMap.addMarker(
                                        MarkerOptions()
                                            .position(LatLng(donor.lat, donor.lng))
                                            .title(donor.name)
                                            .snippet("Blood Group: ${donor.bloodGroup} | Distance: ${"%.2f".format(distanceKm)} km")
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("Hospital location not available.", modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}