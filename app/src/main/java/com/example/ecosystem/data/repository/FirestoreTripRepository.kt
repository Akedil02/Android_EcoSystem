package com.example.ecosystem.data.repository

import com.example.ecosystem.domain.model.CloudTrip
import com.example.ecosystem.domain.repository.CloudTripRepository
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date

class FirestoreTripRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : CloudTripRepository {
    private fun trips() = firestore.collection("users")
        .document(requireNotNull(auth.currentUser?.uid))
        .collection("trips")

    override fun observeTrips(): Flow<List<CloudTrip>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            close(IllegalStateException("Sign in to load your trips."))
            return@callbackFlow
        }
        val registration = firestore.collection("users").document(uid).collection("trips")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) close(error)
                else {
                    val trips = snapshot?.documents?.map { document ->
                        val createdAt = when (val value = document.get("createdAt")) {
                            is Timestamp -> value
                            is Number -> runCatching { Timestamp(Date(value.toLong())) }.getOrNull()
                            else -> null
                        }
                        CloudTrip(
                            id = document.id,
                            pending = document.metadata.hasPendingWrites(),
                            title = (document.get("title") as? String).orEmpty(),
                            done = document.get("done") as? Boolean ?: false,
                            createdAt = createdAt
                        )
                    }.orEmpty()
                    trySend(trips)
                }
            }
        awaitClose { registration.remove() }
    }

    override suspend fun addTrip(title: String) {
        trips().add(CloudTrip(title = title)).await()
    }

    override suspend fun setDone(id: String, done: Boolean) {
        trips().document(id).update("done", done).await()
    }

    override suspend fun deleteTrip(id: String) {
        trips().document(id).delete().await()
    }
}
