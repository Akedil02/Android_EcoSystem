package com.example.ecosystem.domain.repository

import com.example.ecosystem.domain.model.CloudTrip
import kotlinx.coroutines.flow.Flow

interface CloudTripRepository {
    fun observeTrips(): Flow<List<CloudTrip>>
    suspend fun addTrip(title: String)
    suspend fun setDone(id: String, done: Boolean)
    suspend fun deleteTrip(id: String)
}
