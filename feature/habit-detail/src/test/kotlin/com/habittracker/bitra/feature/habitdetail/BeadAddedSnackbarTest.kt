package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadColor
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 구슬을 담은 뒤의 안내는 위로 밀어 치운다. 아래로 밀거나 살짝 건드린 것은 남는다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BeadAddedSnackbarTest {

    @get:Rule
    val compose = createComposeRule()

    private var dismissed = 0

    @Before
    fun setUp() {
        compose.setContent {
            HabitTrackerTheme {
                BeadAddedSnackbar(
                    visible = true,
                    color = BeadColor.WOOD,
                    onAddNote = {},
                    onUndo = {},
                    onDismiss = { dismissed++ },
                )
            }
        }
    }

    @Test
    fun swipingUpDismisses() {
        drag(from = 40f, to = -20f)
        assertEquals(1, dismissed)
    }

    @Test
    fun swipingDownKeepsIt() {
        drag(from = 10f, to = 45f)
        assertEquals(0, dismissed)
    }

    /** 안내 글이 있는 왼쪽을 [from] 에서 [to] 까지 천천히 민다 (화면 위에서 잰 dp). */
    private fun drag(from: Float, to: Float) {
        compose.onRoot().performTouchInput {
            val x = 80.dp.toPx()
            swipe(
                start = Offset(x, from.dp.toPx()),
                end = Offset(x, to.dp.toPx()),
                durationMillis = SWIPE_MILLIS,
            )
        }
        compose.waitForIdle()
    }

    private companion object {
        const val SWIPE_MILLIS = 400L
    }
}
