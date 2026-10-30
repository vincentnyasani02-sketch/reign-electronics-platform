package com.reign.electronics.util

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
import com.reign.electronics.MainActivity

object NotificationHelper {

    private const val CHANNEL_ORDERS = "reign_channel_orders"
    private const val CHANNEL_MPESA = "reign_channel_mpesa"
    private const val CHANNEL_LPG = "reign_channel_lpg"
    private const val CHANNEL_PRODUCTS = "reign_channel_products"

    private fun getAppIcon(context: Context): Int {
        val icon = context.applicationInfo.icon
        return if (icon != 0) icon else android.R.drawable.ic_dialog_info
    }

    fun init(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val ordersChannel = NotificationChannel(
                CHANNEL_ORDERS,
                "Orders & Delivery Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live tracking and status updates for your Reign Electronics orders"
                enableVibration(true)
            }

            val mpesaChannel = NotificationChannel(
                CHANNEL_MPESA,
                "M-Pesa Payment Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Official M-Pesa STK push and payment receipts"
                enableVibration(true)
            }

            val lpgChannel = NotificationChannel(
                CHANNEL_LPG,
                "LPG Gas Express Tracking",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Rider assignment, dispatch, and safety leak-check alerts"
                enableVibration(true)
            }

            val productsChannel = NotificationChannel(
                CHANNEL_PRODUCTS,
                "New Products & Catalog Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications when new products or cylinders are uploaded by the admin"
            }

            notificationManager.createNotificationChannels(
                listOf(ordersChannel, mpesaChannel, lpgChannel, productsChannel)
            )
        }
    }

    private fun getLaunchPendingIntent(context: Context): PendingIntent {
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

    fun showMpesaConfirmed(
        context: Context,
        reference: String,
        amountKsh: Double,
        phone: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_MPESA)
            .setSmallIcon(getAppIcon(context))
            .setContentTitle("M-PESA Confirmed! KSh %,.2f".format(amountKsh))
            .setContentText("Paid to Reign Electronics (Paybill 522123). Ref: $reference")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("M-PESA Ref: $reference. Confirmed. KSh %,.2f paid to Reign Electronics & Mali Mali from $phone. Your order is now processing for express dispatch.".format(amountKsh))
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getLaunchPendingIntent(context))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(1001, notification)
    }

    fun showLpgDispatched(
        context: Context,
        brand: String,
        size: String,
        riderName: String,
        etaMinutes: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_LPG)
            .setSmallIcon(getAppIcon(context))
            .setContentTitle("LPG Gas Rider En-Route! ($brand $size)")
            .setContentText("Rider $riderName is en-route. Est. Arrival: $etaMinutes mins.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Rider $riderName has been assigned with your $brand $size genuine cylinder. Free doorstep mounting & leak check included! Est. arrival: $etaMinutes minutes.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getLaunchPendingIntent(context))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(1002, notification)
    }

    fun showNewProductAdded(
        context: Context,
        productTitle: String,
        category: String,
        priceKsh: Double
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_PRODUCTS)
            .setSmallIcon(getAppIcon(context))
            .setContentTitle("New Product Uploaded: $productTitle")
            .setContentText("Now available in $category for KSh %,d".format(priceKsh.toInt()))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Admin just published $productTitle under $category! Tap to explore full specs, photos, and order before stock runs out.")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(getLaunchPendingIntent(context))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notification)
    }

    fun showOrderStatus(
        context: Context,
        orderId: String,
        status: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ORDERS)
            .setSmallIcon(getAppIcon(context))
            .setContentTitle("Order #$orderId: $status")
            .setContentText("Your Reign Electronics order status: $status")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Order #$orderId is confirmed. $status. Our express courier has dispatched your items.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getLaunchPendingIntent(context))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(1004, notification)
    }

    fun showOrderDelivered(
        context: Context,
        orderId: String,
        details: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ORDERS)
            .setSmallIcon(getAppIcon(context))
            .setContentTitle("Order #$orderId Confirmed!")
            .setContentText(details)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(details)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getLaunchPendingIntent(context))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(1005, notification)
    }
}
