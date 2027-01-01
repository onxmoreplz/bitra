package com.habittracker.bitra.feature.diary

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import java.time.LocalDate

/** 거의 매일 쓴 달: 이름표가 나란히 걸려도 찍어 낸 것처럼 보이지 않아야 한다. 오늘(31일)은 아직 쓰지 않았다. */
@Preview
@Composable
internal fun DiaryListFullPreview() {
    HabitTrackerTheme { DiaryListScreen(state = fullState(), onIntent = {}, onBack = {}) }
}

/** 나흘에 하루씩 거른 12월. 24일을 골랐다. */
internal fun fullState(): DiaryListState {
    val lastDay = LocalDate.parse("2026-12-31")
    val entries = (0L until lastDay.dayOfMonth)
        .filter { it % SKIP_EVERY != 0L }
        .map { entry(lastDay.minusDays(it), SAMPLE_PAST) }
    return listState(entries, selected = LocalDate.parse("2026-12-24")).copy(today = lastDay)
}

private const val SKIP_EVERY = 4L
