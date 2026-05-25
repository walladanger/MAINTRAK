package com.maintrak.app.domain.usecase

import com.maintrak.app.domain.model.EmailNotification
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentStatus
import com.maintrak.app.domain.model.EventType
import com.maintrak.app.domain.model.MaintenanceEvent
import com.maintrak.app.domain.model.NotificationType
import com.maintrak.app.domain.model.User
import com.maintrak.app.domain.repository.EquipmentRepository
import com.maintrak.app.domain.repository.EventRepository
import com.maintrak.app.domain.repository.NotificationRepository
import com.maintrak.app.domain.repository.UserRepository
import java.util.UUID
import javax.inject.Inject

class ChiefApproveUseCase @Inject constructor(
    private val equipmentRepo: EquipmentRepository,
    private val eventRepo: EventRepository,
    private val notificationRepo: NotificationRepository,
    private val userRepo: UserRepository
) {
    suspend fun approve(
        equipment: Equipment,
        chief: User,
        signOffNote: String,
        signaturePayload: String?,
        allStaffEmails: List<String>,
        gmEmail: String
    ): Result<Unit> = runCatching {
        val updated = equipment.copy(
            status = EquipmentStatus.OPERATIONAL,
            lastServiceDate = System.currentTimeMillis(),
            isSynced = false
        )
        equipmentRepo.updateEquipment(updated)

        val event = MaintenanceEvent(
            eventId = UUID.randomUUID().toString(),
            equipmentId = equipment.id,
            type = EventType.CHIEF_APPROVED,
            description = signOffNote,
            performedByUid = chief.uid,
            performedByName = chief.displayName,
            signaturePayload = signaturePayload,
            isSynced = false
        )
        eventRepo.saveEvent(event)

        val roomInfo = equipment.roomNumber?.let { " — Room $it" } ?: ""
        val notification = EmailNotification(
            notificationId = UUID.randomUUID().toString(),
            type = NotificationType.COMPLETION_RELEASE,
            equipmentId = equipment.id,
            equipmentName = equipment.name,
            layer = equipment.layer,
            roomNumber = equipment.roomNumber,
            triggeredByUid = chief.uid,
            triggeredByName = chief.displayName,
            recipients = allStaffEmails,
            subject = "REPAIR COMPLETE — ${equipment.name}$roomInfo [${equipment.id}]",
            bodyMarkdown = buildCompletionEmailBody(equipment, chief, signOffNote, roomInfo),
            requiresChiefApproval = true,
            chiefApprovedByUid = chief.uid,
            chiefApprovedAt = System.currentTimeMillis()
        )
        notificationRepo.createNotification(notification)
    }

    suspend fun reject(
        equipment: Equipment,
        chief: User,
        rejectionReason: String
    ): Result<Unit> = runCatching {
        val updated = equipment.copy(
            status = EquipmentStatus.NEEDS_REPAIR,
            lastKnownComment = "REJECTED: $rejectionReason",
            isSynced = false
        )
        equipmentRepo.updateEquipment(updated)

        val event = MaintenanceEvent(
            eventId = UUID.randomUUID().toString(),
            equipmentId = equipment.id,
            type = EventType.CHIEF_REJECTED,
            description = rejectionReason,
            performedByUid = chief.uid,
            performedByName = chief.displayName,
            isSynced = false
        )
        eventRepo.saveEvent(event)
    }

    private fun buildCompletionEmailBody(
        equipment: Equipment,
        chief: User,
        signOffNote: String,
        roomInfo: String
    ) = """
        ## Repair Completed — ${equipment.name}$roomInfo

        **Equipment ID:** ${equipment.id}
        **Location:** ${equipment.location}
        **Status:** OPERATIONAL

        **Approved by:** ${chief.displayName} (Chief Engineer)
        **Date/Time:** ${java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}

        **Sign-off Notes:**
        $signOffNote

        This equipment is now back in service.
    """.trimIndent()
}
