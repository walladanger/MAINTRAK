package com.maintrak.app.data.local.dao

import androidx.room.*
import com.maintrak.app.domain.model.AssetLayer
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface EquipmentDao {

    @Query("SELECT * FROM equipment ORDER BY id ASC")
    fun getAllEquipment(): Flow<List<Equipment>>

    @Query("SELECT * FROM equipment WHERE layer = :layer ORDER BY id ASC")
    fun getEquipmentByLayer(layer: AssetLayer): Flow<List<Equipment>>

    @Query("SELECT * FROM equipment WHERE id = :id")
    fun getEquipmentById(id: String): Flow<Equipment?>

    @Query("SELECT * FROM equipment WHERE id = :id")
    suspend fun getEquipmentByIdOnce(id: String): Equipment?

    @Query("SELECT * FROM equipment WHERE status = :status")
    fun getEquipmentByStatus(status: EquipmentStatus): Flow<List<Equipment>>

    @Query("SELECT * FROM equipment WHERE isSynced = 0")
    suspend fun getUnsyncedEquipment(): List<Equipment>

    @Query("SELECT * FROM equipment WHERE roomNumber = :roomNumber LIMIT 1")
    suspend fun getEquipmentByRoom(roomNumber: String): Equipment?

    @Query("SELECT COUNT(*) FROM equipment WHERE status = :status")
    fun countByStatus(status: EquipmentStatus): Flow<Int>

    @Query("SELECT COUNT(*) FROM equipment")
    fun countAll(): Flow<Int>

    @Query("SELECT DISTINCT floor FROM equipment WHERE layer = 'HOTEL_ROOM' AND floor IS NOT NULL ORDER BY floor ASC")
    fun getDistinctFloors(): Flow<List<Int>>

    @Query("SELECT * FROM equipment WHERE layer = 'HOTEL_ROOM' AND floor = :floor ORDER BY roomNumber ASC")
    fun getEquipmentByFloor(floor: Int): Flow<List<Equipment>>

    @Query("""SELECT * FROM equipment WHERE
        (name LIKE '%' || :query || '%' OR id LIKE '%' || :query || '%' OR location LIKE '%' || :query || '%')""")
    fun searchEquipment(query: String): Flow<List<Equipment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEquipment(equipment: Equipment)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(equipment: List<Equipment>)

    @Update
    suspend fun updateEquipment(equipment: Equipment)

    @Delete
    suspend fun deleteEquipment(equipment: Equipment)

    @Query("DELETE FROM equipment WHERE id = :id")
    suspend fun deleteById(id: String)
}
