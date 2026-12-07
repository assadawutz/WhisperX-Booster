package com.example.system

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.example.model.MappingPointOperation
import com.example.model.RovProfile
import com.example.model.TriggerActionMode
import com.example.model.TriggerConfig
import com.example.model.TriggerSide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class GtTriggerAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onServiceConnected() {
        super.onServiceConnected()
        SystemOverlayBridge.setAccessibilityConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!SystemOverlayBridge.externalTriggerDispatchEnabled.value) return false
        val profile = SystemOverlayBridge.activeProfile.value ?: return false
        if (!profile.booster.volumeKeysTestTriggers) return false
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) return false

        val triggerSide = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_BUTTON_L1 -> TriggerSide.LEFT
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_BUTTON_R1 -> TriggerSide.RIGHT
            else -> return false
        }

        val trigger = if (triggerSide == TriggerSide.LEFT) profile.leftTrigger else profile.rightTrigger
        if (!trigger.enabled) return false

        dispatchTriggerGesture(profile, trigger)
        return true
    }

    private fun dispatchTriggerGesture(profile: RovProfile, trigger: TriggerConfig) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.toFloat().coerceAtLeast(1f)
        val height = metrics.heightPixels.toFloat().coerceAtLeast(1f)

        val steps = trigger.parsedMacroSteps()
        if (steps.isNotEmpty()) {
            serviceScope.launch {
                val tapX = trigger.normX * width
                val tapY = trigger.normY * height
                performTapOrSlide(tapX, tapY, trigger, width, height)
                steps.forEach { btn ->
                    delay(trigger.comboDelayMs.toLong().coerceIn(30L, 250L))
                    performSingleTap(btn.defaultX * width, btn.defaultY * height)
                }
            }
            return
        }

        val startX = trigger.normX * width
        val startY = trigger.normY * height
        performTapOrSlide(startX, startY, trigger, width, height)

        if (trigger.actionMode == TriggerActionMode.DUAL_COMBO) {
            serviceScope.launch {
                delay(trigger.comboDelayMs.toLong().coerceIn(30L, 250L))
                val fx = trigger.comboFollowUpButton.defaultX * width
                val fy = trigger.comboFollowUpButton.defaultY * height
                performSingleTap(fx, fy)
            }
        }
    }

    private fun performTapOrSlide(
        startX: Float,
        startY: Float,
        trigger: TriggerConfig,
        width: Float,
        height: Float
    ) {
        val useSlide = (trigger.mappingOperation == MappingPointOperation.SLIDE_AIM_OFFSET ||
            trigger.actionMode == TriggerActionMode.HOLD_AIM) &&
            (kotlin.math.abs(trigger.slideOffsetX) > 0.01f || kotlin.math.abs(trigger.slideOffsetY) > 0.01f)

        if (useSlide) {
            val endX = (startX + trigger.slideOffsetX * width).coerceIn(10f, width - 10f)
            val endY = (startY + trigger.slideOffsetY * height).coerceIn(10f, height - 10f)
            val path = Path().apply {
                moveTo(startX, startY)
                lineTo(endX, endY)
            }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0L, 85L))
                .build()
            dispatchGesture(gesture, null, null)
        } else {
            performSingleTap(startX, startY)
        }
    }

    private fun performSingleTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 28L))
            .build()
        dispatchGesture(gesture, null, null)
    }

    override fun onDestroy() {
        SystemOverlayBridge.setAccessibilityConnected(false)
        serviceScope.cancel()
        super.onDestroy()
    }
}
