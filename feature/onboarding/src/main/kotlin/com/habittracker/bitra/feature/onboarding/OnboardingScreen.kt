package com.habittracker.bitra.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
        when (state.page) {
            0 -> IntroPage(
                animation = R.raw.onboarding_bead_drop,
                title = R.string.onboarding_bead_title,
                body = R.string.onboarding_bead_body,
                aspectRatio = BEAD_DROP_ASPECT,
                modifier = Modifier.weight(1f),
            )
            1 -> IntroPage(
                animation = R.raw.onboarding_jar_to_shelf,
                title = R.string.onboarding_jar_title,
                body = R.string.onboarding_jar_body,
                aspectRatio = JAR_TO_SHELF_ASPECT,
                modifier = Modifier.weight(1f),
                overlay = { JarCountOverlay(it) },
            )
            else -> FirstHabitPage(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
        }
        PageDots(page = state.page, modifier = Modifier.padding(vertical = 24.dp))
        BottomActions(state = state, onIntent = onIntent)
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
    val progress by animateLottieCompositionAsState(composition, iterations = LottieConstants.IterateForever)
    Column(modifier = modifier) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            // 숫자 겹침이 애니메이션 좌표와 맞도록 그림과 같은 비율의 상자 안에 둔다
            Box(modifier = Modifier.fillMaxHeight().aspectRatio(aspectRatio, matchHeightConstraintsFirst = true)) {
                LottieAnimation(composition = composition, progress = { progress }, modifier = Modifier.fillMaxSize())
                overlay { progress }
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
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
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
        }
    }
}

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
