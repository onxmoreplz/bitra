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
 * 그 뒤에는 잎 몇 장이 천천히 내린다. 글은 그 단계에 실제로 달라진 것을 말한다.
 * 확인·바깥 누르기·뒤로 가기는 [onDismiss], 다음 모습 엿보기는 [onOpenStatus] 다.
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
            OliveScene(stage = stage, height = SceneHeight, growth = { growth.value }) {
                FallingLeaves(stage)
                Canvas(modifier = Modifier.fillMaxSize()) { drawFanfare(scraps, cheer.value) }
            }
            GrowthMessage(stage, modifier = Modifier.padding(horizontal = CardSide).padding(top = 24.dp))
            // 다 자란 나무에게는 엿볼 다음 모습이 없다
            val hasNext = oliveAhead(stage) != null
            BitraButton(
                text = stringResource(R.string.habit_list_olive_ok),
                onClick = onDismiss,
                modifier = Modifier
                    .padding(horizontal = CardSide)
                    .padding(top = 24.dp, bottom = if (hasNext) 0.dp else CardSide),
            )
            if (hasNext) {
                BitraTextButton(
                    text = stringResource(R.string.habit_list_olive_see_status),
                    onClick = onOpenStatus,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun GrowthMessage(stage: Int, modifier: Modifier = Modifier) {
    val complete = stage == OliveStages.COUNT - 1
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = if (complete) {
                stringResource(R.string.habit_list_olive_last)
            } else {
                stringResource(R.string.habit_list_olive_stage, stage + 1)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(oliveChange(stage)),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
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

/** 단계마다 그림에서 실제로 달라진 것: 잎 → 가지 → 줄기 → 흰 꽃 → 초록 열매 → 검은 열매 → 큰 화분. [stage] 는 0부터다. */
private fun oliveChange(stage: Int): Int = STAGE_CHANGES.last { stage >= it.first }.second

private val STAGE_CHANGES = listOf(
    0 to R.string.habit_list_olive_change_leaves,
    3 to R.string.habit_list_olive_change_branches,
    6 to R.string.habit_list_olive_change_trunk,
    7 to R.string.habit_list_olive_change_flowers,
    12 to R.string.habit_list_olive_change_fruit,
    13 to R.string.habit_list_olive_change_ripe,
    16 to R.string.habit_list_olive_change_pot,
    17 to R.string.habit_list_olive_change_full,
    20 to R.string.habit_list_olive_grew_complete,
)

/** 모습이 크게 달라지는 단계들. 아직 오지 않은 것은 [oliveAhead] 가 그림자로만 비춘다. */
internal val OliveMilestones: List<Int> = STAGE_CHANGES.map { it.first }.filter { it > 0 }

private val SceneHeight = 320.dp
private const val GROW_MILLIS = 1800
private const val GROW_DELAY_MILLIS = 500

/** 나무가 거의 다 자랐을 때 터진다. */
private const val CHEER_DELAY_MILLIS = 1500
private const val MILLIS = 1_000
private const val LEAF_CYCLE_MILLIS = 9000
