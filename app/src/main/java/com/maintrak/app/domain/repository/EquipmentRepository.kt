package com.maintrak.app.domain.repository

import com.maintrak.app.domain.model.AssetLayer
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentStatus
import kotlinx.coroutines.flow.Flow

interface EquipmentRepository {
    fun getAllEquipment(): Flow<List<Equipment>>
    fun getEquipmentByLayer(layer: AssetLayer): Flow<List<Equipment>>
    fun getEquipmentById(id: String): Flow<Equipment?>
    suspend fun getEquipmentByIdOnce(id: String): Equipment?
    fun getEquipmentByStatus(status: EquipmentStatus): Flow<List<Equipment>>
    fun getDistinctFloors(): Flow<List<Int>>
    fun getEquipmentByFloor(floor: Int): Flow<List<Equipment>>
    fun searchEquipment(query: String): Flow<List<Equipment>>
    fun countByStatus(status: EquipmentStatus): Flow<Int>
    fun countAll(): Flow<Int>
    suspend fun saveEquipment(equipment: Equipment)
    suspend fun updateEquipment(equipment: Equipment)
    suspend fun deleteEquipment(id: String)
    suspend fun syncPendingToFirestore()
    suspend fun syncFromFirestore()
}
