package com.habittracker.bitra.feature.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarSize
import java.time.Instant
import java.time.LocalDate

private val PreviewNow: Instant = Instant.parse("2026-12-02T00:00:00Z")

private fun previewHabit(id: String, title: String, style: BeadStyle, size: JarSize) = Habit(
    id = id,
    title = title,
    subtitle = null,
    startDate = LocalDate.parse("2026-12-01"),
    beadStyle = style,
    createdAt = PreviewNow,
    updatedAt = PreviewNow,
    jarSize = size,
)

/** 위젯을 놓을 때 병을 고르는 화면 (습관이 둘 이상일 때만 뜬다). */
@Preview
@Composable
internal fun HabitPickerPreview() {
    HabitTrackerTheme {
        HabitPicker(
            habits = PickableHabits(
                listOf(
                    previewHabit("1", "Morning stretch", BeadStyle.ALTERNATING, JarSize.LARGE),
                    previewHabit("2", "Reading", BeadStyle.WHITE, JarSize.SMALL),
                    previewHabit("3", "Walk together", BeadStyle.WOOD, JarSize.TINY),
                ),
            ),
            onPick = {},
        )
    }
}
