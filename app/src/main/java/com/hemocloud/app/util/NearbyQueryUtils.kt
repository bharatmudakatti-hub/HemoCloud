package com.hemocloud.app.util

import android.content.Context
import android.widget.Toast
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

suspend fun loadNearbyUsers(
    context: Context,
    db: FirebaseFirestore,
    map: MapLibreMap?,
    currentUid: String
) {
    if (map == null) return

    val me = db.collection("users").document(currentUid).get().await()
    val myLoc = me.get("location") as? Map<*, *> ?: return
    val myLat = (myLoc["lat"] as Number).toDouble()
    val myLng = (myLoc["lng"] as Number).toDouble()
    val myRole = me.getString("role") ?: return

    val targetRole = if (myRole == "donor") "patient" else "donor"

    val prefix = GeoHash.encode(myLat, myLng, 5)
    val end = prefix + "\uf8ff"

    val snap = db.collection("users")
        .whereEqualTo("role", targetRole)
        .whereGreaterThanOrEqualTo("geohash", prefix)
        .whereLessThan("geohash", end)
        .get()
        .await()

    map.clear()
    var count = 0

    for (doc in snap.documents) {
        val loc = doc.get("location") as? Map<*, *> ?: continue
        val lat = (loc["lat"] as Number).toDouble()
        val lng = (loc["lng"] as Number).toDouble()

        val dist = distanceBetween(myLat, myLng, lat, lng)
        if (dist <= 10_000) {
            count++
            map.addMarker(
                MarkerOptions()
                    .position(LatLng(lat, lng))
                    .title(doc.getString("name") ?: "User")
                    .snippet("${"%.1f".format(dist / 1000)} km away")
            )
        }
    }

    Toast.makeText(context, "Found $count nearby $targetRole(s)", Toast.LENGTH_SHORT).show()
}
