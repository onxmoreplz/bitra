package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.DiaryCover
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.RoomInk
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.buttonWidth
import com.habittracker.bitra.core.designsystem.component.isUnfolded
import com.habittracker.bitra.core.designsystem.component.lampLit
import com.habittracker.bitra.core.designsystem.component.nightEdge
import com.habittracker.bitra.core.designsystem.component.paperLit
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.component.restAtNight
import java.time.LocalDate

@Composable
internal fun DiaryListRoute(
    light: RoomLight,
    onBack: () -> Unit,
    onOpenEntry: (LocalDate) -> Unit,
    onOpenFeed: (year: Int?) -> Unit,
    viewModel: DiaryListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    val currentOnOpenFeed by rememberUpdatedState(onOpenFeed)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is DiaryListSideEffect.NavigateToEntry -> currentOnOpenEntry(effect.date)
                is DiaryListSideEffect.NavigateToFeed -> currentOnOpenFeed(effect.year)
            }
        }
    }
    // 켜 둔 채 자정을 넘겼다 돌아오면 새 오늘로 바꾼다
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(DiaryListIntent.Return) }
    DiaryListScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack, light = light)
    NightSystemBars(night = light.look.ink != null)
}

/**
 * 다이어리 목록 (2026-12-22 사진 시안): 위에는 받침에 기댄 종이 달력, 아래 남은 자리는 고른 날의 노트 한 쪽.
 * 펼친 폴드·태블릿에서는 노트가 두 쪽으로 펼쳐져 화면을 채운다 (2026-12-26, [DiarySpread]).
 */
@Composable
internal fun DiaryListScreen(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    light: RoomLight = rememberCloseUpLight(null),
) {
    DiaryTypography {
        DiaryGoalDialog(state = state, onIntent = onIntent)
        NightDesk(light = light, modifier = modifier) { DiaryDesk(state, light, onIntent, onBack) }
    }
}

/** 달력과 노트가 놓인 흰 자리. 밤에는 방처럼 어두워지고 물건 곁에 등 하나가 켜진다 (2026-12-28). */
@Composable
internal fun NightDesk(
    light: RoomLight,
    modifier: Modifier = Modifier,
    lamp: Offset = DeskLamp,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .restAtNight(light)
                .lampLit(light) { Lamp(Offset(size.width * lamp.x, size.height * lamp.y), size.maxDimension / 2f) }
                .background(Color.White),
        )
        Surface(color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
            RoomInk(light = light, content = content)
        }
    }
}

@Composable
private fun DiaryDesk(
    state: DiaryListState,
    light: RoomLight,
    onIntent: (DiaryListIntent) -> Unit,
    onBack: () -> Unit,
) {
    val today = state.today
    val selected = state.selected
    Box(modifier = Modifier.safeDrawingPadding()) {
        if (state.month != null && today != null && selected != null) {
            if (isUnfolded()) {
                DiarySpread(state = state, today = today, selected = selected, light = light, onIntent = onIntent)
            } else {
                DeskAndPage(state = state, today = today, selected = selected, light = light, onIntent = onIntent)
            }
        }
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_back),
            onClick = onBack,
            modifier = Modifier.padding(start = BackStart, top = BackTop),
        )
        if (state.entries.isNotEmpty()) {
            // 지난 글을 한 줄로 이어 보는 화면으로 간다
            BitraTextButton(
                text = stringResource(R.string.diary_feed_open),
                onClick = { onIntent(DiaryListIntent.OpenFeed) },
                modifier = Modifier.align(Alignment.TopEnd).padding(end = OpenEnd, top = OpenTop),
            )
        }
    }
}

/** 폰: 위에 탁상 달력, 아래 남은 자리에 노트 한 쪽. 높이가 모자라면 스크롤한다. */
@Composable
private fun DeskAndPage(
    state: DiaryListState,
    today: LocalDate,
    selected: LocalDate,
    light: RoomLight,
    onIntent: (DiaryListIntent) -> Unit,
) {
    BoxWithConstraints {
        val fit = calendarFit(maxWidth, maxHeight)
        val calendar = MonthDesk.height * (maxWidth / MonthDesk.width).coerceAtMost(1f) * fit
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .height(maxOf(maxHeight, SceneTop + calendar + PageMinHeight + ButtonArea)),
        ) {
            DeskCalendar(
                state = state,
                onIntent = onIntent,
                fit = fit,
                // 등은 달력과 노트 사이에 있다. 종이의 글자까지 함께 빛을 받는다
                modifier = Modifier.padding(top = SceneTop).paperLit(light) {
                    Lamp(center = Offset(size.width / 2f, size.height), radius = PaperLamp.toPx())
                },
            )
            DayPage(
                state = state,
                today = today,
                selected = selected,
                light = light,
                onIntent = onIntent,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 책장이 [PageMinHeight] 는 보이도록 달력을 줄일 배율. [MIN_FIT] 보다 작아져야 하면 거기서 멈추고 스크롤한다. */
private fun calendarFit(width: Dp, height: Dp): Float {
    val calendar = MonthDesk.height * (width / MonthDesk.width).coerceAtMost(1f)
    return ((height - SceneTop - PageMinHeight - ButtonArea) / calendar).coerceIn(MIN_FIT, 1f)
}

/** 달력 아래 남은 자리를 채우는 책장 한 쪽과 버튼. 책장을 눌러도 버튼과 같이 글이 열린다. */
@Composable
private fun DayPage(
    state: DiaryListState,
    today: LocalDate,
    selected: LocalDate,
    light: RoomLight,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val canOpen = state.canOpenSelected
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        BookPage(
            cover = DiaryCover.of(state.bookYear ?: today.year),
            modifier = Modifier.weight(1f).clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = canOpen,
                onClick = { onIntent(DiaryListIntent.OpenSelected) },
            ).paperLit(light) { Lamp(center = Offset(size.width / 2f, 0f), radius = PaperLamp.toPx()) },
        ) {
            PageDate(date = selected)
            SelectedPreview(state = state, modifier = Modifier.weight(1f))
        }
        if (canOpen) OpenButton(state = state, light = light, onIntent = onIntent)
    }
}

/** 고른 날의 글, 없으면 빈 종이의 한 마디. */
@Composable
internal fun SelectedPreview(state: DiaryListState, modifier: Modifier = Modifier) {
    val entry = state.selectedEntry
    PagePreview(
        text = entry?.body ?: stringResource(
            if (state.selected == state.today) R.string.diary_empty_today else R.string.diary_empty_past,
        ),
        color = if (entry == null) PressSoft else PressInk,
        modifier = modifier,
    )
}

/** 글을 여는 하나뿐인 버튼. 쓴 글은 읽기 모드로, 빈 날은 쓰기로 열린다. */
@Composable
internal fun OpenButton(
    state: DiaryListState,
    light: RoomLight,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BitraButton(
        text = stringResource(
            if (state.selectedEntry == null) R.string.diary_button_write else R.string.diary_button_read,
        ),
        onClick = { onIntent(DiaryListIntent.OpenSelected) },
        modifier = modifier
            .padding(horizontal = ScreenPadding)
            .padding(bottom = ButtonBottom)
            .buttonWidth()
            .nightEdge(light),
    )
}

/** 종이에 들어가는 줄까지만 보이는 글. 다 보이지 않으면 끝을 줄임표로 맺는다. */
@Composable
private fun PagePreview(text: String, color: Color, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val line = with(LocalDensity.current) { PageText.lineHeight.toDp() }
        Text(
            text = text,
            style = PageText,
            color = color,
            maxLines = (maxHeight / line).toInt().coerceAtLeast(1),
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val ScreenPadding = 24.dp

/** 뒤로 가기와 모아보기는 달력 위 양 끝, 다른 화면의 머리줄과 같은 자리에 놓인다. 제목 줄은 따로 두지 않는다. */
private val BackStart = 10.dp
private val BackTop = 6.dp

/** 글자 버튼(높이 48dp, 안쪽 여백 12dp)의 글자 끝이 화면 여백 24dp 에 온다. */
private val OpenEnd = 12.dp
private val OpenTop = 4.dp
private val SceneTop = 40.dp
private val PageMinHeight = 250.dp
private val ButtonBottom = 12.dp
private val ButtonArea = 68.dp
private const val MIN_FIT = 0.84f

/** 벽에 비친 등의 높이 (화면에 대한 비율)와, 종이에 등이 닿는 거리. */
private val DeskLamp = Offset(0.5f, 0.36f)
private val PaperLamp = 640.dp
