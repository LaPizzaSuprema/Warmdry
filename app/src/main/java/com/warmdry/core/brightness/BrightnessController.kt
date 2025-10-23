package com.warmdry.core.brightness

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Mantiene la pantalla activa mediante WakeLock y controla brillo al 100%
 */
class BrightnessController(private val context: Context) {

    private var wakeLock: PowerManager.WakeLock? = null
    private var originalBrightness: Int = -1
    private var isActive = false

    companion object {
        private const val TAG = "BrightnessController"
        private const val MAX_BRIGHTNESS = 255
    }

    /**
     * Activa WakeLock para mantener pantalla encendida al máximo brillo
     */
    suspend fun start(brightnessPercent: Int = 100) = withContext(Dispatchers.Main) {
        if (isActive) return@withContext

        Log.d(TAG, "Starting brightness control (target=$brightnessPercent%)")

        // Verificar permiso WRITE_SETTINGS
        if (!Settings.System.canWrite(context)) {
            Log.e(TAG, "No WRITE_SETTINGS permission! Brightness control will fail.")
            Log.e(TAG, "User must grant permission in Settings")
        }

        // Guardar brillo original
        try {
            originalBrightness = Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS
            )
            Log.d(TAG, "Original brightness saved: $originalBrightness")
        } catch (e: Settings.SettingNotFoundException) {
            Log.w(TAG, "Could not read original brightness", e)
            originalBrightness = 128 // Valor por defecto medio
        }

        // Establecer brillo al 100%
        try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                MAX_BRIGHTNESS
            )
            Log.d(TAG, "Brightness set to MAX ($MAX_BRIGHTNESS)")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException setting brightness - permission not granted!", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error setting brightness", e)
        }

        // Adquirir WakeLock
        acquireWakeLock()

        isActive = true
        Log.d(TAG, "Brightness controller started - Screen at 100%")
    }

    /**
     * Libera WakeLock y restaura brillo original
     */
    suspend fun stop() = withContext(Dispatchers.Main) {
        if (!isActive) return@withContext

        Log.d(TAG, "Stopping brightness controller")

        // Restaurar brillo original
        if (originalBrightness >= 0) {
            try {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    originalBrightness
                )
                Log.d(TAG, "Brightness restored to original: $originalBrightness")
            } catch (e: Exception) {
                Log.e(TAG, "Error restoring brightness", e)
            }
        }

        // Liberar WakeLock
        releaseWakeLock()

        isActive = false
        originalBrightness = -1
        Log.d(TAG, "Brightness controller stopped")
    }

    /**
     * No-op: El brillo debe ajustarse manualmente
     */
    suspend fun updateBrightness(brightnessPercent: Int) = withContext(Dispatchers.Main) {
        // No implementado - requiere Activity context
        Log.d(TAG, "updateBrightness called but not implemented (requires Activity)")
    }

    private fun acquireWakeLock() {
        try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "Warmdry::ScreenWakeLock"
            ).apply {
                acquire(15 * 60 * 1000L) // 15 minutos máximo (safety)
                Log.d(TAG, "WakeLock acquired with SCREEN_BRIGHT_WAKE_LOCK flag")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error acquiring WakeLock", e)
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                    Log.d(TAG, "WakeLock released successfully")
                }
            }
            wakeLock = null
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing WakeLock", e)
        }
    }

    /**
     * Limpieza
     */
    fun cleanup() {
        if (isActive) {
            releaseWakeLock()
            isActive = false
        }
    }
}
