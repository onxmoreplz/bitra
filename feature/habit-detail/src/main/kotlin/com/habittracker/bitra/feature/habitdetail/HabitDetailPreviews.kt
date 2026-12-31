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

/** 30알 병에 하루 10알: 병이 낮아지고 아홉 알이 두 층으로 쌓인다. 완성한 병은 아직 없다. */
@Preview
@Composable
internal fun HabitDetailSmallJarPreview() = DetailCase(
    PreviewDetail.copy(jarSize = JarSize.SMALL, totalBeads = 17, todayBeads = 1, dailyLimit = DailyLimits.FALLBACK),
)

/** 14알 병이 가득 찼고 오늘 몫도 다 담았다: 돌의 자리가 비고 버튼은 "뚜껑 닫기" 가 된다. */
@Preview
@Composable
internal fun HabitDetailTinyJarFullPreview() = DetailCase(
    PreviewDetail.copy(jarSize = JarSize.TINY, beadStyle = BeadStyle.WOOD, totalBeads = 42, todayBeads = 3),
)

/** 오늘 몫을 다 담았다: 돌에 파인 빈자리만 남고 버튼이 쉰다. */
@Preview
@Composable
internal fun HabitDetailDonePreview() = DetailCase(PreviewDetail.copy(totalBeads = 536, todayBeads = 3))

/** 가장 긴 이름(30자): 두 줄이 되고 벽감이 그만큼 낮아진다. */
@Preview
@Composable
internal fun HabitDetailLongTitlePreview() = DetailCase(
    PreviewDetail.copy(title = "아침에 일어나자마자 가볍게 스트레칭하고 물 한 잔 마시기", totalBeads = 100),
)

/** 막 시작한 습관: 빈 병과 첫 구슬 한 알. */
@Preview
@Composable
internal fun HabitDetailFirstDayPreview() = DetailCase(
    PreviewDetail.copy(
        startDate = LocalDate.of(2026, 12, 1),
        totalBeads = 0,
        todayBeads = 0,
        dailyLimit = 1,
        beadsByDay = emptyMap(),
    ),
)

/** 밤: 해가 지고 벽감 위에 숨은 등만 켜져 있다 (2026-12-28). */
@Preview
@Composable
internal fun HabitDetailNightPreview() = DetailCase(PreviewDetail, DayPart.NIGHT)

/** 밤의 작은 병. 두 층으로 쌓인 구슬이 벽감의 불빛 아래에서 보이는지 본다. */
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
internal fun DetailCase(state: HabitDetailState, dayPart: DayPart? = null) {
    HabitTrackerTheme(night = dayPart == DayPart.NIGHT) {
        HabitDetailScreen(state = state, onIntent = {}, onBack = {}, light = rememberCloseUpLight(dayPart))
    }
}

internal val PreviewDetail = HabitDetailState(
    isLoading = false,
    title = "Morning stretch",
    subtitle = "Ten minutes to wake up",
    startDate = LocalDate.of(2026, 10, 20),
    today = LocalDate.of(2026, 12, 1),
    totalBeads = 534,
    todayBeads = 1,
    dailyLimit = 3,
    // 열이틀째 이어서 담고 있다
    beadsByDay = (0L until STREAK).associate { LocalDate.of(2026, 12, 1).minusDays(it) to 1 },
    showUndo = false,
)

private const val STREAK = 12L
