package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import com.habittracker.bitra.core.designsystem.component.TWO_PANE_WIDTH_DP
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.habittracker.bitra.core.designsystem.component.BitraMenu
import com.habittracker.bitra.core.designsystem.component.BitraMenuItem
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import com.habittracker.bitra.core.designsystem.component.NotificationPermissionGate
import com.habittracker.bitra.core.designsystem.component.WallBackdrop
import com.habittracker.bitra.core.designsystem.component.needsNotificationPermission
import com.habittracker.bitra.core.designsystem.component.rememberCalendarDayArt
import com.habittracker.bitra.core.model.HolidayRegion
import com.habittracker.bitra.core.model.ScheduleReminder

@Composable
internal fun CalendarRoute(onBack: () -> Unit, viewModel: CalendarViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // 알림을 켤 때 권한이 없으면 안내 → 권한 창을 거친 뒤에만 켠다
    var asking by remember { mutableStateOf<ScheduleFormIntent.ChooseReminder?>(null) }
    val onIntent: (CalendarIntent) -> Unit = { intent ->
        val needsPermission = intent is ScheduleFormIntent.ChooseReminder &&
            intent.reminder != ScheduleReminder.NONE && context.needsNotificationPermission()
        if (needsPermission) asking = intent as ScheduleFormIntent.ChooseReminder else viewModel.onIntent(intent)
    }
    CalendarScreen(state = state, onIntent = onIntent, onBack = onBack)
    NotificationPermissionGate(
        asking = asking != null,
        onResult = { granted ->
            if (granted) asking?.let(viewModel::onIntent)
            asking = null
        },
    )
}

/**
 * 달력 (2026-12-22, 2026-12-23 도자기 벽걸이로 바꿈): 위에 뒤로 가기·제목·+·⋯, 메인과 같은 햇살 드는 벽에 건 달력, 맨 아래에 고른 날의 공휴일과 일정.
 * 날짜를 누르면 그날의 창([DaySheet])이 올라온다.
 * 폰에서는 판 아래에, 펼친 폴드·태블릿에서는 판 옆에 그날의 일정을 둔다.
 */
@Composable
internal fun CalendarScreen(
    state: CalendarState,
    onIntent: (CalendarIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val month = state.month
    val today = state.today
    val selected = state.selected
    // 판과 날짜 창의 타일이 같은 그림 한 벌을 나눠 쓴다
    val art = rememberCalendarDayArt()
    Box(modifier = modifier.fillMaxSize()) {
        WallBackdrop(modifier = Modifier.matchParentSize(), bright = true)
        // 아래쪽 시스템 바 자리는 시트가 흰 바탕으로 채운다
        Column(modifier = Modifier.windowInsetsPadding(TopAndSides)) {
            CalendarTopBar(region = state.holidays.region, onIntent = onIntent, onBack = onBack)
            if (month != null && today != null && selected != null) {
                val marks = remember(month, state.schedules, state.holidays) { MonthMarks(state.marks) }
                val board: @Composable () -> Unit = {
                    CeramicBoard(
                        month = month,
                        art = art,
                        marks = marks,
                        today = today,
                        selectedDay = selected,
                        onIntent = onIntent,
                        modifier = Modifier.padding(bottom = BOARD_BOTTOM_GAP),
                    )
                }
                val marksOfDay = state.selectedMarks
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    if (maxWidth >= TWO_PANE_WIDTH_DP.dp) {
                        BoardBesideDay(board = board) {
                            DaySchedules(selected, marksOfDay, onIntent, modifier = it, beside = true)
                        }
                    } else {
                        BoardAboveDay(board = board) { DaySchedules(selected, marksOfDay, onIntent, modifier = it) }
                    }
                }
            }
        }
    }
    state.form?.let { DaySheet(state = state, form = it, art = art, onIntent = onIntent) }
}

/** 폰: 벽에 건 판 아래에 고른 날의 시트. 한 화면에 다 들어가지 않을 만큼 낮으면 한 장으로 스크롤한다. */
@Composable
private fun BoardAboveDay(
    board: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    day: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val fits = maxHeight >= ceramicBoardHeight(maxWidth) + BOARD_BOTTOM_GAP + SHEET_MIN_HEIGHT
        val page = Modifier.fillMaxSize()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = if (fits) page else page.verticalScroll(rememberScrollState()),
        ) {
            board()
            day(if (fits) Modifier.weight(1f) else Modifier)
        }
    }
}

/** 펼친 폴드·태블릿 (2026-12-23): 벽에 건 판 오른쪽에 고른 날의 카드. 판은 화면 높이에 다 들어가는 폭까지만 키우고 카드는 일정만큼만 길어진다. */
@Composable
private fun BoardBesideDay(
    board: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    day: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val fitting = (maxHeight - BOARD_BOTTOM_GAP) / ceramicBoardHeight(1.dp).value
        val boardWidth = minOf(maxWidth * BOARD_PANE_SHARE, fitting)
        Row(modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.width(boardWidth)) { board() }
            day(
                Modifier
                    .weight(1f)
                    .navigationBarsPadding()
                    .padding(start = 4.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
            )
        }
    }
}

@Composable
private fun CalendarTopBar(region: HolidayRegion, onIntent: (CalendarIntent) -> Unit, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(TOP_BAR_HEIGHT).padding(horizontal = 10.dp)) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.calendar_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            text = stringResource(R.string.calendar_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Center),
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterEnd)) {
            BitraIconButton(
                icon = BitraIcon.Plus,
                contentDescription = stringResource(R.string.calendar_add),
                onClick = { onIntent(CalendarIntent.AddSchedule) },
            )
            RegionMenu(region = region, onChoose = { onIntent(CalendarIntent.ChooseRegion(it)) })
        }
    }
}

/** ⋯ 메뉴: 공휴일을 어느 나라 기준으로 볼지. 지금 고른 줄 앞에 체크가 붙는다. */
@Composable
private fun RegionMenu(region: HolidayRegion, onChoose: (HolidayRegion) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        BitraRoundButton(
            symbol = stringResource(R.string.calendar_menu_symbol),
            contentDescription = stringResource(R.string.calendar_menu),
            onClick = { open = true },
        )
        BitraMenu(expanded = open, onDismissRequest = { open = false }) {
            HolidayRegion.entries.forEach { choice ->
                val label = stringResource(choice.label)
                BitraMenuItem(
                    text = if (choice == region) "✓ $label" else label,
                    onClick = {
                        open = false
                        onChoose(choice)
                    },
                )
            }
        }
    }
}

private val TopAndSides: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

private val TOP_BAR_HEIGHT = 56.dp
private val BOARD_BOTTOM_GAP = 8.dp

/** 나란히 놓을 때 판이 쓰는 화면 폭의 몫. */
private const val BOARD_PANE_SHARE = 0.6f
