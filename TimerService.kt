package com.focusapp.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class TimerService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var timerJob: Job? = null

    // Exposing state for the ViewModel. 
    // In a production app, use a Singleton Repository passed via Dependency Injection.
    companion object {
        const val CHANNEL_ID = "TimerServiceChannel"
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_PAUSE = "ACTION_PAUSE"

        private val _timeLeftMs = MutableStateFlow(25 * 60 * 1000L)
        val timeLeftMs = _timeLeftMs.asStateFlow()
        
        private val _isRunning = MutableStateFlow(false)
        val isRunning = _isRunning.asStateFlow()

        fun setTime(timeMs: Long) {
            _timeLeftMs.value = timeMs
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startForegroundService()
                startTimer()
            }
            ACTION_PAUSE -> {
                pauseTimer()
                updateNotification() // Update notification to show "Resume" instead of "Pause"
            }
            ACTION_STOP -> {
                stopTimer()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimer() {
        if (_isRunning.value) return
        _isRunning.value = true
        timerJob = serviceScope.launch {
            while (_timeLeftMs.value > 0 && _isRunning.value) {
                delay(1000L)
                _timeLeftMs.value -= 1000L
                updateNotification()
            }
            if (_timeLeftMs.value <= 0) {
                _isRunning.value = false
                // Here we would trigger session complete logic (streaks, score, etc.)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun pauseTimer() {
        _isRunning.value = false
        timerJob?.cancel()
    }

    private fun stopTimer() {
        _isRunning.value = false
        timerJob?.cancel()
    }

    private fun startForegroundService() {
        val notification = createNotification()
        // ID must be > 0
        startForeground(1, notification)
    }

    private fun updateNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1, createNotification())
    }

    private fun createNotification(): Notification {
        // Tapping the notification opens the main app
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Setup the Play/Pause Action button on the notification
        val actionIntent = Intent(this, TimerService::class.java).apply {
            action = if (_isRunning.value) ACTION_PAUSE else ACTION_START
        }
        val actionPendingIntent = PendingIntent.getService(
            this, 1, actionIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val actionTitle = if (_isRunning.value) "Pause" else "Resume"

        // Setup the Stop Action button (resets timer)
        val stopIntent = Intent(this, TimerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 2, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val timeString = formatTime(_timeLeftMs.value)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Focus Session Active")
            .setContentText("Time left: $timeString")
            // Using a system lock icon as fallback until custom assets are added
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm) 
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_media_pause, actionTitle, actionPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPendingIntent)
            // Ensures the notification can't be swiped away while running
            .setOngoing(true)
            // Prevents sound/vibration every single second it ticks
            .setOnlyAlertOnce(true) 
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Pomodoro Timer Channel",
                // IMPORTANCE_LOW ensures the notification shows up silently without popping over the screen every tick
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    private fun formatTime(ms: Long): String {
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    override fun onBind(intent: Intent?): IBinder? {
        // Returning null because we are using a Started Service, not a Bound Service
        return null 
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
