package com.habittracker.bitra.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import android.provider.Settings
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

@Composable
internal fun OnboardingRoute(
    onOpenHabit: (String) -> Unit,
    onOpenHabitList: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenHabit by rememberUpdatedState(onOpenHabit)
    val currentOnOpenHabitList by rememberUpdatedState(onOpenHabitList)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is OnboardingSideEffect.OpenHabit -> currentOnOpenHabit(effect.habitId)
                OnboardingSideEffect.OpenHabitList -> currentOnOpenHabitList()
            }
        }
    }
    OnboardingScreen(state = state, onIntent = viewModel::onIntent)
}

@Composable
internal fun OnboardingScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = state.page > 0) { onIntent(OnboardingIntent.GoBack) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
    ) {
        // 앞으로 가면 왼쪽으로, 뒤로 가면 오른쪽으로 밀린다. 기기의 '애니메이션 끄기'는 Compose 가 알아서 따른다
        AnimatedContent(
            targetState = state.page,
            transitionSpec = { pageTransition() },
            label = "onboardingPage",
            modifier = Modifier.weight(1f),
        ) { page ->
            when (page) {
                0 -> IntroPage(
                    animation = R.raw.onboarding_bead_drop,
                    title = R.string.onboarding_bead_title,
                    body = R.string.onboarding_bead_body,
                    aspectRatio = BEAD_DROP_ASPECT,
                    modifier = Modifier.fillMaxSize(),
                )
                1 -> IntroPage(
                    animation = R.raw.onboarding_jar_to_shelf,
                    title = R.string.onboarding_jar_title,
                    body = R.string.onboarding_jar_body,
                    aspectRatio = JAR_TO_SHELF_ASPECT,
                    modifier = Modifier.fillMaxSize(),
                    overlay = { JarCountOverlay(it) },
                )
                else -> FirstHabitPage(state = state, onIntent = onIntent, modifier = Modifier.fillMaxSize())
            }
        }
        PageDots(page = state.page, modifier = Modifier.padding(vertical = 24.dp))
        BottomActions(state = state, onIntent = onIntent)
    }
}

private fun AnimatedContentTransitionScope<Int>.pageTransition() = run {
    val direction = if (targetState > initialState) {
        AnimatedContentTransitionScope.SlideDirection.Left
    } else {
        AnimatedContentTransitionScope.SlideDirection.Right
    }
    (slideIntoContainer(direction, tween(PAGE_MILLIS)) + fadeIn(tween(PAGE_MILLIS))) togetherWith
        (slideOutOfContainer(direction, tween(PAGE_MILLIS)) + fadeOut(tween(PAGE_MILLIS / 2)))
}

/** 기기에서 애니메이션을 끈 상태인지 (설정 > 개발자 옵션 / 접근성의 '애니메이션 제거'). Lottie 는 이 설정을 모른다. */
@Composable
private fun rememberAnimationsOff(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

@Composable
private fun IntroPage(
    @RawRes animation: Int,
    @StringRes title: Int,
    @StringRes body: Int,
    aspectRatio: Float,
    modifier: Modifier = Modifier,
    overlay: @Composable (progress: () -> Float) -> Unit = {},
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(animation))
    val animationsOff = rememberAnimationsOff()
    val playing by animateLottieCompositionAsState(
        composition,
        iterations = LottieConstants.IterateForever,
        isPlaying = !animationsOff,
    )
    // 애니메이션을 끈 사람에게는 반복하지 않고 끝난 장면(구슬이 담긴 병)을 한 장으로 보여 준다
    // 값을 읽는 일은 그릴 때까지 미룬다 (매 프레임 리컴포지션하지 않게, CMP-03)
    val progress: () -> Float = { if (animationsOff) STILL_PROGRESS else playing }
    Column(modifier = modifier) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            // 숫자 겹침이 애니메이션 좌표와 맞도록 그림과 같은 비율의 상자 안에 둔다
            Box(modifier = Modifier.fillMaxHeight().aspectRatio(aspectRatio, matchHeightConstraintsFirst = true)) {
                LottieAnimation(composition = composition, progress = progress, modifier = Modifier.fillMaxSize())
                overlay(progress)
            }
        }
        Text(text = stringResource(title), style = MaterialTheme.typography.headlineMedium)
        Text(
            text = stringResource(body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun PageDots(page: Int, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.onboarding_page_indicator, page + 1, OnboardingState.PAGE_COUNT)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = modifier.fillMaxWidth().semantics {
            contentDescription = description
            // 장이 바뀌면 "2 / 3" 을 바로 읽어 준다
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        repeat(OnboardingState.PAGE_COUNT) { index ->
            val current = index == page
            Box(
                modifier = Modifier
                    .height(DOT)
                    .width(if (current) DOT_ACTIVE else DOT)
                    .background(
                        color = if (current) DotActive else DotIdle,
                        shape = RoundedCornerShape(DOT / 2),
                    ),
            )
        }
    }
}

@Composable
private fun BottomActions(state: OnboardingState, onIntent: (OnboardingIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (state.isFirstHabitPage) {
            BitraButton(
                text = stringResource(R.string.onboarding_start),
                onClick = { onIntent(OnboardingIntent.StartJar) },
                enabled = state.canStart,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.onboarding_local_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                textAlign = TextAlign.Center,
            )
        } else {
            // 무게가 비슷한 짧은 두 행동: 가로 투버튼 (보조 왼쪽, 주 오른쪽)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BitraSecondaryButton(
                    text = stringResource(R.string.onboarding_skip),
                    onClick = { onIntent(OnboardingIntent.Skip) },
                    modifier = Modifier.weight(1f),
                )
                BitraButton(
                    text = stringResource(R.string.onboarding_next),
                    onClick = { onIntent(OnboardingIntent.Next) },
                    modifier = Modifier.weight(1f),
                )
            }
            // 마지막 장의 안내 글줄만큼 비워 둬, 장이 바뀔 때 아래 영역 높이가 달라져 위쪽이 출렁이지 않게 한다
            Spacer(modifier = Modifier.height(NOTE_AREA))
        }
    }
}

private const val PAGE_MILLIS = 320
private const val STILL_PROGRESS = 1f
// 안내 글줄 하나: 위 간격 12dp + labelMedium 줄 높이 16dp
private val NOTE_AREA = 28.dp
private val DOT = 6.dp
private val DOT_ACTIVE = 20.dp
private val DotActive = Color(0xFFB39276)
private val DotIdle = Color(0xFFF0DDCC)

// res/raw 의 Lottie 크기 (scripts 없이 시안 캔버스에서 만든 그림: 220×300, 320×400)
private const val BEAD_DROP_ASPECT = 220f / 300f
private const val JAR_TO_SHELF_ASPECT = 320f / 400f

@Preview
@Composable
internal fun OnboardingScreenPreview() {
    HabitTrackerTheme {
        OnboardingScreen(state = OnboardingState(page = 2, habitName = "Read 10 pages"), onIntent = {})
    }
}
