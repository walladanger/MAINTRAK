package com.maintrak.app.data.repository

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.maintrak.app.data.local.dao.EventDao
import com.maintrak.app.data.remote.FirestoreEventSource
import com.maintrak.app.data.worker.SyncWorker
import com.maintrak.app.domain.model.MaintenanceEvent
import com.maintrak.app.domain.repository.EventRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventRepositoryImpl @Inject constructor(
    private val dao: EventDao,
    private val firestoreSource: FirestoreEventSource,
    @ApplicationContext private val context: Context
) : EventRepository {

    override fun getAllEvents(): Flow<List<MaintenanceEvent>> = dao.getAllEvents()
    override fun getEventsByEquipment(equipmentId: String): Flow<List<MaintenanceEvent>> =
        dao.getEventsByEquipment(equipmentId)
    override fun getRecentEvents(limit: Int): Flow<List<MaintenanceEvent>> = dao.getRecentEvents(limit)

    override suspend fun saveEvent(event: MaintenanceEvent) {
        dao.insertEvent(event.copy(isSynced = false))
        runCatching { firestoreSource.saveEvent(event.copy(isSynced = true)) }
            .onSuccess { dao.updateEvent(event.copy(isSynced = true)) }
            .onFailure { enqueueSyncWorker() }
    }

    override suspend fun syncPendingToFirestore() {
        dao.getUnsyncedEvents().forEach { event ->
            runCatching {
                firestoreSource.saveEvent(event)
                dao.updateEvent(event.copy(isSynced = true))
            }
        }
    }

    override suspend fun syncFromFirestore() {
        val remoteList = firestoreSource.getAllEvents()
        dao.insertAll(remoteList.map { it.copy(isSynced = true) })
    }

    private fun enqueueSyncWorker() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }
}
