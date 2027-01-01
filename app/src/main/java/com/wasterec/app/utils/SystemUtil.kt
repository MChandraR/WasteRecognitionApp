package com.wasterec.app.utils

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Debug

fun getBatteryLevel(context: Context): Int {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    return intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
}

fun getBatteryVoltageMv(context: Context): Int {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    return intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
}

fun getNativeMemoryAllocatedBytes(): Long {
    return Debug.getNativeHeapAllocatedSize()
}

fun calculateCpuUsagePercent(
    prevCpuMs: Long,
    prevWallMs: Long,
    currCpuMs: Long,
    currWallMs: Long,
): Float {
    val wallDelta = currWallMs - prevWallMs
    if (wallDelta <= 0L) return 0f
    val cpuDelta = (currCpuMs - prevCpuMs).coerceAtLeast(0L)
    return (cpuDelta.toFloat() / wallDelta.toFloat()) * 100f
}

object CommunicationTelemetryStore {
    private const val PREFS_NAME = "comm_telemetry_prefs"
    private const val KEY_DOWNLOAD_BYTES = "last_download_bytes"
    private const val KEY_DOWNLOAD_LATENCY_MS = "last_download_latency_ms"

    fun recordDownload(context: Context, bytes: Long, latencyMs: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_DOWNLOAD_BYTES, bytes.coerceAtLeast(0L))
            .putLong(KEY_DOWNLOAD_LATENCY_MS, latencyMs.coerceAtLeast(0L))
            .apply()
    }

    fun getLastDownloadBytes(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_DOWNLOAD_BYTES, 0L)
    }

    fun getLastDownloadLatencyMs(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_DOWNLOAD_LATENCY_MS, 0L)
    }
}
