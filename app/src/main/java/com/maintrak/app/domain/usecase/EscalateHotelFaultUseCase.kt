package com.maintrak.app.domain.usecase

import com.maintrak.app.domain.model.EmailNotification
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.NotificationType
import com.maintrak.app.domain.model.User
import com.maintrak.app.domain.repository.NotificationRepository
import java.util.UUID
import javax.inject.Inject

class EscalateHotelFaultUseCase @Inject constructor(
    private val notificationRepo: NotificationRepository
) {
    suspend operator fun invoke(
        equipment: Equipment,
        headHousekeeper: User,
        additionalNotes: String,
        gmEmail: String,
        chiefEmail: String
    ): Result<Unit> = runCatching {
        val roomInfo = equipment.roomNumber?.let { " — Room $it" } ?: ""
        val notification = EmailNotification(
            notificationId = UUID.randomUUID().toString(),
            type = NotificationType.FAULT_ALERT,
            equipmentId = equipment.id,
            equipmentName = equipment.name,
            layer = equipment.layer,
            roomNumber = equipment.roomNumber,
            triggeredByUid = headHousekeeper.uid,
            triggeredByName = headHousekeeper.displayName,
            recipients = listOf(gmEmail, chiefEmail),
            subject = "ESCALATED FAULT — ${equipment.name}$roomInfo [${equipment.id}]",
            bodyMarkdown = """
                ## Hotel Room Fault Escalated — ${equipment.name}$roomInfo

                **Equipment ID:** ${equipment.id}
                **Floor:** ${equipment.floor}
                **Room:** ${equipment.roomNumber}

                **Escalated by:** ${headHousekeeper.displayName} (Head Housekeeper)
                **Date/Time:** ${java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}

                **Original Fault:** ${equipment.lastKnownComment}

                **Additional Notes:**
                $additionalNotes

                This fault has been escalated for immediate attention.
            """.trimIndent(),
            requiresChiefApproval = false
        )
        notificationRepo.createNotification(notification)
    }
}
