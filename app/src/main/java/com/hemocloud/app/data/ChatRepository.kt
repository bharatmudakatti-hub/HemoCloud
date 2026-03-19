package com.hemocloud.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ChatRepository(private val db: FirebaseFirestore) {

    suspend fun getOrCreateConversation(selfUid: String, otherUid: String): String {
        val userIds = listOf(selfUid, otherUid).sorted()
        val query = db.collection("conversations")
            .whereEqualTo("userIds", userIds)

        val documents = query.get().await().documents

        return if (documents.isNotEmpty()) {
            documents.first().id
        } else {
            val newConversation = Conversation(
                userIds = userIds
            )
            val documentReference = db.collection("conversations").add(newConversation).await()
            documentReference.id
        }
    }

    fun getConversations(userId: String): Flow<List<Conversation>> = callbackFlow {
        val listener = db.collection("conversations")
            .whereArrayContains("userIds", userId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val conversations = snapshot.toObjects(Conversation::class.java)
                    trySend(conversations)
                }
            }
        awaitClose { listener.remove() }
    }

    fun getMessages(conversationId: String): Flow<List<Message>> = callbackFlow {
        val listener = db.collection("conversations").document(conversationId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val messages = snapshot.toObjects(Message::class.java)
                    trySend(messages)
                }
            }

        awaitClose { listener.remove() }
    }

    suspend fun sendMessage(conversationId: String, message: Message) {
        val conversationRef = db.collection("conversations").document(conversationId)
        val messageRef = conversationRef.collection("messages").document()

        db.runBatch {
            it.set(messageRef, message.copy(id = messageRef.id, conversationId = conversationId))
            it.update(conversationRef, "lastMessage", message, "timestamp", message.timestamp)
        }.await()
    }
}
