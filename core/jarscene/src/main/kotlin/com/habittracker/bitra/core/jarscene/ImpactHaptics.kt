package com.habittracker.bitra.core.jarscene

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition.PRIMITIVE_CLICK
import android.os.VibrationEffect.Composition.PRIMITIVE_TICK
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.annotation.RequiresApi
import kotlin.math.pow

/** 이보다 세게 닿으면(m/s) 또렷한 진동, 약하면 가벼운 진동. */
private const val CLICK_FROM = 0.6f
private const val STRONGEST_SPEED = 1.4f
private const val STRENGTH_CURVE = 0.7f
private const val MIN_STRENGTH = 0.15f

/**
 * 충돌 햅틱 (PHY-03). 부딪힌 세기만큼 진동의 세기가 달라진다: 첫 "톡"이 가장 또렷하고 튕길수록 옅어진다 (2026-12-28).
 * 세기를 조절하는 진동을 지원하지 않는 기기와 Android 12 이하는 시스템의 두 단계 진동을 쓴다.
 * 어느 쪽이든 기기 설정에서 터치 진동을 끄면 울리지 않는다.
 */
internal class ImpactHaptics(private val view: View) {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) scalableVibrator(view.context) else null

    fun onHit(hit: BeadHit) {
        if (vibrator != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.tap(hit.speed)
        } else {
            val strong = hit.isFirst || hit.speed >= CLICK_FROM
            view.performHapticFeedback(
                if (strong) HapticFeedbackConstants.KEYBOARD_TAP else HapticFeedbackConstants.CLOCK_TICK,
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun scalableVibrator(context: Context): Vibrator? =
    context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        ?.takeIf { it.areAllPrimitivesSupported(PRIMITIVE_CLICK, PRIMITIVE_TICK) }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Vibrator.tap(speed: Float) {
    val strength = (speed / STRONGEST_SPEED).pow(STRENGTH_CURVE).coerceIn(MIN_STRENGTH, 1f)
    val effect = VibrationEffect.startComposition()
        .addPrimitive(if (speed >= CLICK_FROM) PRIMITIVE_CLICK else PRIMITIVE_TICK, strength)
        .compose()
    vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
}
