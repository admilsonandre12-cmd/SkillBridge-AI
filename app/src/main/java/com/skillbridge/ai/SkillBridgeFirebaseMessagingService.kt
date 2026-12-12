
package com.skillbridge.ai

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
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class SkillBridgeFirebaseMessagingService : FirebaseMessagingService() {

    
override fun onNewToken(token: String) {
    super.onNewToken(token)

    getSharedPreferences(
        "SkillBridgeSettings",
        Context.MODE_PRIVATE
    ).edit()
        .putString("fcm_token", token)
        .apply()

    android.util.Log.d(
        "SKILLBRIDGE_FCM",
        "Novo token Firebase guardado localmente."
    )
}


    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: "SkillBridge AI"

        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Tens uma nova notificação."

        val screen = message.data["screen"] ?: "NOTIFICATIONS"

        showNotification(title, body, screen)
    }

    private fun showNotification(
    title: String,
    body: String,
    screen: String
) {

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val channelId = "skillbridge_notifications"

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                channelId,
                "Notificações SkillBridge AI",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Respostas da administração e novidades importantes."
                enableVibration(true)
            }

            notificationManager.createNotificationChannel(channel)
        }


val intent = Intent(this, MainActivity::class.java).apply {
    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP

    putExtra("screen", screen)
}

        val pendingIntent = PendingIntent.getActivity(
    this,
    System.currentTimeMillis().toInt(),
    intent,
    PendingIntent.FLAG_UPDATE_CURRENT or
            PendingIntent.FLAG_IMMUTABLE
)

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.skillbridge_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(this).notify(
            System.currentTimeMillis().toInt(),
            notification
        )
    }
}
