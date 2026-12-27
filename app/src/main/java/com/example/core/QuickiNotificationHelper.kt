package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging
import java.net.HttpURLConnection
import java.net.URL

object QuickiNotificationHelper {
    const val CHANNEL_ORDERS = "quicki_orders"
    const val CHANNEL_OFFERS = "quicki_offers"
    const val EXTRA_DEEP_LINK_ROUTE = "deep_link_route"
    private const val TOPIC_UPDATES = "quicki_updates"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val orderChannel = NotificationChannel(
            CHANNEL_ORDERS,
            "Live Order & Service Updates",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Real-time kitchen prep, rider tracking, and booking updates"
            enableVibration(true)
        }

        val offerChannel = NotificationChannel(
            CHANNEL_OFFERS,
            "Deals & Promo Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Food combos, grocery price drops, and coupon codes"
        }

        manager.createNotificationChannel(orderChannel)
        manager.createNotificationChannel(offerChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun subscribeToUpdatesTopic() {
        runCatching {
            Firebase.messaging.subscribeToTopic(TOPIC_UPDATES)
        }
    }

    fun fetchBitmapSync(imageUrl: String?): Bitmap? {
        val url = imageUrl?.trim().orEmpty()
        if (!url.startsWith("http")) return null
        return runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4_000
                readTimeout = 4_000
                instanceFollowRedirects = true
            }
            conn.inputStream.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    fun showOrderOrBookingNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int,
        deepLinkRoute: String? = null,
        channelId: String = CHANNEL_ORDERS,
        imageBitmap: Bitmap? = null,
        trackActionLabel: String? = null
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val notifManager = NotificationManagerCompat.from(context)
        if (!notifManager.areNotificationsEnabled()) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!deepLinkRoute.isNullOrBlank()) {
                putExtra(EXTRA_DEEP_LINK_ROUTE, deepLinkRoute)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notif_bolt)
            .setColor(ContextCompat.getColor(context, R.color.quicki_brand_red))
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(
                if (channelId == CHANNEL_ORDERS) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (imageBitmap != null) {
            builder.setLargeIcon(imageBitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(imageBitmap)
                    .bigLargeIcon(null as Bitmap?)
                    .setSummaryText(body)
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        val isOrderTrack = !deepLinkRoute.isNullOrBlank() && deepLinkRoute.startsWith("order_track/")
        if (isOrderTrack || !trackActionLabel.isNullOrBlank()) {
            builder.addAction(
                R.drawable.ic_notif_bolt,
                trackActionLabel ?: "Track Live",
                pendingIntent
            )
        }

        try {
            notifManager.notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked mid-flight; fail safely.
        }
    }
}
