package com.habittracker.bitra.feature.habitlist

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraEmptyJar
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.WallBackdrop
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.SettledPile
import com.habittracker.bitra.core.jarscene.settledPile
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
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
    onOpenDiary: () -> Unit,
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
    val currentOnJoinWithCode by rememberUpdatedState(onJoinWithCode)
    val currentOnRequireSignIn by rememberUpdatedState(onRequireSignIn)
    val currentOnRequireUpgrade by rememberUpdatedState(onRequireUpgrade)

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is HabitListSideEffect.NavigateToDetail -> currentOnOpenHabit(effect.habitId)
                HabitListSideEffect.NavigateToCreate -> currentOnCreateHabit()
                HabitListSideEffect.NavigateToSettings -> currentOnOpenSettings()
                HabitListSideEffect.NavigateToDiary -> currentOnOpenDiary()
                HabitListSideEffect.NavigateToJoin -> currentOnJoinWithCode()
                // 두 번째 병은 로그인이 필요하다: 로그인 시트를 연다
                HabitListSideEffect.ShowSignInRequired -> currentOnRequireSignIn()
                // 한도에 닿았다: 결제 시트를 연다
                HabitListSideEffect.ShowUpgradeRequired -> currentOnRequireUpgrade()
            }
        }
    }

    HabitListScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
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
            }
        }
    }
}

/**
 * 벽 선반: 맨 위 선반에 화분, 아래로 선반 줄(한 줄에 병 [SLOTS_PER_ROW]개, 최소 [MIN_ROWS] 줄).
 * 마지막 병 바로 뒤의 점선 빈 병이 새 병을 만드는 자리다. 병이 많으면 세로로 스크롤한다.
 */
@Composable
private fun Bookcase(state: HabitListState, onIntent: (HabitListIntent) -> Unit, modifier: Modifier = Modifier) {
    // 처음 쓰는 사람에게 책장이 비어 보이지 않도록 선반은 최소 [MIN_ROWS] 줄을 둔다
    val rows = remember(state.habits) {
        val filled = (state.habits + null).chunked(SLOTS_PER_ROW)
        filled + List((MIN_ROWS - filled.size).coerceAtLeast(0)) { emptyList() }
    }
    // 병마다 구슬을 따로 쌓지 않도록 100알 병의 쌓인 모양을 한 번만 계산해 나눠 쓴다
    val pile by produceState<SettledPile?>(initialValue = null) { value = settledPile(SETTLED_CAPACITY) }
    val oliveStage = OliveGrowth.stage(state.activeHours)
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = WindowInsets.navigationBars.asPaddingValues().let {
            PaddingValues(top = 8.dp, bottom = it.calculateBottomPadding() + 48.dp)
        },
    ) {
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
            BookcaseTop(
                oliveStage = oliveStage,
                onOpenDiary = { onIntent(HabitListIntent.OpenDiary) },
            )
        }
        itemsIndexed(rows, key = { index, row -> row.firstOrNull()?.id ?: "new-$index" }) { rowIndex, row ->
            WallShelf {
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
                            pile = pile,
                            onClick = { onIntent(HabitListIntent.OpenHabit(habit.id)) },
                            modifier = slot.entrance(entrance),
                        )
                    }
                }
                repeat(SLOTS_PER_ROW - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
        // 선반에 못 올라갈 만큼 자란 올리브나무는 마지막 선반 아래 바닥에 선다
        if (!OliveStages.isOnShelf(oliveStage)) item(key = "olive-floor") { OliveFloor(oliveStage) }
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
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.weight(1f)) {
            state.today?.let {
                // 기기 언어에 맞는 날짜 순서: 영어 "December 2", 한국어 "12월 2일"
                val locale = Locale.getDefault()
                val monthDay = remember(locale) {
                    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMMd"), locale)
                }
                Text(text = it.format(monthDay), style = MaterialTheme.typography.headlineMedium, maxLines = 1)
                Text(
                    text = it.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // 좁은 폰(320dp)에서 요일이 글자 단위로 꺾이지 않게 한 줄로 두고, 모자라면 줄임표로 줄인다
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                )
            }
        }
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

/**
 * 선반 위의 병 하나. 위에서부터 이름 → 담은 수 → 오늘 여부, 그 아래에 병.
 * 오늘 담은 병은 따뜻한 빛을 두르고 또렷하게, 아직 안 담은 병은 조금 가라앉혀 보여
 * 하루 동안 책장이 점점 밝아지게 한다 (색만으로 구분하지 않도록 "오늘" 글줄을 함께 둔다).
 */
@Composable
private fun ShelfJar(
    habit: HabitCardUi,
    pile: SettledPile?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = habit.todayBeads > 0
    val tag = ImageBitmap.imageResource(R.drawable.jar_tag)
    // 오늘 담았는지는 글줄 대신 병의 이름표·밝기로 보이므로, 화면 읽기에는 말로 알린다
    val todayState = if (done) {
        stringResource(R.string.habit_list_today_beads, habit.todayBeads)
    } else {
        stringResource(R.string.habit_list_today_none)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = stringResource(R.string.habit_list_open), role = Role.Button, onClick = onClick)
            .semantics { stateDescription = todayState },
    ) {
        JarCaption(habit = habit)
        // 오늘 담은 병은 끈과 종이 이름표를 건다 (2026-12-10 시안). 구슬은 병 그림 위에 실제 구슬 그림으로 쌓는다
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.width(SHELF_JAR_WIDTH).height(SHELF_JAR_VISIBLE).jarOnShelf(lit = done, tag = tag),
        ) {
            // 100알 병은 미리 쌓아 둔 더미가 준비된 뒤에 그린다. 준비 전에 그리면 구슬이 하나씩 떨어지며 생긴다 (2026-12-10)
            if (habit.jarCapacity != SETTLED_CAPACITY || pile != null) {
                JarStill(
                    beadCount = habit.beadsInCurrentJar,
                    beadStyle = habit.beadStyle,
                    capacity = habit.jarCapacity,
                    sealed = false,
                    pile = pile.takeIf { habit.jarCapacity == SETTLED_CAPACITY },
                    loading = { ShelfJarLoading() },
                    modifier = Modifier
                        .wrapContentSize(Alignment.TopCenter, unbounded = true)
                        .width(SHELF_JAR_WIDTH)
                        .offset(y = -SHELF_JAR_RISE),
                )
            } else {
                ShelfJarLoading()
            }
        }
    }
}


/** 병 그림과 구슬이 준비되는 동안 그 자리에 보이는 로딩 병. */
@Composable
private fun ShelfJarLoading(modifier: Modifier = Modifier) {
    BitraLoadingIndicator(
        contentDescription = stringResource(R.string.habit_list_loading),
        size = SHELF_LOADING_SIZE,
        modifier = modifier,
    )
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
        Box(contentAlignment = Alignment.Center, modifier = Modifier.coaster()) {
            // 간유리 병: 속을 옅게 채워 "아직 비어 있는 새 병"으로 보이게 한다
            BitraEmptyJar(
                fill = FrostFill,
                modifier = Modifier
                    .size(width = JAR_WIDTH, height = JAR_WIDTH * EMPTY_JAR_RATIO)
                    .alpha(GHOST_ALPHA),
            )
            BitraIconImage(icon = BitraIcon.Plus, tint = BookInkSoft, size = 24.dp)
        }
    }
}

/**
 * 병이 판자 위에 서 있는 느낌: 바닥에 접촉 그림자, 오늘 담은 병은 끈과 종이 이름표를 건다 (2026-12-10 시안, 뚜껑·빛 대신).
 * 안 담은 병은 조금 어둡게 눌러 둔다.
 */
private fun Modifier.jarOnShelf(lit: Boolean, tag: ImageBitmap): Modifier = this
    .drawBehind {
        // 좁고 짙은 접촉 그림자 하나 + 그 둘레의 아주 옅은 번짐 (2026-12-14: 넓게 퍼져 보인다는 지적)
        drawOval(
            color = SoftShadow,
            topLeft = Offset(size.width * SOFT_INSET, size.height - 3.5.dp.toPx()),
            size = Size(size.width * (1f - SOFT_INSET - SOFT_INSET), 4.dp.toPx()),
        )
        drawOval(
            color = ContactShadow,
            topLeft = Offset(size.width * SHADOW_INSET, size.height - 2.5.dp.toPx()),
            size = Size(size.width * (1f - SHADOW_INSET - SHADOW_INSET), 2.5.dp.toPx()),
        )
    }
    .alpha(if (lit) 1f else DIM_ALPHA)
    .drawWithContent {
        drawContent()
        if (lit) drawJarTag(tag)
    }


/** 새 병 자리 바닥에 까는 코르크 받침. */
private fun Modifier.coaster(): Modifier = drawBehind {
    val width = size.width * COASTER_WIDTH
    val topLeft = Offset((size.width - width) / 2f, size.height - COASTER_HEIGHT.toPx() * COASTER_LIFT)
    drawOval(CorkEdge, topLeft, Size(width, COASTER_HEIGHT.toPx()))
    drawOval(Cork, topLeft + Offset(0f, -1.dp.toPx()), Size(width, COASTER_HEIGHT.toPx() - 1.dp.toPx()))
}

private val COASTER_HEIGHT = 9.dp
private const val COASTER_WIDTH = 0.98f
private val Cork = Color(0xFFE2C79C)
private val CorkEdge = Color(0xFFC49F6E)
private val FrostFill = Color(0xB3FFFFFF)
private const val SETTLED_CAPACITY = 100
private val SHELF_LOADING_SIZE = 40.dp
private val SHELF_JAR_WIDTH = 104.dp
private const val SHELF_JAR_ASPECT = 300f / 220f
private val SHELF_JAR_RISE =
    SHELF_JAR_WIDTH * SHELF_JAR_ASPECT * (JarSceneLayout.FLOOR_FRACTION - JarSceneLayout.JAR_HEIGHT_FRACTION)
private val SHELF_JAR_VISIBLE = SHELF_JAR_WIDTH * SHELF_JAR_ASPECT * JarSceneLayout.JAR_HEIGHT_FRACTION + 4.dp
private const val SLOTS_PER_ROW = 3
private const val MIN_ROWS = 2

/** 병이 없는 빈 선반 줄의 높이: 병이 선 줄과 비슷하게 맞춘다. */
private val EMPTY_ROW_HEIGHT = 155.dp
private val JAR_WIDTH = 58.dp
private const val EMPTY_JAR_RATIO = 194f / 136f
private const val GHOST_ALPHA = 0.85f
private const val DIM_ALPHA = 0.78f
private const val SHADOW_INSET = 0.3f
private const val SOFT_INSET = 0.26f
private const val COASTER_LIFT = 1.2f
private val ContactShadow = Color(0x4D000000)
private val SoftShadow = Color(0x14000000)

/** 머리줄 아이콘: 검정 대신 짙은 호두색 잉크 (2026-12-12). */
private val HeaderIconInk = Color(0xFF373029)

/** 44dp 누름 자리 가운데의 아이콘을 왼쪽 날짜 글자의 가운데 높이로 내린다. */
private val HeaderIconDrop = 9.dp
