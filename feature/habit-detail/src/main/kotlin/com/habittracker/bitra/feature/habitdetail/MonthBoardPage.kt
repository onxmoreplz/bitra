package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields

/**
 * 월 보기 페이지 (2026-12-14 시안 "월별 조회"): 위에 뒤로 가기·"연 | 월" 전환·⋯ 메뉴(구분선 없음), 그 아래 "‹ 2026년 12월 ›",
 * 오크 판, 맨 아래에 고른 날의 시트. 한 해 보기의 요약 네 칸은 두지 않는다.
 * 판과 시트가 한 화면에 다 들어가지 않을 만큼 낮으면(분할 화면, 가로 등) 시트까지 한 장으로 스크롤한다.
 */
@Composable
internal fun MonthBoardPage(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val year = state.boardYear
    val month = state.boardMonth
    val today = state.today
    if (year == null || month == null || today == null) return
    var statsOpen by rememberSaveable { mutableStateOf(false) }
    if (statsOpen) BoardStatsDialog(stats = state.boardStats, onDismiss = { statsOpen = false })
    val locale = LocalConfiguration.current.locales[0]
    val current = YearMonth.of(year, month)
    val weekCount = remember(current, locale) {
        monthWeeks(current, WeekFields.of(locale).firstDayOfWeek).size
    }
    val content: @Composable () -> Unit = {
        MonthTitle(state = state, current = current, onIntent = onIntent)
        MonthBoard(
            month = current,
            beadCounts = remember(state.beadsByDay) { BeadCounts(state.beadsByDay) },
            today = today,
            selectedDay = state.selectedBoardDay,
            shelfObject = state.shelfObject,
            onSelectDay = { onIntent(HabitDetailIntent.SelectBoardDay(it)) },
            modifier = Modifier.padding(top = TITLE_GAP, bottom = BOARD_BOTTOM_GAP),
        )
    }
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        // 아래쪽 시스템 바 자리는 시트가 흰 바탕으로 채운다 (시트 그림자가 바 위에 걸려 어두운 띠로 보이던 것을 없앰, 2026-12-14)
        Column(modifier = Modifier.windowInsetsPadding(TopAndSides)) {
            BoardTopBar(monthly = true, onIntent = onIntent, onShowStats = { statsOpen = true })
            // 위쪽 줄 아래 남은 높이를 재서, 시트가 최소 높이를 못 채우면 한 장으로 스크롤한다 (화면 크기가 아니라 실제 자리 기준)
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val needed = TITLE_TOP + TITLE_HEIGHT + TITLE_GAP + monthBoardHeight(maxWidth, weekCount) +
                    BOARD_BOTTOM_GAP + SHEET_MIN_HEIGHT
                if (maxHeight < needed) {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        content()
                        MonthDaySheet(state = state, onIntent = onIntent)
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        content()
                        MonthDaySheet(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** "‹ 2026년 12월 ›": 시작한 달과 이번 달 밖으로는 넘기지 못한다. */
@Composable
private fun MonthTitle(
    state: HabitDetailState,
    current: YearMonth,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, TITLE_PATTERN_SKELETON), locale)
    }
    val first = state.firstBoardMonth ?: current
    val last = state.today?.let(YearMonth::from) ?: current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = TITLE_TOP)
            .height(TITLE_HEIGHT),
    ) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.habit_detail_board_previous_month),
            onClick = { onIntent(HabitDetailIntent.ShowPreviousMonth) },
            enabled = current.isAfter(first),
        )
        Text(
            text = formatter.format(current),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = TITLE_SIDE),
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.habit_detail_board_next_month),
            onClick = { onIntent(HabitDetailIntent.ShowNextMonth) },
            enabled = current.isBefore(last),
        )
    }
}

private val TopAndSides: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

private const val TITLE_PATTERN_SKELETON = "yMMMM"
private val TITLE_HEIGHT = 40.dp
private val TITLE_TOP = 16.dp
private val TITLE_SIDE = 4.dp
private val TITLE_GAP = 18.dp
private val BOARD_BOTTOM_GAP = 36.dp
