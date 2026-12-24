package com.example.core

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class QuickiMessagingService : FirebaseMessagingService() {

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        QuickiNotificationHelper.ensureChannels(applicationContext)
        QuickiNotificationHelper.subscribeToUpdatesTopic()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Quicki Live Update"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Tap to view your live order or booking update."
        val isOffer = message.data["type"].equals("OFFER", ignoreCase = true)
        val channelId = if (isOffer) {
            QuickiNotificationHelper.CHANNEL_OFFERS
        } else {
            QuickiNotificationHelper.CHANNEL_ORDERS
        }
        val route = message.data["route"]
        val notifId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
        QuickiNotificationHelper.showOrderOrBookingNotification(
            context = applicationContext,
            title = title,
            body = body,
            notificationId = notifId,
            deepLinkRoute = route,
            channelId = channelId
        )
    }
}
