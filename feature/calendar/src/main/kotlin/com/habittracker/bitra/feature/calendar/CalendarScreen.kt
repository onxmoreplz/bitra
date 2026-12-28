package com.habittracker.bitra.feature.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.NotificationPermissionGate
import com.habittracker.bitra.core.designsystem.component.TWO_PANE_WIDTH_DP
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.needsNotificationPermission
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.HolidayRegion
import com.habittracker.bitra.core.model.ScheduleReminder

@Composable
internal fun CalendarRoute(
    onBack: () -> Unit,
    onRequireUpgrade: () -> Unit,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentOnRequireUpgrade by rememberUpdatedState(onRequireUpgrade)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                CalendarSideEffect.OpenPaywall -> currentOnRequireUpgrade()
            }
        }
    }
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
 * 달력 (2026-12-22, 2026-12-25 장식을 다 빼고 달력 기능만 남김): 위에 뒤로 가기·제목·오늘·⋯, 흰 바탕에 한 달, 그 아래 고른 날의 공휴일과 일정.
 * 날짜를 누르면 아래에 그날 일정이 보이고, 고른 날을 한 번 더 누르거나 + 를 누르면 적는 화면([ScheduleFormOverlay])이 열린다 (2026-12-24).
 * 폰에서는 달력 아래에, 펼친 폴드·태블릿에서는 달력 옆에 그날의 일정을 둔다.
 */
@Composable
internal fun CalendarScreen(
    state: CalendarState,
    onIntent: (CalendarIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(TopAndSides),
        ) {
            CalendarTopBar(
                region = state.holidays.region,
                awayFromToday = state.selected != state.today,
                onIntent = onIntent,
                onBack = onBack,
            )
            if (state.month != null && state.today != null && state.selected != null) {
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    when {
                        maxWidth >= TWO_PANE_WIDTH_DP.dp -> MonthBesideDay(state = state, onIntent = onIntent)
                        // 한 화면에 다 들어가지 않을 만큼 낮으면 한 장으로 스크롤한다
                        maxHeight < MonthCalendarHeight + DAY_MIN_HEIGHT ->
                            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                Month(state = state, onIntent = onIntent)
                                Day(state = state, onIntent = onIntent, scrolls = false)
                            }
                        else -> Column(modifier = Modifier.fillMaxSize()) {
                            Month(state = state, onIntent = onIntent)
                            Day(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        ScheduleFormOverlay(state = state, onIntent = onIntent)
    }
}

/** 펼친 폴드·태블릿 (2026-12-23): 왼쪽에 달력, 오른쪽에 고른 날. 낮은 가로 화면이면 달력만 따로 스크롤한다. */
@Composable
private fun MonthBesideDay(state: CalendarState, onIntent: (CalendarIntent) -> Unit) {
    Row(modifier = Modifier.fillMaxSize()) {
        Month(
            state = state,
            onIntent = onIntent,
            modifier = Modifier.weight(MONTH_PANE).verticalScroll(rememberScrollState()).navigationBarsPadding(),
        )
        Day(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Month(state: CalendarState, onIntent: (CalendarIntent) -> Unit, modifier: Modifier = Modifier) {
    val month = state.month
    val today = state.today
    val selected = state.selected
    if (month == null || today == null || selected == null) return
    val marks = remember(month, state.schedules, state.holidays) { MonthMarks(month, state.marks, state.spans) }
    MonthCalendar(
        marks = marks,
        today = today,
        selected = selected,
        onIntent = onIntent,
        modifier = modifier,
    )
}

@Composable
private fun Day(
    state: CalendarState,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
    scrolls: Boolean = true,
) {
    DaySchedules(
        day = state.selected ?: return,
        marks = state.selectedMarks,
        onIntent = onIntent,
        modifier = modifier,
        scrolls = scrolls,
    )
}

@Composable
private fun CalendarTopBar(
    region: HolidayRegion,
    awayFromToday: Boolean,
    onIntent: (CalendarIntent) -> Unit,
    onBack: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(TOP_BAR_HEIGHT).padding(start = BAR_START, end = BAR_END),
    ) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.calendar_back),
            onClick = onBack,
        )
        // 이 화면의 제목은 아래의 큰 달 이름이라 화면 이름은 작게 둔다
        Text(
            text = stringResource(R.string.calendar_title),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.textDp),
            color = LabelInk.now,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
        // 오늘을 보고 있으면 돌아갈 곳이 없으므로 감춘다
        AnimatedVisibility(visible = awayFromToday, enter = fadeIn(), exit = fadeOut()) {
            BitraTextButton(
                text = stringResource(R.string.calendar_today),
                onClick = { onIntent(CalendarIntent.ShowToday) },
            )
        }
        HolidayMenu(region = region, onChoose = { onIntent(CalendarIntent.ChooseRegion(it)) })
    }
}

/** 이보다 좁은 폰(320dp)에서는 큰 글자를 한 단계 줄인다. */
@Composable
internal fun isNarrow(): Boolean = LocalConfiguration.current.screenWidthDp < NARROW_WIDTH_DP

private val TopAndSides: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

private val TOP_BAR_HEIGHT = 56.dp

/** 뒤로 아이콘(20dp)은 44dp 누름 자리 가운데 있어 다른 화면(`BitraScreenHeader`)처럼 16dp 에, ⋯ 은 [GRID_SIDE] 에 선다. */
private val BAR_START = 4.dp
private val BAR_END = 8.dp
private const val NARROW_WIDTH_DP = 360

/** 날짜·구분선·일정 한 줄이 들어가는 높이. 이보다 좁으면 화면 전체를 스크롤한다. */
private val DAY_MIN_HEIGHT = 140.dp

/** 나란히 놓을 때 달력이 쓰는 몫 (그날의 일정이 1). */
private const val MONTH_PANE = 1.4f
