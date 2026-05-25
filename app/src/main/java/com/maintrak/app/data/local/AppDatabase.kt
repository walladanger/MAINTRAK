package com.maintrak.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.maintrak.app.data.local.converter.ListConverter
import com.maintrak.app.data.local.converter.StatusConverter
import com.maintrak.app.data.local.dao.EquipmentDao
import com.maintrak.app.data.local.dao.EventDao
import com.maintrak.app.data.local.dao.UserDao
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.MaintenanceEvent
import com.maintrak.app.domain.model.User

@Database(
    entities = [Equipment::class, MaintenanceEvent::class, User::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(StatusConverter::class, ListConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun equipmentDao(): EquipmentDao
    abstract fun eventDao(): EventDao
    abstract fun userDao(): UserDao
}
