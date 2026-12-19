package com.example.ecosystem.domain.repository

/** Authentication operations exposed to the presentation layer. */
interface AuthRepository {
    val currentUserId: String?

    val currentEmail: String?

    suspend fun signIn(email: String, password: String)

    suspend fun signUp(email: String, password: String)

    fun signOut()
}
