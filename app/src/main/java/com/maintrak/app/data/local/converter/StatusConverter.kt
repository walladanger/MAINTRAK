package com.maintrak.app.data.local.converter

import androidx.room.TypeConverter
import com.maintrak.app.domain.model.AssetLayer
import com.maintrak.app.domain.model.Department
import com.maintrak.app.domain.model.EquipmentCategory
import com.maintrak.app.domain.model.EquipmentStatus
import com.maintrak.app.domain.model.EventType
import com.maintrak.app.domain.model.UserRole

class StatusConverter {

    @TypeConverter fun fromEquipmentStatus(v: EquipmentStatus): String = v.name
    @TypeConverter fun toEquipmentStatus(v: String): EquipmentStatus = EquipmentStatus.valueOf(v)

    @TypeConverter fun fromEquipmentCategory(v: EquipmentCategory): String = v.name
    @TypeConverter fun toEquipmentCategory(v: String): EquipmentCategory = EquipmentCategory.valueOf(v)

    @TypeConverter fun fromAssetLayer(v: AssetLayer): String = v.name
    @TypeConverter fun toAssetLayer(v: String): AssetLayer = AssetLayer.valueOf(v)

    @TypeConverter fun fromDepartment(v: Department): String = v.name
    @TypeConverter fun toDepartment(v: String): Department = Department.valueOf(v)

    @TypeConverter fun fromUserRole(v: UserRole): String = v.name
    @TypeConverter fun toUserRole(v: String): UserRole = UserRole.valueOf(v)

    @TypeConverter fun fromEventType(v: EventType): String = v.name
    @TypeConverter fun toEventType(v: String): EventType = EventType.valueOf(v)
}
