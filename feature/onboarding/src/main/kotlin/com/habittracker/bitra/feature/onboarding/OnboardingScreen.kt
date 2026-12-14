package com.habittracker.bitra.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

@Composable
internal fun OnboardingRoute(
    onOpenHabitList: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenHabitList by rememberUpdatedState(onOpenHabitList)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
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
    // 2장의 가득 찬 병 위치는 1장을 보는 동안 미리 계산해 둔다
    val pile = rememberJarPile()
    val jarGate = rememberJarGate(onNext = { onIntent(OnboardingIntent.Next) })
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(top = 8.dp, bottom = 12.dp),
    ) {
        // 세 장을 모두 미리 그려 두고 옆으로 밀기만 한다. 장면이 새로 만들어지는 비용이 전환 중에 들지 않아 끊기지 않는다.
        // 연출은 장이 멈춘 뒤에만 시작한다 (active). 기기의 '애니메이션 끄기'는 animateScrollToPage 가 따른다
        val pagerState = rememberPagerState(initialPage = state.page) { OnboardingState.PAGE_COUNT }
        LaunchedEffect(state.page) {
            pagerState.animateScrollToPage(state.page, animationSpec = tween(PAGE_MILLIS, easing = FastOutSlowInEasing))
        }
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            beyondViewportPageCount = OnboardingState.PAGE_COUNT,
            modifier = Modifier.weight(1f),
        ) { page ->
            val active = pagerState.settledPage == page && !pagerState.isScrollInProgress
            when (page) {
                0 -> IntroPage(
                    title = R.string.onboarding_bead_title,
                    body = R.string.onboarding_bead_body,
                    modifier = PageModifier,
                ) { BeadDropScene(animationsOff = rememberAnimationsOff(), active = active) }
                1 -> IntroPage(
                    title = R.string.onboarding_jar_title,
                    body = R.string.onboarding_jar_body,
                    modifier = PageModifier,
                ) {
                    JarToShelfScene(
                        animationsOff = rememberAnimationsOff(),
                        pile = pile,
                        active = active,
                        onReady = jarGate::open,
                    )
                }
                else -> FirstHabitPage(state = state, onIntent = onIntent, modifier = PageModifier)
            }
        }
        PageDots(page = state.page, modifier = Modifier.padding(top = 12.dp, bottom = 16.dp))
        BottomActions(
            state = state,
            onIntent = { if (it == OnboardingIntent.Next && state.page == 0) jarGate.next() else onIntent(it) },
            modifier = Modifier.padding(horizontal = PAGE_SIDE),
        )
    }
}

/**
 * 2장의 병이 다 그려지기 전에 넘기면 선반의 병이 깜빡이며 생긴다. 1장의 "다음"은 병이 준비된 뒤에 넘긴다.
 * 준비 신호가 오지 않아도 화면에 갇히지 않게 [JAR_WAIT_MILLIS] 가 지나면 그냥 넘어간다.
 */
private class JarGate {
    private var ready by mutableStateOf(false)
    var nextRequested by mutableStateOf(false)
        private set

    fun open() {
        ready = true
    }

    fun next() {
        nextRequested = true
    }

    suspend fun pass(onNext: () -> Unit) {
        withTimeoutOrNull(JAR_WAIT_MILLIS) { snapshotFlow { ready }.first { it } }
        onNext()
        nextRequested = false
    }
}

@Composable
private fun rememberJarGate(onNext: () -> Unit): JarGate {
    val gate = remember { JarGate() }
    val currentOnNext by rememberUpdatedState(onNext)
    LaunchedEffect(gate.nextRequested) {
        if (gate.nextRequested) gate.pass { currentOnNext() }
    }
    return gate
}

/** 기기에서 애니메이션을 끈 상태인지 (설정 > 개발자 옵션 / 접근성의 '애니메이션 제거'). 구슬 연출은 이 설정을 모른다. */
@Composable
internal fun rememberAnimationsOff(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

@Composable
private fun IntroPage(
    @StringRes title: Int,
    @StringRes body: Int,
    modifier: Modifier = Modifier,
    scene: @Composable () -> Unit,
) {
    Column(modifier = modifier) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) { scene() }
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
    // 모든 장에 버튼은 하나: 마지막 장만 "시작", 나머지는 "다음"
    if (state.isFirstHabitPage) {
        BitraButton(
            text = stringResource(R.string.onboarding_start),
            onClick = { onIntent(OnboardingIntent.StartJar) },
            enabled = state.canStart,
            modifier = modifier.fillMaxWidth(),
        )
    } else {
        BitraButton(
            text = stringResource(R.string.onboarding_next),
            onClick = { onIntent(OnboardingIntent.Next) },
            modifier = modifier.fillMaxWidth(),
        )
    }
}

/** 좌우 여백은 장 안에 둔다: 판이 화면 끝까지 닿아야 옆 장의 뒤로 가기 화살표(왼쪽으로 당겨 그림)가 이 장에 비치지 않는다. */
private val PAGE_SIDE = 24.dp
private val PageModifier = Modifier.fillMaxSize().padding(horizontal = PAGE_SIDE)

private const val PAGE_MILLIS = 520
private const val JAR_WAIT_MILLIS = 3_000L
private val DOT = 6.dp
private val DOT_ACTIVE = 20.dp
private val DotActive = Color(0xFFB39276)
private val DotIdle = Color(0xFFF0DDCC)

@Preview
@Composable
internal fun OnboardingScreenPreview() {
    HabitTrackerTheme {
        OnboardingScreen(state = OnboardingState(page = 2, habitName = "Read 10 pages"), onIntent = {})
    }
}
