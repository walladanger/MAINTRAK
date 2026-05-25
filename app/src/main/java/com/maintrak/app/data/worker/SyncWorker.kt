package com.maintrak.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.maintrak.app.domain.repository.EquipmentRepository
import com.maintrak.app.domain.repository.EventRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val equipmentRepo: EquipmentRepository,
    private val eventRepo: EventRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            equipmentRepo.syncPendingToFirestore()
            eventRepo.syncPendingToFirestore()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 5) Result.retry() else Result.failure()
        }
    }
}
