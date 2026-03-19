package com.hemocloud.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.hemocloud.app.data.model.Notification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class NotificationViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _notifications = MutableStateFlow<List<Notification>>(emptyList())
    val notifications: StateFlow<List<Notification>> = _notifications

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _hasError = MutableStateFlow(false)
    val hasError: StateFlow<Boolean> = _hasError

    fun fetchNotifications() {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            _hasError.value = false
            db.collection("notifications")
                .whereEqualTo("userId", userId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener { snapshot ->
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Notification::class.java)?.copy(id = doc.id)
                    }
                    _notifications.value = list
                    _isLoading.value = false
                }
                .addOnFailureListener {
                    db.collection("notifications")
                        .whereEqualTo("userId", userId)
                        .get()
                        .addOnSuccessListener { snapshot ->
                            val list = snapshot.documents.mapNotNull { doc ->
                                doc.toObject(Notification::class.java)?.copy(id = doc.id)
                            }.sortedByDescending { it.timestamp }
                            _notifications.value = list
                            _isLoading.value = false
                        }
                        .addOnFailureListener {
                            _isLoading.value = false
                            _hasError.value = true
                        }
                }
        }
    }

    fun markAsRead(notification: Notification) {
        db.collection("notifications").document(notification.id)
            .delete()
            .addOnSuccessListener {
                _notifications.value = _notifications.value.filter { it.id != notification.id }
            }
    }

    fun sendNotification(userId: String, message: String, requestId: String, type: String) {
        val notification = Notification(
            userId = userId,
            message = message,
            requestId = requestId,
            timestamp = System.currentTimeMillis(),
            isRead = false,
            type = type
        )
        db.collection("notifications").add(notification)
    }
}
