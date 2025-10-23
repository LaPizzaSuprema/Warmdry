package com.warmdry.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.warmdry.R
import com.warmdry.data.SessionState
import com.warmdry.data.WarmDryConfig
import com.warmdry.manager.HeatManager
import com.warmdry.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Foreground Service que ejecuta la sesión de calentamiento
 */
class WarmDryService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "warmdry_service"

        const val ACTION_START = "com.warmdry.ACTION_START"
        const val ACTION_STOP = "com.warmdry.ACTION_STOP"

        const val EXTRA_CONFIG = "config"
    }

    private val binder = LocalBinder()
    private lateinit var heatManager: HeatManager
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    inner class LocalBinder : Binder() {
        fun getService(): WarmDryService = this@WarmDryService
    }

    override fun onCreate() {
        super.onCreate()

        // Inicializar HeatManager
        heatManager = HeatManager(this)

        // Configurar callbacks
        heatManager.onSessionComplete = {
            showCompletionNotification()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }

        heatManager.onEmergencyStop = { reason ->
            showEmergencyNotification(reason)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }

        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        android.util.Log.d("WarmDryService", "onStartCommand: action=${intent?.action}")

        when (intent?.action) {
            ACTION_START -> {
                android.util.Log.d("WarmDryService", "Received ACTION_START")
                val config = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_CONFIG, WarmDryConfig::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_CONFIG)
                }

                if (config == null) {
                    android.util.Log.e("WarmDryService", "Config is NULL!")
                } else {
                    android.util.Log.d("WarmDryService", "Config received: threads=${config.cpuThreads}, duration=${config.durationMinutes}min, vibration=${config.vibrationEnabled}")
                    startSession(config)
                }
            }
            ACTION_STOP -> {
                android.util.Log.d("WarmDryService", "Received ACTION_STOP")
                stopSession()
            }
            else -> {
                android.util.Log.w("WarmDryService", "Unknown action: ${intent?.action}")
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    /**
     * Inicia la sesión de calentamiento
     */
    private fun startSession(config: WarmDryConfig) {
        android.util.Log.d("WarmDryService", "startSession() called")

        // Iniciar como foreground service
        val notification = createRunningNotification()
        android.util.Log.d("WarmDryService", "Notification created")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
            android.util.Log.d("WarmDryService", "Foreground service started (API Q+)")
        } else {
            startForeground(NOTIFICATION_ID, notification)
            android.util.Log.d("WarmDryService", "Foreground service started")
        }

        // Iniciar calentamiento
        android.util.Log.d("WarmDryService", "Launching HeatManager.startSession()")
        scope.launch {
            android.util.Log.d("WarmDryService", "Inside coroutine, calling heatManager.startSession()")
            heatManager.startSession(config)
            android.util.Log.d("WarmDryService", "heatManager.startSession() completed")
        }

        // Actualizar notificación con métricas en tiempo real
        scope.launch {
            android.util.Log.d("WarmDryService", "Starting notification update flow")
            heatManager.sessionState.collect { state ->
                if (state.isRunning) {
                    android.util.Log.d("WarmDryService", "Updating notification: temp=${state.currentTemperature}°C, battery=${state.batteryPercent}%")
                    updateNotification(state)
                }
            }
        }

        android.util.Log.d("WarmDryService", "startSession() finished")
    }

    /**
     * Detiene la sesión
     */
    private fun stopSession() {
        scope.launch {
            heatManager.stopSession()
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /**
     * Crea el canal de notificaciones
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Warmdry Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notificaciones del servicio de calentamiento"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Crea notificación de servicio activo
     */
    private fun createRunningNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Warmdry activo 🔥")
            .setContentText("Generando calor...")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /**
     * Actualiza la notificación con métricas
     */
    private fun updateNotification(state: SessionState) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Warmdry activo 🔥")
            .setContentText("Temp: ${state.currentTemperature.toInt()}°C | Batería: ${state.batteryPercent}% | ${formatTime(state.timeRemainingSeconds)}")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    /**
     * Muestra notificación de sesión completada
     */
    private fun showCompletionNotification() {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Sesión completada ✓")
            .setContentText("El calentamiento ha finalizado")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID + 1, notification)
    }

    /**
     * Muestra notificación de parada de emergencia
     */
    private fun showEmergencyNotification(reason: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("⚠️ Sesión detenida")
            .setContentText(reason)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID + 2, notification)
    }

    /**
     * Expone el estado de la sesión
     */
    fun getSessionState(): Flow<SessionState> = heatManager.sessionState

    /**
     * Permite obtener reporte de estado
     */
    fun getStatusReport(): String = heatManager.getStatusReport()

    override fun onDestroy() {
        super.onDestroy()
        heatManager.cleanup()
    }

    private fun formatTime(seconds: Int): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return "%02d:%02d".format(mins, secs)
    }
}
