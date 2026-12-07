package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.JarMember
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * 한 해 보기: 화면 전체를 덮는 페이지.
 * 대화상자(Dialog) 창으로 띄우면 시스템 바 자리를 창이 따로 칠해(뒤 화면이 어둡게 비침) 흰색으로 맞출 수 없어서,
 * 상세 화면 위에 겹쳐 그린다 (2026-12-04). 시스템 바는 앱 창의 흰 바탕을 그대로 쓴다. 위에서부터 해 넘기기 → 요약 네 칸 → 나무 기록판 → 고른 날의 카드.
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
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            YearTopBar(state = state, year = year, onIntent = onIntent)
            BoardViewToggle(
                monthly = state.boardMonth != null,
                onChoose = { onIntent(HabitDetailIntent.ChooseBoardView(it)) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            YearStatsRow(stats = state.boardStats, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            val month = state.boardMonth
            if (month == null) {
                YearBoard(
                    year = year,
                    beadDays = beadDays,
                    today = today,
                    selectedDay = state.selectedBoardDay,
                    onSelectDay = { onIntent(HabitDetailIntent.SelectBoardDay(it)) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                MonthBoard(
                    month = YearMonth.of(year, month),
                    beadCounts = remember(state.beadsByDay) { BeadCounts(state.beadsByDay) },
                    today = today,
                    startDate = state.startDate,
                    selectedDay = state.selectedBoardDay,
                    onSelectDay = { onIntent(HabitDetailIntent.SelectBoardDay(it)) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            DayCard(
                state = state,
                onIntent = onIntent,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun YearTopBar(
    state: HabitDetailState,
    year: Int,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TOP_BAR_HEIGHT)
            .padding(horizontal = 4.dp),
    ) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.habit_detail_back_description),
            onClick = { onIntent(HabitDetailIntent.CloseYearBoard) },
            modifier = Modifier.align(Alignment.CenterStart),
        )
        val month = state.boardMonth
        if (month != null) {
            MonthSwitcher(
                state = state,
                year = year,
                month = month,
                onIntent = onIntent,
                modifier = Modifier.align(Alignment.Center),
            )
            return@Box
        }
        Row(modifier = Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            BitraIconButton(
                icon = BitraIcon.Back,
                contentDescription = stringResource(R.string.habit_detail_board_previous),
                onClick = { onIntent(HabitDetailIntent.ShowPreviousYear) },
                enabled = year > (state.firstBoardYear ?: year),
            )
            Text(
                text = stringResource(R.string.habit_detail_board_year, year),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            BitraIconButton(
                icon = BitraIcon.Forward,
                contentDescription = stringResource(R.string.habit_detail_board_next),
                onClick = { onIntent(HabitDetailIntent.ShowNextYear) },
                enabled = year < (state.today?.year ?: year),
            )
        }
    }
}

/** 요약 네 칸: 그 해 담은 구슬, 담은 날, 지금 연속, 가장 긴 연속. */
@Composable
private fun YearStatsRow(stats: YearStats, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(16.dp))
            .padding(vertical = 14.dp, horizontal = 4.dp),
    ) {
        StatCell(stats.beads, stringResource(R.string.habit_detail_stat_beads), Modifier.weight(1f))
        StatCell(stats.days, stringResource(R.string.habit_detail_stat_days), Modifier.weight(1f))
        StatCell(stats.currentStreak, stringResource(R.string.habit_detail_stat_current), Modifier.weight(1f))
        StatCell(stats.bestStreak, stringResource(R.string.habit_detail_stat_best), Modifier.weight(1f))
    }
}

@Composable
private fun StatCell(value: Int, label: String, modifier: Modifier = Modifier) {
    // TalkBack이 숫자와 이름을 한 번에 읽도록 묶는다
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value.toString(), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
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
            .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        if (day != null) {
            DayCardHeader(day = day, isToday = day == state.today, beads = beads.size)
            if (beads.isNotEmpty()) {
                val timeFormat = remember(state.zone) {
                    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(state.zone)
                }
                // 담은 순서대로 한 줄씩. 페이지 전체가 스크롤되므로 줄이 많아도 그대로 이어진다
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    beads.forEachIndexed { index, bead ->
                        if (index > 0) RowDivider()
                        // 함께 채우는 병: 누가 담았는지 붙이고, 상대 구슬의 메모는 볼 수만 있다
                        val editable = state.shared?.isMine(bead) ?: true
                        BeadRow(
                            number = index + 1,
                            time = timeFormat.format(bead.droppedAt),
                            note = bead.note,
                            owner = state.shared?.owner(bead),
                            onClick = if (editable) {
                                { onIntent(HabitDetailNoteIntent.EditBeadNote(bead.id)) }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }
        Text(
            text = stringResource(
                when {
                    beads.isNotEmpty() -> R.string.habit_detail_note_row_hint
                    state.boardMonth != null -> R.string.habit_detail_month_hint
                    else -> R.string.habit_detail_board_hint
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = if (day != null) 10.dp else 0.dp),
        )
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
        Text(text = dateFormat.format(day), style = MaterialTheme.typography.titleMedium)
        Text(
            text = if (isToday) stringResource(R.string.habit_detail_day_today, count) else count,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(RowLine),
    )
}

/**
 * 구슬 한 알: 담은 시각, 몇 번째 구슬인지, 메모가 있으면 그 아래 회색 한 줄.
 * 함께 채우는 병이면 시각 앞에 담은 사람의 색 점과 이름을 붙인다. [onClick] 이 없으면 누를 수 없다(상대 구슬).
 */
@Composable
private fun BeadRow(
    number: Int,
    time: String,
    note: String?,
    owner: JarMember?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val clickLabel = stringResource(
        if (note == null) R.string.habit_detail_note_title else R.string.habit_detail_note_edit_title,
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .then(
                    if (onClick == null) {
                        Modifier
                    } else {
                        Modifier.clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                    },
                )
                .padding(vertical = 8.dp)
                .semantics(mergeDescendants = true) {},
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                owner?.let {
                    BeadDot(it.color)
                    Text(
                        text = it.displayLabel(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 6.dp, end = 8.dp),
                    )
                }
                Text(text = time, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.habit_detail_day_bead_number, number),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            note?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val TOP_BAR_HEIGHT = 56.dp
private val RowLine = Color(0xFFEBE7E2)

@Preview(widthDp = 390, heightDp = 1100)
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
