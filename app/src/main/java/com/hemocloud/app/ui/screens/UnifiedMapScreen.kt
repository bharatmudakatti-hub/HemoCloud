package com.hemocloud.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.hemocloud.app.data.Donor
import com.hemocloud.app.data.DonorRepository
import com.hemocloud.app.util.getCurrentLocationSuspend
import com.hemocloud.app.util.getFusedClient
import com.hemocloud.app.util.rememberMapViewWithLifecycle
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style

private const val MAPTILER_STYLE =
    "https://api.maptiler.com/maps/streets/style.json?key=Vibp12A6HmWLNDtinjRy"

@Composable
fun UnifiedMapScreen(lat: Double?, lng: Double?) {
    val ctx = LocalContext.current
    val uid = Firebase.auth.currentUser?.uid ?: return
    val db = Firebase.firestore
    val repo = remember { DonorRepository(db) }
    val fused = remember { getFusedClient(ctx) }

    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    val mapView = rememberMapViewWithLifecycle()
    val markers = remember { mutableStateListOf<Marker>() }

    var myLocation by remember { mutableStateOf<LatLng?>(null) }
    var nearbyUsers by remember { mutableStateOf<List<Donor>>(emptyList()) }
    var userRole by remember { mutableStateOf<String?>(null) }
    var userBloodGroup by remember { mutableStateOf<String?>(null) }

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

    LaunchedEffect(mapView) {
        mapView.getMapAsync {
            map = it
            it.setStyle(Style.Builder().fromUri(MAPTILER_STYLE))
        }
    }

    LaunchedEffect(uid) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { snap ->
                userRole = snap.getString("role")
                userBloodGroup = snap.getString("bloodGroup")
            }
    }

    LaunchedEffect(userRole, userBloodGroup) {
        if (userRole == null) return@LaunchedEffect

        try {
            val loc = fused.getCurrentLocationSuspend()
            if (loc != null) {
                myLocation = LatLng(loc.latitude, loc.longitude)
                repo.updateUserLocation(uid, loc.latitude, loc.longitude)
                
                nearbyUsers = when (userRole) {
                    "hospital" -> {
                        val donors = repo.queryNearbyUsers(loc.latitude, loc.longitude, "donor")
                        val patients = repo.queryNearbyUsers(loc.latitude, loc.longitude, "patient")
                        donors + patients
                    }
                    "donor" -> {
                        val hospitals = repo.queryNearbyUsers(loc.latitude, loc.longitude, "hospital")
                        val patients = repo.queryNearbyUsers(loc.latitude, loc.longitude, "patient")
                        hospitals + patients
                    }
                    "patient" -> {
                        val hospitals = repo.queryNearbyUsers(loc.latitude, loc.longitude, "hospital")
                        val donors = if (userBloodGroup != null) {
                            repo.queryNearbyUsers(loc.latitude, loc.longitude, "donor", userBloodGroup)
                        } else {
                            repo.queryNearbyUsers(loc.latitude, loc.longitude, "donor")
                        }
                        hospitals + donors
                    }
                    else -> emptyList()
                }

                val targetLocation = if (lat != null && lng != null) {
                    LatLng(lat, lng)
                } else {
                    myLocation
                }
                map?.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(targetLocation!!, 13.5)
                )
            }
        } catch (e: Exception) {
        }
    }

    LaunchedEffect(map, myLocation, nearbyUsers) {
        val m = map ?: return@LaunchedEffect

        markers.forEach { m.removeMarker(it) }
        markers.clear()

        myLocation?.let {
            markers += m.addMarker(
                MarkerOptions().position(it).title("You (${userRole ?: ""})")
            )
        }

        nearbyUsers.forEach { user ->
            val title = if (user.role == "hospital") {
                "🏥 ${user.name ?: "Hospital"}"
            } else if (user.role == "patient") {
                "🩸 Patient: ${user.name ?: "Anonymous"}"
            } else {
                "${user.name ?: "User"} (${user.role ?: ""})"
            }

            markers += m.addMarker(
                MarkerOptions()
                    .position(LatLng(user.lat, user.lng))
                    .title(title)
                    .snippet("BG: ${user.bloodGroup ?: "N/A"} | ${"%.1f".format(user.distanceMeters / 1000)} km")
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView({ mapView })
    }
}
