package com.example.ecosystem.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

class FirebaseAccountRepository(context: Context) {
    private val auth: FirebaseAuth? = FirebaseApp.getApps(context)
        .firstOrNull()
        ?.let(FirebaseAuth::getInstance)

    fun createAccount(
        email: String,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            onError("Firebase isn't configured. Add app/google-services.json and sync Gradle.")
            return
        }

        firebaseAuth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result -> onSuccess(result.user?.email ?: email) }
            .addOnFailureListener { exception ->
                onError(exception.localizedMessage ?: "Unable to create the account.")
            }
    }
}
