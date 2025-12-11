package com.example.mocklocation

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class MockLocationService : Service() {

    private lateinit var mockLocationManager: MockLocationManager
    private val handler = Handler(Looper.getMainLooper())
    private var isRunning = false
    private var currentLat = 0.0
    private var currentLng = 0.0

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_UPDATE = "ACTION_UPDATE"
        const val EXTRA_LAT = "EXTRA_LAT"
        const val EXTRA_LNG = "EXTRA_LNG"
        const val CHANNEL_ID = "MockLocationChannel"
        const val NOTIFICATION_ID = 1
    }

    private val updateRunnable = object : Runnable {
        override fun run() {
            if (isRunning) {
                mockLocationManager.setLocation(currentLat, currentLng)
                handler.postDelayed(this, 1000) // Update every second
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        mockLocationManager = MockLocationManager(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                currentLat = intent.getDoubleExtra(EXTRA_LAT, 0.0)
                currentLng = intent.getDoubleExtra(EXTRA_LNG, 0.0)
                startForegroundService()
            }
            ACTION_UPDATE -> {
                currentLat = intent.getDoubleExtra(EXTRA_LAT, currentLat)
                currentLng = intent.getDoubleExtra(EXTRA_LNG, currentLng)
            }
            ACTION_STOP -> {
                stopForegroundService()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundService() {
        if (isRunning) return
        try {
            mockLocationManager.startMockLocation()
            isRunning = true
            handler.post(updateRunnable)
            startForeground(NOTIFICATION_ID, createNotification())
        } catch (e: SecurityException) {
            stopSelf()
        }
    }

    private fun stopForegroundService() {
        isRunning = false
        handler.removeCallbacks(updateRunnable)
        mockLocationManager.stopMockLocation()
        stopForeground(true)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_content))
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
