package com.hemocloud.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

data class Request(
    val id: String = "",
    val patientName: String = "",
    val hospitalName: String = "",
    val bloodGroup: String = "",
    val location: GeoPoint? = null,
    val status: String = "",
    val createdAt: Timestamp? = null,
    val requesterId: String = "",
    val requesterType: String = "",
    val unitsRequested: Int = 0,
    val priority: String = "normal",
    val neededBy: String = "",
    val notes: String = "",
    val assignedDonorId: String? = null,
    val assignedAt: Timestamp? = null
)
