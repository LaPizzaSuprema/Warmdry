package com.warmdry.core.safety

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.HardwarePropertiesManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitorea la seguridad del dispositivo durante la sesión de calentamiento
 * - Temperatura
 * - Nivel de batería
 * - Tiempo transcurrido
 */
class SafetyMonitor(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var monitorJob: Job? = null
    private var isActive = false

    // Estado observable
    private val _temperature = MutableStateFlow(0f)
    val temperature: StateFlow<Float> = _temperature.asStateFlow()

    private val _batteryPercent = MutableStateFlow(100)
    val batteryPercent: StateFlow<Int> = _batteryPercent.asStateFlow()

    private val _timeRemainingSeconds = MutableStateFlow(0)
    val timeRemainingSeconds: StateFlow<Int> = _timeRemainingSeconds.asStateFlow()

    // Callbacks
    var onTemperatureLimit: ((Float) -> Unit)? = null
    var onBatteryLow: ((Int) -> Unit)? = null
    var onTimeExpired: (() -> Unit)? = null
    var onWarning: ((String) -> Unit)? = null

    // Safety limits
    private var maxTemperature = 48f
    private var minBattery = 20
    private var startTimeMillis = 0L
    private var durationSeconds = 0

    /**
     * Inicia el monitoreo de seguridad
     */
    fun start(
        durationMinutes: Int,
        maxTemp: Float = 48f,
        minBatteryPercent: Int = 20
    ) {
        if (isActive) return

        maxTemperature = maxTemp
        minBattery = minBatteryPercent
        durationSeconds = durationMinutes * 60
        startTimeMillis = System.currentTimeMillis()
        _timeRemainingSeconds.value = durationSeconds

        monitorJob = scope.launch {
            while (isActive) {
                // Actualizar métricas cada segundo
                updateTemperature()
                updateBattery()
                updateTimeRemaining()

                // Verificar límites de seguridad
                checkSafetyLimits()

                delay(1000)
            }
        }

        isActive = true
    }

    /**
     * Detiene el monitoreo
     */
    fun stop() {
        if (!isActive) return

        monitorJob?.cancel()
        monitorJob = null
        isActive = false
    }

    /**
     * Lee la temperatura del dispositivo
     */
    private fun updateTemperature() {
        val temp = readDeviceTemperature()
        _temperature.value = temp
    }

    /**
     * Obtiene temperatura del dispositivo (varios métodos según OEM)
     */
    private fun readDeviceTemperature(): Float {
        // Método 1: Temperatura de batería (más universal)
        val batteryTemp = getBatteryTemperature()

        // Método 2: HardwarePropertiesManager (Android 7+, no siempre disponible)
        val cpuTemp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            getCpuTemperature()
        } else {
            batteryTemp
        }

        // Usar la temperatura más alta como referencia
        return maxOf(batteryTemp, cpuTemp)
    }

    /**
     * Temperatura de batería (método más confiable)
     */
    private fun getBatteryTemperature(): Float {
        val batteryStatus = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val temp = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        return temp / 10f // La temperatura viene en décimas de grado
    }

    /**
     * Temperatura de CPU (Android 7+, puede no estar disponible en todos los dispositivos)
     */
    private fun getCpuTemperature(): Float {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val hardwarePropertiesManager = context.getSystemService(Context.HARDWARE_PROPERTIES_SERVICE)
                    as? HardwarePropertiesManager

                val temps = hardwarePropertiesManager?.getDeviceTemperatures(
                    HardwarePropertiesManager.DEVICE_TEMPERATURE_CPU,
                    HardwarePropertiesManager.TEMPERATURE_CURRENT
                )

                temps?.firstOrNull() ?: 0f
            } else {
                0f
            }
        } catch (e: Exception) {
            0f
        }
    }

    /**
     * Actualiza el nivel de batería
     */
    private fun updateBattery() {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val batteryLevel = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        _batteryPercent.value = batteryLevel
    }

    /**
     * Actualiza el tiempo restante
     */
    private fun updateTimeRemaining() {
        val elapsedSeconds = ((System.currentTimeMillis() - startTimeMillis) / 1000).toInt()
        val remaining = (durationSeconds - elapsedSeconds).coerceAtLeast(0)
        _timeRemainingSeconds.value = remaining
    }

    /**
     * Verifica los límites de seguridad
     */
    private fun checkSafetyLimits() {
        // Verificar temperatura
        if (_temperature.value >= maxTemperature) {
            onTemperatureLimit?.invoke(_temperature.value)
            return
        }

        // Advertencia si está cerca del límite (95% del máximo)
        if (_temperature.value >= maxTemperature * 0.95f) {
            onWarning?.invoke("Temperatura alta: ${_temperature.value}°C")
        }

        // Verificar batería
        if (_batteryPercent.value <= minBattery) {
            onBatteryLow?.invoke(_batteryPercent.value)
            return
        }

        // Advertencia si batería está bajando (30%)
        if (_batteryPercent.value <= 30) {
            onWarning?.invoke("Batería baja: ${_batteryPercent.value}%")
        }

        // Verificar tiempo
        if (_timeRemainingSeconds.value <= 0) {
            onTimeExpired?.invoke()
            return
        }

        // Advertencia 3 minutos antes de terminar
        if (_timeRemainingSeconds.value <= 180 && _timeRemainingSeconds.value % 60 == 0) {
            val minutesLeft = _timeRemainingSeconds.value / 60
            onWarning?.invoke("$minutesLeft minutos restantes")
        }
    }

    /**
     * Obtiene un reporte del estado actual
     */
    fun getStatusReport(): String {
        return buildString {
            appendLine("=== Safety Monitor Report ===")
            appendLine("Temperature: ${_temperature.value}°C / ${maxTemperature}°C")
            appendLine("Battery: ${_batteryPercent.value}% (min: ${minBattery}%)")
            appendLine("Time remaining: ${_timeRemainingSeconds.value}s")
            appendLine("Status: ${if (isActive) "ACTIVE" else "INACTIVE"}")
        }
    }

    /**
     * Limpieza
     */
    fun cleanup() {
        stop()
        scope.cancel()
    }
}
