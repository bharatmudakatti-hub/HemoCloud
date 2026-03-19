package com.hemocloud.app.util

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

suspend fun updateUserLocation(
    uid: String,
    lat: Double,
    lng: Double,
    db: FirebaseFirestore
) {
    val geohash = GeoHash.encode(lat, lng, 5)

    val data = mapOf(
        "location" to mapOf(
            "lat" to lat,
            "lng" to lng
        ),
        "geohash" to geohash,
        "lastActiveAt" to Timestamp.now()
    )

    db.collection("users")
        .document(uid)
        .update(data)
        .await()
}
