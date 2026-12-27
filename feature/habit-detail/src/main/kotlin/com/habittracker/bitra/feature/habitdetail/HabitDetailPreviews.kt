package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.JarSize
import java.time.LocalDate

@Preview
@Composable
internal fun HabitDetailScreenPreview() = DetailCase(PreviewDetail)

/** 30알 병에 하루 10알: 병이 낮아지고 접시가 넓어진다. 아래 칸은 아직 비어 있다. */
@Preview
@Composable
internal fun HabitDetailSmallJarPreview() = DetailCase(
    PreviewDetail.copy(jarSize = JarSize.SMALL, totalBeads = 17, todayBeads = 1, dailyLimit = DailyLimits.FALLBACK),
)

/** 14알 병이 가득 찼고 오늘 몫도 다 담았다: 접시가 비고 버튼은 "뚜껑 닫기" 가 된다. */
@Preview
@Composable
internal fun HabitDetailTinyJarFullPreview() = DetailCase(
    PreviewDetail.copy(jarSize = JarSize.TINY, beadStyle = BeadStyle.WOOD, totalBeads = 42, todayBeads = 3),
)

/** 밤: 병 곁에 등 하나가 켜지고 완성한 병이 든 칸에도 불이 들어온다 (2026-12-28). */
@Preview
@Composable
internal fun HabitDetailNightPreview() = DetailCase(PreviewDetail, DayPart.NIGHT)

/** 밤에 함께 채우는 병이 아닌, 아직 완성한 병이 없는 작은 병. 빈 칸의 글과 접시가 보이는지 본다. */
@Preview
@Composable
internal fun HabitDetailNightSmallJarPreview() = DetailCase(
    PreviewDetail.copy(jarSize = JarSize.SMALL, totalBeads = 17, todayBeads = 1, dailyLimit = DailyLimits.FALLBACK),
    DayPart.NIGHT,
)

@Preview
@Composable
internal fun HabitDetailDuskPreview() = DetailCase(PreviewDetail, DayPart.DUSK)

@Composable
private fun DetailCase(state: HabitDetailState, dayPart: DayPart? = null) {
    HabitTrackerTheme(night = dayPart == DayPart.NIGHT) {
        HabitDetailScreen(state = state, onIntent = {}, onBack = {}, light = rememberCloseUpLight(dayPart))
    }
}

private val PreviewDetail = HabitDetailState(
    isLoading = false,
    title = "Morning stretch",
    subtitle = "Ten minutes to wake up",
    startDate = LocalDate.of(2026, 10, 20),
    today = LocalDate.of(2026, 12, 1),
    totalBeads = 534,
    todayBeads = 1,
    dailyLimit = 3,
    showUndo = false,
)
