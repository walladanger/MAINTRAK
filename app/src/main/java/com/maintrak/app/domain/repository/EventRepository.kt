package com.maintrak.app.domain.repository

import com.maintrak.app.domain.model.MaintenanceEvent
import kotlinx.coroutines.flow.Flow

interface EventRepository {
    fun getAllEvents(): Flow<List<MaintenanceEvent>>
    fun getEventsByEquipment(equipmentId: String): Flow<List<MaintenanceEvent>>
    fun getRecentEvents(limit: Int = 50): Flow<List<MaintenanceEvent>>
    suspend fun saveEvent(event: MaintenanceEvent)
    suspend fun syncPendingToFirestore()
    suspend fun syncFromFirestore()
}
