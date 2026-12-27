package com.habittracker.bitra.core.designsystem.component

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 알림이 떴다가 스스로 사라지고, 이어서 온 것은 앞의 것이 사라진 뒤에 뜬다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoticeHostTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun noticesShowOneAtATimeAndLeaveByThemselves() {
        val queue = Channel<String>(Channel.BUFFERED)
        val notices = queue.receiveAsFlow()
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme { BitraNoticeHost(notices) { it } } }

        queue.trySend(FIRST)
        queue.trySend(SECOND)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText(FIRST).assertIsDisplayed()
        compose.onNodeWithText(SECOND).assertDoesNotExist()

        compose.mainClock.advanceTimeBy(4_000)
        compose.onNodeWithText(FIRST).assertDoesNotExist()
        compose.onNodeWithText(SECOND).assertIsDisplayed()

        compose.mainClock.advanceTimeBy(5_000)
        compose.onNodeWithText(SECOND).assertDoesNotExist()
    }

    private companion object {
        const val FIRST = "로그아웃했어요."
        const val SECOND = "로그인했어요."
    }
}
