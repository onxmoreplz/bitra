package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.background
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.BoxWithConstraints
import com.habittracker.bitra.core.designsystem.component.TWO_PANE_WIDTH_DP
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadDrop
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.Year
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 한 해 보기: 화면 전체를 덮는 페이지.
 * 대화상자(Dialog) 창으로 띄우면 시스템 바 자리를 창이 따로 칠해(뒤 화면이 어둡게 비침) 흰색으로 맞출 수 없어서,
 * 상세 화면 위에 겹쳐 그린다 (2026-12-04). 시스템 바는 앱 창의 흰 바탕을 그대로 쓴다.
 * 위에서부터 뒤로 가기·제목·⋯ → "‹ 2026년 ›" → 기록판 → 고른 날의 카드. 월 보기는 2026-12-22 에 없앴다 (달력 화면이 대신한다).
 * 상세 화면의 상태([HabitDetailState.boardYear])로 열고 닫으므로 따로 화면 이동(내비게이션)을 두지 않는다.
 */
@Composable
internal fun YearBoardOverlay(
    state: HabitDetailState,
    beadDays: BeadDays,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.boardYear == null) return
    BackHandler { onIntent(HabitDetailIntent.CloseYearBoard) }
    YearBoardPage(
        state = state,
        beadDays = beadDays,
        onIntent = onIntent,
        // 아래 상세 화면이 눌리지 않게 빈 곳의 누름을 받아 둔다
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
        ),
    )
}

@Composable
internal fun YearBoardPage(
    state: HabitDetailState,
    beadDays: BeadDays,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val year = state.boardYear ?: return
    val today = state.today ?: return
    var statsOpen by rememberSaveable { mutableStateOf(false) }
    if (statsOpen) BoardStatsDialog(stats = state.boardStats, onDismiss = { statsOpen = false })
    val board: @Composable () -> Unit = {
        BoardOfYear(state = state, year = year, today = today, beadDays = beadDays, onIntent = onIntent)
    }
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.safeDrawingPadding()) {
            val sideBySide = maxWidth >= TWO_PANE_WIDTH_DP.dp
            val page = if (sideBySide) Modifier else Modifier.verticalScroll(rememberScrollState())
            Column(modifier = page) {
                BoardTopBar(onIntent = onIntent, onShowStats = { statsOpen = true })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                if (sideBySide) {
                    BoardBesideCard(
                        title = { YearTitle(state = state, year = year, onIntent = onIntent) },
                        board = board,
                        card = { DayCard(state = state, onIntent = onIntent) },
                    )
                } else {
                    YearTitle(state = state, year = year, onIntent = onIntent)
                    board()
                    DayCard(
                        state = state,
                        onIntent = onIntent,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BoardOfYear(
    state: HabitDetailState,
    year: Int,
    today: LocalDate,
    beadDays: BeadDays,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    YearBoard(
        year = year,
        beadDays = beadDays,
        today = today,
        selectedDay = state.selectedBoardDay,
        onSelectDay = { onIntent(HabitDetailIntent.SelectBoardDay(it)) },
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/**
 * 펼친 폴드·태블릿 (2026-12-23): 왼쪽에 기록판, 오른쪽에 고른 날의 카드. 판은 12월 31일까지 한눈에 들어오는 크기로 두고,
 * 화면이 낮아 너무 작아지면 판만 스크롤한다. 구슬이 많은 날의 카드는 따로 스크롤한다.
 */
@Composable
private fun BoardBesideCard(
    title: @Composable () -> Unit,
    board: @Composable () -> Unit,
    card: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fitting = (maxHeight - TITLE_ROOM) * (YearBoardGrid.WIDTH / YearBoardGrid.HEIGHT) + BOARD_SIDES
        val boardWidth = fitting.coerceIn(BOARD_MIN_WIDTH, maxWidth * BOARD_MAX_SHARE)
        Row(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.width(boardWidth).verticalScroll(rememberScrollState())) {
                title()
                board()
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 4.dp, end = 24.dp, top = TITLE_ROOM - BOARD_GAP, bottom = 24.dp),
            ) { card() }
        }
    }
}

/** "‹ 2026년 ›" 아래에 짧은 줄. 시작한 해와 올해 밖으로는 넘기지 못한다. */
@Composable
private fun YearTitle(
    state: HabitDetailState,
    year: Int,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, YEAR_PATTERN_SKELETON), locale)
    }
    Box(modifier = modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(TITLE_HEIGHT)) {
                BitraIconButton(
                    icon = BitraIcon.Back,
                    contentDescription = stringResource(R.string.habit_detail_board_previous),
                    onClick = { onIntent(HabitDetailIntent.ShowPreviousYear) },
                    enabled = year > (state.firstBoardYear ?: year),
                )
                Text(
                    text = formatter.format(Year.of(year)),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                BitraIconButton(
                    icon = BitraIcon.Forward,
                    contentDescription = stringResource(R.string.habit_detail_board_next),
                    onClick = { onIntent(HabitDetailIntent.ShowNextYear) },
                    enabled = year < (state.today?.year ?: year),
                )
            }
            Box(
                modifier = Modifier
                    .width(UNDERLINE_WIDTH)
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.onSurface, CircleShape),
            )
        }
    }
}

/**
 * 고른 날의 카드: 날짜, 담은 수, 담은 구슬마다 시각과 메모. 구슬 줄을 누르면 메모를 쓰거나 고친다.
 * 고른 날이 없으면 판을 눌러보라는 안내만 둔다.
 */
@Composable
private fun DayCard(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val day = state.selectedBoardDay
    val beads = state.selectedDayBeads
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardFill, RoundedCornerShape(CARD_CORNER))
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        if (day != null) {
            DayCardHeader(day = day)
            if (beads.isNotEmpty()) {
                // 담은 순서대로 한 줄씩. 페이지 전체가 스크롤되므로 줄이 많아도 그대로 이어진다
                DayBeadList(state = state, onIntent = onIntent, modifier = Modifier.padding(top = 12.dp))
            }
        }
        // 구슬이 있으면 줄마다 "메모 남기기"·꺾쇠가 보이므로 따로 안내하지 않는다
        if (beads.isEmpty()) {
            Text(
                text = stringResource(R.string.habit_detail_board_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = if (day != null) 8.dp else 0.dp),
            )
        }
    }
}

@Composable
private fun DayCardHeader(day: LocalDate, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    // 기기 언어에 맞는 "요일, 월 일" (영어 "Thursday, Dec 3", 한국어 "12월 3일 목요일")
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    Text(
        text = dateFormat.format(day),
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.fillMaxWidth(),
    )
}

private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private const val YEAR_PATTERN_SKELETON = "y"
private val TITLE_HEIGHT = 40.dp

// 좌우로 나란히 놓을 때: 해 제목과 판 위아래 여백이 쓰는 높이, 판 좌우 여백, 판 칸의 폭 범위
private val TITLE_ROOM = 74.dp
private val BOARD_GAP = 12.dp
private val BOARD_SIDES = 32.dp
private val BOARD_MIN_WIDTH = 320.dp
private const val BOARD_MAX_SHARE = 0.56f
private val UNDERLINE_WIDTH = 28.dp

@Preview(widthDp = 390, heightDp = 1300)
@Composable
internal fun YearBoardPagePreview() {
    val today = LocalDate.of(2026, 12, 3)
    val zone = ZoneId.of("Asia/Seoul")
    val days = (0 until 337 step 3).map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }
    val drops = days.map { it.atTime(7, 12).atZone(zone).toInstant() } + Instant.parse("2026-12-03T03:40:00Z")
    val state = HabitDetailState(
        isLoading = false,
        today = today,
        zone = zone,
        boardYear = 2026,
        selectedBoardDay = today,
        beadsByDay = days.associateWith { 1 },
        drops = drops.mapIndexed { i, at ->
            BeadDrop("b$i", "h", at, note = if (i == drops.lastIndex) "Read on the subway, 20 pages" else null)
        },
    )
    HabitTrackerTheme {
        YearBoardPage(state = state, beadDays = BeadDays(state.beadsByDay.keys), onIntent = {})
    }
}
