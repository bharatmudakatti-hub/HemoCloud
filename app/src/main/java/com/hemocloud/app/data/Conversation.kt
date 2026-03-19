package com.hemocloud.app.data

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Conversation(
    val id: String = "",
    val userIds: List<String> = emptyList(),
    val lastMessage: Message? = null,
    @ServerTimestamp
    val timestamp: Date? = null
)
