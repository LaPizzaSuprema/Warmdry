package com.warmdry.core.vibration

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.*

/**
 * Controla la vibración continua del dispositivo
 * La vibración genera calor del motor y puede ayudar a expulsar agua de puertos
 */
class VibrationController(private val context: Context) {

    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    private var vibrationJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var isActive = false

    companion object {
        private const val TAG = "VibrationController"
    }

    /**
     * Inicia vibración continua
     */
    fun start() {
        if (isActive) {
            Log.w(TAG, "Vibration already active")
            return
        }

        if (!vibrator.hasVibrator()) {
            Log.e(TAG, "Device has no vibrator!")
            return
        }

        Log.d(TAG, "Starting continuous vibration")

        // Marcar como activo ANTES de iniciar el patrón
        isActive = true

        // Primero iniciar el patrón de vibración
        performVibrationPattern()

        vibrationJob = scope.launch {
            Log.d(TAG, "Vibration job launched")
            // El patrón ya está corriendo en loop
        }

        Log.d(TAG, "Vibration started successfully")
    }

    /**
     * Detiene la vibración
     */
    fun stop() {
        if (!isActive) return

        Log.d(TAG, "Stopping vibration")

        vibrationJob?.cancel()
        vibrationJob = null
        vibrator.cancel()

        isActive = false
        Log.d(TAG, "Vibration stopped")
    }

    /**
     * Patrón de vibración continua AGRESIVO para máximo calor del motor
     */
    private fun performVibrationPattern() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // API 26+: VibrationEffect
            // Patrón AGRESIVO: vibrar 800ms, pausar 50ms (mucho más tiempo vibrando)
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0, 800, 50), // delays - MÁS vibración
                intArrayOf(0, 255, 0),    // amplitudes máximas (0-255)
                0                          // repeat desde índice 0
            )
            vibrator.vibrate(effect)
        } else {
            // API < 26: deprecated pero funcional
            @Suppress("DEPRECATION")
            vibrator.vibrate(
                longArrayOf(0, 800, 50),
                0 // repeat desde índice 0
            )
        }
    }

    /**
     * Vibración de pulso (alternativa más suave)
     */
    private fun performPulsePattern() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0, 200, 200, 200, 200), // Patrón más rápido
                intArrayOf(0, 255, 0, 255, 0),
                0
            )
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0, 200, 200, 200, 200), 0)
        }
    }

    /**
     * Verifica si el dispositivo tiene vibrador
     */
    fun hasVibrator(): Boolean = vibrator.hasVibrator()

    /**
     * Limpieza
     */
    fun cleanup() {
        stop()
        scope.cancel()
    }
}
