package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import androidx.compose.ui.semantics.contentDescription
import com.habittracker.bitra.core.designsystem.component.BitraAlertDialog
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.NotificationPermissionGate
import com.habittracker.bitra.core.designsystem.component.needsNotificationPermission
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import com.habittracker.bitra.core.model.BeadColor
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import android.text.format.DateFormat
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.jarscene.JarScene
import com.habittracker.bitra.core.jarscene.JarSceneState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun HabitDetailRoute(
    onBack: () -> Unit,
    /** 떠나며 생긴 개인 병을 이 화면 대신 연다. */
    onOpenHabit: (String) -> Unit,
    onRequireUpgrade: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // 자정을 넘기고 돌아왔을 때 "오늘" 이 어제로 남지 않게 한다
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onIntent(HabitDetailIntent.AppResumed) }

    // 되살린 옛 메모 조각도 잠시 보였다가 사라진다
    LaunchedEffect(state.resurfaced) {
        if (state.resurfaced != null) {
            delay(UNDO_VISIBLE_MILLIS)
            viewModel.onIntent(HabitDetailResurfaceIntent.DismissResurfaced)
        }
    }

    // 상대 구슬 도착 안내도 잠시 보였다가 사라진다. 그 사이 더 오면 수가 늘고 시간이 다시 흐른다
    LaunchedEffect(state.arrival) {
        if (state.arrival != null) {
            delay(UNDO_VISIBLE_MILLIS)
            viewModel.onIntent(HabitDetailSharedIntent.DismissArrival)
        }
    }

    val context = LocalContext.current
    SideEffects(viewModel.sideEffect, onBack = onBack, onOpenHabit = onOpenHabit, onRequireUpgrade = onRequireUpgrade)

    // 알림을 켤 때 권한이 없으면 안내 → 권한 창을 거친 뒤에만 켠다
    var askingNotifications by remember { mutableStateOf(false) }
    val onIntent: (HabitDetailIntent) -> Unit = { intent ->
        val needsPermission = intent is HabitDetailIntent.TurnEditReminder && intent.on &&
            context.needsNotificationPermission()
        if (needsPermission) askingNotifications = true else viewModel.onIntent(intent)
    }
    Box(modifier = modifier) {
        HabitDetailScreen(state = state, onIntent = onIntent, onBack = onBack)
        NotificationPermissionGate(
            asking = askingNotifications,
            onResult = { granted ->
                askingNotifications = false
                if (granted) viewModel.onIntent(HabitDetailIntent.TurnEditReminder(true))
            },
        )
    }
}

@Composable
private fun SideEffects(
    effects: Flow<HabitDetailSideEffect>,
    onBack: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onRequireUpgrade: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnOpenHabit by rememberUpdatedState(onOpenHabit)
    val currentOnRequireUpgrade by rememberUpdatedState(onRequireUpgrade)
    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                HabitDetailSideEffect.HabitDeleted -> currentOnBack()
                HabitDetailSideEffect.RequireUpgrade -> currentOnRequireUpgrade()
                is HabitDetailSideEffect.ShareInvite -> context.shareInvite(effect)
                is HabitDetailSideEffect.LeftJar ->
                    effect.personalHabitId?.let { currentOnOpenHabit(it) } ?: currentOnBack()
            }
        }
    }
}

/** 상세 화면 바탕: 따뜻한 아이보리. */
private val Ivory = Color(0xFFFFFFFF)

/** 아래 영역 바탕. 2026-12-15 시안부터 둥근 시트가 아니라 벽과 이어지고 가는 선으로만 나눈다. */
private val SheetColor = Color.White

@Composable
internal fun HabitDetailScreen(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 봉인한 병이 내려앉을 선반 자리 (화면 좌표). 선반이 그려질 때 재고, 연출이 그리기 단계에서만 읽는다
    var shelfSlot by remember { mutableStateOf<Offset?>(null) }
    // 3D 장면은 투명하게 지워지므로 그 뒤를 화면 바탕색으로 칠한다 (안 칠하면 창 기본 배경 #FAFAFA 가 비친다)
    Box(modifier = modifier.fillMaxSize().background(Ivory)) {
        // 벽과 선반 배경. 봉인 연출에서 병만 움직이도록 장면 밖에 둔다
        DetailWall(Modifier.padding(top = sceneTop()).fillMaxWidth().height(SCENE_HEIGHT))
        SceneWithLoading(
            state = state,
            onIntent = onIntent,
            shelfSlot = { shelfSlot },
            // 봉인하며 선반(시트) 쪽으로 내려가는 동안은 시트 위에 그린다 (zIndex는 형제끼리만 통한다)
            modifier = Modifier.padding(top = sceneTop()).zIndex(if (state.isSealing) 1f else 0f),
        )
        SceneTopBar(state = state, onIntent = onIntent, onBack = onBack)
        Surface(
            color = SheetColor,
            // 아래 영역이 장면 아래쪽을 살짝 덮고 화면 끝까지 차도록 위쪽 여백으로 위치를 잡는다
            modifier = Modifier
                .fillMaxSize()
                .padding(top = sceneTop() + SCENE_HEIGHT - SHEET_OVERLAP),
        ) {
            when {
                // 불러오는 동안은 위쪽 병 자리에 로딩 병을 띄우고 시트는 비워 둔다
                state.isLoading -> Unit
                // 병을 찾을 수 없으면 아래 얼럿이 안내하고 돌아가게 한다
                state.isMissing -> Unit
                else -> HabitSheet(state = state, onIntent = onIntent, onShelfSlotPlace = { shelfSlot = it })
            }
        }
        if (state.isMissing) {
            // 위젯·알림에서 지워진 병으로 들어온 경우 (2026-12-10): 막다른 화면 대신 안내하고 이전(메인)으로 보낸다
            BitraAlertDialog(
                title = stringResource(R.string.habit_detail_missing),
                message = stringResource(R.string.habit_detail_missing_body),
                confirmText = stringResource(R.string.habit_detail_missing_back),
                onConfirm = onBack,
            )
        }
        state.noteEditor?.let { form -> BeadNoteSheet(form = form, onIntent = onIntent) }
        state.openShelfJar?.let { FortuneSlipsSheet(state = state, jarIndex = it, onIntent = onIntent) }
        state.invite?.let { sheet -> InviteSheetView(sheet = sheet, onIntent = onIntent) }
        LeaveJarDialog(state = state, onIntent = onIntent)
        if (state.confirmingDelete) {
            DeleteHabitDialog(title = state.title, onIntent = onIntent)
        }
        if (state.boardYear != null) {
            YearBoardOverlay(
                state = state,
                beadDays = remember(state.beadsByDay) { BeadDays(state.beadsByDay.keys) },
                onIntent = onIntent,
                // 봉인 중인 장면(zIndex 1)보다도 위에
                modifier = Modifier.zIndex(2f),
            )
        }
        EditHabitOverlay(state = state, onIntent = onIntent, modifier = Modifier.zIndex(2f))
    }
}

/**
 * 3D 병 장면과 그 자리의 로딩 병. 데이터를 불러오는 동안과 장면이 첫 프레임을 그리기 전까지
 * 같은 로딩 병 하나를 이어서 보여주고, 장면이 나타나면 둘을 겹쳐 바꾼다.
 */
@Composable
private fun SceneWithLoading(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    shelfSlot: () -> Offset?,
    modifier: Modifier = Modifier,
) {
    // 3D 장면이 첫 프레임을 그렸는지. 그 전까지 장면은 투명하고 로딩 병이 자리를 지킨다
    var sceneReady by remember { mutableStateOf(false) }
    val sceneAlpha by animateFloatAsState(
        targetValue = if (sceneReady) 1f else 0f,
        animationSpec = tween(SCENE_FADE_MILLIS),
        label = "sceneFadeIn",
    )
    Box(modifier = modifier.fillMaxWidth()) {
        // 처음 그릴 때의 구슬 수로 미리 쌓으므로, 데이터가 오기 전에는 장면을 만들지 않는다
        if (!state.isLoading && !state.isMissing) {
            JarSceneArea(
                state = state,
                onIntent = onIntent,
                shelfSlot = shelfSlot,
                onFirstFrame = { sceneReady = true },
                modifier = Modifier.graphicsLayer { alpha = sceneAlpha },
            )
        }
        // 데이터를 불러오는 동안과 3D 장면이 준비되는 동안을 한 로딩 병으로 이어서 보여준다 (중간에 다시 그려지지 않음).
        // 장면이 나타나면 로딩 병은 그만큼 천천히 사라져 둘이 겹쳐 바뀐다
        AnimatedVisibility(
            visible = !state.isMissing && !sceneReady,
            enter = EnterTransition.None,
            exit = fadeOut(tween(SCENE_FADE_MILLIS)),
        ) {
            BitraLoadingIndicator(
                contentDescription = stringResource(R.string.habit_detail_loading),
                size = LOADING_JAR_WIDTH,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SCENE_HEIGHT - SHEET_OVERLAP),
            )
        }
    }
}

@Composable
private fun JarSceneArea(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    shelfSlot: () -> Offset?,
    onFirstFrame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SealingBox(
        isSealing = state.isSealing,
        shelfSlot = shelfSlot,
        onFinish = { onIntent(HabitDetailIntent.SealingFinished) },
        modifier = modifier
            .fillMaxWidth()
            .height(SCENE_HEIGHT),
    ) {
        val beads = state.beadsInJar
        val suffixes = stringArrayResource(R.array.habit_detail_ordinal_suffixes)
        JarScene(
            state = JarSceneState(
                beadCount = state.beadsInJar,
                beadColors = state.jarBeadColors,
                beadCapacity = state.jarSize.beads,
                sealed = state.isSealing,
                restingPositions = state.jarDrops.map { it.restingPosition },
                soundsEnabled = state.feedback.soundsEnabled,
                hapticsEnabled = state.feedback.hapticsEnabled,
                // 병 오른쪽 지시선 옆 글줄과 방금 담은 구슬의 빛 (2026-12-18 시안). 봉인하는 동안은 뺀다
                calloutLabel = stringResource(
                    R.string.habit_detail_callout,
                    "$beads${suffixes[ordinalSuffixIndex(beads)]}",
                ).takeIf { beads > 0 && !state.isSealing },
                highlightLatest = true,
            ),
            calloutStyle = MaterialTheme.typography.bodySmall.copy(fontSize = CALLOUT_TEXT_SIZE),
            onPileSettle = { onIntent(HabitDetailIntent.PileSettled(it)) },
            onFirstFrame = onFirstFrame,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** 오늘 날짜 (영어 "December 9 Wednesday", 한국어 "12월 9일 수요일"). */
@Composable
private fun TopBarDate(visible: Boolean, today: LocalDate?, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DATE_SKELETON), locale)
    }
    if (visible && today != null) {
        Text(
            text = today.format(format),
            style = MaterialTheme.typography.titleMedium,
            color = DateInk,
            modifier = modifier,
        )
    }
}

private const val DATE_SKELETON = "MMMMdEEEE"

/** 장면 위쪽 줄: 뒤로, 담기 알림, ⋯ 메뉴. 상태 바 뒤로는 창가 사진이 보인다. */
@Composable
private fun SceneTopBar(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        BackButton(onBack = onBack)
        ResurfacedNoteSlip(
            note = state.resurfaced,
            ordinal = state.drops.indexOfFirst { it.id == state.resurfaced?.beadId } + 1,
            onOpen = { onIntent(HabitDetailResurfaceIntent.OpenResurfacedDay) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = RESURFACED_TOP_PADDING),
        )
        // 가운데에는 오늘 날짜만 차분하게 둔다. 담기·도착 안내는 날짜 아래에 뜨므로 날짜는 늘 보인다 (2026-12-14)
        TopBarDate(
            visible = true,
            today = state.today,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = DATE_TOP_PADDING),
        )
        // 구슬을 담은 직후 날짜 아래에서 위→아래로 내려오는 스낵바 (2026-12-21)
        BeadAddedSnackbar(
            visible = state.showUndo && state.beadsInJar > 0 && !state.isSealing && !state.isMissing,
            color = state.jarBeadColors.lastOrNull() ?: BeadColor.WOOD,
            onAddNote = { onIntent(HabitDetailNoteIntent.AddNoteToLastBead) },
            onUndo = { onIntent(HabitDetailIntent.UndoLastBead) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = TOAST_TOP_PADDING),
        )
        // 스낵바가 떠 있으면 상대 도착 안내는 그 아래로 내린다
        PartnerArrivalToast(
            arrival = state.arrival,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = if (state.showUndo) TOAST_TOP_PADDING + SNACKBAR_STACK_OFFSET else TOAST_TOP_PADDING),
        )
        if (!state.isLoading && !state.isMissing) {
            HabitMenu(
                shared = state.shared != null,
                canInvite = state.shared?.hasOpenSeat == true,
                onIntent = onIntent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 20.dp, top = 8.dp),
            )
        }
    }
}

@Composable
private fun BackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BitraIconButton(
        icon = BitraIcon.Back,
        contentDescription = stringResource(R.string.habit_detail_back_description),
        onClick = onBack,
        // 장면은 상태 바 뒤까지 꽉 채우고, 버튼만 상태 바 아래로 내린다
        modifier = modifier
            .statusBarsPadding()
            .padding(start = 4.dp, top = 8.dp),
    )
}




private val DATE_TOP_PADDING = 20.dp

/** 스낵바 높이(약 48)와 간격. 도착 안내가 스낵바 아래로 내려가는 거리. */
private val SNACKBAR_STACK_OFFSET = 56.dp

/** 담기·도착 안내가 상태 바 아래에서 떨어지는 거리 (2026-12-14, 12dp → 28dp: 너무 붙어 보임) */
/** 날짜 줄(위 20dp + 글줄 약 24dp) 아래로 띄운다. */
private val TOAST_TOP_PADDING = 60.dp

/** 담기 안내(위 [TOAST_TOP_PADDING]) 바로 아래. */
private val RESURFACED_TOP_PADDING = 112.dp
private val DateInk = Color(0xFF2D2926)
private const val UNDO_VISIBLE_MILLIS = 4_000L
// 선반을 시트에 넣으려고 560 → 500 (2026-12-03)
private val SCENE_HEIGHT = 500.dp
private val CALLOUT_TEXT_SIZE = 11.sp

/** 기준 상태 바 높이. 장면(병·벽·선반)과 시트의 자리는 이 높이에 맞춰 정했다. */
private val BASE_STATUS_BAR = 24.dp
private val MAX_SCENE_TOP = 32.dp

/**
 * 장면을 내리는 거리: 상태 바가 기준보다 높은 만큼. 날짜 줄이 상태 바 아래에 놓여 같이 내려가므로, 병도 그만큼 내려야 둘 사이가 그대로다.
 * 장면 높이를 늘리면 병도 비율대로 커져 간격이 거의 벌어지지 않는다 (2026-12-22, 에뮬레이터 Android 16 에서 확인).
 */
@Composable
private fun sceneTop(): Dp {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    return (statusBar - BASE_STATUS_BAR).coerceIn(0.dp, MAX_SCENE_TOP)
}

private val SHEET_OVERLAP = 64.dp
private val LOADING_JAR_WIDTH = 72.dp
private const val SCENE_FADE_MILLIS = 300


@Preview
@Composable
internal fun HabitDetailScreenPreview() {
    HabitTrackerTheme {
        HabitDetailScreen(
            state = HabitDetailState(
                isLoading = false,
                title = "Morning stretch",
                subtitle = "Ten minutes to wake up",
                startDate = LocalDate.of(2026, 10, 20),
                today = LocalDate.of(2026, 12, 1),
                totalBeads = 135,
                todayBeads = 3,
                showUndo = false,
            ),
            onIntent = {},
            onBack = {},
        )
    }
}
