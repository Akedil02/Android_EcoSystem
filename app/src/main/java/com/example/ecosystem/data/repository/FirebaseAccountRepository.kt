package com.example.ecosystem.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.example.ecosystem.domain.repository.AuthRepository
import kotlinx.coroutines.tasks.await

class FirebaseAccountRepository(private val auth: FirebaseAuth) : AuthRepository {
    override val currentUserId: String?
        get() = auth.currentUser?.uid

    override suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    override suspend fun signUp(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password).await()
    }

    override fun signOut() = auth.signOut()
}
