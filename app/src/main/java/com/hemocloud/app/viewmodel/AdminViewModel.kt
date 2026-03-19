package com.hemocloud.app.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.hemocloud.app.data.model.BloodInventory
import com.hemocloud.app.data.UserProfile
import com.hemocloud.app.data.model.Request
import com.hemocloud.app.data.RequestNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class AdminReportData(
    val totalUsers: Int = 0,
    val totalRequests: Int = 0,
    val totalInventory: Int = 0,
    val requestsByStatus: Map<String, Int> = emptyMap()
)

class AdminViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    private val _users = MutableStateFlow<List<UserProfile>>(emptyList())
    val users: StateFlow<List<UserProfile>> = _users

    private val _bloodInventory = MutableStateFlow<List<BloodInventory>>(emptyList())
    val bloodInventory: StateFlow<List<BloodInventory>> = _bloodInventory
    
    private val _requests = MutableStateFlow<List<Request>>(emptyList())
    val requests: StateFlow<List<Request>> = _requests

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    
    private val _hasError = MutableStateFlow(false)
    val hasError: StateFlow<Boolean> = _hasError

    private val _reportData = MutableStateFlow(AdminReportData())
    val reportData: StateFlow<AdminReportData> = _reportData

    fun fetchRequests() {
        viewModelScope.launch {
            _isLoading.value = true
            _hasError.value = false
            db.collection("requests")
                .get()
                .addOnSuccessListener { snapshot ->
                    try {
                        val list = snapshot.documents.mapNotNull { doc ->
                            try {
                                doc.toObject(Request::class.java)?.copy(id = doc.id)
                            } catch (e: Exception) {
                                Log.e("AdminViewModel", "Error parsing request ${doc.id}", e)
                                null
                            }
                        }
                        _requests.value = list
                    } catch (e: Exception) {
                        Log.e("AdminViewModel", "Error processing requests", e)
                        _hasError.value = true
                    } finally {
                        _isLoading.value = false
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("AdminViewModel", "Error fetching requests", e)
                    _isLoading.value = false
                    _hasError.value = true
                }
        }
    }

    fun updateRequestStatus(request: Request, newStatus: String) {
        viewModelScope.launch {
            try {
                if (newStatus == "Fulfilled" && request.assignedDonorId != null) {
                    db.runTransaction { transaction ->
                        val requestRef = db.collection("requests").document(request.id)
                        val donorRef = db.collection("users").document(request.assignedDonorId)
                        val donationRef = db.collection("donations").document()

                        transaction.update(requestRef, "status", "Fulfilled")

                        val now = Timestamp.now()
                        transaction.update(donorRef, "lastDonationDate", now)

                        val donationData = mapOf(
                            "donorId" to request.assignedDonorId,
                            "requestId" to request.id,
                            "bloodGroup" to request.bloodGroup,
                            "units" to request.unitsRequested,
                            "date" to now,
                            "status" to "completed",
                            "patientName" to request.patientName
                        )
                        transaction.set(donationRef, donationData)
                    }.await()
                } else {
                    db.collection("requests").document(request.id)
                        .update("status", newStatus)
                        .await()
                }
                fetchRequests()
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error updating status: ${e.message}")
            }
        }
    }

    fun fetchUsers() {
        viewModelScope.launch {
            _isLoading.value = true
            _hasError.value = false
            db.collection("users")
                .get()
                .addOnSuccessListener { snapshot ->
                    val list = snapshot.documents.mapNotNull { doc ->
                        UserProfile(
                            uid = doc.id,
                            name = doc.getString("name") ?: "N/A",
                            email = doc.getString("email") ?: "",
                            role = doc.getString("role") ?: "",
                            bloodGroup = doc.getString("bloodGroup") ?: "",
                            phone = doc.getString("phone") ?: "",
                            lastDonationDate = doc.getTimestamp("lastDonationDate")
                        )
                    }
                    _users.value = list
                    _isLoading.value = false
                }
                .addOnFailureListener {
                    _isLoading.value = false
                    _hasError.value = true
                }
        }
    }

    fun deleteUser(user: UserProfile) {
        db.collection("users").document(user.uid).delete()
    }

    fun fetchBloodInventory() {
        viewModelScope.launch {
            _isLoading.value = true
            _hasError.value = false
            db.collection("inventory")
                .get()
                .addOnSuccessListener { snapshot ->
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(BloodInventory::class.java)?.copy(id = doc.id)
                    }
                    _bloodInventory.value = list
                    _isLoading.value = false
                }
                .addOnFailureListener {
                    _isLoading.value = false
                    _hasError.value = true
                }
        }
    }

    fun updateBloodInventory(inventory: BloodInventory) {
        viewModelScope.launch {
            val docRef = if (inventory.id.isEmpty()) {
                db.collection("inventory").document()
            } else {
                db.collection("inventory").document(inventory.id)
            }
            
            docRef.set(inventory.copy(id = docRef.id))
                .addOnSuccessListener {
                    fetchBloodInventory()
                }
        }
    }

    fun fetchReportData() {
        viewModelScope.launch {
            _isLoading.value = true
            _hasError.value = false
            try {
                val usersSnap = db.collection("users").get().await()
                val reqSnap = db.collection("requests").get().await()
                val invSnap = db.collection("inventory").get().await()

                val totalUsers = usersSnap.size()
                val totalRequests = reqSnap.size()
                val requestsByStatus = reqSnap.documents
                    .mapNotNull { it.getString("status") }
                    .groupingBy { it }
                    .eachCount()
                val totalInventory = invSnap.documents.sumOf {
                    it.getLong("units")?.toInt() ?: 0
                }

                _reportData.value = AdminReportData(
                    totalUsers = totalUsers,
                    totalRequests = totalRequests,
                    totalInventory = totalInventory,
                    requestsByStatus = requestsByStatus
                )
            } catch (e: Exception) {
                _hasError.value = true
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun approveRequest(request: Request, donorId: String) {
        viewModelScope.launch {
            db.collection("requests").document(request.id)
                .update("status", "approved")
                .addOnSuccessListener {
                    RequestNotifier.notifyAdminApproval(
                        requestId = request.id,
                        patientId = request.requesterId,
                        donorId = donorId
                    )
                    fetchRequests()
                }
        }
    }
}
