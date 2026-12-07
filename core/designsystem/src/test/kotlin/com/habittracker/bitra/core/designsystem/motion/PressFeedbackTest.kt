package com.habittracker.bitra.core.designsystem.motion

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 눌림 피드백이 누르면 작아지고, 떼면 원래대로 돌아오고, 비활성이면 옅어지는지 확인한다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PressFeedbackTest {

    @get:Rule
    val compose = createComposeRule()

    private val pressed = mutableStateOf(false)
    private val enabled = mutableStateOf(true)
    private lateinit var feedback: PressFeedback

    private val scale: State<Float> get() = feedback.scale
    private val alpha: State<Float> get() = feedback.alpha

    private fun start() {
        compose.mainClock.autoAdvance = false
        compose.setContent { feedback = rememberPressFeedback(pressed, enabled.value) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    /** 시계를 멈춘 채 상태를 바꾸면 Compose 가 변경을 모르므로, 바꾼 뒤 알려 준다. */
    private fun change(block: () -> Unit) {
        compose.runOnUiThread(block)
        Snapshot.sendApplyNotifications()
    }

    @Test
    fun restsAtFullSizeAndOpacity() {
        start()
        assertEquals(1f, scale.value, TOLERANCE)
        assertEquals(1f, alpha.value, TOLERANCE)
    }

    @Test
    fun shrinksWhilePressedAndReturnsWhenReleased() {
        start()
        change { pressed.value = true }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        assertEquals(BitraMotion.PRESS_SCALE, scale.value, TOLERANCE)

        change { pressed.value = false }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        assertEquals(1f, scale.value, TOLERANCE)
    }

    @Test
    fun disabledFadesAndIgnoresPress() {
        start()
        change {
            enabled.value = false
            pressed.value = true
        }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        assertEquals(1f, scale.value, TOLERANCE)
        assertEquals(DISABLED_ALPHA, alpha.value, TOLERANCE)
    }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
        const val TOLERANCE = 0.01f
        const val DISABLED_ALPHA = 0.32f
    }
}
