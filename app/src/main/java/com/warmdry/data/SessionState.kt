package com.warmdry.data

/**
 * Estado de la sesión de calentamiento
 */
data class SessionState(
    val isRunning: Boolean = false,
    val currentTemperature: Float = 0f,
    val batteryPercent: Int = 100,
    val timeRemainingSeconds: Int = 0,
    val startTimeMillis: Long = 0L,
    val safetyWarning: SafetyWarning? = null
)

/**
 * Tipos de advertencias de seguridad
 */
sealed class SafetyWarning {
    data class HighTemperature(val temp: Float) : SafetyWarning()
    data class LowBattery(val percent: Int) : SafetyWarning()
    data object TimeExpiring : SafetyWarning()
}
