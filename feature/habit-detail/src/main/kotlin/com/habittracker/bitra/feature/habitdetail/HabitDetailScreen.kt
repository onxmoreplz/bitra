package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import androidx.compose.ui.semantics.contentDescription
import com.habittracker.bitra.core.designsystem.component.BitraAlertDialog
import com.habittracker.bitra.core.designsystem.component.NotificationPermissionGate
import com.habittracker.bitra.core.designsystem.component.needsNotificationPermission
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.JarSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import android.text.format.DateFormat
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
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

@Composable
internal fun HabitDetailScreen(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Color.White)) {
        // 햇살 드는 벽 앞의 오크 콘솔 한 채: 상판의 병·접시, 서랍의 이름, 열린 칸의 완성 병
        DetailStage(state = state, onIntent = onIntent)
        SceneTopBar(state = state, onIntent = onIntent, onBack = onBack)
        if (state.isMissing) {
            // 위젯·알림에서 지워진 병으로 들어온 경우 (2026-12-10): 막다른 화면 대신 안내하고 이전(메인)으로 보낸다
            BitraAlertDialog(
                title = stringResource(R.string.habit_detail_missing),
                message = stringResource(R.string.habit_detail_missing_body),
                confirmText = stringResource(R.string.habit_detail_missing_back),
                onConfirm = onBack,
            )
        }
        val notedBead = state.notedBead
        state.noteEditor?.let { form ->
            if (notedBead != null) BeadNoteSheet(form = form, bead = notedBead, onIntent = onIntent)
        }
        state.openShelfJar?.let { FortuneSlipsSheet(state = state, jarIndex = it, onIntent = onIntent) }
        state.invite?.let { sheet -> InviteSheetView(sheet = sheet, onIntent = onIntent) }
        LeaveJarDialog(state = state, onIntent = onIntent)
        if (state.confirmingDelete) {
            DeleteHabitDialog(title = state.title, onIntent = onIntent)
        }
        HistoryOverlay(state = state, onIntent = onIntent, modifier = Modifier.zIndex(2f))
        EditHabitOverlay(state = state, onIntent = onIntent, modifier = Modifier.zIndex(2f))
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
            color = state.resurfacedColor,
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
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .height(DATE_ROW_HEIGHT)
                .wrapContentHeight(),
        )
        // 구슬을 담은 직후 날짜 아래에서 위→아래로 내려오는 스낵바 (2026-12-21)
        BeadAddedSnackbar(
            visible = state.showUndo && state.beadsInJar > 0 && !state.isSealing && !state.isMissing,
            color = state.jarBeadColors.lastOrNull() ?: BeadColor.WOOD,
            onAddNote = { onIntent(HabitDetailNoteIntent.AddNoteToLastBead) },
            onUndo = { onIntent(HabitDetailIntent.UndoLastBead) },
            onDismiss = { onIntent(HabitDetailIntent.DismissUndo) },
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
                    .padding(end = 20.dp, top = 6.dp),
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
            .padding(start = 10.dp, top = 6.dp),
    )
}


/** 다른 화면의 머리줄과 같은 높이. 날짜는 그 가운데에 온다 (2026-12-27). */
private val DATE_ROW_HEIGHT = 56.dp

/** 스낵바 높이(약 48)와 간격. 도착 안내가 스낵바 아래로 내려가는 거리. */
private val SNACKBAR_STACK_OFFSET = 56.dp

/** 담기·도착 안내가 상태 바 아래에서 떨어지는 거리 (2026-12-14, 12dp → 28dp: 너무 붙어 보임) */
/** 날짜 줄([DATE_ROW_HEIGHT]) 아래로 띄운다. */
private val TOAST_TOP_PADDING = 60.dp

/** 담기 안내(위 [TOAST_TOP_PADDING]) 바로 아래. */
private val RESURFACED_TOP_PADDING = 112.dp
private val DateInk = Color(0xFF2D2926)
private const val UNDO_VISIBLE_MILLIS = 4_000L

@Preview
@Composable
internal fun HabitDetailScreenPreview() = DetailCase(PreviewDetail)

/** 30알 병에 하루 10알: 병이 낮아지고 접시가 넓어진다. 아래 칸은 아직 비어 있다. */
@Preview
@Composable
internal fun HabitDetailSmallJarPreview() = DetailCase(
    PreviewDetail.copy(jarSize = JarSize.SMALL, totalBeads = 17, todayBeads = 1, dailyLimit = DailyLimits.FALLBACK),
)

/** 14알 병이 가득 찼고 오늘 몫도 다 담았다: 접시가 비고 버튼은 "뚜껑 닫기" 가 된다. */
@Preview
@Composable
internal fun HabitDetailTinyJarFullPreview() = DetailCase(
    PreviewDetail.copy(jarSize = JarSize.TINY, beadStyle = BeadStyle.WOOD, totalBeads = 42, todayBeads = 3),
)

@Composable
private fun DetailCase(state: HabitDetailState) {
    HabitTrackerTheme { HabitDetailScreen(state = state, onIntent = {}, onBack = {}) }
}

private val PreviewDetail = HabitDetailState(
    isLoading = false,
    title = "Morning stretch",
    subtitle = "Ten minutes to wake up",
    startDate = LocalDate.of(2026, 10, 20),
    today = LocalDate.of(2026, 12, 1),
    totalBeads = 534,
    todayBeads = 1,
    dailyLimit = 3,
    showUndo = false,
)
