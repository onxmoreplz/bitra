package com.habittracker.bitra.feature.hourglass

import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.NotificationPermissionGate
import com.habittracker.bitra.core.designsystem.component.needsNotificationPermission
import com.habittracker.bitra.core.model.HourglassRun
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
internal fun HourglassRoute(onBack: () -> Unit, viewModel: HourglassViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var asking by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                HourglassSideEffect.AskForNotifications -> if (context.needsNotificationPermission()) {
                    // 유리가 도는 것을 창이 가리지 않게 다 돈 뒤에 묻는다
                    delay(ASK_AFTER_MILLIS)
                    asking = true
                }
            }
        }
    }
    // 흐르는 동안에는 알림이 남은 시간을 보이고 끝을 알린다. 휴대폰을 다시 켠 뒤에 열어도 여기서 이어진다
    LaunchedEffect(state.phase, state.turnedAt) {
        if (state.phase == HourglassPhase.Running) HourglassService.start(context)
    }
    DisposableEffect(context) { onDispose { HourglassNotifier.clearFinished(context) } }
    HourglassScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
    NotificationPermissionGate(
        asking = asking,
        onResult = { granted ->
            asking = false
            viewModel.onIntent(HourglassIntent.AnswerNotifications)
            // 이미 흐르고 있다: 허락한 순간부터 진행 알림을 보인다
            if (granted) HourglassService.start(context)
        },
    )
}

/**
 * 모래시계 (2026-12-27 시안): 화면을 위아래로 밀어 모래를 담고, 뒤집으면 그만큼의 시간 동안 떨어진다.
 * [loadedAtOnce] 는 프리뷰와 캡처 테스트에서만 켠다 ([rememberStillArt]).
 */
@Composable
internal fun HourglassScreen(
    state: HourglassState,
    onIntent: (HourglassIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    loadedAtOnce: Boolean = false,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current.density
        val scene = remember(constraints, density) {
            StillScene(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), density)
        }
        val art by rememberStillArt(wide = scene.wide, blocking = loadedAtOnce)
        val motion = rememberStageMotion(state)
        val running = state.phase == HourglassPhase.Running
        val quiet = rememberQuiet(running)
        val breath = rememberBreath(running)
        val fading = Modifier.graphicsLayer { alpha = quiet.words.value }
        HourglassStage(scene = scene, art = art, motion = motion, breath = breath, running = running)
        if (!running) {
            // 유리 위에서 밀기 시작해도 모래가 담기도록 유리를 미는 자리 안에 둔다
            PouringArea(state = state, onIntent = onIntent) {
                TurningGlass(scene = scene, onTurn = { onIntent(HourglassIntent.TurnOver) })
            }
        }
        BreathWords(breath = breath, scene = scene)
        SandLabels(state = state, scene = scene, motion = motion, modifier = fading)
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.hourglass_back),
            onClick = onBack,
            modifier = fading.statusBarsPadding().padding(start = 10.dp, top = 6.dp),
        )
        Crossfade(
            targetState = state.phase,
            label = "engraving",
            modifier = fading.layout { measurable, limits ->
                val placeable = measurable.measure(limits.copy(minWidth = 0, minHeight = 0))
                layout(placeable.width, placeable.height) {
                    placeable.place(
                        (scene.engraving.x - placeable.width / 2f).roundToInt(),
                        (scene.engraving.y - placeable.height / 2f).roundToInt(),
                    )
                }
            },
        ) { phase ->
            EngravedButton(
                text = stringResource(phase.engraving),
                scene = scene,
                onClick = {
                    onIntent(if (phase == HourglassPhase.Running) HourglassIntent.Stop else HourglassIntent.TurnOver)
                },
            )
        }
        if (quiet.hushed) Hush(onTouch = quiet::wake)
    }
}

@get:StringRes
private val HourglassPhase.engraving: Int
    get() = when (this) {
        HourglassPhase.Setting -> R.string.hourglass_turn
        HourglassPhase.Running -> R.string.hourglass_stop
        HourglassPhase.Done -> R.string.hourglass_again
    }

/** 화면 어디서든 위로 밀면 모래가 늘고 아래로 밀면 준다. 1분마다 톡 하고 울린다. */
@Composable
private fun PouringArea(
    state: HourglassState,
    onIntent: (HourglassIntent) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val current by rememberUpdatedState(state)
    val currentOnIntent by rememberUpdatedState(onIntent)
    val label = stringResource(R.string.hourglass_sand)
    val spoken = pluralStringResource(R.plurals.hourglass_minutes_spoken, state.minutes, state.minutes)
    val range = HourglassRun.MIN_MINUTES.toFloat()..HourglassRun.MAX_MINUTES.toFloat()
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var poured = 0f
                detectVerticalDragGestures(onDragStart = { poured = current.minutes.toFloat() }) { change, dragged ->
                    change.consume()
                    poured = (poured - dragged / DragPerMinute.toPx()).coerceIn(range)
                    val minutes = poured.roundToInt()
                    if (minutes != current.minutes || current.phase == HourglassPhase.Done) {
                        if (current.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        currentOnIntent(HourglassIntent.PourSand(minutes))
                    }
                }
            }
            .semantics {
                contentDescription = label
                stateDescription = spoken
                progressBarRangeInfo = ProgressBarRangeInfo(state.minutes.toFloat(), range)
                setProgress { value ->
                    currentOnIntent(HourglassIntent.PourSand(value.roundToInt()))
                    true
                }
            },
    ) { content() }
}

/** 모래시계를 직접 눌러도 뒤집힌다. 화면을 읽어 주는 사람에게는 아래 글자 버튼 하나면 되므로 겹쳐 알리지 않는다. */
@Composable
private fun TurningGlass(scene: StillScene, onTurn: () -> Unit, modifier: Modifier = Modifier) {
    val half = GlassShape.RADIUS * scene.cm
    val top = scene.y(GlassShape.HEIGHT)
    val size = with(LocalDensity.current) { (half * 2).toDp() to (scene.y(0f) - top).toDp() }
    Box(
        modifier = modifier
            .offset { IntOffset((scene.centreX - half).roundToInt(), top.roundToInt()) }
            .size(size.first, size.second)
            .clearAndSetSemantics {}
            .clickable(interactionSource = null, indication = null, onClick = onTurn),
    )
}

/** 글자가 물러난 동안 화면을 덮는다. 첫 손길은 글자를 다시 부르기만 한다: 안 보이는 "멈추기"가 눌리지 않게. */
@Composable
private fun Hush(onTouch: () -> Unit, modifier: Modifier = Modifier) {
    val currentOnTouch by rememberUpdatedState(onTouch)
    Box(modifier = modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onPress = { currentOnTouch() }) })
}

/** 이만큼 밀 때마다 1분이 바뀐다. */
private val DragPerMinute = 5.dp
private const val ASK_AFTER_MILLIS = 1_600L
