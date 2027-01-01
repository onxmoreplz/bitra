package com.habittracker.bitra.feature.habitdetail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadSprites
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.TWO_PANE_WIDTH_DP
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.RoomInk
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.component.rememberBeadSprites
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import java.time.Year

/**
 * 기록 화면 (2026-12-24, 나무 기록판을 바꿈): 흰 바탕에 병 속 구슬만 놓는다.
 * 큰 숫자 → 연속·평균 → 이번 달 달력 → 앞선 달들 → 요일 주판 → 실에 꿴 메모. 구슬은 달력에서부터 나온다.
 * 상세 화면의 상태([HabitDetailState.boardYear])로 열고 닫으며, 대화상자 창이 아니라 상세 화면 위에 겹쳐 그린다
 * (창으로 띄우면 시스템 바 자리를 창이 따로 칠한다, 2026-12-04).
 */
@Composable
internal fun HistoryOverlay(
    state: HabitDetailState,
    light: RoomLight,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.boardYear == null) return
    BackHandler { onIntent(HabitDetailIntent.CloseYearBoard) }
    Box(
        // 아래 상세 화면이 눌리지 않게 빈 곳의 누름을 받아 둔다
        modifier = modifier.fillMaxSize().clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
        ),
    ) {
        HistoryPage(state = state, onIntent = onIntent, light = light)
        HistoryDaySheet(state = state, onIntent = onIntent)
    }
}

@Composable
internal fun HistoryPage(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
    light: RoomLight = rememberCloseUpLight(null),
) {
    // 구슬 수백 알을 세므로 기록이 바뀔 때만 다시 계산한다
    val history = remember(state.drops, state.boardYear, state.today, state.startDate, state.shared, state.dailyLimit) {
        state.historyYear()
    } ?: return
    val sprites = rememberBeadSprites()
    // 상세 화면의 벽이 이어진 바탕이다 (2026-12-28): 땅거미에는 벽과 함께 가라앉고, 밤에는 다른 화면들과 같은 어두운 바탕이 된다
    val night = MaterialTheme.colorScheme.background
    RoomInk(light) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .drawBehind { drawRect(lerp(light.shade(Color.White), night, light.darkness)) }
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
        ) {
            HistoryTopBar(state = state, year = history.year, onIntent = onIntent)
            BoxWithConstraints(modifier = Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                if (maxWidth >= TWO_PANE_WIDTH_DP.dp) {
                    HistoryBesideMonths(state, history, sprites, onIntent)
                } else {
                    Column(modifier = Modifier.padding(bottom = PAGE_BOTTOM)) {
                        HistoryHero(state = state, history = history)
                        HistoryMonth(history, sprites, onIntent, Modifier.padding(top = SECTION_GAP))
                        if (history.beads > 0) {
                            EarlierMonths(history, sprites, onIntent, Modifier.padding(top = SECTION_GAP))
                            HistoryWeek(history, sprites, Modifier.padding(top = SECTION_GAP))
                            HistoryNotes(state, history, onIntent, Modifier.padding(top = SECTION_GAP))
                        }
                    }
                }
            }
        }
    }
}

/** 펼친 폴드·태블릿: 왼쪽에 숫자·요일·메모, 오른쪽에 이번 달과 앞선 달들. */
@Composable
private fun HistoryBesideMonths(
    state: HabitDetailState,
    history: HistoryYear,
    sprites: BeadSprites,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(PANE_GAP),
        modifier = modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = PAGE_BOTTOM),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            HistoryHero(state = state, history = history)
            if (history.beads > 0) {
                HistoryWeek(history, sprites, Modifier.padding(top = SECTION_GAP))
                HistoryNotes(state, history, onIntent, Modifier.padding(top = SECTION_GAP))
            }
        }
        Column(modifier = Modifier.weight(1f).widthIn(max = MONTHS_MAX_WIDTH)) {
            HistoryMonth(history, sprites, onIntent, Modifier.padding(top = HERO_TOP))
            EarlierMonths(history, sprites, onIntent, Modifier.padding(top = SECTION_GAP))
        }
    }
}

/** 맨 위 줄: 왼쪽 뒤로 가기, 가운데 "‹ 2026 ›". 시작한 해와 올해 밖으로는 넘기지 못하고, 한 해뿐이면 화살표를 두지 않는다. */
@Composable
private fun HistoryTopBar(
    state: HabitDetailState,
    year: Int,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val first = state.firstBoardYear ?: year
    val last = state.today?.year ?: year
    val turns = first < last
    BitraScreenHeader(
        backDescription = stringResource(R.string.habit_detail_back_description),
        onBack = { onIntent(HabitDetailIntent.CloseYearBoard) },
        modifier = modifier,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (turns) {
                BitraIconButton(
                    icon = BitraIcon.Back,
                    contentDescription = stringResource(R.string.habit_detail_board_previous),
                    onClick = { onIntent(HabitDetailIntent.ShowPreviousYear) },
                    enabled = year > first,
                    tint = HistoryInk.quiet,
                )
            }
            Text(
                text = rememberDateFormat(YEAR_SKELETON).format(Year.of(year)),
                style = MaterialTheme.typography.titleMedium,
            )
            if (turns) {
                BitraIconButton(
                    icon = BitraIcon.Forward,
                    contentDescription = stringResource(R.string.habit_detail_board_next),
                    onClick = { onIntent(HabitDetailIntent.ShowNextYear) },
                    enabled = year < last,
                    tint = HistoryInk.quiet,
                )
            }
        }
    }
}

/** 구역 제목과 그 아래 작은 글 한 줄. */
@Composable
internal fun HistoryHeading(title: String, hint: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = HISTORY_SIDE)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge.copy(fontSize = HeadingSize))
        hint?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = HistoryInk.quiet,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

private const val YEAR_SKELETON = "y"
private val SECTION_GAP = 44.dp
private val PAGE_BOTTOM = 56.dp
private val PANE_GAP = 8.dp
private val MONTHS_MAX_WIDTH = 520.dp
