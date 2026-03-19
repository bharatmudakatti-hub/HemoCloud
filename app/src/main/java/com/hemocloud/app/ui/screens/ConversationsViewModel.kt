package com.hemocloud.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hemocloud.app.data.ChatRepository
import com.hemocloud.app.data.Conversation
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ConversationsViewModel(
    private val chatRepository: ChatRepository
) : ViewModel() {

    fun getConversations(userId: String): StateFlow<List<Conversation>> {
        return chatRepository.getConversations(userId)
            .map { conversations ->
                conversations.sortedByDescending { it.lastMessage?.timestamp }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }
}
