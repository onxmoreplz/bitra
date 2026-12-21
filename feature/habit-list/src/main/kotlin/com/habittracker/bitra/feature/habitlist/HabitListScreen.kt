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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.designsystem.component.PlankFace
import kotlin.math.roundToInt
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.core.designsystem.component.BitraAlertDialog
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.WallBackdrop
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.SettledPile
import com.habittracker.bitra.core.jarscene.cachedSettledPile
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
            if (!state.isLoading && state.habits.isNotEmpty()) TodayProgress(state)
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
        // 앱을 열었더니 올리브나무가 자랐으면 머리줄 아래에 잠깐 알린다 (2026-12-17)
        state.oliveGrewTo?.let { stage ->
            OliveGrowthNotice(
                stage = stage,
                onOpen = { onIntent(HabitListIntent.OpenOliveStatus) },
                onDismiss = { onIntent(HabitListIntent.DismissOliveGrowthNotice) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = OLIVE_NOTICE_TOP),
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
 * 벽 선반: 맨 위 선반에 화분, 아래로 선반 줄(한 줄에 병 [SLOTS_PER_ROW]개, 최소 [MIN_ROWS] 줄).
 * 맨 아래 "새 습관/병 추가하기" 버튼이 새 병을 만든다. 병이 많으면 세로로 스크롤한다.
 */
@Composable
private fun Bookcase(state: HabitListState, onIntent: (HabitListIntent) -> Unit, modifier: Modifier = Modifier) {
    // 처음 쓰는 사람에게 책장이 비어 보이지 않도록 선반은 최소 [MIN_ROWS] 줄을 둔다
    val rows = remember(state.habits) {
        val filled = state.habits.chunked(SLOTS_PER_ROW)
        filled + List((MIN_ROWS - filled.size).coerceAtLeast(0)) { emptyList() }
    }
    // 병마다 구슬을 따로 쌓지 않도록 100알 병의 쌓인 모양을 한 번만 계산해 나눠 쓴다
    val pile by produceState(initialValue = cachedSettledPile(SETTLED_CAPACITY)) {
        value = settledPile(SETTLED_CAPACITY)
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
                onOpenOlive = { onIntent(HabitListIntent.OpenOliveStatus) },
            )
        }
        itemsIndexed(rows, key = { index, row -> row.firstOrNull()?.id ?: "empty-$index" }) { rowIndex, row ->
            WallShelf {
                if (row.isEmpty()) Spacer(modifier = Modifier.height(EMPTY_ROW_HEIGHT))
                row.forEachIndexed { column, habit ->
                    // 처음 열면 병이 앞에서부터 차례로 떠오른다
                    val entrance = rememberEntrance(key = habit.id, order = rowIndex * SLOTS_PER_ROW + column)
                    ShelfJar(
                        habit = habit,
                        pile = pile,
                        art = art,
                        onClick = { onIntent(HabitListIntent.OpenHabit(habit.id)) },
                        modifier = Modifier.weight(1f).entrance(entrance),
                    )
                }
                repeat(SLOTS_PER_ROW - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
        item(key = "footer") {
            // 선반에 못 올라갈 만큼 자란 올리브나무는 푸터의 마루 위에 선다
            HabitListFooter(
                state = state,
                onIntent = onIntent,
                oliveStage = oliveStage.takeIf { !OliveStages.isOnShelf(it) },
                onOpenOlive = { onIntent(HabitListIntent.OpenOliveStatus) },
                modifier = Modifier.heightIn(min = footerMinHeight),
            )
        }
    }
}

/**
 * 습관이 적어 목록이 화면보다 짧을 때, 푸터(마루)가 화면 맨 아래(내비게이션 바 뒤)까지 닿게 하는 푸터의 최소 높이.
 * 마루 아래가 흰 벽으로 비어 보이던 것을 막는다 (2026-12-21, 키가 큰 화면에서 확인).
 * 목록이 화면보다 길면 푸터 아래 끝이 이미 화면 끝이거나 그 밖이라 값이 푸터 높이 이하가 되어 아무 일도 하지 않는다.
 */
@Composable
private fun rememberFooterMinHeight(listState: LazyListState): Dp {
    val density = LocalDensity.current
    val minHeightPx by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val footer = info.visibleItemsInfo.lastOrNull { it.key == "footer" }
            if (footer == null) 0 else (info.viewportEndOffset - footer.offset).coerceAtLeast(0)
        }
    }
    return with(density) { minHeightPx.toDp() }
}

/** 머리줄 아래 작은 글줄 "오늘의 습관 3 / 8 완료" (2026-12-17, 아래쪽 알약에서 옮김). 알림용이라 누르지 않는다. */
@Composable
private fun TodayProgress(state: HabitListState, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.habit_list_today_progress, state.habitsDoneToday, state.habits.size),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 24.dp, bottom = 4.dp),
    )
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
 * 선반 위의 병 하나. 위에서부터 이름 → 담은 수, 그 아래에 병.
 * 오늘 담은 병은 따뜻한 빛을 두르고 또렷하게, 아직 안 담은 병은 조금 가라앉혀 보여
 * 하루 동안 책장이 점점 밝아지게 한다 (색만으로 구분하지 않도록 "오늘" 글줄을 함께 둔다).
 */
@Composable
private fun ShelfJar(
    habit: HabitCardUi,
    pile: SettledPile?,
    art: ShelfJarArt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = habit.todayBeads > 0
    // 오늘 담았는지는 글줄 대신 병의 이름표·밝기로 보이므로, 화면 읽기에는 말로 알린다
    val todayState = if (done) {
        stringResource(R.string.habit_list_today_beads, habit.todayBeads)
    } else {
        stringResource(R.string.habit_list_today_none)
    }
    // 이름표는 병이 다 나타난 뒤에 서서히 뜬다 (2026-12-15, 병이 로딩 중일 때 체크만 먼저 보이던 것을 고침)
    // 스크롤로 화면 밖에 나갔다 돌아와도 기억해, 로딩과 서서히 나타나는 연출을 되풀이하지 않는다 (2026-12-18)
    var jarShown by rememberSaveable(habit.id, habit.jarCapacity) { mutableStateOf(false) }
    val shownBefore = remember(habit.id, habit.jarCapacity) { jarShown }
    val tagAlpha by animateFloatAsState(
        targetValue = if (done && jarShown) 1f else 0f,
        animationSpec = tween(durationMillis = TAG_FADE_MILLIS),
        label = "jarTagAlpha",
    )
    // 벽 그림자도 병이 다 나타난 뒤에 뜬다 (병보다 먼저 허공에 보이지 않게)
    val shownAlpha by animateFloatAsState(
        targetValue = if (jarShown) 1f else 0f,
        animationSpec = tween(durationMillis = TAG_FADE_MILLIS),
        label = "jarShownAlpha",
    )
    // 코스터와 벽 그림자는 눌림 영역(둥글게 잘리는 Column) 밖, 병 칸 전체 상자에 그린다: 안에 그리면 가장자리가 잘렸다
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier.jarBackdrop(art = art, shown = { shownAlpha }),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    onClickLabel = stringResource(R.string.habit_list_open),
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics { stateDescription = todayState },
        ) {
            JarCaption(habit = habit)
            ShelfJarBody(
                habit = habit,
                pile = pile,
                lit = done,
                art = art,
                tagAlpha = { tagAlpha },
                shownBefore = shownBefore,
                onShow = { jarShown = true },
            )
        }
        // 함께 채우는 병의 몫은 판자 앞에 알약으로 얹는다 (2026-12-14 시안). 눌림 영역 밖이라 병을 둘러싼 clip 에 잘리지 않는다
        habit.shared?.let { SharedCountPill(it, modifier = Modifier.offset(y = SHARED_PILL_DROP)) }
    }
}

/** 병 그림과 구슬. 오늘 담은 병만 병목에 삼끈 나비 매듭과 종이 이름표를 건다 (2026-12-10, 2026-12-16 시안). */
@Composable
private fun ShelfJarBody(
    habit: HabitCardUi,
    pile: SettledPile?,
    lit: Boolean,
    art: ShelfJarArt,
    tagAlpha: () -> Float,
    shownBefore: Boolean,
    onShow: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(SHELF_JAR_WIDTH)
            .height(SHELF_JAR_VISIBLE)
            .jarOnShelf(lit = lit, art = art, tagAlpha = tagAlpha),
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
                onShow = onShow,
                skipIntro = shownBefore,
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

/** 병 그림과 구슬이 준비되는 동안 그 자리에 보이는 로딩 병. */
@Composable
private fun ShelfJarLoading(modifier: Modifier = Modifier) {
    BitraLoadingIndicator(
        contentDescription = stringResource(R.string.habit_list_loading),
        size = SHELF_LOADING_SIZE,
        modifier = modifier,
    )
}

/**
 * 병 칸 뒤에 까는 것 (2026-12-16 시안): 왼쪽 위 빛에 오른쪽 벽으로 지는 흐린 병 그림자와 병 밑의 황마 코스터.
 * 병 칸 상자의 아래가 병 상자의 아래와 같고(BottomCenter), 병 그림의 자리는 `JarCanvas` 의 투영과 같은 계산이다:
 * 병 그림 높이 1000px 이 [SHELF_JAR_VISIBLE] − [FLOOR_GAP] 에 맞고, 그림의 밑면(980px)이 바닥선에,
 * 그림 x 320px 가 가운데에 온다.
 */
private fun Modifier.jarBackdrop(art: ShelfJarArt, shown: () -> Float): Modifier = drawBehind {
    val floor = size.height - FLOOR_GAP.toPx()
    val scale = (SHELF_JAR_VISIBLE - FLOOR_GAP).toPx() / GLASS_IMAGE_HEIGHT
    val glassLeft = size.width / 2f - GLASS_CENTER_X * scale
    val glassTop = floor - GLASS_SILL_Y * scale
    // 벽 그림자: 판자 윗면 뒤쪽 모서리 위까지만 (판자 위에 걸치지 않게)
    clipRect(bottom = floor - PlankFace.toPx() * WALL_SHADOW_CLIP) {
        drawImage(
            image = art.wallShadow,
            dstOffset = IntOffset(
                (glassLeft + WALL_SHADOW_DX.toPx()).roundToInt(),
                (glassTop - WALL_SHADOW_DY.toPx()).roundToInt(),
            ),
            dstSize = IntSize((GLASS_IMAGE_WIDTH * scale).roundToInt(), (GLASS_IMAGE_HEIGHT * scale).roundToInt()),
            alpha = WALL_SHADOW_ALPHA * shown(),
            filterQuality = FilterQuality.Medium,
        )
    }
    // 코스터: 그림 60dp × 14dp, 윗면 타원 가운데가 그림 위에서 5.5dp
    val coasterWidth = COASTER_WIDTH.toPx()
    val coasterHeight = coasterWidth * art.coaster.height / art.coaster.width
    drawImage(
        image = art.coaster,
        dstOffset = IntOffset(
            ((size.width - coasterWidth) / 2f).roundToInt(),
            (floor - coasterHeight * COASTER_CENTER).roundToInt(),
        ),
        dstSize = IntSize(coasterWidth.roundToInt(), coasterHeight.roundToInt()),
        filterQuality = FilterQuality.High,
    )
}

/**
 * 병이 코스터 위에 서 있는 느낌: 병 밑의 작은 접촉 그림자, 오늘 담은 병은 병목의 끈과 이름표.
 * 안 담은 병은 조금 어둡게 눌러 둔다.
 */
private fun Modifier.jarOnShelf(
    lit: Boolean,
    art: ShelfJarArt,
    tagAlpha: () -> Float,
): Modifier = this
    .drawBehind {
        val floor = size.height - FLOOR_GAP.toPx()
        val height = JAR_SHADOW_HEIGHT.toPx()
        drawOval(
            color = ContactShadow,
            topLeft = Offset(size.width * SHADOW_INSET, floor - height * JAR_SHADOW_LIFT),
            size = Size(size.width * (1f - SHADOW_INSET - SHADOW_INSET), height),
        )
    }
    .alpha(if (lit) 1f else DIM_ALPHA)
    .drawWithContent {
        drawContent()
        // 오늘 담은 병만 끈과 이름표를 건다. 안 담은 병은 끈도 없다 (2026-12-16 시안)
        drawJarTag(art.tag, tagAlpha())
    }

/** 머리줄(상태 바 아래 12+44+12dp) 바로 아래. */
private val OLIVE_NOTICE_TOP = 72.dp
private const val SETTLED_CAPACITY = 100
private const val TAG_FADE_MILLIS = 300
private val SHELF_LOADING_SIZE = 30.dp

/** 목록 전체를 불러오는 동안의 로딩 구슬 폭 (기본 64dp 보다 작게, 2026-12-16 요청). */
private val LIST_LOADING_SIZE = 48.dp
private val SHELF_JAR_WIDTH = 104.dp
private const val SHELF_JAR_ASPECT = 300f / 220f
private val SHELF_JAR_RISE =
    SHELF_JAR_WIDTH * SHELF_JAR_ASPECT * (JarSceneLayout.FLOOR_FRACTION - JarSceneLayout.JAR_HEIGHT_FRACTION)
private val SHELF_JAR_VISIBLE = SHELF_JAR_WIDTH * SHELF_JAR_ASPECT * JarSceneLayout.JAR_HEIGHT_FRACTION + 4.dp
private val SHARED_PILL_DROP = 17.dp
private const val SLOTS_PER_ROW = 3
private const val MIN_ROWS = 2

/** 병이 없는 빈 선반 줄의 높이: 병이 선 줄과 비슷하게 맞춘다. */
private val EMPTY_ROW_HEIGHT = 155.dp
private const val DIM_ALPHA = 0.78f
private const val SHADOW_INSET = 0.34f
private val JAR_SHADOW_HEIGHT = 6.dp
private const val JAR_SHADOW_LIFT = 0.7f

/** 병 그림의 바닥선이 병 상자 아래에서 떨어진 거리 ([SHELF_JAR_VISIBLE] 의 덧붙인 4dp). */
private val FLOOR_GAP = 4.dp
private val ContactShadow = Color(0x2E000000)

/** 코스터 그림 폭(윗면 지름은 그 90%). 병 그림 밑동보다 한 둘레 넓다. */
private val COASTER_WIDTH = 57.dp
private const val COASTER_CENTER = 5.5f / 14f

// 병 그림(jar_glass.webp, 640×1000)의 기준점 — JarCanvas 와 같은 값
private const val GLASS_IMAGE_WIDTH = 640f
private const val GLASS_IMAGE_HEIGHT = 1000f
private const val GLASS_CENTER_X = 320f
private const val GLASS_SILL_Y = 980f
private val WALL_SHADOW_DX = 11.dp
private val WALL_SHADOW_DY = 3.dp
private const val WALL_SHADOW_ALPHA = 0.09f
private const val WALL_SHADOW_CLIP = 0.55f

/** 머리줄 아이콘: 검정 대신 짙은 호두색 잉크 (2026-12-12). */
private val HeaderIconInk = Color(0xFF373029)

/** 44dp 누름 자리 가운데의 아이콘을 왼쪽 날짜 글자의 가운데 높이로 내린다. */
private val HeaderIconDrop = 9.dp
