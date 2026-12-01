package com.example.habittracker.core.jarscene

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import com.example.habittracker.core.physics.ImpactEvent

private const val HAPTIC_MIN_SPEED = 0.25f
private const val HAPTIC_MIN_INTERVAL_MS = 35L

/** 충돌 햅틱 (PHY-03). 너무 잦으면 진동이 뭉개지므로 세기와 간격으로 거른다. */
internal class ImpactHaptics(private val view: View) {
    private var lastAtMillis = 0L

    fun onImpact(impact: ImpactEvent) {
        val now = SystemClock.uptimeMillis()
        if (impact.speed < HAPTIC_MIN_SPEED || now - lastAtMillis < HAPTIC_MIN_INTERVAL_MS) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        lastAtMillis = now
    }
}
