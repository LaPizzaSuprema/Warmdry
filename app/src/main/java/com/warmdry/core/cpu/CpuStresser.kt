package com.warmdry.core.cpu

import android.util.Log
import kotlin.math.*
import kotlin.random.Random

/**
 * Genera carga intensiva de CPU mediante Java Threads NATIVOS
 * NO usa coroutines para evitar throttling de Android
 */
class CpuStresser {

    private val threads = mutableListOf<Thread>()
    @Volatile
    private var isActive = false

    companion object {
        private const val TAG = "CpuStresser"
    }

    /**
     * Inicia threads de CPU stress NATIVOS (Java Thread, NO coroutines)
     * @param threadCount Número de threads a crear (recomendado: 8-12 para máximo calor)
     */
    fun start(threadCount: Int) {
        if (isActive) {
            Log.w(TAG, "CPU Stresser already active")
            return
        }

        val actualThreadCount = threadCount.coerceIn(1, 16) // Máximo 16 threads
        Log.d(TAG, "Starting NATIVE CPU stress with $actualThreadCount threads (requested: $threadCount)")

        isActive = true

        repeat(actualThreadCount) { threadIndex ->
            val thread = Thread {
                Log.d(TAG, "NATIVE CPU thread $threadIndex started")
                performIntensiveCalculations(threadIndex)
                Log.d(TAG, "NATIVE CPU thread $threadIndex finished")
            }.apply {
                name = "CPUStress-$threadIndex"
                priority = Thread.MAX_PRIORITY // Máxima prioridad
                start()
            }
            threads.add(thread)
        }

        Log.d(TAG, "CPU stress started successfully with ${threads.size} active NATIVE threads")
    }

    /**
     * Detiene todos los threads NATIVOS
     */
    fun stop() {
        if (!isActive) return

        Log.d(TAG, "Stopping CPU stress (${threads.size} NATIVE threads)")
        isActive = false // Los threads verán este flag y terminarán

        // Esperar a que terminen (máximo 2 segundos)
        threads.forEach { thread ->
            try {
                thread.join(2000) // Wait max 2s por thread
            } catch (e: InterruptedException) {
                Log.w(TAG, "Thread interrupted while stopping: ${thread.name}")
            }
        }
        threads.clear()

        Log.d(TAG, "CPU stress stopped - All NATIVE threads terminated")
    }

    /**
     * Actualiza el número de threads activos
     */
    fun updateThreadCount(newThreadCount: Int) {
        stop()
        start(newThreadCount)
    }

    /**
     * Cálculos matemáticos intensivos que generan calor
     * MODO EXTREMO: Loop infinito BLOQUEANTE sin pauses
     * NO ES suspend function - Es blocking thread nativo
     */
    private fun performIntensiveCalculations(threadId: Int) {
        while (isActive) {
            // SIN yield(), SIN sleep(), SIN suspend
            // Loop 100% bloqueante = CPU al máximo

            // Mix de operaciones matemáticas intensivas
            performMatrixMultiplication()
            performTrigonometricCalculations()
            performPrimeNumberSearch()
            performFloatingPointOperations()
        }
    }

    /**
     * Multiplicación de matrices (MEGA EXTREMO)
     * 150x150 matrices = 3,375,000 operaciones por multiplicación!
     */
    private fun performMatrixMultiplication() {
        val size = 150 // MEGA: 150x150 = 9x más que original 50x50
        val matrix1 = Array(size) { DoubleArray(size) { Random.nextDouble() } }
        val matrix2 = Array(size) { DoubleArray(size) { Random.nextDouble() } }
        val result = Array(size) { DoubleArray(size) }

        for (i in 0 until size) {
            for (j in 0 until size) {
                var sum = 0.0
                for (k in 0 until size) {
                    sum += matrix1[i][k] * matrix2[k][j]
                }
                result[i][j] = sum
            }
        }
    }

    /**
     * Cálculos trigonométricos intensivos
     */
    private fun performTrigonometricCalculations() {
        var result = 0.0
        for (i in 0..5000) {
            val x = i * 0.001
            result += sin(x) * cos(x) * tan(x) +
                     asin(sin(x)) + acos(cos(x)) + atan(tan(x)) +
                     sinh(x) + cosh(x) + tanh(x)
        }
    }

    /**
     * Búsqueda de números primos (intensivo)
     */
    private fun performPrimeNumberSearch() {
        val limit = 10000
        val primes = mutableListOf<Int>()

        for (num in 2..limit) {
            if (isPrime(num)) {
                primes.add(num)
            }
        }
    }

    private fun isPrime(n: Int): Boolean {
        if (n < 2) return false
        if (n == 2) return true
        if (n % 2 == 0) return false

        val sqrtN = sqrt(n.toDouble()).toInt()
        for (i in 3..sqrtN step 2) {
            if (n % i == 0) return false
        }
        return true
    }

    /**
     * Operaciones de punto flotante intensivas
     */
    private fun performFloatingPointOperations() {
        var result = Random.nextDouble()

        repeat(10000) {
            result = (result * 1.000001 + sqrt(result)) / 1.000001
            result = result.pow(1.5) + ln(abs(result) + 1.0)
            result = exp(result / 1000.0) - log10(abs(result) + 1.0)
        }
    }

    /**
     * Limpieza de recursos
     */
    fun cleanup() {
        stop()
        // No hay scope - usamos threads nativos
    }
}
