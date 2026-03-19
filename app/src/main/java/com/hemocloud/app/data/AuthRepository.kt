package com.hemocloud.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.AuthResult
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import kotlinx.coroutines.tasks.await

data class AppUser(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "",
    val createdAt: Timestamp? = null
)

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    suspend fun registerUser(email: String, password: String, name: String, role: String): Result<AppUser> {
        return try {
            val res: AuthResult = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = res.user?.uid ?: throw Exception("uid null")
            val user = AppUser(uid = uid, name = name, email = email, role = role, createdAt = Timestamp.now())
            firestore.collection("users").document(uid).set(user).await()
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun login(email: String, password: String): Result<AppUser> {
        return try {
            val res = auth.signInWithEmailAndPassword(email, password).await()
            val uid = res.user?.uid ?: throw Exception("uid null")
            val snapshot = firestore.collection("users").document(uid).get().await()
            if (!snapshot.exists()) throw Exception("User doc not found")
            val user = snapshot.toObject(AppUser::class.java)!!.copy(uid = uid)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun currentUid(): String? = auth.currentUser?.uid
    suspend fun signOut() {
        auth.signOut()
    }
}
