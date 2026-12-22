package com.habittracker.bitra.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import java.time.LocalDate
import java.time.LocalTime

private val FormDay = LocalDate.of(2026, 12, 24)

/** 생일을 적는 창. */
@Preview(widthDp = 390)
@Composable
internal fun ScheduleFormBirthdayPreview() {
    HabitTrackerTheme {
        ScheduleFormCard(
            form = ScheduleForm(
                id = null,
                date = FormDay,
                title = "Mom",
                kind = ScheduleKind.BIRTHDAY,
                yearly = true,
                reminder = ScheduleReminder.DAY_BEFORE,
            ),
            onIntent = {},
        )
    }
}

/** 시각까지 정해 고치는 창. */
@Preview(widthDp = 390)
@Composable
internal fun ScheduleFormEditPreview() {
    HabitTrackerTheme {
        ScheduleFormCard(
            form = ScheduleForm("s5", FormDay, LocalTime.of(19, 0), "Dinner with Mina"),
            onIntent = {},
        )
    }
}

/** 새 일정 창 (하루 종일). */
@Preview(widthDp = 390)
@Composable
internal fun ScheduleFormNewPreview() {
    HabitTrackerTheme { ScheduleFormCard(form = ScheduleForm(id = null, date = FormDay), onIntent = {}) }
}
