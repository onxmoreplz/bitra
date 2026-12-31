package com.habittracker.bitra.feature.onboarding

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.ButtonBottomGap
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DaylightTheme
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
    // 첫 안내의 그림은 모두 흰 벽이라 밤에도 낮으로 둔다
    DaylightTheme { OnboardingScreen(state = state, onIntent = viewModel::onIntent) }
    NightSystemBars(night = false)
}

@Composable
internal fun OnboardingScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = state.page > 0) { onIntent(OnboardingIntent.GoBack) }
    // 2장의 가득 찬 병 위치는 1장을 보는 동안 미리 계산해 두고, 2장도 화면 밖에서 미리 그려 둔다(beyondViewportPageCount).
    // "다음"은 기다리지 않고 바로 넘긴다 (2026-12-16 요청). 계산이 아직 안 끝났으면 2장의 병은 준비되는 대로 서서히 나타난다
    val pile = rememberJarPile()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(bottom = ButtonBottomGap),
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
                    )
                }
                else -> FirstHabitPage(state = state, onIntent = onIntent, modifier = Modifier.fillMaxSize())
            }
        }
        PageDots(page = state.page, modifier = Modifier.padding(top = 12.dp, bottom = 16.dp))
        BottomActions(
            state = state,
            onIntent = onIntent,
            modifier = Modifier.padding(horizontal = PAGE_SIDE),
        )
    }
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
internal val PAGE_SIDE = 24.dp
private val PageModifier = Modifier.fillMaxSize().padding(start = PAGE_SIDE, end = PAGE_SIDE, top = 8.dp)

private const val PAGE_MILLIS = 520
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
