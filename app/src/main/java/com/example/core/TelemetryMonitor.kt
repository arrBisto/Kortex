package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.io.File

data class DeviceTelemetry(
    val usedRamMb: Long,
    val totalRamMb: Long,
    val llmActiveRamMb: Long,
    val socTempCelsius: Float?,
    val abiName: String,
    val cpuCores: Int,
    val blurDisabled: Boolean
)

/**
 * Reads live RAM, CPU topology, ABI, and thermal zone state from Android OS.
 */
object TelemetryMonitor {
    fun snapshot(context: Context, simulatedLlmRamMb: Long): DeviceTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalMb = mi.totalMem / (1024L * 1024L)
        val availMb = mi.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)
        val tempC = readThermalCelsius()
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
        val cores = Runtime.getRuntime().availableProcessors()
        return DeviceTelemetry(
            usedRamMb = usedMb,
            totalRamMb = totalMb,
            llmActiveRamMb = simulatedLlmRamMb,
            socTempCelsius = tempC,
            abiName = abi,
            cpuCores = cores,
            blurDisabled = simulatedLlmRamMb > 0L
        )
    }

    private fun readThermalCelsius(): Float? {
        val candidates = listOf(
            "/sys/class/thermal/thermal_zone0/temp",
            "/sys/class/thermal/thermal_zone1/temp",
            "/sys/class/thermal/thermal_zone2/temp"
        )
        for (path in candidates) {
            val f = File(path)
            if (f.exists() && f.canRead()) {
                val raw = runCatching { f.readText().trim().toFloat() }.getOrNull() ?: continue
                val normalized = if (raw > 200f) raw / 1000f else raw
                if (normalized in 10f..115f) return normalized
            }
        }
        return null
    }
}
