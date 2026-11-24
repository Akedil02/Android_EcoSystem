package com.example.ecosystem.domain.repository

/** Authentication operations exposed to the presentation layer. */
interface AuthRepository {
    fun createAccount(
        email: String,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    )
}
