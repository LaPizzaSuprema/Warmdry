package com.warmdry.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.warmdry.ui.screens.MainScreen
import com.warmdry.ui.theme.WarmdryTheme

class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Verificar y solicitar permisos necesarios
        checkWriteSettingsPermission()
        checkOverlayPermission()

        setContent {
            WarmdryTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen()
                }
            }
        }
    }

    /**
     * Verifica y solicita el permiso WRITE_SETTINGS necesario para controlar brillo
     */
    private fun checkWriteSettingsPermission() {
        if (!Settings.System.canWrite(this)) {
            Log.w(TAG, "WRITE_SETTINGS permission not granted")
            Log.d(TAG, "Opening Settings to request WRITE_SETTINGS permission")

            // Abrir configuración para que usuario otorgue permiso
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } else {
            Log.d(TAG, "WRITE_SETTINGS permission already granted")
        }
    }

    /**
     * Verifica y solicita el permiso SYSTEM_ALERT_WINDOW necesario para GPU overlay
     */
    private fun checkOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                Log.w(TAG, "SYSTEM_ALERT_WINDOW permission not granted")
                Log.d(TAG, "Opening Settings to request overlay permission for GPU rendering")

                // Abrir configuración para que usuario otorgue permiso
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } else {
                Log.d(TAG, "SYSTEM_ALERT_WINDOW permission already granted - GPU rendering enabled")
            }
        } else {
            Log.d(TAG, "Android < M, overlay permission not needed")
        }
    }
}
