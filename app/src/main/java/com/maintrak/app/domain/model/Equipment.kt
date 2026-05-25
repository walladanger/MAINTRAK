package com.maintrak.app.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.maintrak.app.data.local.converter.ListConverter
import com.maintrak.app.data.local.converter.StatusConverter

@Entity(tableName = "equipment")
@TypeConverters(StatusConverter::class, ListConverter::class)
data class Equipment(
    @PrimaryKey val id: String,
    val name: String,
    val category: EquipmentCategory,
    val department: Department,
    val location: String,
    val floor: Int? = null,
    val roomNumber: String? = null,
    val status: EquipmentStatus,
    val lastKnownComment: String = "",
    val reportedByUid: String? = null,
    val reportedAt: Long? = null,
    val lastServiceDate: Long? = null,
    val qrPayload: String,
    val imageUrls: List<String> = emptyList(),
    val layer: AssetLayer,
    val isSynced: Boolean = true
)

enum class EquipmentStatus {
    OPERATIONAL,
    NEEDS_REPAIR,
    PENDING_CHIEF_APPROVAL,
    COMPLETED,
    DECOMMISSIONED
}

enum class EquipmentCategory {
    HVAC, REFRIGERATION, COOKING, DISHWASHING, VENTILATION,
    ELECTRICAL, PLUMBING, FURNITURE, FIXTURES, LINENS,
    BATHROOM, ELECTRONICS, FIRE_SAFETY, ELEVATOR, OTHER
}

enum class AssetLayer {
    FACILITY,
    HOTEL_ROOM
}
