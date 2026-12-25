package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.designsystem.theme.Pretendard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 버튼은 어느 화면에 놓아도 같다 (CMP-05). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ButtonStyleTest {

    @get:Rule
    val compose = createComposeRule()

    /** 다이어리처럼 화면이 글꼴 테마를 바꿔도 버튼 글꼴은 따라 바뀌지 않는다. */
    @Test
    fun buttonFontIgnoresTheScreenTypography() {
        compose.setContent {
            HabitTrackerTheme {
                val diary = MaterialTheme.typography.run {
                    copy(labelLarge = labelLarge.copy(fontFamily = GowunDodum))
                }
                MaterialTheme(typography = diary) {
                    Column {
                        BitraButton(text = MAIN, onClick = {})
                        BitraSecondaryButton(text = SECOND, onClick = {})
                        BitraTextButton(text = PLAIN, onClick = {})
                    }
                }
            }
        }
        listOf(MAIN, SECOND, PLAIN).forEach { assertEquals(it, Pretendard, fontOf(it)) }
    }

    @Test
    fun aWorkingButtonCannotBePressedAgain() {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme { BitraButton(text = MAIN, onClick = {}, loading = true) } }
        compose.onNodeWithText(MAIN).assertIsNotEnabled()
    }

    /** 폰에서는 자리를 채우고, 펼친 화면에서는 어느 버튼이든 400dp 에서 멈춘다. */
    @Test
    fun buttonsFillAPhoneButStopGrowingOnAWideScreen() {
        compose.setContent {
            HabitTrackerTheme {
                Column {
                    Box(modifier = Modifier.requiredWidth(PHONE)) { BitraButton(text = MAIN, onClick = {}) }
                    Box(modifier = Modifier.requiredWidth(UNFOLDED)) {
                        BitraSecondaryButton(text = SECOND, onClick = {})
                    }
                }
            }
        }
        compose.onNodeWithText(MAIN).assertWidthIsEqualTo(PHONE)
        compose.onNodeWithText(SECOND).assertWidthIsEqualTo(400.dp)
    }

    private fun fontOf(text: String) = buildList<TextLayoutResult> {
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(this)
    }.single().layoutInput.style.fontFamily

    private companion object {
        val PHONE = 300.dp
        val UNFOLDED = 673.dp
        const val MAIN = "Save"
        const val SECOND = "Cancel"
        const val PLAIN = "Edit"
    }
}
