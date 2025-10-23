package com.warmdry.data

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Configuración de la sesión de calentamiento
 */
@Parcelize
data class WarmDryConfig(
    val isExpertMode: Boolean = false,

    // Configuración Simple Mode
    val durationMinutes: Int = 10,

    // Configuración Expert Mode
    val cpuThreads: Int = 12, // ACTUALIZADO: 8 -> 12 threads NATIVOS para MÁXIMO calor
    val gpuLoadPercent: Int = 100,
    val brightnessPercent: Int = 100,
    val vibrationEnabled: Boolean = true,

    // Safety limits
    val maxTemperatureCelsius: Float = 48f,
    val maxDurationMinutes: Int = 15,
    val minBatteryPercent: Int = 20
) : Parcelable {
    companion object {
        /**
         * Preset para modo simple - configuración MEGA AGRESIVA con threads NATIVOS
         */
        fun simplePreset() = WarmDryConfig(
            isExpertMode = false,
            durationMinutes = 10,
            cpuThreads = 12, // 12 threads NATIVOS = 3x por core (4 cores)
            gpuLoadPercent = 100,
            brightnessPercent = 100,
            vibrationEnabled = true
        )

        /**
         * Preset para emergencias - máximo calor por 5 minutos
         */
        fun rescuePreset() = WarmDryConfig(
            isExpertMode = false,
            durationMinutes = 5,
            cpuThreads = Runtime.getRuntime().availableProcessors(),
            gpuLoadPercent = 100,
            brightnessPercent = 100,
            vibrationEnabled = true,
            maxTemperatureCelsius = 50f
        )
    }
}
