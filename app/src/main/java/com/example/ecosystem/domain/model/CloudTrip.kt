package com.example.ecosystem.domain.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.ServerTimestamp

data class CloudTrip(
    @DocumentId val id: String = "",
    val title: String = "",
    val done: Boolean = false,
    @get:Exclude val pending: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)
