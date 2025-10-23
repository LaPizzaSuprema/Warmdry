package com.warmdry.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.warmdry.data.PreferencesRepository
import com.warmdry.data.SessionState
import com.warmdry.data.WarmDryConfig
import com.warmdry.service.WarmDryService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = PreferencesRepository(application)

    // Disclaimer state
    val disclaimerAccepted: StateFlow<Boolean> = preferencesRepository.disclaimerAccepted
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    // Service binding
    private var warmDryService: WarmDryService? = null
    private var isServiceBound = false

    // Session state from service
    private val _sessionState = MutableStateFlow(SessionState())
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    // UI state
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val localBinder = binder as? WarmDryService.LocalBinder
            warmDryService = localBinder?.getService()
            isServiceBound = true

            // Observar estado del servicio
            warmDryService?.let { service ->
                viewModelScope.launch {
                    service.getSessionState().collect { state ->
                        _sessionState.value = state
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            warmDryService = null
            isServiceBound = false
        }
    }

    /**
     * Acepta el disclaimer
     */
    fun acceptDisclaimer() {
        viewModelScope.launch {
            preferencesRepository.setDisclaimerAccepted()
        }
    }

    /**
     * Inicia una sesión de calentamiento
     */
    fun startSession(config: WarmDryConfig) {
        val context = getApplication<Application>()

        // Crear intent para iniciar el servicio
        val intent = Intent(context, WarmDryService::class.java).apply {
            action = WarmDryService.ACTION_START
            putExtra(WarmDryService.EXTRA_CONFIG, config)
        }

        // Iniciar servicio
        context.startService(intent)

        // Bind al servicio para recibir actualizaciones
        val bindIntent = Intent(context, WarmDryService::class.java)
        context.bindService(bindIntent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    /**
     * Detiene la sesión de calentamiento
     */
    fun stopSession() {
        val context = getApplication<Application>()

        // Enviar intent para detener
        val intent = Intent(context, WarmDryService::class.java).apply {
            action = WarmDryService.ACTION_STOP
        }
        context.startService(intent)

        // Unbind del servicio
        if (isServiceBound) {
            context.unbindService(serviceConnection)
            isServiceBound = false
        }

        // Resetear estado
        _sessionState.value = SessionState()
    }

    /**
     * Limpia mensajes de error
     */
    fun clearError() {
        _errorMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()

        // Unbind del servicio si está bound
        if (isServiceBound) {
            val context = getApplication<Application>()
            context.unbindService(serviceConnection)
            isServiceBound = false
        }
    }
}
