package com.reign.rider.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.reign.rider.MainActivity

object RiderNotificationHelper {

    private const val CHANNEL_DISPATCH = "reign_rider_dispatch"

    fun init(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val dispatchChannel = NotificationChannel(
                CHANNEL_DISPATCH,
                "New Delivery Assignments",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority alerts when backoffice assigns a delivery order to you"
                enableVibration(true)
            }

            manager.createNotificationChannel(dispatchChannel)
        }
    }

    private fun getPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showDeliveryAssignment(
        context: Context,
        orderId: String,
        customer: String,
        destination: String,
        payoutKsh: Double
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val payoutFormatted = "KES %,.0f".format(payoutKsh)
        val notification = NotificationCompat.Builder(context, CHANNEL_DISPATCH)
            .setSmallIcon(context.applicationInfo.icon)
            .setContentTitle("🏍️ New Delivery Allocated! #$orderId ($payoutFormatted Payout)")
            .setContentText("Deliver to $customer at $destination")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Order #$orderId has been assigned to you by the admin. Customer: $customer. Destination: $destination. Delivery fee payout: $payoutFormatted. Tap to open Reign Rider app and navigate.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getPendingIntent(context))
            .setAutoCancel(true)
            .build()

        val notifId = orderId.hashCode()
        NotificationManagerCompat.from(context).notify(notifId, notification)
    }
}
