package com.habittracker.bitra.feature.habitlist

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraAlertDialog
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.WallBackdrop
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.designsystem.component.shelfSlotsPerRow
import com.habittracker.bitra.core.designsystem.motion.entrance
import com.habittracker.bitra.core.designsystem.motion.rememberEntrance
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun HabitListRoute(
    onOpenHabit: (String) -> Unit,
    onCreateHabit: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenArchive: () -> Unit,
    onJoinWithCode: () -> Unit,
    onRequireSignIn: () -> Unit,
    onRequireUpgrade: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenHabit by rememberUpdatedState(onOpenHabit)
    val currentOnCreateHabit by rememberUpdatedState(onCreateHabit)
    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)
    val currentOnOpenCalendar by rememberUpdatedState(onOpenCalendar)
    val currentOnOpenDiary by rememberUpdatedState(onOpenDiary)
    val currentOnOpenArchive by rememberUpdatedState(onOpenArchive)
    val currentOnJoinWithCode by rememberUpdatedState(onJoinWithCode)
    val currentOnRequireSignIn by rememberUpdatedState(onRequireSignIn)
    val currentOnRequireUpgrade by rememberUpdatedState(onRequireUpgrade)

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is HabitListSideEffect.NavigateToDetail -> currentOnOpenHabit(effect.habitId)
                HabitListSideEffect.NavigateToCreate -> currentOnCreateHabit()
                HabitListSideEffect.NavigateToSettings -> currentOnOpenSettings()
                HabitListSideEffect.NavigateToCalendar -> currentOnOpenCalendar()
                HabitListSideEffect.NavigateToDiary -> currentOnOpenDiary()
                HabitListSideEffect.NavigateToArchive -> currentOnOpenArchive()
                HabitListSideEffect.NavigateToJoin -> currentOnJoinWithCode()
                // 두 번째 병은 로그인이 필요하다: 로그인 시트를 연다
                HabitListSideEffect.ShowSignInRequired -> currentOnRequireSignIn()
                // 한도에 닿았다: 결제 시트를 연다
                HabitListSideEffect.ShowUpgradeRequired -> currentOnRequireUpgrade()
            }
        }
    }

    HabitListScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
    if (state.droppedGuestHabits > 0) {
        // 로그인한 계정이 이미 무료 한도만큼 습관이 있어, 비회원으로 만든 습관을 옮기지 못했다 (2026-12-16)
        BitraAlertDialog(
            title = stringResource(R.string.habit_list_guest_dropped_title),
            message = pluralStringResource(
                R.plurals.habit_list_guest_dropped_message,
                state.droppedGuestHabits,
                state.droppedGuestHabits,
            ),
            confirmText = stringResource(R.string.habit_list_guest_dropped_ok),
            onConfirm = { viewModel.onIntent(HabitListIntent.DismissDroppedGuestHabits) },
        )
    }
}

@Composable
internal fun HabitListScreen(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // 따뜻한 크림색 벽 (2026-12-10 시안, 흰 바탕을 바꿈). 선반은 이 벽에 단다
        WallBackdrop(modifier = Modifier.matchParentSize(), bright = true)
        // 엣지투엣지: 머리줄이 상태 바 뒤까지 깔리고, 내용은 바(내비게이션 포함)만큼 안쪽으로 들인다
        Column(modifier = Modifier.fillMaxSize()) {
            ListHeader(state = state, onIntent = onIntent)
            if (!state.isLoading && state.habits.isNotEmpty()) TodayMessage(state)
            if (state.isLoading) {
                // 기기 DB라 대개 금방 끝나고, 그때는 병이 나타나기 전에 책장이 뜬다 (BitraLoadingIndicator 가 늦게 나타남)
                BitraLoadingIndicator(
                    contentDescription = stringResource(R.string.habit_list_loading),
                    size = LIST_LOADING_SIZE,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            } else {
                Bookcase(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
            }
        }
        // 앱을 열었더니 올리브나무가 자랐으면 축하 팝업을 띄운다 (2026-12-21)
        state.oliveGrewTo?.let { stage ->
            OliveGrowthDialog(
                stage = stage,
                onOpenStatus = { onIntent(HabitListIntent.OpenOliveStatus) },
                onDismiss = { onIntent(HabitListIntent.DismissOliveGrowthNotice) },
            )
        }
        state.shelvedNotice?.let { volume ->
            ShelvedDiaryDialog(
                volume = volume,
                newYear = state.bookYear,
                onOpenArchive = { onIntent(HabitListIntent.OpenShelvedDiary) },
                onDismiss = { onIntent(HabitListIntent.DismissShelvedDiary) },
            )
        }
        if (state.oliveStatusOpen) {
            OliveStatusDialog(
                activeHours = state.activeHours,
                onDismiss = { onIntent(HabitListIntent.DismissOliveStatus) },
            )
        }
    }
}

/**
 * 벽 선반: 맨 위에 다이어리가 놓인 선반, 아래로 선반 줄(한 줄에 병 3개, 넓은 화면은 5개, 최소 [MIN_ROWS] 줄).
 * 맨 아래 "새 습관/병 추가하기" 버튼이 새 병을 만든다. 병이 많으면 세로로 스크롤한다.
 */
@Composable
private fun Bookcase(state: HabitListState, onIntent: (HabitListIntent) -> Unit, modifier: Modifier = Modifier) {
    // 처음 쓰는 사람에게 책장이 비어 보이지 않도록 선반은 최소 [MIN_ROWS] 줄을 둔다
    val slots = shelfSlotsPerRow()
    val rows = remember(state.habits, slots) {
        val filled = state.habits.chunked(slots)
        // 첫 습관이 없을 때는 한 줄만 둔다: 보관함까지 늘 서 있어, 두 줄이면 "새 습관 만들기"가 첫 화면 밖으로 밀린다 (2026-12-26)
        val least = if (filled.isEmpty()) 1 else MIN_ROWS
        filled + List((least - filled.size).coerceAtLeast(0)) { emptyList() }
    }
    val oliveStage = OliveGrowth.stage(state.activeHours)
    // 병 둘레 그림은 병마다 디코딩하지 않고 목록에서 한 번만 읽어 나눠 쓴다 (2026-12-17)
    val art = rememberShelfJarArt()
    val listState = rememberLazyListState()
    val footerMinHeight = rememberFooterMinHeight(listState)
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        // 아래쪽 여백은 푸터의 마루가 내비게이션 바 뒤까지 이어지며 맡는다 (2026-12-17)
        contentPadding = PaddingValues(top = 8.dp),
    ) {
        if (state.habits.isEmpty()) {
            item(key = "empty") {
                EmptyShelfHint(modifier = Modifier.fillMaxWidth())
            }
        }
        item(key = "top") {
            BookcaseTop(year = state.bookYear, onOpenDiary = { onIntent(HabitListIntent.OpenDiary) })
        }
        itemsIndexed(rows, key = { index, row -> row.firstOrNull()?.id ?: "empty-$index" }) { rowIndex, row ->
            WallShelf(grain = rowIndex + 1) {
                if (row.isEmpty()) {
                    val height = if (state.habits.isEmpty()) FIRST_ROW_HEIGHT else EMPTY_ROW_HEIGHT
                    Spacer(modifier = Modifier.height(height))
                }
                row.forEachIndexed { column, habit ->
                    // 처음 열면 병이 앞에서부터 차례로 떠오른다
                    val entrance = rememberEntrance(key = habit.id, order = rowIndex * slots + column)
                    ShelfJar(
                        habit = habit,
                        art = art,
                        onClick = { onIntent(HabitListIntent.OpenHabit(habit.id)) },
                        modifier = Modifier.weight(1f).entrance(entrance),
                    )
                }
                repeat(slots - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
        item(key = "footer") {
            HabitListFooter(
                state = state,
                onIntent = onIntent,
                oliveStage = oliveStage,
                onOpenOlive = { onIntent(HabitListIntent.OpenOliveStatus) },
                modifier = Modifier.heightIn(min = footerMinHeight),
            )
        }
    }
}

@Composable
private fun ListHeader(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 머리줄은 벽 위에 그대로 얹는다: 바탕·구분선 없음 (2026-12-10 시안, 아이보리 띠를 뺌)
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    ) {
        // 제목 자리에 "오늘"을 둔다: 화면이 이미 병을 보여주니 "유리병"이라고 다시 쓰지 않는다
        Row(modifier = Modifier.weight(1f).offset(y = DateDrop)) {
            state.today?.let {
                // 기기 언어에 맞는 날짜 순서: 영어 "Dec 2", 한국어 "12월 2일"
                val locale = Locale.getDefault()
                // 오른쪽 아이콘이 셋이라 영어 달 이름은 늘 "Dec 24" 로 줄인다 (2026-12-24). 아주 좁은 폰은 요일도 "Thu"
                val narrow = LocalConfiguration.current.screenWidthDp < NARROW_HEADER_DP
                val monthDay = remember(locale) {
                    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DATE_SKELETON), locale)
                }
                val date = it.format(monthDay)
                val drop = if (date.any(::isHangul)) with(LocalDensity.current) { HangulDrop.roundToPx() } else 0
                Text(
                    text = date,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = it.dayOfWeek.getDisplayName(if (narrow) TextStyle.SHORT else TextStyle.FULL, locale),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // 좁은 폰(320dp)에서 요일이 글자 단위로 꺾이지 않게 한 줄로 두고, 모자라면 줄임표로 줄인다
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // 한글은 글자가 밑선 아래로 내려와, 밑선만 맞추면 작은 요일이 떠 보인다. 글자의 아래 끝을 맞춘다 (2026-12-26)
                    modifier = Modifier.padding(start = 8.dp).alignBy { text ->
                        text[FirstBaseline] - drop
                    },
                )
            }
        }
        // 달력은 화면을 채우지 않게 아이콘으로만 둔다 (2026-12-23, 벽에 걸었던 작은 달력을 옮김)
        BitraIconButton(
            icon = BitraIcon.Calendar,
            contentDescription = stringResource(R.string.habit_list_calendar),
            onClick = { onIntent(HabitListIntent.OpenCalendar) },
            tint = HeaderIconInk,
            modifier = Modifier.offset(y = HeaderIconDrop),
        )
        // 초대 코드로 참여: 예전의 아래쪽 버튼을 머리줄 아이콘으로 옮겼다
        BitraIconButton(
            icon = BitraIcon.Mail,
            contentDescription = stringResource(R.string.habit_list_join_with_code),
            onClick = { onIntent(HabitListIntent.JoinWithCode) },
            tint = HeaderIconInk,
            modifier = Modifier.offset(y = HeaderIconDrop),
        )
        BitraIconButton(
            icon = BitraIcon.Settings,
            contentDescription = stringResource(R.string.habit_list_settings),
            onClick = { onIntent(HabitListIntent.OpenSettings) },
            contentAlignment = Alignment.Center,
            tint = HeaderIconInk,
            modifier = Modifier.offset(y = HeaderIconDrop),
        )
    }
}

/** 목록 전체를 불러오는 동안의 로딩 구슬 폭 (기본 64dp 보다 작게, 2026-12-16 요청). */
private val LIST_LOADING_SIZE = 48.dp
private const val MIN_ROWS = 2

/** 병이 없는 빈 선반 줄의 높이: 병이 선 줄과 비슷하게 맞춘다. */
private val EMPTY_ROW_HEIGHT = 155.dp

/** 아직 습관이 하나도 없을 때의 빈 줄. 펼친 폴드(높이 841dp)에서도 버튼이 첫 화면에 들어오게 낮다. */
private val FIRST_ROW_HEIGHT = 110.dp

/** 머리줄 아이콘: 검정 대신 짙은 호두색 잉크 (2026-12-12). */
private val HeaderIconInk = Color(0xFF373029)

private const val DATE_SKELETON = "MMMd"

/** 머리줄 요일을 줄여 쓰기 시작하는 화면 폭. */
private const val NARROW_HEADER_DP = 360

/** 26dp 마루부리 한글이 14dp Pretendard 한글보다 밑선 아래로 더 내려오는 길이 (글꼴에서 잰 값, 4.5dp - 1.1dp). */
private val HangulDrop = 3.4.dp

private fun isHangul(char: Char): Boolean = char in '가'..'힣'

/** 마루부리 글 상자의 아래 여백만큼 날짜 줄을 내려 아이콘과 높이를 맞춘다 (2026-12-24). */
private val DateDrop = 2.5.dp

/** 44dp 누름 자리 가운데의 아이콘을 왼쪽 날짜 글자의 가운데 높이로 내린다. */
private val HeaderIconDrop = 9.dp
