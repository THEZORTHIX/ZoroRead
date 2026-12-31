package com.zororead.app.data.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.zororead.app.MainActivity
import com.zororead.app.R

object ZoroReadNotifier {
    const val CH_MESSAGES = "zr_messages"
    const val CH_SOCIAL = "zr_social"
    const val CH_DROPS = "zr_drops"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CH_MESSAGES,
                    "Messages & DMs",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "New direct messages and chat replies" },
                NotificationChannel(
                    CH_SOCIAL,
                    "Follow Requests",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Incoming follow requests" },
                NotificationChannel(
                    CH_DROPS,
                    "Book Drops",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Books sent to you by friends" }
            )
        )
    }

    private fun canPost(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    private fun openAppIntent(context: Context): PendingIntent {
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

    fun notifyMessage(context: Context, roomId: String, roomTitle: String, sender: String, text: String) {
        if (!canPost(context)) return
        ensureChannels(context)
        val notif = NotificationCompat.Builder(context, CH_MESSAGES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$sender in $roomTitle")
            .setContentText(text.take(140))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(("msg_$roomId").hashCode(), notif)
        }
    }

    fun notifyFollowRequest(context: Context, followId: String, senderName: String, senderHandle: String) {
        if (!canPost(context)) return
        ensureChannels(context)
        val notif = NotificationCompat.Builder(context, CH_SOCIAL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("New follow request")
            .setContentText("$senderName (@$senderHandle) wants to follow you")
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(("flw_$followId").hashCode(), notif)
        }
    }

    fun notifyBookDrop(context: Context, dropId: String, senderName: String, bookTitle: String, format: String) {
        if (!canPost(context)) return
        ensureChannels(context)
        val notif = NotificationCompat.Builder(context, CH_DROPS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Book drop from $senderName")
            .setContentText("Tap to grab \"$bookTitle\" ($format) before it's gone")
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(("drp_$dropId").hashCode(), notif)
        }
    }
}
