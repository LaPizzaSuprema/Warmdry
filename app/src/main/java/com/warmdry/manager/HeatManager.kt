package com.warmdry.manager

import android.content.Context
import android.util.Log
import android.view.View
import com.warmdry.core.brightness.BrightnessController
import com.warmdry.core.cpu.CpuStresser
import com.warmdry.core.gpu.GpuRenderer
import com.warmdry.core.safety.SafetyMonitor
import com.warmdry.core.vibration.VibrationController
import com.warmdry.data.SessionState
import com.warmdry.data.WarmDryConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Orquestador principal que coordina todos los componentes de calentamiento
 * y monitoreo de seguridad
 */
class HeatManager(private val context: Context) {

    companion object {
        private const val TAG = "HeatManager"
    }

    // Componentes de calentamiento
    private val brightnessController = BrightnessController(context)
    private val cpuStresser = CpuStresser()
    private val gpuRenderer = GpuRenderer(context)
    private val vibrationController = VibrationController(context)

    // Monitoreo de seguridad
    private val safetyMonitor = SafetyMonitor(context)

    // Estado
    private val _sessionState = MutableStateFlow(SessionState())
    val sessionState: Flow<SessionState> = _sessionState.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var currentConfig: WarmDryConfig? = null

    // Callbacks
    var onSessionComplete: (() -> Unit)? = null
    var onEmergencyStop: ((String) -> Unit)? = null

    init {
        setupSafetyCallbacks()
        observeSafetyMetrics()
    }

    /**
     * Inicia una sesión de calentamiento
     */
    suspend fun startSession(config: WarmDryConfig) {
        Log.d(TAG, "startSession() called - isRunning=${_sessionState.value.isRunning}")

        if (_sessionState.value.isRunning) {
            Log.w(TAG, "Session already running, ignoring")
            return
        }

        currentConfig = config
        Log.d(TAG, "Config: CPU=${config.cpuThreads} threads, Duration=${config.durationMinutes}min, Vibration=${config.vibrationEnabled}")

        // Verificar batería antes de iniciar
        val batteryLevel = safetyMonitor.batteryPercent.value
        Log.d(TAG, "Battery level: $batteryLevel% (min required: ${config.minBatteryPercent}%)")

        if (batteryLevel < config.minBatteryPercent) {
            val msg = "Batería muy baja ($batteryLevel%). Carga al menos al ${config.minBatteryPercent}%."
            Log.e(TAG, msg)
            onEmergencyStop?.invoke(msg)
            return
        }

        // Actualizar estado
        _sessionState.value = SessionState(
            isRunning = true,
            startTimeMillis = System.currentTimeMillis(),
            timeRemainingSeconds = config.durationMinutes * 60
        )
        Log.d(TAG, "Session state updated to RUNNING")

        // Iniciar componentes de calentamiento
        Log.d(TAG, "Starting BrightnessController...")
        brightnessController.start(config.brightnessPercent)

        Log.d(TAG, "Starting CpuStresser with ${config.cpuThreads} NATIVE threads...")
        cpuStresser.start(config.cpuThreads)

        // GPU renderer con overlay window (requiere permiso SYSTEM_ALERT_WINDOW)
        Log.d(TAG, "Starting GPU renderer via overlay window...")
        gpuRenderer.start(config.gpuLoadPercent)

        if (config.vibrationEnabled) {
            Log.d(TAG, "Starting VibrationController...")
            vibrationController.start()
        } else {
            Log.d(TAG, "Vibration disabled in config")
        }

        // Iniciar monitoreo de seguridad
        Log.d(TAG, "Starting SafetyMonitor...")
        safetyMonitor.start(
            durationMinutes = config.durationMinutes,
            maxTemp = config.maxTemperatureCelsius,
            minBatteryPercent = config.minBatteryPercent
        )

        Log.d(TAG, "All components started successfully!")
    }

    /**
     * Detiene la sesión de calentamiento
     */
    suspend fun stopSession() {
        if (!_sessionState.value.isRunning) return

        // Detener todos los componentes
        brightnessController.stop()
        cpuStresser.stop()
        gpuRenderer.stop()
        vibrationController.stop()
        safetyMonitor.stop()

        // Actualizar estado
        _sessionState.value = SessionState(isRunning = false)

        currentConfig = null
    }

    /**
     * Configura callbacks de seguridad
     */
    private fun setupSafetyCallbacks() {
        safetyMonitor.onTemperatureLimit = { temp ->
            scope.launch {
                stopSession()
                onEmergencyStop?.invoke("Límite de temperatura alcanzado: ${temp}°C. Sesión detenida por seguridad.")
            }
        }

        safetyMonitor.onBatteryLow = { percent ->
            scope.launch {
                stopSession()
                onEmergencyStop?.invoke("Batería muy baja: $percent%. Sesión detenida por seguridad.")
            }
        }

        safetyMonitor.onTimeExpired = {
            scope.launch {
                stopSession()
                onSessionComplete?.invoke()
            }
        }
    }

    /**
     * Observa las métricas de seguridad y actualiza el estado
     */
    private fun observeSafetyMetrics() {
        scope.launch {
            combine(
                safetyMonitor.temperature,
                safetyMonitor.batteryPercent,
                safetyMonitor.timeRemainingSeconds
            ) { temp, battery, timeRemaining ->
                Triple(temp, battery, timeRemaining)
            }.collect { (temp, battery, timeRemaining) ->
                if (_sessionState.value.isRunning) {
                    _sessionState.value = _sessionState.value.copy(
                        currentTemperature = temp,
                        batteryPercent = battery,
                        timeRemainingSeconds = timeRemaining
                    )
                }
            }
        }
    }

    /**
     * Obtiene la vista del GPU renderer (para incrustar en UI si es necesario)
     */
    fun getGpuRendererView(loadPercent: Int): View? {
        return gpuRenderer.start(loadPercent)
    }

    /**
     * Obtiene reporte de estado completo
     */
    fun getStatusReport(): String {
        return buildString {
            appendLine("=== Heat Manager Status ===")
            appendLine("Session running: ${_sessionState.value.isRunning}")
            appendLine("\nComponents:")
            appendLine("- Brightness: ${if (_sessionState.value.isRunning) "ACTIVE" else "INACTIVE"}")
            appendLine("- CPU Stress: ${if (_sessionState.value.isRunning) "ACTIVE (${currentConfig?.cpuThreads ?: 0} threads)" else "INACTIVE"}")
            appendLine("- GPU Render: ${if (_sessionState.value.isRunning) "ACTIVE (${currentConfig?.gpuLoadPercent ?: 0}%)" else "INACTIVE"}")
            appendLine("- Vibration: ${if (_sessionState.value.isRunning && currentConfig?.vibrationEnabled == true) "ACTIVE" else "INACTIVE"}")
            appendLine("\n${safetyMonitor.getStatusReport()}")
        }
    }

    /**
     * Limpieza de recursos
     */
    fun cleanup() {
        scope.launch {
            stopSession()
        }
        brightnessController.cleanup()
        cpuStresser.cleanup()
        gpuRenderer.cleanup()
        vibrationController.cleanup()
        safetyMonitor.cleanup()
    }
}
