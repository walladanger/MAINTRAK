package com.maintrak.app.domain.repository

import com.maintrak.app.domain.model.EmailNotification
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun getAllNotifications(): Flow<List<EmailNotification>>
    suspend fun createNotification(notification: EmailNotification)
    suspend fun approveNotification(notificationId: String, chiefUid: String)
}
