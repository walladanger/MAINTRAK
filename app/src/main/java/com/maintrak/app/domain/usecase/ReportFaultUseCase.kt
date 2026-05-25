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
import java.util.UUID
import javax.inject.Inject

class ReportFaultUseCase @Inject constructor(
    private val equipmentRepo: EquipmentRepository,
    private val eventRepo: EventRepository,
    private val notificationRepo: NotificationRepository
) {
    suspend operator fun invoke(
        equipment: Equipment,
        reporter: User,
        description: String,
        imageUrls: List<String> = emptyList(),
        gmEmail: String,
        chiefEmail: String
    ): Result<Unit> = runCatching {
        val updated = equipment.copy(
            status = EquipmentStatus.NEEDS_REPAIR,
            lastKnownComment = description,
            reportedByUid = reporter.uid,
            reportedAt = System.currentTimeMillis(),
            isSynced = false
        )
        equipmentRepo.updateEquipment(updated)

        val event = MaintenanceEvent(
            eventId = UUID.randomUUID().toString(),
            equipmentId = equipment.id,
            type = EventType.FAULT_REPORTED,
            description = description,
            performedByUid = reporter.uid,
            performedByName = reporter.displayName,
            imageUrls = imageUrls,
            isSynced = false
        )
        eventRepo.saveEvent(event)

        val roomInfo = equipment.roomNumber?.let { " — Room $it" } ?: ""
        val notification = EmailNotification(
            notificationId = UUID.randomUUID().toString(),
            type = NotificationType.FAULT_ALERT,
            equipmentId = equipment.id,
            equipmentName = equipment.name,
            layer = equipment.layer,
            roomNumber = equipment.roomNumber,
            triggeredByUid = reporter.uid,
            triggeredByName = reporter.displayName,
            recipients = listOf(gmEmail, chiefEmail),
            subject = "FAULT REPORTED — ${equipment.name}$roomInfo [${equipment.id}]",
            bodyMarkdown = buildFaultEmailBody(equipment, reporter, description, roomInfo),
            requiresChiefApproval = false
        )
        notificationRepo.createNotification(notification)
    }

    private fun buildFaultEmailBody(
        equipment: Equipment,
        reporter: User,
        description: String,
        roomInfo: String
    ) = """
        ## Fault Report — ${equipment.name}$roomInfo

        **Equipment ID:** ${equipment.id}
        **Location:** ${equipment.location}
        **Category:** ${equipment.category.name}
        **Department:** ${equipment.department.name}

        **Reported by:** ${reporter.displayName} (${reporter.department.name})
        **Date/Time:** ${java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}

        **Fault Description:**
        $description

        Please review and assign a technician at your earliest convenience.
    """.trimIndent()
}
