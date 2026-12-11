package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.background
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadDrop
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.habittracker.bitra.core.designsystem.component.BitraMenu
import com.habittracker.bitra.core.designsystem.component.BitraMenuItem
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import java.time.Year
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 한 해 보기: 화면 전체를 덮는 페이지.
 * 대화상자(Dialog) 창으로 띄우면 시스템 바 자리를 창이 따로 칠해(뒤 화면이 어둡게 비침) 흰색으로 맞출 수 없어서,
 * 상세 화면 위에 겹쳐 그린다 (2026-12-04). 시스템 바는 앱 창의 흰 바탕을 그대로 쓴다.
 * 위에서부터 뒤로 가기·⋯ → "‹ 2026년 ›"와 연/월 전환 → 기록판 → 안내 글줄(누르면 고른 날의 카드가 펼쳐짐).
 * 2026-12-11 시안 "연 보기"로 개편하며 요약 네 칸은 뺐다.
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
    if (state.boardMonth != null) {
        // 월 보기는 시안에 맞춘 별도 페이지다
        MonthBoardPage(state = state, onIntent = onIntent, modifier = modifier)
    } else {
        YearListPage(state = state, beadDays = beadDays, onIntent = onIntent, modifier = modifier)
    }
}

@Composable
private fun YearListPage(
    state: HabitDetailState,
    beadDays: BeadDays,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val year = state.boardYear ?: return
    val today = state.today ?: return
    // 기록 카드는 아래 안내 글줄을 눌러야 펼쳐진다 (시안). 해를 넘기면 접는다
    var recordOpen by rememberSaveable(year) { mutableStateOf(false) }
    var statsOpen by rememberSaveable { mutableStateOf(false) }
    if (statsOpen) BoardStatsDialog(stats = state.boardStats, onDismiss = { statsOpen = false })
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            YearTopBar(onIntent = onIntent, onShowStats = { statsOpen = true })
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            YearTitle(state = state, year = year, onIntent = onIntent)
            YearBoard(
                year = year,
                beadDays = beadDays,
                today = today,
                selectedDay = state.selectedBoardDay,
                onSelectDay = { onIntent(HabitDetailIntent.SelectBoardDay(it)) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            YearCaption(
                day = state.selectedBoardDay ?: today,
                hasBeads = state.selectedDayBeads.isNotEmpty(),
                open = recordOpen,
                onToggle = { recordOpen = !recordOpen },
            )
            if (recordOpen) {
                DayCard(
                    state = state,
                    onIntent = onIntent,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** 위쪽 줄: 왼쪽 뒤로 가기, 오른쪽 ⋯ (월 보기로 바꾸기). */
@Composable
private fun YearTopBar(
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
                    text = stringResource(R.string.habit_detail_menu_month_view),
                    onClick = {
                        menuOpen = false
                        onIntent(HabitDetailIntent.ChooseBoardView(monthly = true))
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

/** "‹ 2026년 ›" 아래에 짧은 줄, 오른쪽에 "연 | 월" 전환. 시작한 해와 올해 밖으로는 넘기지 못한다. */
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
        BoardViewToggle(
            monthly = false,
            onChoose = { onIntent(HabitDetailIntent.ChooseBoardView(it)) },
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
        )
    }
}

/** 판 아래 한 줄: "12월 10일 목요일 · 터치하여 기록 확인 →". 누르면 아래에 그날의 기록이 펼쳐진다. */
@Composable
private fun YearCaption(
    day: LocalDate,
    hasBeads: Boolean,
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val date = dateFormat.format(day)
    val text = when {
        !hasBeads -> stringResource(R.string.habit_detail_year_caption_empty, date)
        open -> stringResource(R.string.habit_detail_year_caption_close, date)
        else -> stringResource(R.string.habit_detail_year_caption_open, date)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = hasBeads, onClick = onToggle)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    )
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
            DayCardHeader(day = day, isToday = day == state.today, beads = beads.size)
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
private fun DayCardHeader(day: LocalDate, isToday: Boolean, beads: Int, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    // 기기 언어에 맞는 "요일, 월 일" (영어 "Thursday, Dec 3", 한국어 "12월 3일 목요일")
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val count = if (beads == 0) {
        stringResource(R.string.habit_detail_day_empty)
    } else {
        pluralStringResource(R.plurals.habit_detail_day_beads, beads, beads)
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dateFormat.format(day),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(
            text = if (isToday) stringResource(R.string.habit_detail_day_today, count) else count,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = CountInk,
            modifier = Modifier
                .padding(start = 12.dp)
                .background(CountFill, CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private const val YEAR_PATTERN_SKELETON = "y"
private val TOP_BAR_HEIGHT = 56.dp
private val TITLE_HEIGHT = 40.dp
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
