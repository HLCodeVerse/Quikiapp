package com.example.core

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class QuickiMessagingService : FirebaseMessagingService() {

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        QuickiNotificationHelper.ensureChannels(applicationContext)
        QuickiNotificationHelper.subscribeToUpdatesTopic()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                QuickiPrefsDataStore(applicationContext).setFcmToken(token)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Quiki Live Update"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Tap to view your live order or booking update."
        val isOffer = message.data["type"].equals("OFFER", ignoreCase = true)
        val channelId = if (isOffer) {
            QuickiNotificationHelper.CHANNEL_OFFERS
        } else {
            QuickiNotificationHelper.CHANNEL_ORDERS
        }
        val orderId = message.data["order_id"]?.takeIf { it.isNotBlank() }
        val route = message.data["route"]?.takeIf { it.isNotBlank() }
        val imageUrl = message.notification?.imageUrl?.toString()
            ?: message.data["image_url"]
        val trackActionLabel = if (route?.startsWith("order_track/") == true) "Track Live" else null
        val notifId = orderId?.hashCode()?.let { it and 0x7FFFFFFF }
            ?: (System.currentTimeMillis() and 0x7FFFFFFF).toInt()

        CoroutineScope(Dispatchers.IO).launch {
            val bitmap = QuickiNotificationHelper.fetchBitmapSync(imageUrl)
            QuickiNotificationHelper.showOrderOrBookingNotification(
                context = applicationContext,
                title = title,
                body = body,
                notificationId = notifId,
                deepLinkRoute = route,
                channelId = channelId,
                imageBitmap = bitmap,
                trackActionLabel = trackActionLabel
            )
        }
    }
}
