
package com.hemocloud.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.hemocloud.app.viewmodel.NotificationViewModel
import kotlinx.coroutines.tasks.await

object RequestNotifier {

    private val notificationViewModel = NotificationViewModel()

    suspend fun notifyNewRequest(db: FirebaseFirestore, requestId: String, bloodGroup: String) {
        val admins = db.collection("users").whereEqualTo("role", "admin").get().await()
        admins.documents.forEach {
            notificationViewModel.sendNotification(
                userId = it.id,
                message = "An urgent blood is needed with $bloodGroup blood group.",
                requestId = requestId,
                type = "new_request"
            )
        }

        val hospitals = db.collection("users").whereEqualTo("role", "hospital").get().await()
        hospitals.documents.forEach {
            notificationViewModel.sendNotification(
                userId = it.id,
                message = "An urgent blood is needed with $bloodGroup blood group.",
                requestId = requestId,
                type = "new_request"
            )
        }

        val donors = db.collection("users").whereEqualTo("bloodGroup", bloodGroup).get().await()
        donors.documents.forEach {
            notificationViewModel.sendNotification(
                userId = it.id,
                message = "An urgent blood is needed with $bloodGroup blood group near you.",
                requestId = requestId,
                type = "new_request"
            )
        }
    }

    fun notifyDonorAcceptance(db: FirebaseFirestore, requestId: String) {
        val admins = db.collection("users").whereEqualTo("role", "admin").get()
        admins.addOnSuccessListener {
            it.documents.forEach {
                notificationViewModel.sendNotification(
                    userId = it.id,
                    message = "Someone is ready to donate for the request.",
                    requestId = requestId,
                    type = "donor_acceptance"
                )
            }
        }
    }

    fun notifyAdminApproval(requestId: String, patientId: String, donorId: String) {
        notificationViewModel.sendNotification(
            userId = patientId,
            message = "Your blood request has been approved.",
            requestId = requestId,
            type = "admin_approval"
        )
        notificationViewModel.sendNotification(
            userId = donorId,
            message = "Your donation has been approved.",
            requestId = requestId,
            type = "admin_approval"
        )
    }
}
