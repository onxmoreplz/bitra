package com.habittracker.bitra.feature.habitlist

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraEmptyJar
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.BitraNotice
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.JarThumbnail
import com.habittracker.bitra.core.designsystem.motion.entrance
import com.habittracker.bitra.core.designsystem.motion.rememberEntrance
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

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
        // 엣지투엣지: 상태 바·내비게이션 바만큼 안쪽으로 들인다. 바탕은 따뜻한 벽 색
        Box(modifier = Modifier.background(Brush.verticalGradient(listOf(WallTop, WallBottom)))) {
            Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                ListHeader(state = state, onIntent = onIntent)
                if (state.isLoading) {
                    // 기기 DB라 대개 금방 끝나고, 그때는 병이 나타나기 전에 책장이 뜬다 (BitraLoadingIndicator 가 늦게 나타남)
                    BitraLoadingIndicator(
                        contentDescription = stringResource(R.string.habit_list_loading),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                } else {
                    Bookcase(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
                // 코드로 참여하기는 목록 끝이 아니라 화면 아래에 붙여 둔다
                BitraSecondaryButton(
                    text = stringResource(R.string.habit_list_join_with_code),
                    onClick = { onIntent(HabitListIntent.JoinWithCode) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                )
                }
            }
        }
    }
}

/**
 * 책장: 윗면과 화분, 선반 줄(한 줄에 병 [SLOTS_PER_ROW]개, 칸막이 없음, 최소 [MIN_ROWS] 줄), 다리.
 * 마지막 병 바로 뒤의 점선 빈 병이 새 병을 만드는 자리다. 병이 많으면 세로로 스크롤한다.
 */
@Composable
private fun Bookcase(state: HabitListState, onIntent: (HabitListIntent) -> Unit, modifier: Modifier = Modifier) {
    // 처음 쓰는 사람에게 책장이 비어 보이지 않도록 선반은 최소 [MIN_ROWS] 줄을 둔다
    val rows = remember(state.habits) {
        val filled = (state.habits + null).chunked(SLOTS_PER_ROW)
        filled + List((MIN_ROWS - filled.size).coerceAtLeast(0)) { emptyList() }
    }
    LazyColumn(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = 16.dp)) {
        if (state.habits.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.habit_list_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        }
        item(key = "top") {
            // 햇살은 책장 윗부분과 함께 스크롤된다 (화면에 고정하면 날짜 글줄 밑에서 잘려 보임)
            Box(modifier = Modifier.clipToBounds()) {
                SunBeams(modifier = Modifier.matchParentSize())
                BookcaseTop(growth = OliveGrowth.scale(state.activeHours))
            }
        }
        itemsIndexed(rows, key = { index, row -> row.firstOrNull()?.id ?: "new-$index" }) { rowIndex, row ->
            ShelfRow {
                if (row.isEmpty()) Spacer(modifier = Modifier.height(EMPTY_ROW_HEIGHT))
                row.forEachIndexed { column, habit ->
                    val slot = Modifier.weight(1f)
                    if (habit == null) {
                        NewJarSlot(onClick = { onIntent(HabitListIntent.CreateHabit) }, modifier = slot)
                    } else {
                        // 처음 열면 병이 앞에서부터 차례로 떠오른다
                        val entrance = rememberEntrance(key = habit.id, order = rowIndex * SLOTS_PER_ROW + column)
                        ShelfJar(
                            habit = habit,
                            onClick = { onIntent(HabitListIntent.OpenHabit(habit.id)) },
                            modifier = slot.entrance(entrance),
                        )
                    }
                }
                repeat(SLOTS_PER_ROW - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
        item(key = "legs") { BookcaseLegs() }
    }
}

@Composable
private fun ListHeader(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
    ) {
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
        BitraIconButton(
            icon = BitraIcon.Settings,
            contentDescription = stringResource(R.string.habit_list_settings),
            onClick = { onIntent(HabitListIntent.OpenSettings) },
            contentAlignment = Alignment.CenterEnd,
        )
    }
}

/**
 * 선반 위의 병 하나. 위에서부터 이름 → 담은 수 → 오늘 여부, 그 아래에 병.
 * 오늘 담은 병은 따뜻한 빛을 두르고 또렷하게, 아직 안 담은 병은 조금 가라앉혀 보여
 * 하루 동안 책장이 점점 밝아지게 한다 (색만으로 구분하지 않도록 "오늘" 글줄을 함께 둔다).
 */
@Composable
private fun ShelfJar(
    habit: HabitCardUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = habit.todayBeads > 0
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = stringResource(R.string.habit_list_open), role = Role.Button, onClick = onClick),
    ) {
        JarCaption(habit = habit, done = done)
        JarThumbnail(
            beadsInJar = habit.beadsInCurrentJar,
            capacity = habit.jarCapacity,
            beadStyle = habit.beadStyle,
            woodShare = habit.woodShare,
            modifier = Modifier
                .width(JAR_WIDTH)
                .jarOnShelf(lit = done),
        )
    }
}


/** 책장의 빈 자리: 점선 빈 병. 누르면 새 병을 만든다. */
@Composable
private fun NewJarSlot(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(
            text = stringResource(R.string.habit_list_create),
            style = MaterialTheme.typography.labelLarge,
            color = BookInkSoft,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Box(contentAlignment = Alignment.Center, modifier = Modifier.jarOnShelf(lit = false)) {
            BitraEmptyJar(
                modifier = Modifier
                    .size(width = JAR_WIDTH, height = JAR_WIDTH * EMPTY_JAR_RATIO)
                    .alpha(GHOST_ALPHA),
            )
            BitraIconImage(icon = BitraIcon.Plus, tint = BookInkSoft, size = 24.dp)
        }
    }
}

/**
 * 병이 판자 위에 서 있는 느낌: 바닥에 접촉 그림자, 오늘 담은 병 뒤에는 따뜻한 빛.
 * 안 담은 병은 조금 어둡게 눌러 둔다.
 */
private fun Modifier.jarOnShelf(lit: Boolean): Modifier = this
    .drawBehind {
        if (lit) {
            val radius = size.maxDimension * GLOW_RADIUS
            drawCircle(
                brush = Brush.radialGradient(listOf(Glow, Color.Transparent), center = center, radius = radius),
                radius = radius,
                center = center,
            )
        }
        drawOval(
            color = ContactShadow,
            topLeft = Offset(size.width * SHADOW_INSET, size.height - 4.dp.toPx()),
            size = Size(size.width * (1f - SHADOW_INSET - SHADOW_INSET), 8.dp.toPx()),
        )
    }
    .alpha(if (lit) 1f else DIM_ALPHA)


private val WallTop = Color(0xFFFCF8F1)
private val WallBottom = Color(0xFFF2E8D8)
private const val SLOTS_PER_ROW = 3
private const val MIN_ROWS = 2

/** 병이 없는 빈 선반 줄의 높이: 병이 선 줄과 비슷하게 맞춘다. */
private val EMPTY_ROW_HEIGHT = 155.dp
private val JAR_WIDTH = 72.dp
private const val EMPTY_JAR_RATIO = 194f / 136f
private const val GHOST_ALPHA = 0.55f
private const val DIM_ALPHA = 0.78f
private const val GLOW_RADIUS = 0.55f
private const val SHADOW_INSET = 0.12f
private val Glow = Color(0x66FFD98A)
private val ContactShadow = Color(0x47000000)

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
