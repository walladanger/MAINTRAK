package com.maintrak.app.data.remote

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.maintrak.app.R
import com.maintrak.app.data.repository.UserRepositoryImpl
import com.maintrak.app.presentation.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class FCMService : FirebaseMessagingService() {

    @Inject
    lateinit var userRepository: UserRepositoryImpl

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        serviceScope.launch {
            val uid = userRepository.getFirebaseUid() ?: return@launch
            userRepository.updateFcmToken(uid, token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: "MAINTRAK"
        val body = message.notification?.body ?: message.data["body"] ?: ""
        val deepLink = message.data["deepLink"]
        val channelId = when (message.data["type"]) {
            "FAULT_ALERT" -> CHANNEL_FAULTS
            "PENDING_APPROVAL" -> CHANNEL_APPROVALS
            else -> CHANNEL_GENERAL
        }
        showNotification(title, body, channelId, deepLink)
    }

    private fun showNotification(title: String, body: String, channelId: String, deepLink: String?) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannels(notificationManager)

        val intent = if (deepLink != null) {
            Intent(Intent.ACTION_VIEW, Uri.parse(deepLink), this, MainActivity::class.java)
        } else {
            Intent(this, MainActivity::class.java)
        }.apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun ensureChannels(nm: NotificationManager) {
        listOf(
            NotificationChannel(CHANNEL_FAULTS, "Fault Alerts", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Alerts when faults are reported" },
            NotificationChannel(CHANNEL_APPROVALS, "Approval Requests", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Alerts when chief approval is needed" },
            NotificationChannel(CHANNEL_GENERAL, "General", NotificationManager.IMPORTANCE_DEFAULT)
        ).forEach { nm.createNotificationChannel(it) }
    }

    companion object {
        const val CHANNEL_FAULTS = "fault_alerts"
        const val CHANNEL_APPROVALS = "approval_requests"
        const val CHANNEL_GENERAL = "general"
    }
}
