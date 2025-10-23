package com.warmdry.core.gpu

import android.content.Context
import android.graphics.*
import android.opengl.GLSurfaceView
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.view.Gravity
import kotlinx.coroutines.*
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Genera carga intensiva de GPU mediante rendering continuo en ventana overlay
 */
class GpuRenderer(private val context: Context) {

    private var glSurfaceView: GLSurfaceView? = null
    private var windowManager: WindowManager? = null
    private var loadPercent: Int = 100
    private var isActive = false
    private val renderJob: Job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Main + renderJob)

    companion object {
        private const val TAG = "GpuRenderer"
    }

    /**
     * Inicia el rendering de GPU en ventana overlay transparente
     */
    fun start(loadPercent: Int = 100): View? {
        if (isActive) {
            Log.w(TAG, "GPU Renderer already active")
            return glSurfaceView
        }

        // Verificar permiso SYSTEM_ALERT_WINDOW
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(context)) {
                Log.e(TAG, "No SYSTEM_ALERT_WINDOW permission! GPU rendering disabled.")
                return null
            }
        }

        this.loadPercent = loadPercent.coerceIn(0, 100)
        Log.d(TAG, "Starting GPU rendering with overlay window (load=$loadPercent%)")

        try {
            // Crear GLSurfaceView para rendering intensivo
            glSurfaceView = GLSurfaceView(context).apply {
                setEGLContextClientVersion(2)
                setRenderer(IntensiveRenderer(this@GpuRenderer.loadPercent))
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                setBackgroundColor(Color.TRANSPARENT) // Transparente
            }

            // Obtener WindowManager para agregar overlay
            windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

            // Parámetros para ventana overlay
            val params = WindowManager.LayoutParams(
                1, // 1px width (mínimo, no queremos obstruir pantalla)
                1, // 1px height
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 0
                y = 0
            }

            // Agregar vista al overlay
            windowManager?.addView(glSurfaceView, params)

            isActive = true
            Log.d(TAG, "GPU rendering started successfully with overlay")
            return glSurfaceView

        } catch (e: Exception) {
            Log.e(TAG, "Error starting GPU overlay rendering", e)
            glSurfaceView = null
            return null
        }
    }

    /**
     * Detiene el rendering y remueve overlay
     */
    fun stop() {
        if (!isActive) return

        Log.d(TAG, "Stopping GPU rendering")

        try {
            glSurfaceView?.onPause()

            // Remover vista del overlay
            if (glSurfaceView != null && windowManager != null) {
                windowManager?.removeView(glSurfaceView)
            }

            glSurfaceView = null
            windowManager = null

        } catch (e: Exception) {
            Log.e(TAG, "Error stopping GPU rendering", e)
        }

        isActive = false
        Log.d(TAG, "GPU rendering stopped")
    }

    /**
     * Actualiza la carga de GPU
     */
    fun updateLoad(newLoadPercent: Int) {
        loadPercent = newLoadPercent.coerceIn(0, 100)
    }

    /**
     * Limpieza
     */
    fun cleanup() {
        stop()
        renderJob.cancel()
    }

    /**
     * Renderer OpenGL ES que genera carga intensiva
     */
    private class IntensiveRenderer(private var loadPercent: Int) : GLSurfaceView.Renderer {

        private var frame = 0
        private val random = Random(System.currentTimeMillis())

        override fun onSurfaceCreated(gl: GL10, config: EGLConfig) {
            gl.glClearColor(0f, 0f, 0f, 1f)
        }

        override fun onSurfaceChanged(gl: GL10, width: Int, height: Int) {
            gl.glViewport(0, 0, width, height)
        }

        override fun onDrawFrame(gl: GL10) {
            frame++

            // Clear screen
            gl.glClear(GL10.GL_COLOR_BUFFER_BIT or GL10.GL_DEPTH_BUFFER_BIT)

            // Calcular cuántas operaciones hacer basado en loadPercent
            val iterations = (loadPercent * 50).coerceIn(10, 5000)

            // Renderizar muchos triángulos con transformaciones
            gl.glMatrixMode(GL10.GL_MODELVIEW)
            gl.glLoadIdentity()

            gl.glEnableClientState(GL10.GL_VERTEX_ARRAY)
            gl.glEnableClientState(GL10.GL_COLOR_ARRAY)

            repeat(iterations) { i ->
                // Transformaciones para cada triángulo
                gl.glPushMatrix()

                val time = frame * 0.01f
                val angle = (i * 360f / iterations) + time
                val scale = 0.1f + (i % 10) * 0.05f
                val tx = cos(angle * 0.017453f) * 0.5f
                val ty = sin(angle * 0.017453f) * 0.5f

                gl.glTranslatef(tx, ty, -2f - (i % 10) * 0.1f)
                gl.glRotatef(angle * 2, 1f, 1f, 1f)
                gl.glScalef(scale, scale, scale)

                // Dibujar triángulo con colores
                drawColoredTriangle(gl, i)

                gl.glPopMatrix()
            }

            gl.glDisableClientState(GL10.GL_VERTEX_ARRAY)
            gl.glDisableClientState(GL10.GL_COLOR_ARRAY)
        }

        private fun drawColoredTriangle(gl: GL10, seed: Int) {
            val vertices = floatArrayOf(
                0f, 1f, 0f,
                -1f, -1f, 0f,
                1f, -1f, 0f
            )

            val colors = floatArrayOf(
                1f, 0f, 0f, 1f,  // rojo
                0f, 1f, 0f, 1f,  // verde
                0f, 0f, 1f, 1f   // azul
            )

            val vertexBuffer = java.nio.ByteBuffer.allocateDirect(vertices.size * 4)
                .order(java.nio.ByteOrder.nativeOrder())
                .asFloatBuffer()
                .put(vertices)
                .position(0)

            val colorBuffer = java.nio.ByteBuffer.allocateDirect(colors.size * 4)
                .order(java.nio.ByteOrder.nativeOrder())
                .asFloatBuffer()
                .put(colors)
                .position(0)

            gl.glVertexPointer(3, GL10.GL_FLOAT, 0, vertexBuffer)
            gl.glColorPointer(4, GL10.GL_FLOAT, 0, colorBuffer)
            gl.glDrawArrays(GL10.GL_TRIANGLES, 0, 3)
        }
    }
}
