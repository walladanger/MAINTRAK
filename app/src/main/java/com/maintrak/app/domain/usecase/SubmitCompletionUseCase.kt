package com.maintrak.app.domain.usecase

import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentStatus
import com.maintrak.app.domain.model.EventType
import com.maintrak.app.domain.model.MaintenanceEvent
import com.maintrak.app.domain.model.User
import com.maintrak.app.domain.repository.EquipmentRepository
import com.maintrak.app.domain.repository.EventRepository
import java.util.UUID
import javax.inject.Inject

class SubmitCompletionUseCase @Inject constructor(
    private val equipmentRepo: EquipmentRepository,
    private val eventRepo: EventRepository
) {
    suspend operator fun invoke(
        equipment: Equipment,
        performer: User,
        completionNotes: String,
        imageUrls: List<String> = emptyList()
    ): Result<Unit> = runCatching {
        val updated = equipment.copy(
            status = EquipmentStatus.PENDING_CHIEF_APPROVAL,
            lastKnownComment = completionNotes,
            isSynced = false
        )
        equipmentRepo.updateEquipment(updated)

        val event = MaintenanceEvent(
            eventId = UUID.randomUUID().toString(),
            equipmentId = equipment.id,
            type = EventType.COMPLETION_SUBMITTED,
            description = completionNotes,
            performedByUid = performer.uid,
            performedByName = performer.displayName,
            imageUrls = imageUrls,
            isSynced = false
        )
        eventRepo.saveEvent(event)
    }
}
