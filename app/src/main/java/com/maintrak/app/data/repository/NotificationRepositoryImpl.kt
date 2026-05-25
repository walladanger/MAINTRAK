package com.maintrak.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.maintrak.app.domain.model.AssetLayer
import com.maintrak.app.domain.model.EmailNotification
import com.maintrak.app.domain.model.NotificationStatus
import com.maintrak.app.domain.model.NotificationType
import com.maintrak.app.domain.repository.NotificationRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : NotificationRepository {

    private val collection = firestore.collection("notifications")

    override fun getAllNotifications(): Flow<List<EmailNotification>> = callbackFlow {
        val listener = collection
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.data?.let { fromMap(it, doc.id) }
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun createNotification(notification: EmailNotification) {
        collection.document(notification.notificationId).set(notification.toMap()).await()
    }

    override suspend fun approveNotification(notificationId: String, chiefUid: String) {
        collection.document(notificationId).update(
            mapOf(
                "chiefApprovedByUid" to chiefUid,
                "chiefApprovedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    private fun EmailNotification.toMap(): Map<String, Any?> = mapOf(
        "notificationId" to notificationId,
        "type" to type.name,
        "equipmentId" to equipmentId,
        "equipmentName" to equipmentName,
        "layer" to layer.name,
        "roomNumber" to roomNumber,
        "triggeredByUid" to triggeredByUid,
        "triggeredByName" to triggeredByName,
        "recipients" to recipients,
        "subject" to subject,
        "bodyMarkdown" to bodyMarkdown,
        "requiresChiefApproval" to requiresChiefApproval,
        "chiefApprovedByUid" to chiefApprovedByUid,
        "chiefApprovedAt" to chiefApprovedAt,
        "status" to status.name,
        "createdAt" to createdAt
    )

    private fun fromMap(map: Map<String, Any?>, id: String): EmailNotification = EmailNotification(
        notificationId = id,
        type = NotificationType.valueOf(map["type"] as? String ?: "FAULT_ALERT"),
        equipmentId = map["equipmentId"] as? String ?: "",
        equipmentName = map["equipmentName"] as? String ?: "",
        layer = AssetLayer.valueOf(map["layer"] as? String ?: "FACILITY"),
        roomNumber = map["roomNumber"] as? String,
        triggeredByUid = map["triggeredByUid"] as? String ?: "",
        triggeredByName = map["triggeredByName"] as? String ?: "",
        recipients = (map["recipients"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
        subject = map["subject"] as? String ?: "",
        bodyMarkdown = map["bodyMarkdown"] as? String ?: "",
        requiresChiefApproval = map["requiresChiefApproval"] as? Boolean ?: false,
        chiefApprovedByUid = map["chiefApprovedByUid"] as? String,
        chiefApprovedAt = map["chiefApprovedAt"] as? Long,
        status = NotificationStatus.valueOf(map["status"] as? String ?: "PENDING"),
        createdAt = map["createdAt"] as? Long ?: System.currentTimeMillis()
    )
}
