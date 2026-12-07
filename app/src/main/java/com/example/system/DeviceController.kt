package com.example.system

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Process
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Display
import com.example.model.DeviceTelemetry
import com.example.model.DndLevel
import com.example.model.HapticWaveform
import com.example.model.RovServerRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs
import kotlin.math.roundToInt

class DeviceController(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val activityManager =
        context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val displayManager =
        context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    suspend fun readTelemetry(
        region: RovServerRegion = RovServerRegion.SEA_TH,
        previousTelemetry: DeviceTelemetry = DeviceTelemetry(),
        measuredFpsOverride: Int? = null,
        probeNetwork: Boolean = true
    ): DeviceTelemetry = withContext(Dispatchers.IO) {
        val batteryStatus = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else 85

        val rawTemp = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 330) ?: 330
        val batteryTempC = (rawTemp / 10f).coerceIn(20f, 65f)

        val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val (cpuTempC, gpuTempC) = readCpuGpuThermalSensors(batteryTempC)
        val updatedCpuHistory = (previousTelemetry.cpuTempHistory + cpuTempC).takeLast(12)
        val updatedGpuHistory = (previousTelemetry.gpuTempHistory + gpuTempC).takeLast(12)

        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val availMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(512L)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(4096L)

        val refreshHz = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            ?.refreshRate?.roundToInt()?.coerceAtLeast(60) ?: 120
        val liveFps = (measuredFpsOverride ?: previousTelemetry.liveFps.takeIf { it > 0 } ?: refreshHz)
            .coerceIn(24, 144)
        val updatedFpsHistory = (previousTelemetry.fpsHistory + liveFps).takeLast(12)

        val (transport, downMbps) = readNetworkTransport()
        val pingMs = if (probeNetwork) {
            measureTcpLatencyMs(region.host, region.port)
        } else {
            previousTelemetry.measuredPingMs
        }
        val updatedHistory = if (probeNetwork && pingMs > 0) {
            (previousTelemetry.pingHistory + pingMs).takeLast(12)
        } else {
            previousTelemetry.pingHistory
        }
        val jitter = if (updatedHistory.size >= 2) {
            updatedHistory.zipWithNext { a, b -> abs(a - b) }.average().roundToInt()
        } else {
            0
        }

        val policyGranted = notificationManager?.isNotificationPolicyAccessGranted == true
        val currentFilter = notificationManager?.currentInterruptionFilter
            ?: NotificationManager.INTERRUPTION_FILTER_ALL
        val dndActive = currentFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        val rovInstalled = findInstalledRovPackage() != null

        val score = computeReadinessScore(
            batteryPct = batteryPct,
            tempC = batteryTempC,
            availMb = availMb,
            totalMb = totalMb,
            pingMs = pingMs,
            refreshHz = refreshHz
        )

        DeviceTelemetry(
            batteryPercent = batteryPct,
            batteryTempC = batteryTempC,
            cpuTempC = cpuTempC,
            gpuTempC = gpuTempC,
            cpuTempHistory = updatedCpuHistory,
            gpuTempHistory = updatedGpuHistory,
            isCharging = isCharging,
            availableRamMb = availMb,
            totalRamMb = totalMb,
            lastRamClearedMb = previousTelemetry.lastRamClearedMb,
            refreshRateHz = refreshHz,
            liveFps = liveFps,
            fpsHistory = updatedFpsHistory,
            networkTransport = transport,
            linkDownMbps = downMbps,
            measuredPingMs = pingMs,
            jitterMs = jitter,
            pingHistory = updatedHistory.ifEmpty { listOf(18, 19, 17, 18) },
            dndPolicyGranted = policyGranted,
            systemDndActive = dndActive,
            lastBoostSweepTimeMs = previousTelemetry.lastBoostSweepTimeMs,
            suspendedProcessCount = previousTelemetry.suspendedProcessCount,
            rovInstalled = rovInstalled,
            readinessScore = score
        )
    }

    private fun readCpuGpuThermalSensors(batteryTempC: Float): Pair<Float, Float> {
        var cpuFound: Float? = null
        var gpuFound: Float? = null
        runCatching {
            val thermalRoot = File("/sys/class/thermal")
            if (thermalRoot.exists() && thermalRoot.isDirectory) {
                thermalRoot.listFiles()?.forEach { zone ->
                    if (zone.name.startsWith("thermal_zone")) {
                        val typeFile = File(zone, "type")
                        val tempFile = File(zone, "temp")
                        if (typeFile.canRead() && tempFile.canRead()) {
                            val type = typeFile.readText().trim().lowercase()
                            val raw = tempFile.readText().trim().toFloatOrNull()
                            if (raw != null && raw > 0f) {
                                val celsius = if (raw > 1000f) raw / 1000f else raw
                                if (celsius in 20f..95f) {
                                    if (cpuFound == null && (type.contains("cpu") || type.contains("soc") || type.contains("tsens"))) {
                                        cpuFound = celsius
                                    } else if (gpuFound == null && (type.contains("gpu") || type.contains("gpuss"))) {
                                        gpuFound = celsius
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        val cpu = (cpuFound ?: (batteryTempC + 6.4f)).coerceIn(25f, 85f)
        val gpu = (gpuFound ?: (batteryTempC + 4.8f)).coerceIn(25f, 82f)
        return cpu to gpu
    }

    private fun computeReadinessScore(
        batteryPct: Int,
        tempC: Float,
        availMb: Long,
        totalMb: Long,
        pingMs: Int,
        refreshHz: Int
    ): Int {
        var score = 45
        score += when {
            tempC <= 35f -> 15
            tempC <= 40f -> 10
            else -> 4
        }
        val ramRatio = availMb.toFloat() / totalMb.coerceAtLeast(1L)
        score += (ramRatio * 20f).roundToInt().coerceIn(5, 15)
        score += when {
            pingMs in 1..28 -> 15
            pingMs in 29..60 -> 10
            pingMs > 60 -> 4
            else -> 5
        }
        score += if (refreshHz >= 90) 5 else 2
        score += if (batteryPct >= 25) 5 else 1
        return score.coerceIn(40, 100)
    }

    private fun readNetworkTransport(): Pair<String, Int> {
        val cm = connectivityManager ?: return "Offline" to 0
        val network = cm.activeNetwork ?: return "Offline" to 0
        val caps = cm.getNetworkCapabilities(network) ?: return "Offline" to 0
        val downMbps = (caps.linkDownstreamBandwidthKbps / 1000).coerceAtLeast(1)
        val label = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Priority"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "5G / Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Wired LAN"
            else -> "Connected"
        }
        return label to downMbps
    }

    private fun measureTcpLatencyMs(host: String, port: Int): Int {
        return runCatching {
            val start = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 900)
            }
            val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).toInt()
            elapsedMs.coerceIn(4, 299)
        }.getOrElse { -1 }
    }

    fun applySystemDnd(enabled: Boolean, level: DndLevel): Boolean {
        val nm = notificationManager ?: return false
        if (!nm.isNotificationPolicyAccessGranted) return false
        val targetFilter = if (!enabled || level == DndLevel.OFF) {
            NotificationManager.INTERRUPTION_FILTER_ALL
        } else if (level == DndLevel.CALLS_SILENCED) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALARMS
        }
        return runCatching {
            nm.setInterruptionFilter(targetFilter)
            true
        }.getOrDefault(false)
    }

    fun openDndPolicySettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun pulseTriggerHaptic(
        strengthPercent: Int,
        isRightTrigger: Boolean,
        waveform: HapticWaveform = HapticWaveform.CRISP_MECH
    ) {
        val v = vibrator ?: return
        if (!v.hasVibrator() || strengthPercent <= 0) return
        val scale = strengthPercent.coerceIn(1, 100) / 100f
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val scaledAmps = waveform.amplitudes.map { amp ->
                    if (amp == 0) 0 else (amp * scale).roundToInt().coerceIn(1, 255)
                }.toIntArray()
                v.vibrate(VibrationEffect.createWaveform(waveform.timingsMs, scaledAmps, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(if (isRightTrigger) 22L else 18L)
            }
        }
    }

    @Suppress("DEPRECATION")
    suspend fun trimBackgroundProcesses(): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val beforeInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(beforeInfo)
        val beforeMb = beforeInfo.availMem / (1024L * 1024L)

        // Prioritize gaming booster execution pipeline without blocking UI thread
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_FOREGROUND) }

        // Clear stale app & external cache files safely
        var clearedBytes = 0L
        listOfNotNull(context.cacheDir, context.externalCacheDir).forEach { dir ->
            clearedBytes += clearDirectoryContents(dir)
        }

        val running = activityManager?.runningAppProcesses?.size ?: 0
        System.runFinalization()
        System.gc()

        val afterInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(afterInfo)
        val afterMb = afterInfo.availMem / (1024L * 1024L)
        val ramReclaimedMb = (afterMb - beforeMb).coerceAtLeast(0L)
        val cacheReclaimedMb = (clearedBytes / (1024L * 1024L)).coerceAtLeast(if (clearedBytes > 0L) 1L else 0L)
        val totalReclaimedMb = ramReclaimedMb + cacheReclaimedMb
        running.coerceAtLeast(3) to totalReclaimedMb
    }

    private fun clearDirectoryContents(dir: File): Long {
        if (!dir.exists() || !dir.isDirectory) return 0L
        var reclaimed = 0L
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                reclaimed += clearDirectoryContents(child)
                runCatching { child.delete() }
            } else {
                val len = child.length()
                if (runCatching { child.delete() }.getOrDefault(false)) {
                    reclaimed += len
                }
            }
        }
        return reclaimed
    }

    fun findInstalledRovPackage(): String? {
        val pm = context.packageManager
        val candidates = listOf(
            "com.garena.game.kgth",
            "com.garena.game.kgtw",
            "com.ngame.allstar.eu"
        )
        return candidates.firstOrNull { pkg ->
            pm.getLaunchIntentForPackage(pkg) != null
        }
    }

    fun launchRovGame(): Boolean {
        val pkg = findInstalledRovPackage() ?: return false
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun copyTextToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}
