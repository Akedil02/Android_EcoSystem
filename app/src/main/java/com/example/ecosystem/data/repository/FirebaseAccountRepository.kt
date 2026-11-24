package com.example.ecosystem.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.example.ecosystem.domain.repository.AuthRepository

class FirebaseAccountRepository(private val auth: FirebaseAuth) : AuthRepository {
    override fun createAccount(
        email: String,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result -> onSuccess(result.user?.email ?: email) }
            .addOnFailureListener { exception ->
                onError(exception.localizedMessage ?: "Unable to create the account.")
            }
    }
}
