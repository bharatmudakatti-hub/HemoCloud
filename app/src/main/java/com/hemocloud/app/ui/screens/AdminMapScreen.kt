package com.hemocloud.app.ui.screens

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.hemocloud.app.data.UserProfile
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.annotations.MarkerOptions

private const val MAPTILER_STYLE_URL =
    "https://api.maptiler.com/maps/streets/style.json?key=0JYnmq5fYSXvwW6dVTgE"

@Composable
fun AdminMapScreen() {
    val context = LocalContext.current
    val adminId = Firebase.auth.currentUser?.uid ?: return
    var users by remember { mutableStateOf<List<UserProfile>>(emptyList()) }

    val mapView = rememberMapLibreMapViewWithLifecycle(context)

    DisposableEffect(Unit) {
        val listener = Firebase.firestore.collection("users")
            .addSnapshotListener { snapshot, _ ->
                snapshot?.let {
                    users = it.toObjects(UserProfile::class.java)
                        .filter { user -> user.uid != adminId && user.lat != null && user.lng != null }
                }
            }
        onDispose { listener.remove() }
    }

    AndroidView(factory = { mapView }) { mapView ->
        mapView.getMapAsync { map ->
            map.setStyle(Style.Builder().fromUri(MAPTILER_STYLE_URL)) {

                map.clear()

                val boundsBuilder = LatLngBounds.Builder()
                var hasLocation = false

                users.forEach { user ->
                    val lat = user.lat ?: return@forEach
                    val lng = user.lng ?: return@forEach

                    val position = LatLng(lat, lng)

                    map.addMarker(
                        MarkerOptions()
                            .position(position)
                            .title(user.name)
                            .snippet("${user.role} • ${user.bloodGroup ?: "N/A"}")
                    )

                    boundsBuilder.include(position)
                    hasLocation = true
                }

                if (hasLocation) {
                    map.animateCamera(
                        CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 80)
                    )
                }
            }
        }
    }
}

@Composable
fun rememberMapLibreMapViewWithLifecycle(context: Context): MapView {
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context)
    }

    DisposableEffect(Unit) {
        mapView.onStart()
        mapView.onResume()

        onDispose {
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    return mapView
}
