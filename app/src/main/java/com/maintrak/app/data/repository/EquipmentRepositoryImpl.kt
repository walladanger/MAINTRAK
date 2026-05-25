package com.maintrak.app.data.repository

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.maintrak.app.data.local.dao.EquipmentDao
import com.maintrak.app.data.remote.FirestoreEquipmentSource
import com.maintrak.app.data.worker.SyncWorker
import com.maintrak.app.domain.model.AssetLayer
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentStatus
import com.maintrak.app.domain.repository.EquipmentRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EquipmentRepositoryImpl @Inject constructor(
    private val dao: EquipmentDao,
    private val firestoreSource: FirestoreEquipmentSource,
    @ApplicationContext private val context: Context
) : EquipmentRepository {

    override fun getAllEquipment(): Flow<List<Equipment>> = dao.getAllEquipment()
    override fun getEquipmentByLayer(layer: AssetLayer): Flow<List<Equipment>> = dao.getEquipmentByLayer(layer)
    override fun getEquipmentById(id: String): Flow<Equipment?> = dao.getEquipmentById(id)
    override suspend fun getEquipmentByIdOnce(id: String): Equipment? = dao.getEquipmentByIdOnce(id)
    override fun getEquipmentByStatus(status: EquipmentStatus): Flow<List<Equipment>> = dao.getEquipmentByStatus(status)
    override fun getDistinctFloors(): Flow<List<Int>> = dao.getDistinctFloors()
    override fun getEquipmentByFloor(floor: Int): Flow<List<Equipment>> = dao.getEquipmentByFloor(floor)
    override fun searchEquipment(query: String): Flow<List<Equipment>> = dao.searchEquipment(query)
    override fun countByStatus(status: EquipmentStatus): Flow<Int> = dao.countByStatus(status)
    override fun countAll(): Flow<Int> = dao.countAll()

    override suspend fun saveEquipment(equipment: Equipment) {
        dao.insertEquipment(equipment.copy(isSynced = false))
        tryFirestoreWrite(equipment) { firestoreSource.saveEquipment(it) }
    }

    override suspend fun updateEquipment(equipment: Equipment) {
        dao.updateEquipment(equipment.copy(isSynced = false))
        tryFirestoreWrite(equipment) { firestoreSource.saveEquipment(it) }
    }

    override suspend fun deleteEquipment(id: String) {
        dao.deleteById(id)
    }

    override suspend fun syncPendingToFirestore() {
        dao.getUnsyncedEquipment().forEach { equipment ->
            runCatching {
                firestoreSource.saveEquipment(equipment)
                dao.updateEquipment(equipment.copy(isSynced = true))
            }
        }
    }

    override suspend fun syncFromFirestore() {
        val remoteList = firestoreSource.getAllEquipment()
        dao.insertAll(remoteList.map { it.copy(isSynced = true) })
    }

    private suspend fun tryFirestoreWrite(equipment: Equipment, write: suspend (Equipment) -> Unit) {
        runCatching { write(equipment.copy(isSynced = true)) }
            .onSuccess { dao.updateEquipment(equipment.copy(isSynced = true)) }
            .onFailure { enqueueSyncWorker() }
    }

    private fun enqueueSyncWorker() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }
}
