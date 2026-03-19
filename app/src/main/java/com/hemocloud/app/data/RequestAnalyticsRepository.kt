package com.hemocloud.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class RequestAnalyticsRepository(private val db: FirebaseFirestore) {

    suspend fun getRequestAnalytics(hospitalId: String): Map<String, Any> {
        val requests = db.collection("requests")
            .whereEqualTo("requesterId", hospitalId)
            .get()
            .await()

        val fulfilledRequests = requests.filter { it.getString("status") == "fulfilled" }
        val emergencyRequests = requests.filter { it.getString("priority") == "emergency" }

        val avgResponseTime = calculateAverageResponseTime(fulfilledRequests)
        val fulfilledThisMonth = calculateFulfilledThisMonth(fulfilledRequests)
        val emergencySuccessRate = calculateEmergencySuccessRate(emergencyRequests)

        return mapOf(
            "avgResponseTime" to avgResponseTime,
            "fulfilledThisMonth" to fulfilledThisMonth,
            "emergencySuccessRate" to emergencySuccessRate
        )
    }

    private fun calculateAverageResponseTime(requests: List<com.google.firebase.firestore.QueryDocumentSnapshot>): Long {
        if (requests.isEmpty()) return 0

        val totalResponseTime = requests.sumOf { request ->
            val createdAt = request.getTimestamp("createdAt")?.toDate()?.time ?: 0
            val fulfilledAt = request.getTimestamp("fulfilledAt")?.toDate()?.time ?: 0
            if (createdAt > 0 && fulfilledAt > 0) {
                fulfilledAt - createdAt
            } else {
                0
            }
        }

        val avgInMillis = totalResponseTime / requests.size
        return TimeUnit.MILLISECONDS.toHours(avgInMillis)
    }

    private fun calculateFulfilledThisMonth(requests: List<com.google.firebase.firestore.QueryDocumentSnapshot>): Int {
        val currentMonth = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
        return requests.count { request ->
            val fulfilledAt = request.getTimestamp("fulfilledAt")?.toDate()
            fulfilledAt != null && java.util.Calendar.getInstance().apply { time = fulfilledAt }.get(java.util.Calendar.MONTH) == currentMonth
        }
    }

    private fun calculateEmergencySuccessRate(requests: List<com.google.firebase.firestore.QueryDocumentSnapshot>): Int {
        if (requests.isEmpty()) return 0
        val fulfilledEmergencies = requests.count { it.getString("status") == "fulfilled" }
        return (fulfilledEmergencies.toDouble() / requests.size * 100).toInt()
    }
}
