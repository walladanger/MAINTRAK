package com.maintrak.app.domain.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.maintrak.app.data.local.converter.ListConverter

@Entity(
    tableName = "maintenance_events",
    foreignKeys = [ForeignKey(
        entity = Equipment::class,
        parentColumns = ["id"],
        childColumns = ["equipmentId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["equipmentId"])]
)
@TypeConverters(ListConverter::class)
data class MaintenanceEvent(
    @PrimaryKey val eventId: String,
    val equipmentId: String,
    val type: EventType,
    val description: String,
    val performedByUid: String,
    val performedByName: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val imageUrls: List<String> = emptyList(),
    val signaturePayload: String? = null,
    val isSynced: Boolean = true
)

enum class EventType {
    FAULT_REPORTED,
    REPAIR_STARTED,
    COMPLETION_SUBMITTED,
    CHIEF_APPROVED,
    CHIEF_REJECTED,
    ROUTINE_INSPECTION,
    DECOMMISSION
}
