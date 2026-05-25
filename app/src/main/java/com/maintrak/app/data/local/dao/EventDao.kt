package com.maintrak.app.data.local.dao

import androidx.room.*
import com.maintrak.app.domain.model.MaintenanceEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("SELECT * FROM maintenance_events ORDER BY timestamp DESC")
    fun getAllEvents(): Flow<List<MaintenanceEvent>>

    @Query("SELECT * FROM maintenance_events WHERE equipmentId = :equipmentId ORDER BY timestamp ASC")
    fun getEventsByEquipment(equipmentId: String): Flow<List<MaintenanceEvent>>

    @Query("SELECT * FROM maintenance_events WHERE isSynced = 0")
    suspend fun getUnsyncedEvents(): List<MaintenanceEvent>

    @Query("SELECT * FROM maintenance_events ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentEvents(limit: Int = 50): Flow<List<MaintenanceEvent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: MaintenanceEvent)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<MaintenanceEvent>)

    @Update
    suspend fun updateEvent(event: MaintenanceEvent)

    @Delete
    suspend fun deleteEvent(event: MaintenanceEvent)
}
