package com.maintrak.app.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val uid: String,
    val displayName: String,
    val email: String,
    val role: UserRole,
    val department: Department,
    val pin: String? = null,
    val fcmToken: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

enum class UserRole {
    REPORTER,
    HOUSEKEEPER,
    HEAD_HOUSEKEEPER,
    CHIEF_ENGINEER,
    GENERAL_MANAGER,
    ADMIN
}

enum class Department {
    KITCHEN, HOUSEKEEPING, MAINTENANCE, MANAGEMENT, ENGINEERING, FACILITIES
}
