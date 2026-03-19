
package com.hemocloud.app.data.model

data class Notification(
    val id: String = "",
    val userId: String = "",
    val message: String = "",
    val requestId: String = "",
    val timestamp: Long = 0,
    val isRead: Boolean = false,
    val type: String = ""
)
