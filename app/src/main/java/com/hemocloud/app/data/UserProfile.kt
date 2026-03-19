package com.hemocloud.app.data

import com.google.firebase.Timestamp

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val bloodGroup: String = "",
    val role: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val lastDonationDate: Timestamp? = null
)
