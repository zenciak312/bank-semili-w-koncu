package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.data.BankingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class NotificationBackgroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        // Listen to live events and fire standard Android system notifications
        serviceScope.launch {
            BankingRepository.liveNotificationEvent.collectLatest { notification ->
                // Check currently logged-in user
                val currentUser = BankingRepository.currentLoggedInUser.value
                if (currentUser != null && notification.targetUserLogin.equals(currentUser.login, ignoreCase = true)) {
                    // Check if matching toggle settings
                    val isIncoming = notification.title.contains("otrzymany", ignoreCase = true) || 
                                     notification.title.contains("wpłat", ignoreCase = true) ||
                                     notification.title.contains("wpłata", ignoreCase = true)
                    val isOutgoing = notification.title.contains("wysłany", ignoreCase = true) || 
                                     notification.title.contains("wypłat", ignoreCase = true) ||
                                     notification.title.contains("wypłata", ignoreCase = true)
                    
                    val notifyOnIncoming = BankingRepository.notifyOnIncoming.value
                    val notifyOnOutgoing = BankingRepository.notifyOnOutgoing.value
                    
                    val shouldNotify = when {
                        isIncoming -> notifyOnIncoming
                        isOutgoing -> notifyOnOutgoing
                        else -> true // Admin balance edits are always notified
                    }

                    if (shouldNotify) {
                        showSystemNotification(notification.title, notification.description)
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Szybkie powiadomienia bankowe"
            val descriptionText = "Kanał powiadomień dla transakcji i korekt salda"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel("SEMI_BANK_NOTIFS", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun showSystemNotification(title: String, message: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = NotificationCompat.Builder(this, "SEMI_BANK_NOTIFS")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
    }
}
