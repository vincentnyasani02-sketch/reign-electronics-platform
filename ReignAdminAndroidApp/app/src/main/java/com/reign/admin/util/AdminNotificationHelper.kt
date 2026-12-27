package com.reign.admin.util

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
import com.reign.admin.MainActivity
import com.reign.admin.data.model.AdminOrder

object AdminNotificationHelper {

    private const val CHANNEL_NEW_ORDERS = "reign_admin_orders"
    private const val CHANNEL_SYSTEM_ALERTS = "reign_admin_system"

    fun init(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val ordersChannel = NotificationChannel(
                CHANNEL_NEW_ORDERS,
                "New Customer Orders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority notifications when new customer orders are placed"
                enableVibration(true)
            }

            val systemChannel = NotificationChannel(
                CHANNEL_SYSTEM_ALERTS,
                "System & Security Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Security, 2FA, and system operations"
            }

            manager.createNotificationChannels(listOf(ordersChannel, systemChannel))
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

    fun showNewOrderNotification(context: Context, order: AdminOrder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val orderDisplayId = order.orderId.ifEmpty { order.id }
        val customer = if (order.customerName.isNotBlank()) order.customerName else "Direct Customer"
        val total = order.total.toInt()

        val notification = NotificationCompat.Builder(context, CHANNEL_NEW_ORDERS)
            .setSmallIcon(context.applicationInfo.icon)
            .setContentTitle("🚨 NEW ORDER #$orderDisplayId — KES $total")
            .setContentText("Customer: $customer • Tap to dispatch courier")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Order #$orderDisplayId placed by $customer for KES $total. Ready for courier assignment in the Reign Admin Console.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getPendingIntent(context))
            .setAutoCancel(true)
            .build()

        val notifId = orderDisplayId.hashCode()
        NotificationManagerCompat.from(context).notify(notifId, notification)
    }
}
