package com.habittracker.bitra.feature.habitlist

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.BitraNotice
import com.habittracker.bitra.core.designsystem.component.BitraTextSwap
import com.habittracker.bitra.core.designsystem.motion.entrance
import com.habittracker.bitra.core.designsystem.motion.rememberEntrance
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import com.habittracker.bitra.core.designsystem.component.JarThumbnail
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val DoneToday = Color(0xFF46563A)
private val ShelfTop = Color(0xFFE3CDB7)
private val ShelfEdge = Color(0xFFC9A98F)

@Composable
internal fun HabitListRoute(
    onOpenHabit: (String) -> Unit,
    onCreateHabit: () -> Unit,
    onOpenSettings: () -> Unit,
    onJoinWithCode: () -> Unit,
    onRequireSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val currentOnOpenHabit by rememberUpdatedState(onOpenHabit)
    val currentOnCreateHabit by rememberUpdatedState(onCreateHabit)
    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)
    val currentOnJoinWithCode by rememberUpdatedState(onJoinWithCode)
    val currentOnRequireSignIn by rememberUpdatedState(onRequireSignIn)

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is HabitListSideEffect.NavigateToDetail -> currentOnOpenHabit(effect.habitId)
                HabitListSideEffect.NavigateToCreate -> currentOnCreateHabit()
                HabitListSideEffect.NavigateToSettings -> currentOnOpenSettings()
                HabitListSideEffect.NavigateToJoin -> currentOnJoinWithCode()
                // 두 번째 병은 로그인이 필요하다: 로그인 시트를 연다
                HabitListSideEffect.ShowSignInRequired -> currentOnRequireSignIn()
                HabitListSideEffect.ShowUpgradeRequired ->
                    snackbarHostState.showSnackbar(context.getString(R.string.habit_list_upgrade_required))
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        HabitListScreen(state = state, onIntent = viewModel::onIntent)
        SnackbarHost(
            hostState = snackbarHostState,
            snackbar = { BitraNotice(message = it.visuals.message) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 80.dp),
        )
    }
}

@Composable
internal fun HabitListScreen(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // 엣지투엣지: 상태 바·내비게이션 바만큼 안쪽으로 들인다
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            ListHeader(state = state, onIntent = onIntent)
            when {
                // 기기 DB라 대개 금방 끝나고, 그때는 병이 나타나기 전에 목록이 뜬다 (BitraLoadingIndicator 가 늦게 나타남)
                state.isLoading -> BitraLoadingIndicator(
                    contentDescription = stringResource(R.string.habit_list_loading),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                state.habits.isEmpty() -> EmptyShelf(
                    onCreate = { onIntent(HabitListIntent.CreateHabit) },
                    modifier = Modifier.weight(1f),
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
                ) {
                    itemsIndexed(state.habits, key = { _, habit -> habit.id }) { index, habit ->
                        // 처음 열면 병이 앞에서부터 차례로 떠오르고, 습관을 더하거나 지우면 나머지가 자리를 옮긴다
                        val entrance = rememberEntrance(key = habit.id, order = index)
                        ShelfJar(
                            habit = habit,
                            onClick = { onIntent(HabitListIntent.OpenHabit(habit.id)) },
                            modifier = Modifier.animateItem().entrance(entrance),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListHeader(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 28.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            // 제목 자리에 "오늘"을 둔다: 화면이 이미 병을 보여주니 "유리병"이라고 다시 쓰지 않는다
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.weight(1f)) {
                state.today?.let {
                    // 기기 언어에 맞는 날짜 순서: 영어 "December 2", 한국어 "12월 2일"
                    val locale = Locale.getDefault()
                    val monthDay = remember(locale) {
                        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMMd"), locale)
                    }
                    Text(text = it.format(monthDay), style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = it.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                    )
                }
            }
            BitraRoundButton(
                symbol = stringResource(R.string.habit_list_settings_symbol),
                contentDescription = stringResource(R.string.habit_list_settings),
                onClick = { onIntent(HabitListIntent.OpenSettings) },
                contentAlignment = Alignment.CenterEnd,
            )
            if (state.habits.isNotEmpty()) {
                BitraRoundButton(
                    symbol = "+",
                    contentDescription = stringResource(R.string.habit_list_create),
                    onClick = { onIntent(HabitListIntent.CreateHabit) },
                    contentAlignment = Alignment.CenterEnd,
                )
            }
        }
        if (state.habits.isNotEmpty()) {
            BitraTextSwap(
                text = pluralStringResource(
                    R.plurals.habit_list_today_summary,
                    state.habits.size,
                    state.habits.size,
                    state.habitsDoneToday,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        // 초대 코드를 받은 사람을 위한 조용한 입구 (링크가 앱을 바로 열지 못했을 때)
        Text(
            text = stringResource(R.string.habit_list_join_with_code),
            style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 6.dp)
                .clickable(role = Role.Button) { onIntent(HabitListIntent.JoinWithCode) }
                .padding(vertical = 6.dp),
        )
    }
}

/** 선반 위의 병 하나: 병 → 선반 → 이름 → 담은 수 → 오늘 여부. */
@Composable
private fun ShelfJar(
    habit: HabitCardUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countDescription = pluralStringResource(
        R.plurals.habit_list_count_description,
        habit.beadsInCurrentJar,
        habit.beadsInCurrentJar,
        habit.jarCapacity,
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = stringResource(R.string.habit_list_open), role = Role.Button, onClick = onClick),
    ) {
        JarThumbnail(
            beadsInJar = habit.beadsInCurrentJar,
            capacity = habit.jarCapacity,
            beadStyle = habit.beadStyle,
            woodShare = habit.woodShare,
            modifier = Modifier.width(112.dp),
        )
        Shelf(modifier = Modifier.fillMaxWidth().offset(y = (-4).dp))
        Text(
            text = habit.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 10.dp),
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            // "86" "/100" 을 따로 읽지 않고 한 문장으로
            modifier = Modifier.clearAndSetSemantics { contentDescription = countDescription },
        ) {
            Text(text = habit.beadsInCurrentJar.toString(), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.habit_list_of_jar, habit.jarCapacity),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, bottom = 3.dp),
            )
        }
        habit.shared?.let { SharedLine(it) }
        Text(
            text = if (habit.todayBeads > 0) {
                stringResource(R.string.habit_list_today_beads, habit.todayBeads)
            } else {
                stringResource(R.string.habit_list_today_none)
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (habit.todayBeads > 0) DoneToday else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
    }
}

/** 함께 채우는 병의 몫 "● 41 · ● 35 · with Mina" (시안 31). 이름이 길면 이름만 줄인다. */
@Composable
private fun SharedLine(shared: SharedCardUi, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelMedium
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        shared.counts.forEachIndexed { index, member ->
            if (index > 0) Text(text = SEPARATOR, style = style, color = muted)
            BeadDot(member.color, size = 8.dp)
            Text(text = member.count.toString(), style = style, modifier = Modifier.padding(start = 4.dp))
        }
        shared.partnerName?.let { name ->
            Text(
                text = SEPARATOR + stringResource(R.string.habit_list_shared_with, name),
                style = style,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

private const val SEPARATOR = " · "

@Composable
private fun Shelf(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(9.dp)
            .background(ShelfEdge, RoundedCornerShape(2.dp))
            .padding(bottom = 2.dp)
            .background(ShelfTop, RoundedCornerShape(2.dp)),
    )
}

@Composable
private fun EmptyShelf(
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
    ) {
        EmptyJarAnimation(modifier = Modifier.width(120.dp))
        Shelf(modifier = Modifier.width(180.dp).offset(y = (-4).dp))
        Text(
            text = stringResource(R.string.habit_list_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 20.dp),
        )
        BitraButton(
            text = stringResource(R.string.habit_list_create_first),
            onClick = onCreate,
            modifier = Modifier.padding(top = 24.dp).width(220.dp),
        )
    }
}

@Preview
@Composable
internal fun HabitListScreenPreview() {
    HabitTrackerTheme {
        HabitListScreen(
            state = HabitListState(
                isLoading = false,
                today = LocalDate.of(2026, 12, 2),
                habits = listOf(
                    HabitCardUi(
                        "1",
                        "Morning stretch",
                        "Ten minutes to wake up",
                        BeadStyle.ALTERNATING,
                        34,
                        1,
                        todayBeads = 1,
                    ),
                    HabitCardUi("2", "Reading", null, BeadStyle.WHITE, 7, 0),
                    HabitCardUi(
                        "3",
                        "Walk together",
                        null,
                        BeadStyle.WOOD,
                        76,
                        0,
                        shared = SharedCardUi(
                            woodShare = 41f / 76,
                            counts = listOf(MemberBeads(BeadColor.WOOD, 41), MemberBeads(BeadColor.WHITE, 35)),
                            partnerName = "Mina",
                        ),
                    ),
                ),
            ),
            onIntent = {},
        )
    }
}

@Preview
@Composable
internal fun HabitListScreenEmptyPreview() {
    HabitTrackerTheme {
        HabitListScreen(state = HabitListState(isLoading = false), onIntent = {})
    }
}
