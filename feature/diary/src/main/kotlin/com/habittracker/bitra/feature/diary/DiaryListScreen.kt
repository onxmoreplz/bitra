package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.alignTextButtonEnd
import com.habittracker.bitra.core.designsystem.component.asDateTitle
import com.habittracker.bitra.core.designsystem.component.isUnfolded
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.component.rememberTimeFormat
import com.habittracker.bitra.core.designsystem.theme.Fraunces
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.DiaryHalf
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.roundToInt
import java.time.format.TextStyle as DateNameStyle

@Composable
internal fun DiaryListRoute(
    light: RoomLight,
    onBack: () -> Unit,
    onOpenEntry: (LocalDate) -> Unit,
    onOpenFeed: (book: DiaryHalf?) -> Unit,
    viewModel: DiaryListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    val currentOnOpenFeed by rememberUpdatedState(onOpenFeed)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is DiaryListSideEffect.NavigateToEntry -> currentOnOpenEntry(effect.date)
                is DiaryListSideEffect.NavigateToFeed -> currentOnOpenFeed(effect.book)
            }
        }
    }
    // 켜 둔 채 자정을 넘겼다 돌아오면 새 오늘로 바꾼다
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(DiaryListIntent.Return) }
    DiaryListScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack, light = light)
    DiarySystemBars()
}

/**
 * 다이어리 목록 (2027-01-01): 흰 벽에 한 달의 도자기 이름표가 걸리고, 가는 선 아래에 고른 날의 글이 있다.
 * 펼친 폴드·태블릿에서는 둘이 나란히 놓인다 ([DiarySpread]).
 */
@Composable
internal fun DiaryListScreen(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    light: RoomLight = rememberCloseUpLight(null),
) {
    val spread = isUnfolded()
    DiaryTypography { DiaryGoalDialog(state = state, onIntent = onIntent) }
    DiaryWall(light = light, modifier = modifier) {
        Column(modifier = Modifier.safeDrawingPadding()) {
            BitraScreenHeader(
                backDescription = stringResource(R.string.diary_back),
                onBack = onBack,
                actions = {
                    // 지난 글을 한 줄로 이어 보는 화면으로 간다
                    if (state.entries.isNotEmpty()) {
                        BitraTextButton(
                            text = stringResource(R.string.diary_feed_open),
                            onClick = { onIntent(DiaryListIntent.OpenFeed) },
                        )
                    }
                },
            )
            val month = state.month
            val selected = state.selected
            if (month != null && selected != null) {
                if (spread) {
                    DiarySpread(month = month, selected = selected, state = state, onIntent = onIntent, light = light)
                } else {
                    MonthAndDay(month = month, selected = selected, state = state, onIntent = onIntent, light = light)
                }
            }
        }
    }
}

/** 폰: 위에 한 달, 가는 선 아래 고른 날의 글. 낮은 화면에서는 날짜 칸을 좁히고, 그래도 모자라면 스크롤한다. */
@Composable
private fun MonthAndDay(
    month: YearMonth,
    selected: LocalDate,
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    light: RoomLight,
) {
    BoxWithConstraints {
        val weeks = rememberWeeks(month).size
        val rest = MonthHeadHeight + LineTop + DayTitleHeight + TextMinHeight
        val dayHeight = ((maxHeight - rest) / weeks).coerceIn(MinDayHeight, MaxDayHeight)
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .height(maxOf(maxHeight, rest + dayHeight * weeks)),
        ) {
            DiaryMonth(
                month = month,
                state = state,
                onIntent = onIntent,
                dayHeight = dayHeight,
                light = light,
                modifier = Modifier.padding(horizontal = PageSide - GridInset),
            )
            PaperLine(modifier = Modifier.padding(top = LineTop).pageSides())
            DayTitle(date = selected, state = state, onIntent = onIntent)
            SelectedPreview(
                state = state,
                onIntent = onIntent,
                light = light,
                side = PageSide,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 고른 날: 크고 가는 날짜와 요일, 그날 쓴 시각, 오른쪽에 "쓰기"나 "읽기". */
@Composable
private fun DayTitle(date: LocalDate, state: DiaryListState, onIntent: (DiaryListIntent) -> Unit) {
    val spoken = rememberLongDate(date)
    val locale = Locale.getDefault()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(DayTitleHeight).pageSides(),
    ) {
        Row(modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = spoken }) {
            Text(
                text = date.dayOfMonth.toString(),
                style = DayNumberStyle,
                color = PressInk,
                softWrap = false,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                text = date.dayOfWeek.getDisplayName(DateNameStyle.FULL_STANDALONE, locale).asDateTitle(locale),
                style = WeekdayNameStyle,
                color = PressSoft,
                maxLines = 1,
                modifier = Modifier.alignByBaseline().padding(start = 12.dp),
            )
            state.writtenAt?.let { at ->
                Text(
                    text = rememberTimeFormat().format(at),
                    style = TimeStyle,
                    color = PressSoft,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline().padding(start = 10.dp),
                )
            }
        }
        OpenButton(state = state, onIntent = onIntent)
    }
}

/**
 * 고른 날의 글, 없으면 한 마디. 들어가는 줄까지만 보이고 끝은 줄임표로 맺는다. 빈 곳까지 어디를 눌러도 위의 글자 버튼과 같이 열린다.
 * 아직 한 편도 쓰지 않았으면 오른쪽 아래에 작은 정물을 놓는다 ([FirstPage]). [side] 는 글의 양옆 여백이다: 정물은 화면 끝까지 간다.
 */
@Composable
internal fun SelectedPreview(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    light: RoomLight,
    side: Dp,
    modifier: Modifier = Modifier,
) {
    val entry = state.selectedEntry
    val isFirst = state.entries.isEmpty() && !state.isShelved
    val empty = when {
        isFirst -> R.string.diary_first_page
        state.selected == state.today -> R.string.diary_empty_today
        else -> R.string.diary_empty_past
    }
    BoxWithConstraints(
        modifier = modifier.fillMaxSize().clickable(
            enabled = state.canOpenSelected,
            // 벽 전체가 번쩍이지 않게 누름 표시는 두지 않는다
            interactionSource = null,
            indication = null,
            onClick = { onIntent(DiaryListIntent.OpenSelected) },
        ),
    ) {
        if (isFirst && maxHeight >= FirstPageHeight) {
            FirstPage(light = light, modifier = Modifier.align(Alignment.BottomEnd))
        }
        val line = with(LocalDensity.current) { PageText.lineHeight.toDp() }
        Text(
            text = entry?.body ?: stringResource(empty),
            style = PageText,
            color = if (entry == null) PressSoft else PressInk,
            maxLines = ((maxHeight - TextBottom) / line).toInt().coerceAtLeast(1),
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = side),
        )
    }
}

/** 첫 글을 기다리는 다이어리와 연필, 화병. 한 편이라도 쓰면 사라진다. 화병은 화면 끝에서 잘린다. */
@Composable
private fun FirstPage(light: RoomLight, modifier: Modifier = Modifier) {
    val picture = ImageBitmap.imageResource(R.drawable.diary_first_page)
    Canvas(modifier = modifier.padding(bottom = FirstPageBottom).width(FirstPageWidth).aspectRatio(FIRST_PAGE_RATIO)) {
        drawImage(
            image = picture,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            colorFilter = light.filter(near = true),
            filterQuality = FilterQuality.Medium,
        )
    }
}

/** 글을 여는 하나뿐인 버튼. 쓴 글은 읽기 모드로, 빈 날은 쓰기로 열린다. */
@Composable
internal fun OpenButton(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.canOpenSelected) return
    BitraTextButton(
        text = stringResource(
            if (state.selectedEntry == null) R.string.diary_button_write else R.string.diary_button_read,
        ),
        onClick = { onIntent(DiaryListIntent.OpenSelected) },
        modifier = modifier.alignTextButtonEnd(),
    )
}

private val DayNumberStyle = TextStyle(fontFamily = Fraunces, fontSize = 34.textDp, lineHeight = 40.textDp)
private val WeekdayNameStyle = TextStyle(fontFamily = MaruBuri, fontSize = 13.textDp, lineHeight = 18.textDp)
private val TimeStyle = TextStyle(fontFamily = GowunDodum, fontSize = 12.textDp, lineHeight = 16.textDp)

private val LineTop = 14.dp
private val DayTitleHeight = 72.dp
private val TextMinHeight = 148.dp
private val TextBottom = 16.dp
private val MaxDayHeight = 62.dp
private val MinDayHeight = 46.dp

/** 정물의 폭과 비율, 그리고 그것을 놓으려면 남아 있어야 하는 높이. 비율은 `scripts/diary/render_first_page.py` 의 그림과 같다. */
private val FirstPageWidth = 148.dp
private const val FIRST_PAGE_RATIO = 640f / 776f
private val FirstPageBottom = 28.dp
private val FirstPageHeight = 220.dp
