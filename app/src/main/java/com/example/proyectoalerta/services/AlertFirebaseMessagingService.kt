package com.example.proyectoalerta.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.proyectoalerta.MainActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class AlertFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Nuevo FCM Token recibido: $token")
        // Aquí se puede guardar o actualizar el token en Firestore bajo el usuario actual
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        val tipo = data["tipo"] ?: data["type"] ?: ""

        // Solo procesar si el tipo es alerta_panico
        if (tipo == "alerta_panico" || remoteMessage.notification != null) {
            val emisorNombre = data["emisorNombre"]
                ?: remoteMessage.notification?.title
                ?: "Un miembro de tu familia"

            val mensaje = data["mensaje"]
                ?: remoteMessage.notification?.body
                ?: "$emisorNombre ha activado la alerta de pánico."

            showPanicNotification(emisorNombre, mensaje)
        }
    }

    private fun showPanicNotification(emisorNombre: String, mensaje: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel(notificationManager)

        // Intent para abrir MainActivity directamente en AlertScreen
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "alert")
            putExtra("emisorNombre", emisorNombre)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("🚨 ¡ALERTA DE PÁNICO!")
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$emisorNombre ha activado la señal de pánico. Toca aquí para ver los detalles y confirmar recepción."))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setVibrate(vibrationPattern)
            .setColor(Color.RED)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannel(notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Alertas de Pánico Familiares",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Notificaciones de emergencia de alta prioridad con sonido y vibración"
                enableLights(true)
                lightColor = Color.RED
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val TAG = "AlertFCMService"
        private const val CHANNEL_ID = "panic_alerts_channel_id"
        private const val NOTIFICATION_ID = 1001
        private const val NOTIFICATION_REQUEST_CODE = 2001
    }
}
