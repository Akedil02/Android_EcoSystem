package com.example.ecosystem.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.example.ecosystem.domain.repository.AuthRepository
import kotlinx.coroutines.tasks.await

class FirebaseAccountRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val messaging: FirebaseMessaging
) : AuthRepository {
    override val currentUserId: String?
        get() = auth.currentUser?.uid

    override val currentEmail: String?
        get() = auth.currentUser?.email

    override suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
        saveMessagingToken()
    }

    override suspend fun signUp(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password).await()
        saveMessagingToken()
    }

    override fun signOut() = auth.signOut()

    private fun saveMessagingToken() {
        val uid = auth.currentUser?.uid ?: return
        messaging.token.addOnSuccessListener { token ->
            if (auth.currentUser?.uid == uid) {
                firestore.collection("users").document(uid)
                    .set(mapOf("fcmToken" to token), SetOptions.merge())
            }
        }
    }
}
