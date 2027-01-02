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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraAlertDialog
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.RoomWall
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.designsystem.component.rememberRoomLight
import com.habittracker.bitra.core.designsystem.component.shelfSlotsPerRow
import com.habittracker.bitra.core.designsystem.motion.entrance
import com.habittracker.bitra.core.designsystem.motion.rememberEntrance
import com.habittracker.bitra.core.domain.OliveGrowth
import com.habittracker.bitra.core.model.DayPart
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun HabitListRoute(
    onOpenHabit: (String) -> Unit,
    onCreateHabit: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenHourglass: () -> Unit,
    onOpenBeadCabinet: () -> Unit,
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
    val currentOnOpenDiary by rememberUpdatedState(onOpenDiary)
    val currentOnOpenHourglass by rememberUpdatedState(onOpenHourglass)
    val currentOnOpenArchive by rememberUpdatedState(onOpenArchive)
    val currentOnOpenBeadCabinet by rememberUpdatedState(onOpenBeadCabinet)
    val currentOnJoinWithCode by rememberUpdatedState(onJoinWithCode)
    val currentOnRequireSignIn by rememberUpdatedState(onRequireSignIn)
    val currentOnRequireUpgrade by rememberUpdatedState(onRequireUpgrade)

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is HabitListSideEffect.NavigateToDetail -> currentOnOpenHabit(effect.habitId)
                HabitListSideEffect.NavigateToCreate -> currentOnCreateHabit()
                HabitListSideEffect.NavigateToSettings -> currentOnOpenSettings()
                HabitListSideEffect.NavigateToHourglass -> currentOnOpenHourglass()
                HabitListSideEffect.NavigateToDiary -> currentOnOpenDiary()
                HabitListSideEffect.NavigateToArchive -> currentOnOpenArchive()
                HabitListSideEffect.NavigateToBeadCabinet -> currentOnOpenBeadCabinet()
                HabitListSideEffect.NavigateToJoin -> currentOnJoinWithCode()
                // 두 번째 병은 로그인이 필요하다: 로그인 시트를 연다
                HabitListSideEffect.ShowSignInRequired -> currentOnRequireSignIn()
                // 한도에 닿았다: 결제 시트를 연다
                HabitListSideEffect.ShowUpgradeRequired -> currentOnRequireUpgrade()
            }
        }
    }

    HabitListScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
    NightSystemBars(night = state.dayPart == DayPart.NIGHT)
    if (state.guestsOverLimit > 0) {
        // 비회원으로 만든 습관을 모두 계정에 옮겼지만 무료 한도를 넘어 일부는 기록만 볼 수 있다 (2026-12-28)
        BitraAlertDialog(
            title = stringResource(R.string.habit_list_guest_over_title),
            message = stringResource(R.string.habit_list_guest_over_message),
            confirmText = stringResource(R.string.habit_list_guest_over_ok),
            onConfirm = { viewModel.onIntent(HabitListIntent.DismissGuestOverLimit) },
        )
    }
}

@Composable
internal fun HabitListScreen(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 방에 드는 빛은 하루의 다섯 시간대를 따라간다 (2026-12-26)
    val light = rememberRoomLight(state.dayPart)
    Box(modifier = modifier.fillMaxSize()) {
        RoomWall(light = light, modifier = Modifier.matchParentSize())
        // 엣지투엣지: 머리줄이 상태 바 뒤까지 깔리고, 내용은 바(내비게이션 포함)만큼 안쪽으로 들인다
        Column(modifier = Modifier.fillMaxSize()) {
            ListHeader(state = state, light = light, onIntent = onIntent)
            if (!state.isLoading && state.habits.isNotEmpty()) TodayMessage(state, light)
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
                Bookcase(state = state, light = light, onIntent = onIntent, modifier = Modifier.weight(1f))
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
                newBook = state.book,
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
 * 벽 선반: 맨 위에 모래시계와 다이어리가 놓인 선반, 아래로 선반 줄(한 줄에 병 3개, 넓은 화면은 5개).
 * 병이 놓이지 않은 빈 선반은 두지 않는다 (2026-12-26 사용자 요청). 첫 습관을 만들기 전에만 병이 설 자리로 한 줄을 둔다.
 * 맨 아래 "새 습관/병 추가하기" 버튼이 새 병을 만든다. 병이 많으면 세로로 스크롤한다.
 */
@Composable
private fun Bookcase(
    state: HabitListState,
    light: RoomLight,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slots = shelfSlotsPerRow()
    val rows = remember(state.habits, slots) { state.habits.chunked(slots).ifEmpty { listOf(emptyList()) } }
    val oliveStage = OliveGrowth.stage(state.activeHours)
    // 병 둘레 그림은 병마다 디코딩하지 않고 목록에서 한 번만 읽어 나눠 쓴다 (2026-12-17)
    val art = rememberShelfJarArt()
    val listState = rememberLazyListState()
    val footerMinHeight = rememberFooterMinHeight(listState)
    // 오늘의 구슬은 화면에 들어올 때마다 떨어진다. 목록 항목 밖에서 쥐어, 굴렸다 돌아올 때는 되풀이하지 않는다
    val drop = rememberShelfDrop()
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        // 아래쪽 여백은 푸터의 마루가 내비게이션 바 뒤까지 이어지며 맡는다 (2026-12-17)
        contentPadding = PaddingValues(top = 8.dp),
    ) {
        if (state.habits.isEmpty()) {
            item(key = "empty") {
                EmptyShelfHint(light = light, modifier = Modifier.fillMaxWidth())
            }
        }
        item(key = "top") {
            BookcaseTop(
                book = state.book,
                sandQuarters = state.sandQuarters,
                todayEvent = state.todayEvent,
                eventEarned = state.todayEventEarned,
                drop = drop,
                light = light,
                onOpenDiary = { onIntent(HabitListIntent.OpenDiary) },
                onOpenHourglass = { onIntent(HabitListIntent.OpenHourglass) },
                onOpenEvent = { onIntent(HabitListIntent.OpenBeadCabinet) },
            )
        }
        itemsIndexed(rows, key = { index, row -> row.firstOrNull()?.id ?: "empty-$index" }) { rowIndex, row ->
            WallShelf(grain = rowIndex + 1, light = light) {
                if (row.isEmpty()) Spacer(modifier = Modifier.height(FIRST_ROW_HEIGHT))
                row.forEachIndexed { column, habit ->
                    // 처음 열면 병이 앞에서부터 차례로 떠오른다
                    val entrance = rememberEntrance(key = habit.id, order = rowIndex * slots + column)
                    ShelfJar(
                        habit = habit,
                        art = art,
                        light = light,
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
                light = light,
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
    light: RoomLight,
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
                val drop = with(LocalDensity.current) { dropOf(date).roundToPx() }
                Text(
                    text = date,
                    style = MaterialTheme.typography.headlineMedium,
                    color = light.look.ink ?: Color.Unspecified,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = it.dayOfWeek.getDisplayName(if (narrow) TextStyle.SHORT else TextStyle.FULL, locale),
                    style = MaterialTheme.typography.bodyMedium,
                    color = light.look.inkSoft ?: MaterialTheme.colorScheme.onSurfaceVariant,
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
        HeaderIcons(ink = light.look.ink ?: HeaderIconInk, onIntent = onIntent)
    }
}

@Composable
private fun HeaderIcons(ink: Color, onIntent: (HabitListIntent) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.offset(y = HeaderIconDrop)) {
        // 초대 코드로 참여: 예전의 아래쪽 버튼을 머리줄 아이콘으로 옮겼다
        BitraIconButton(
            icon = BitraIcon.Mail,
            contentDescription = stringResource(R.string.habit_list_join_with_code),
            onClick = { onIntent(HabitListIntent.JoinWithCode) },
            tint = ink,
        )
        BitraIconButton(
            icon = BitraIcon.Settings,
            contentDescription = stringResource(R.string.habit_list_settings),
            onClick = { onIntent(HabitListIntent.OpenSettings) },
            contentAlignment = Alignment.Center,
            tint = ink,
        )
    }
}

/** 목록 전체를 불러오는 동안의 로딩 구슬 폭 (기본 64dp 보다 작게, 2026-12-16 요청). */
private val LIST_LOADING_SIZE = 48.dp

/** 아직 습관이 하나도 없을 때의 빈 줄. 펼친 폴드(높이 841dp)에서도 버튼이 첫 화면에 들어오게 낮다. */
private val FIRST_ROW_HEIGHT = 110.dp

/** 머리줄 아이콘: 검정 대신 짙은 호두색 잉크 (2026-12-12). */
private val HeaderIconInk = Color(0xFF373029)

private const val DATE_SKELETON = "MMMd"

/** 머리줄 요일을 줄여 쓰기 시작하는 화면 폭. */
private const val NARROW_HEADER_DP = 360

/** 26dp 마루부리 한글이 14dp Pretendard 한글보다 밑선 아래로 더 내려오는 길이 (글꼴에서 잰 값, 4.5dp - 1.1dp). */
private val HangulDrop = 3.4.dp

/** 한자(일본어·중국어 날짜)는 한글보다 덜 내려온다 (글꼴에서 잰 값, 2.2dp - 0.9dp). */
private val KanjiDrop = 1.3.dp

/** 요일을 날짜의 아래 끝에 맞추려고 내리는 길이. 라틴 글자는 밑선 그대로다. */
private fun dropOf(date: String): Dp = when {
    date.any { it in '가'..'힣' } -> HangulDrop
    date.any(Char::isIdeographic) -> KanjiDrop
    else -> 0.dp
}

private fun Char.isIdeographic(): Boolean = Character.isIdeographic(code)

/** 마루부리 글 상자의 아래 여백만큼 날짜 줄을 내려 아이콘과 높이를 맞춘다 (2026-12-24). */
private val DateDrop = 2.5.dp

/** 44dp 누름 자리 가운데의 아이콘을 왼쪽 날짜 글자의 가운데 높이로 내린다. */
private val HeaderIconDrop = 9.dp
