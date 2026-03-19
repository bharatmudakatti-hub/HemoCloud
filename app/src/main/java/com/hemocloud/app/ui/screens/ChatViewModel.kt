package com.hemocloud.app.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.hemocloud.app.data.ChatRepository
import com.hemocloud.app.data.Message
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date

class ChatViewModel(
    private val chatRepository: ChatRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val conversationId: String = savedStateHandle.get<String>("conversationId")!!

    val messages: StateFlow<List<Message>> = chatRepository.getMessages(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun sendMessage(text: String) {
        viewModelScope.launch {
            val senderId = Firebase.auth.currentUser?.uid
            if (senderId != null) {
                val message = Message(
                    senderId = senderId,
                    text = text,
                    timestamp = Date()
                )
                chatRepository.sendMessage(conversationId, message)
            }
        }
    }
}
