package com.maintrak.app.domain.model

data class EmailNotification(
    val notificationId: String,
    val type: NotificationType,
    val equipmentId: String,
    val equipmentName: String,
    val layer: AssetLayer,
    val roomNumber: String? = null,
    val triggeredByUid: String,
    val triggeredByName: String,
    val recipients: List<String>,
    val subject: String,
    val bodyMarkdown: String,
    val requiresChiefApproval: Boolean,
    val chiefApprovedByUid: String? = null,
    val chiefApprovedAt: Long? = null,
    val status: NotificationStatus = NotificationStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)

enum class NotificationType {
    FAULT_ALERT,
    COMPLETION_RELEASE,
    REJECTION_NOTICE
}

enum class NotificationStatus {
    PENDING, SENT, FAILED
}

enum class RoomFaultCategory(val displayName: String, val items: List<String>) {
    HVAC("Climate Control", listOf(
        "AC not cooling", "AC not heating", "AC remote missing",
        "Thermostat unresponsive", "Noisy AC unit", "AC leaking water"
    )),
    BATHROOM("Bathroom", listOf(
        "Shower not draining", "No hot water", "Toilet running constantly",
        "Toilet not flushing", "Tap dripping", "Shower pressure low",
        "Extractor fan noisy", "Bathroom light flicker"
    )),
    ELECTRICAL("Electrical", listOf(
        "TV not powering on", "TV remote missing", "USB ports not working",
        "Main light out", "Bedside lamp fault", "Power outlet dead",
        "Safe not opening", "Phone not working"
    )),
    FURNITURE("Furniture & Fixtures", listOf(
        "Bed frame damaged", "Mattress stained", "Curtains off track",
        "Blackout blind broken", "Wardrobe door off hinge", "Mirror cracked",
        "Chair/sofa damaged", "Desk lamp fault"
    )),
    DOOR("Door & Security", listOf(
        "Door lock not reading keycard", "Door not closing properly",
        "Deadbolt stiff", "Peephole missing", "Chain lock broken",
        "Connecting door issue"
    )),
    MISCELLANEOUS("Other", listOf("Free text entry"))
}
