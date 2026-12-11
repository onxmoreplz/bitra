package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import com.habittracker.bitra.core.designsystem.component.BitraMenu
import com.habittracker.bitra.core.designsystem.component.BitraMenuItem
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * 월 보기 페이지 (2026-12-11 시안 "월별 조회"): 위에 뒤로 가기와 ⋯ 메뉴, 그 아래 "‹ 2026년 12월 ›",
 * 오크 판과 선반, 맨 아래에 고른 날의 시트. 한 해 보기의 요약 네 칸은 두지 않는다.
 * 연 보기로 돌아가는 길은 ⋯ 메뉴에 있다.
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
    // 화면이 낮으면 시트까지 한 장으로 스크롤하고, 아니면 시트가 판 아래부터 화면 끝까지 채운다 (시안)
    val compact = LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP
    val content: @Composable () -> Unit = {
        MonthTitle(state = state, current = YearMonth.of(year, month), onIntent = onIntent)
        MonthBoard(
            month = YearMonth.of(year, month),
            beadCounts = remember(state.beadsByDay) { BeadCounts(state.beadsByDay) },
            today = today,
            startDate = state.startDate,
            selectedDay = state.selectedBoardDay,
            onSelectDay = { onIntent(HabitDetailIntent.SelectBoardDay(it)) },
            modifier = Modifier.padding(top = TITLE_GAP, bottom = BOARD_BOTTOM_GAP),
        )
    }
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.safeDrawingPadding()) {
            MonthTopBar(onIntent = onIntent, onShowStats = { statsOpen = true })
            if (compact) {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    content()
                    MonthDaySheet(state = state, onIntent = onIntent)
                }
            } else {
                content()
                MonthDaySheet(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** 위쪽 줄: 왼쪽 뒤로 가기, 오른쪽 ⋯ (연 보기로 바꾸기). */
@Composable
private fun MonthTopBar(
    onIntent: (HabitDetailIntent) -> Unit,
    onShowStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(TOP_BAR_HEIGHT)
            .padding(horizontal = 4.dp),
    ) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.habit_detail_back_description),
            onClick = { onIntent(HabitDetailIntent.CloseYearBoard) },
        )
        Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            BitraRoundButton(
                symbol = stringResource(R.string.habit_detail_menu_symbol),
                contentDescription = stringResource(R.string.habit_detail_menu_description),
                onClick = { menuOpen = true },
                contentAlignment = Alignment.CenterEnd,
            )
            BitraMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                BitraMenuItem(
                    text = stringResource(R.string.habit_detail_menu_year_view),
                    onClick = {
                        menuOpen = false
                        onIntent(HabitDetailIntent.ChooseBoardView(monthly = false))
                    },
                )
                BitraMenuItem(
                    text = stringResource(R.string.habit_detail_menu_stats),
                    onClick = {
                        menuOpen = false
                        onShowStats()
                    },
                )
            }
        }
    }
}

/** "‹ 2026년 12월 ›": 시작한 달과 이번 달 밖으로는 넘기지 못한다. 위쪽 여백은 시안보다 좁게 둔다. */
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

private const val TITLE_PATTERN_SKELETON = "yMMMM"
private const val COMPACT_HEIGHT_DP = 640
private val TOP_BAR_HEIGHT = 56.dp
private val TITLE_HEIGHT = 40.dp
private val TITLE_SIDE = 4.dp
private val TITLE_GAP = 12.dp
private val BOARD_BOTTOM_GAP = 20.dp
