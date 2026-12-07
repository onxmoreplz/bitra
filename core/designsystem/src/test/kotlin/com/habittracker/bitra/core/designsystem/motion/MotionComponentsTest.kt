package com.habittracker.bitra.core.designsystem.motion

import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import com.habittracker.bitra.core.designsystem.component.BitraRollingNumber
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.designsystem.component.BitraTextSwap
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 숫자·글자 교체·목록 등장·글자 수 표시 모션이 끝난 뒤 올바른 모습으로 남는지 확인한다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MotionComponentsTest {

    @get:Rule
    val compose = createComposeRule()

    private var number by mutableIntStateOf(1)
    private var text by mutableStateOf("a")
    private var typed by mutableStateOf("")
    private lateinit var entrance: State<Float>

    /** 시계를 멈춘 채 상태를 바꾸면 Compose 가 변경을 모르므로, 바꾼 뒤 알려 준다. */
    private fun change(block: () -> Unit) {
        compose.runOnUiThread(block)
        Snapshot.sendApplyNotifications()
    }

    @Test
    fun rollingNumberShowsOnlyTheNewValueAfterRolling() {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme { BitraRollingNumber(value = number) } }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onNodeWithText("1").assertIsDisplayed()

        change { number = 2 }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onNodeWithText("2").assertIsDisplayed()
        compose.onAllNodesWithText("1").assertCountEquals(0)
    }

    @Test
    fun textSwapShowsOnlyTheNewTextAfterSwapping() {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme { BitraTextSwap(text = text) } }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)

        change { text = "b" }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onNodeWithText("b").assertIsDisplayed()
        compose.onAllNodesWithText("a").assertCountEquals(0)
    }

    @Test
    fun entranceStartsHiddenThenFillsAndLaterItemsStartLater() {
        compose.mainClock.autoAdvance = false
        lateinit var later: State<Float>
        compose.setContent {
            entrance = rememberEntrance(key = "first", order = 0)
            later = rememberEntrance(key = "later", order = BitraMotion.ENTRANCE_MAX_STAGGER)
        }
        assertEquals(0f, entrance.value, 0f)

        compose.mainClock.advanceTimeBy(BitraMotion.ENTRANCE_STAGGER_MILLIS.toLong() * 2)
        assertTrue("앞쪽 항목은 이미 차오르기 시작", entrance.value > 0f)
        assertEquals("뒤쪽 항목은 아직 시작 전", 0f, later.value, 0f)

        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        assertEquals(1f, entrance.value, TOLERANCE)
        assertEquals(1f, later.value, TOLERANCE)
    }

    @Test
    fun fieldCounterAppearsNearTheLimitOnly() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            HabitTrackerTheme {
                BitraTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    label = "Habit",
                    placeholder = "p",
                    maxLength = LIMIT,
                )
            }
        }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onAllNodesWithText("0/$LIMIT").assertCountEquals(0)

        change { typed = "x".repeat(LIMIT - 5) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onNodeWithText("${LIMIT - 5}/$LIMIT").assertIsDisplayed()
    }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
        const val TOLERANCE = 0.01f
        const val LIMIT = 30
    }
}
