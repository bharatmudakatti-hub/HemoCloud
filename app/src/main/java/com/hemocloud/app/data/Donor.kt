package com.hemocloud.app.data

import com.google.firebase.Timestamp

data class Donor(
    val uid: String = "",
    val name: String? = null,
    val role: String? = null,
    val bloodGroup: String? = null,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    var distanceMeters: Double = 0.0,
    val lastDonationDate: Timestamp? = null,
    val availability: Boolean = true
)
