package com.example.system

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.example.model.DeviceTelemetry
import com.example.model.RovProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SystemOverlayBridge {
    private val _activeProfile = MutableStateFlow<RovProfile?>(null)
    val activeProfile: StateFlow<RovProfile?> = _activeProfile.asStateFlow()

    private val _latestTelemetry = MutableStateFlow<DeviceTelemetry?>(null)
    val latestTelemetry: StateFlow<DeviceTelemetry?> = _latestTelemetry.asStateFlow()

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    private val _externalTriggerDispatchEnabled = MutableStateFlow(true)
    val externalTriggerDispatchEnabled: StateFlow<Boolean> = _externalTriggerDispatchEnabled.asStateFlow()

    @Volatile
    var onCycleStrategyRequested: (() -> Unit)? = null

    fun publishProfile(profile: RovProfile) {
        _activeProfile.value = profile
    }

    fun publishTelemetry(telemetry: DeviceTelemetry) {
        _latestTelemetry.value = telemetry
    }

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }

    fun setAccessibilityConnected(connected: Boolean) {
        _accessibilityConnected.value = connected
    }

    fun setExternalTriggerDispatchEnabled(enabled: Boolean) {
        _externalTriggerDispatchEnabled.value = enabled
    }

    fun canDrawOverlays(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        if (_accessibilityConnected.value) return true
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
        val expectedComponent = ComponentName(context, GtTriggerAccessibilityService::class.java)
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return enabledServices.any {
            val info = it.resolveInfo?.serviceInfo ?: return@any false
            ComponentName(info.packageName, info.name) == expectedComponent
        }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
