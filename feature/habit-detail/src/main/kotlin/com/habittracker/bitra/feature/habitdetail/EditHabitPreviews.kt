package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.DayOfWeek
import java.time.LocalTime

/* 병 수정 화면의 프리뷰. 캡처 테스트(TEST-05)도 이 프리뷰를 그린다. */

private val PreviewForm = HabitEditForm(
    title = "Morning stretch",
    jarSize = JarSize.LARGE,
    dailyLimit = 3,
    originalJarSize = JarSize.SMALL,
)

@Preview
@Composable
internal fun EditHabitPagePreview() {
    HabitTrackerTheme {
        EditHabitPage(form = PreviewForm, beadStyle = BeadStyle.ALTERNATING, perPerson = false, onIntent = {})
    }
}

/** 가장 큰 병이라 더 키울 수 없고, 알림을 켠 모습. */
@Preview
@Composable
internal fun EditHabitPageReminderPreview() {
    HabitTrackerTheme {
        EditHabitPage(
            form = PreviewForm.copy(
                originalJarSize = JarSize.LARGE,
                reminder = ReminderSettings(
                    enabled = true,
                    time = LocalTime.of(20, 30),
                    days = DayOfWeek.entries.toSet() - DayOfWeek.SUNDAY,
                ),
            ),
            beadStyle = BeadStyle.WOOD,
            perPerson = true,
            onIntent = {},
        )
    }
}

/** 이름을 비우고 저장을 누른 모습. */
@Preview
@Composable
internal fun EditHabitPageNameMissingPreview() {
    HabitTrackerTheme {
        EditHabitPage(
            form = PreviewForm.copy(title = "", jarSize = JarSize.TINY, originalJarSize = JarSize.TINY),
            beadStyle = BeadStyle.WHITE,
            perPerson = false,
            onIntent = {},
            startNameMissing = true,
        )
    }
}
