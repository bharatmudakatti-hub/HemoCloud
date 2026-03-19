package com.hemocloud.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class DonorRepository(private val db: FirebaseFirestore) {

    suspend fun getRecommendedDonors(
        lat: Double,
        lng: Double,
        bloodGroup: String
    ): List<Donor> {
        val donors = queryNearbyUsers(
            lat = lat,
            lng = lng,
            filterRole = "donor",
            filterBloodGroup = bloodGroup
        )

        return donors.sortedWith(
            compareByDescending<Donor> { it.availability }
                .thenBy { it.lastDonationDate }
                .thenBy { it.distanceMeters }
        )
    }

    suspend fun queryNearbyUsers(
        lat: Double,
        lng: Double,
        filterRole: String,
        filterBloodGroup: String? = null
    ): List<Donor> {
        val query = if (filterBloodGroup != null) {
            db.collection("users")
                .whereEqualTo("role", filterRole)
                .whereEqualTo("bloodGroup", filterBloodGroup)
        } else {
            db.collection("users")
                .whereEqualTo("role", filterRole)
        }

        val donors = query.get().await().toObjects(Donor::class.java)

        donors.forEach {
            it.distanceMeters = calculateDistance(lat, lng, it.lat, it.lng)
        }

        return donors
    }

    suspend fun updateUserLocation(uid: String, lat: Double, lng: Double) {
        db.collection("users").document(uid).update(mapOf(
            "lat" to lat,
            "lng" to lng
        )).await()
    }

    suspend fun queryUsersByRole(role: String): List<Donor> {
        return db.collection("users")
            .whereEqualTo("role", role)
            .get()
            .await()
            .toObjects(Donor::class.java)
    }

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371e3
        val phi1 = lat1 * Math.PI / 180
        val phi2 = lat2 * Math.PI / 180
        val deltaPhi = (lat2 - lat1) * Math.PI / 180
        val deltaLambda = (lon2 - lon1) * Math.PI / 180

        val a = Math.sin(deltaPhi / 2) * Math.sin(deltaPhi / 2) +
                Math.cos(phi1) * Math.cos(phi2) *
                Math.sin(deltaLambda / 2) * Math.sin(deltaLambda / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))

        return r * c
    }
}
