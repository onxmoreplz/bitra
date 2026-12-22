package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.rememberOliveStage
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * 앱을 열었더니 올리브나무가 자랐을 때 띄우는 축하 팝업 (2026-12-21). 머리줄 아래 잠깐 뜨던 알림을 대신한다.
 * 색종이는 놓치지 않게 [CONFETTI_CYCLE_MILLIS] 마다 다시 내린다. 확인·바깥 누르기·뒤로 가기는 [onDismiss], 성장 현황 보기는 [onOpenStatus] 다.
 */
@Composable
internal fun OliveGrowthDialog(
    stage: Int,
    onOpenStatus: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val complete = stage == OliveStages.COUNT - 1
    // InfiniteTransition 은 UI 테스트가 끝없는 애니메이션을 기다리다 멈추지 않게 해 준다
    val elapsed by rememberInfiniteTransition(label = "confetti").animateFloat(
        initialValue = 0f,
        targetValue = CONFETTI_CYCLE_MILLIS.toFloat(),
        animationSpec = infiniteRepeatable(tween(CONFETTI_CYCLE_MILLIS, easing = LinearEasing)),
        label = "confettiElapsed",
    )
    val confetti = remember(stage) { confettiPieces(stage) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = modifier.fillMaxWidth(),
        ) {
            Box {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                ) {
                    GrowthMessage(complete)
                    Image(
                        bitmap = rememberOliveStage(stage),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .padding(top = 20.dp)
                            .height(200.dp)
                            .fillMaxWidth(),
                    )
                    Text(
                        text = stringResource(oliveStageName(stage)) + " · " +
                            stringResource(R.string.habit_list_olive_stage, stage + 1, OliveStages.COUNT),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    BitraButton(
                        text = stringResource(R.string.habit_list_olive_ok),
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
                    )
                    TextButton(onClick = onOpenStatus, modifier = Modifier.padding(top = 4.dp)) {
                        Text(
                            text = stringResource(R.string.habit_list_olive_see_status),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Canvas(modifier = Modifier.matchParentSize()) { drawConfetti(confetti, elapsed / CONFETTI_MILLIS) }
            }
        }
    }
}

@Composable
private fun GrowthMessage(complete: Boolean, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = stringResource(R.string.habit_list_olive_congrats),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = stringResource(
                if (complete) R.string.habit_list_olive_grew_complete else R.string.habit_list_olive_grew,
            ),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** 색종이 한 조각. 가로 자리와 출발 시각·흔들림은 0~1 비율이다. */
private class Confetti(val x: Float, val delay: Float, val phase: Float, val color: Color)

private fun confettiPieces(seed: Int): List<Confetti> {
    val random = Random(seed)
    return List(CONFETTI_COUNT) {
        Confetti(
            x = random.nextFloat(),
            delay = random.nextFloat() * CONFETTI_SPREAD,
            phase = random.nextFloat(),
            color = ConfettiColors[it % ConfettiColors.size],
        )
    }
}

private fun DrawScope.drawConfetti(pieces: List<Confetti>, progress: Float) {
    val piece = Size(6.dp.toPx(), 10.dp.toPx())
    pieces.forEach {
        val t = (progress - it.delay) / (1f - CONFETTI_SPREAD)
        if (t <= 0f || t >= 1f) return@forEach
        val sway = sin((t * 2f + it.phase) * 2f * PI.toFloat()) * 10.dp.toPx()
        val at = Offset(it.x * size.width + sway, t * size.height)
        rotate(degrees = (t + it.phase) * 540f, pivot = at) {
            drawRect(color = it.color, topLeft = at, size = piece, alpha = 1f - t * t)
        }
    }
}

private val ConfettiColors = listOf(Color(0xFF8A9A5B), Color(0xFFD9A441), Color(0xFFC0745A), Color(0xFFB9C4A0))
private const val CONFETTI_COUNT = 48
private const val CONFETTI_MILLIS = 2600

/** 한 번 내리는 시간과 쉬는 시간을 더한 반복 주기. */
private const val CONFETTI_CYCLE_MILLIS = 4000
private const val CONFETTI_SPREAD = 0.35f
