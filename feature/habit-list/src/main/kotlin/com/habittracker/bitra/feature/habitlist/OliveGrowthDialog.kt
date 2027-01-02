package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.Text

/**
 * 앱을 열었더니 올리브나무가 자랐을 때 띄우는 팝업 (2026-12-21, 2026-12-26 다시 만듦).
 * 어제까지의 나무가 눈앞에서 지금 모습으로 자라고, 다 자랄 무렵 팡파레가 두 번 터진다 ([fanfare], 2026-12-31).
 * 그 뒤에는 잎 몇 장이 천천히 내린다. 그림 안에 몇 단계인지 적고 글은 자랐다는 한 줄뿐이다 (2027-01-01 사용자 요청).
 * 확인·바깥 누르기·뒤로 가기는 [onDismiss], 성장 과정 보기는 [onOpenStatus] 다.
 */
@Composable
internal fun OliveGrowthDialog(
    stage: Int,
    onOpenStatus: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Dialog(onDismissRequest = onDismiss) { OliveGrowthContent(stage, onOpenStatus, onDismiss, modifier) }
}

@Composable
internal fun OliveGrowthContent(
    stage: Int,
    onOpenStatus: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val growth = remember(stage) { Animatable(0f) }
    LaunchedEffect(stage) {
        growth.animateTo(1f, tween(GROW_MILLIS, delayMillis = GROW_DELAY_MILLIS, easing = FastOutSlowInEasing))
    }
    val scraps = remember(stage) { fanfare(stage) }
    val cheer = remember(stage) { Animatable(0f) }
    LaunchedEffect(stage) {
        val millis = (FANFARE_SECONDS * MILLIS).toInt()
        cheer.animateTo(FANFARE_SECONDS, tween(millis, delayMillis = CHEER_DELAY_MILLIS, easing = LinearEasing))
    }
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.widthIn(max = OliveCardWidth).fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            OliveScene(stage = stage, growth = { growth.value }) {
                FallingLeaves(stage)
                Canvas(modifier = Modifier.fillMaxSize()) { drawFanfare(scraps, cheer.value) }
                OliveStageMark(stage)
            }
            val complete = stage == OliveStages.COUNT - 1
            // 나무가 자라는 동안 점도 한 칸 나아간다
            OliveStageLine(
                position = { (stage - 1 + growth.value).coerceAtLeast(0f) / (OliveStages.COUNT - 1) },
                modifier = Modifier.padding(horizontal = CardSide).padding(top = 28.dp),
            )
            Text(
                text = stringResource(
                    if (complete) R.string.habit_list_olive_grew_complete else R.string.habit_list_olive_grew,
                ),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = CardSide).padding(top = 24.dp),
            )
            BitraButton(
                text = stringResource(R.string.habit_list_olive_ok),
                onClick = onDismiss,
                modifier = Modifier
                    .padding(horizontal = CardSide)
                    .padding(top = 24.dp, bottom = if (complete) CardSide else 0.dp),
            )
            // 다 자란 나무에게는 더 볼 것이 없다
            if (!complete) {
                BitraTextButton(
                    text = stringResource(R.string.habit_list_olive_see_status),
                    onClick = onOpenStatus,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
            }
        }
    }
}

/** 잎 몇 장이 바람에 뒤집히며 천천히 내린다. */
@Composable
private fun FallingLeaves(seed: Int) {
    val leaves = remember(seed) { oliveLeaves(seed) }
    // InfiniteTransition 은 UI 테스트가 끝없는 애니메이션을 기다리다 멈추지 않게 해 준다
    val fall = rememberInfiniteTransition(label = "leaves").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(LEAF_CYCLE_MILLIS, easing = LinearEasing)),
        label = "fall",
    )
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.matchParentSize()) { drawLeaves(leaves, fall.value) }
    }
}

private const val GROW_MILLIS = 1800
private const val GROW_DELAY_MILLIS = 500

/** 나무가 거의 다 자랐을 때 터진다. */
private const val CHEER_DELAY_MILLIS = 1500
private const val MILLIS = 1_000
private const val LEAF_CYCLE_MILLIS = 9000
