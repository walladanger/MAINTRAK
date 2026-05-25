package com.maintrak.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.maintrak.app.domain.model.AssetLayer
import com.maintrak.app.domain.model.Department
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentCategory
import com.maintrak.app.domain.model.EquipmentStatus
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreEquipmentSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("equipment")

    suspend fun saveEquipment(equipment: Equipment) {
        collection.document(equipment.id).set(equipment.toMap()).await()
    }

    suspend fun getEquipment(id: String): Equipment? {
        val doc = collection.document(id).get().await()
        return doc.takeIf { it.exists() }?.let { fromMap(it.data ?: return null, it.id) }
    }

    suspend fun getAllEquipment(): List<Equipment> {
        val snapshot = collection.get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.data?.let { fromMap(it, doc.id) }
        }
    }

    private fun Equipment.toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "category" to category.name,
        "department" to department.name,
        "location" to location,
        "floor" to floor,
        "roomNumber" to roomNumber,
        "status" to status.name,
        "lastKnownComment" to lastKnownComment,
        "reportedByUid" to reportedByUid,
        "reportedAt" to reportedAt,
        "lastServiceDate" to lastServiceDate,
        "qrPayload" to qrPayload,
        "imageUrls" to imageUrls,
        "layer" to layer.name,
        "isSynced" to true
    )

    private fun fromMap(map: Map<String, Any?>, id: String): Equipment = Equipment(
        id = id,
        name = map["name"] as? String ?: "",
        category = EquipmentCategory.valueOf(map["category"] as? String ?: "OTHER"),
        department = Department.valueOf(map["department"] as? String ?: "MAINTENANCE"),
        location = map["location"] as? String ?: "",
        floor = (map["floor"] as? Long)?.toInt(),
        roomNumber = map["roomNumber"] as? String,
        status = EquipmentStatus.valueOf(map["status"] as? String ?: "OPERATIONAL"),
        lastKnownComment = map["lastKnownComment"] as? String ?: "",
        reportedByUid = map["reportedByUid"] as? String,
        reportedAt = map["reportedAt"] as? Long,
        lastServiceDate = map["lastServiceDate"] as? Long,
        qrPayload = map["qrPayload"] as? String ?: "maintrak://eq/$id",
        imageUrls = (map["imageUrls"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
        layer = AssetLayer.valueOf(map["layer"] as? String ?: "FACILITY"),
        isSynced = true
    )
}
