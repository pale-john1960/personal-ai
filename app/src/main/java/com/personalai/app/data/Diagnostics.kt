package com.personalai.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** One snapshot of everything the Diagnostics screen shows. All values are
 *  read without special permissions (battery broadcasts are sticky). */
data class DiagnosticsSnapshot(
    // Device
    val deviceModel: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val abis: List<String> = emptyList(),
    // Memory (MB)
    val appUsedMb: Long = 0,
    val appMaxMb: Long = 0,
    val deviceTotalMb: Long = 0,
    val deviceFreeMb: Long = 0,
    val lowMemory: Boolean = false,
    val memoryClassMb: Int = 0,
    val largeMemoryClassMb: Int = 0,
    // Storage
    val storageFreeBytes: Long = 0,
    val storageTotalBytes: Long = 0,
    val appDataBytes: Long = 0,
    // Battery
    val batteryPercent: Int = -1,
    val batteryCharging: Boolean = false,
    val batteryFull: Boolean = false,
    val batteryTempC: Int = 0,
    val batteryHealth: String = "",
    val batteryVoltageMv: Int = 0,
    val thermalStatus: String = "",
    // CPU
    val cpuCores: Int = 0,
    val cpuMaxFreqMhz: Int = 0,
    val cpuUsagePercent: Int = 0,
    // Network
    val network: String = "",
    // Model
    val loadedModel: String? = null,
    val modelBackend: String? = null,
    val modelFileSize: Long = 0,
    val modelContextTokens: Int = 0,
    // App
    val appVersion: String = "",
    val languageTag: String = "",
    // Display
    val screenW: Int = 0,
    val screenH: Int = 0,
    val screenDpi: Int = 0,
)

object Diagnostics {
    suspend fun snapshot(
        context: Context,
        loadedModel: String?,
        modelBackend: String?,
        modelFile: File?,
        modelContextTokens: Int,
    ): DiagnosticsSnapshot = withContext(Dispatchers.IO) {
        val rt = Runtime.getRuntime()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val memInfo = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val stat = StatFs(context.filesDir.absolutePath)
        val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        val metrics = context.resources.displayMetrics

        val batteryIntent = context.registerReceiver(
            null,
            android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED),
        )
        val level = batteryIntent?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1
        val health = batteryIntent?.getIntExtra(android.os.BatteryManager.EXTRA_HEALTH, -1) ?: -1
        val temp = batteryIntent?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltage = batteryIntent?.getIntExtra(android.os.BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        }.getOrDefault("")

        DiagnosticsSnapshot(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = Build.VERSION.RELEASE ?: "",
            sdkInt = Build.VERSION.SDK_INT,
            abis = Build.SUPPORTED_ABIS.toList(),
            appUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024),
            appMaxMb = rt.maxMemory() / (1024 * 1024),
            deviceTotalMb = memInfo.totalMem / (1024 * 1024),
            deviceFreeMb = memInfo.availMem / (1024 * 1024),
            lowMemory = memInfo.lowMemory,
            memoryClassMb = am.memoryClass,
            largeMemoryClassMb = am.largeMemoryClass,
            storageFreeBytes = stat.availableBytes,
            storageTotalBytes = stat.totalBytes,
            appDataBytes = dirSize(context.filesDir),
            batteryPercent = if (level >= 0 && scale > 0) level * 100 / scale else -1,
            batteryCharging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                status == android.os.BatteryManager.BATTERY_STATUS_FULL,
            batteryFull = status == android.os.BatteryManager.BATTERY_STATUS_FULL,
            batteryTempC = temp / 10,
            batteryHealth = batteryHealthName(health),
            batteryVoltageMv = voltage,
            thermalStatus = thermalStatusName(pm),
            cpuCores = rt.availableProcessors(),
            cpuMaxFreqMhz = cpuMaxFreq(),
            cpuUsagePercent = cpuUsage(),
            network = networkName(context),
            loadedModel = loadedModel,
            modelBackend = modelBackend,
            modelFileSize = modelFile?.length() ?: 0L,
            modelContextTokens = modelContextTokens,
            appVersion = version,
            languageTag = java.util.Locale.getDefault().toLanguageTag(),
            screenW = metrics.widthPixels,
            screenH = metrics.heightPixels,
            screenDpi = metrics.densityDpi,
        )
    }

    /** Stable keys — the UI translates them (never user-visible English). */
    private fun batteryHealthName(health: Int): String = when (health) {
        android.os.BatteryManager.BATTERY_HEALTH_GOOD -> "good"
        android.os.BatteryManager.BATTERY_HEALTH_OVERHEAT -> "overheat"
        android.os.BatteryManager.BATTERY_HEALTH_DEAD -> "dead"
        android.os.BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "over_voltage"
        android.os.BatteryManager.BATTERY_HEALTH_COLD -> "cold"
        else -> "unknown"
    }

    private fun thermalStatusName(pm: android.os.PowerManager): String =
        if (android.os.Build.VERSION.SDK_INT < 29) "unknown" else when (pm.currentThermalStatus) {
            android.os.PowerManager.THERMAL_STATUS_NONE -> "none"
            android.os.PowerManager.THERMAL_STATUS_LIGHT -> "light"
            android.os.PowerManager.THERMAL_STATUS_MODERATE -> "moderate"
            android.os.PowerManager.THERMAL_STATUS_SEVERE -> "severe"
            android.os.PowerManager.THERMAL_STATUS_CRITICAL -> "critical"
            android.os.PowerManager.THERMAL_STATUS_EMERGENCY -> "emergency"
            android.os.PowerManager.THERMAL_STATUS_SHUTDOWN -> "shutdown"
            else -> "unknown"
        }

    /** Two samples of /proc/stat ~250 ms apart → busy %. */
    private fun cpuUsage(): Int {
        return runCatching {
            fun read(): LongArray {
                val line = File("/proc/stat").useLines { it.firstOrNull() } ?: return LongArray(0)
                val parts = line.split(" ").drop(1).mapNotNull { it.toLongOrNull() }
                return LongArray(2) { if (it < parts.size) parts[it] else 0L }
            }
            val a = read()
            if (a.size < 2) return 0
            Thread.sleep(250)
            val b = read()
            val idle = (b[3] - a[3]).toFloat()
            val total = (b[0] - a[0]).toFloat() + (b[1] - a[1]) + (b[2] - a[2]) + idle
            if (total <= 0) 0 else ((total - idle) * 100 / total).toInt().coerceIn(0, 100)
        }.getOrDefault(0)
    }

    private fun cpuMaxFreq(): Int = runCatching {
        File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
            .readText().trim().toInt() / 1000
    }.getOrDefault(0)

    private fun networkName(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
            else -> "unknown"
        }
    }

    private fun dirSize(dir: File): Long = runCatching {
        dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)

    fun formatBytes(bytes: Long): String {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        val mb = bytes / (1024.0 * 1024.0)
        return when {
            gb >= 1 -> String.format(java.util.Locale.US, "%.1f GB", gb)
            mb >= 1 -> String.format(java.util.Locale.US, "%.0f MB", mb)
            else -> String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
        }
    }
}
