package com.maintrak.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.maintrak.app.domain.model.EventType
import com.maintrak.app.domain.model.MaintenanceEvent
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreEventSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("maintenance_events")

    suspend fun saveEvent(event: MaintenanceEvent) {
        collection.document(event.eventId).set(event.toMap()).await()
    }

    suspend fun getAllEvents(): List<MaintenanceEvent> {
        val snapshot = collection.get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.data?.let { fromMap(it, doc.id) }
        }
    }

    suspend fun getEventsForEquipment(equipmentId: String): List<MaintenanceEvent> {
        val snapshot = collection.whereEqualTo("equipmentId", equipmentId).get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.data?.let { fromMap(it, doc.id) }
        }
    }

    private fun MaintenanceEvent.toMap(): Map<String, Any?> = mapOf(
        "eventId" to eventId,
        "equipmentId" to equipmentId,
        "type" to type.name,
        "description" to description,
        "performedByUid" to performedByUid,
        "performedByName" to performedByName,
        "timestamp" to timestamp,
        "imageUrls" to imageUrls,
        "signaturePayload" to signaturePayload,
        "isSynced" to true
    )

    private fun fromMap(map: Map<String, Any?>, id: String): MaintenanceEvent = MaintenanceEvent(
        eventId = id,
        equipmentId = map["equipmentId"] as? String ?: "",
        type = EventType.valueOf(map["type"] as? String ?: "FAULT_REPORTED"),
        description = map["description"] as? String ?: "",
        performedByUid = map["performedByUid"] as? String ?: "",
        performedByName = map["performedByName"] as? String ?: "",
        timestamp = map["timestamp"] as? Long ?: System.currentTimeMillis(),
        imageUrls = (map["imageUrls"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
        signaturePayload = map["signaturePayload"] as? String,
        isSynced = true
    )
}
