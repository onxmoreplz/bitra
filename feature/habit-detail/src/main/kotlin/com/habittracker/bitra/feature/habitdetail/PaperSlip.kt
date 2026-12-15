package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.model.BeadColor
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

internal val PaperColor = Color(0xFFFBF6E9)
private val PaperShade = Color(0xFFF1E9D6)
private val PaperRim = Color(0xFFFFFDF6)
internal val PaperInk = Color(0xFF2E2A25)
private val DotWood = Color(0xFFD2AD80)
private val DotWhite = Color(0xFFF3EEE4)
private val DotRim = Color(0x33000000)

/**
 * 종이 쪽지 한 장 (2026-12-15 개편): 손으로 찢은 가장자리의 흰 종이. 메모를 가운데에 크게 두고,
 * 아래 한 줄에 구슬 색 점·몇 번째 구슬(왼쪽)과 날짜(오른쪽)를 둔다. 찢긴 모양과 결은 [seed] 로 정해 다시 그려도 같다.
 */
@Composable
internal fun PaperSlip(
    date: String,
    note: String,
    ordinal: Int,
    beadColor: BeadColor,
    seed: Int,
    tilt: Float,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .rotate(tilt)
            .fillMaxWidth()
            .drawBehind { drawPaper(seed, white = true, fibers = false) }
            .padding(horizontal = SLIP_PADDING_X, vertical = SLIP_PADDING_Y),
    ) {
        Text(
            text = note,
            style = MaterialTheme.typography.titleMedium,
            // 사용자가 적은 글은 다이어리와 같은 글꼴로 보인다
            fontFamily = GowunDodum,
            fontWeight = FontWeight.Normal,
            color = PaperInk,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = NOTE_PADDING_Y),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(DOT_GAP),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Canvas(modifier = Modifier.size(DOT_SIZE)) {
                drawCircle(if (beadColor == BeadColor.WOOD) DotWood else DotWhite)
                drawCircle(DotRim, style = Stroke(width = DOT_RIM.toPx()))
            }
            Text(
                text = stringResource(R.string.habit_detail_slip_footer, ordinal),
                style = MaterialTheme.typography.labelSmall,
                color = PaperInk.copy(alpha = FOOTER_INK_ALPHA),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = date,
                style = MaterialTheme.typography.labelSmall,
                color = PaperInk.copy(alpha = FOOTER_INK_ALPHA),
            )
        }
    }
}

internal fun DrawScope.drawPaper(seed: Int, white: Boolean = false, fibers: Boolean = true) {
    val path = tornPath(size, seed, step = TORN_STEP.toPx(), amplitude = TORN_DEPTH.toPx())
    // 옅은 그림자: 같은 모양을 조금씩 아래로 밀어 겹친다 (안드로이드 그림자는 오목한 모양에서 기기마다 다르게 그려진다).
    SHADOW_LAYERS.forEach { (dx, dy, alpha) ->
        translate(left = dx.dp.toPx(), top = dy.dp.toPx()) {
            drawPath(path, Color.Black.copy(alpha = alpha))
        }
    }
    drawPath(path, if (white) SolidColor(Color.White) else Brush.verticalGradient(listOf(PaperColor, PaperShade)))
    if (fibers) drawFibers(seed)
    // 찢긴 가장자리의 하얀 섬유
    drawPath(path, PaperRim.copy(alpha = RIM_ALPHA), style = Stroke(width = RIM_WIDTH.toPx()))
}

/** 종이 결: 아주 옅고 짧은 섬유 자국을 흩뿌린다. */
private fun DrawScope.drawFibers(seed: Int) {
    val random = Random(seed + FIBER_SEED_OFFSET)
    val margin = FIBER_MARGIN.toPx()
    val area = Size(max(size.width - margin * 2, 1f), max(size.height - margin * 2, 1f))
    repeat(FIBER_COUNT) {
        val start = Offset(margin + random.nextFloat() * area.width, margin + random.nextFloat() * area.height)
        val angle = random.nextFloat() * PI.toFloat()
        val length = FIBER_MIN.toPx() + random.nextFloat() * (FIBER_MAX - FIBER_MIN).toPx()
        drawLine(
            color = PaperInk.copy(alpha = FIBER_ALPHA),
            start = start,
            end = Offset(start.x + cos(angle) * length, start.y + sin(angle) * length),
            strokeWidth = FIBER_WIDTH.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * 직사각형 둘레를 따라 점을 찍고 안쪽으로 들쭉날쭉 밀어 손으로 찢은 가장자리를 만든다.
 * 점은 모두 안쪽으로만 밀리므로 그린 모양이 컴포저블 영역 밖으로 나가지 않는다.
 */
private fun tornPath(size: Size, seed: Int, step: Float, amplitude: Float): Path {
    val random = Random(seed)
    val corners = listOf(
        Offset(0f, 0f),
        Offset(size.width, 0f),
        Offset(size.width, size.height),
        Offset(0f, size.height),
    )
    val path = Path()
    var first = true
    corners.forEachIndexed { index, from ->
        val to = corners[(index + 1) % corners.size]
        val inward = Offset(
            x = if (index == 1) -1f else if (index == 3) 1f else 0f,
            y = if (index == 0) 1f else if (index == 2) -1f else 0f,
        )
        val length = (to - from).getDistance()
        val count = max(ceil(length / step).toInt(), 1)
        val phase = random.nextFloat() * 2 * PI.toFloat()
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val wave = (sin(t * WAVES * 2 * PI.toFloat() + phase) + 1f) / 2f * amplitude * WAVE_SHARE
            val jitter = random.nextFloat() * amplitude * (1f - WAVE_SHARE)
            val offset = wave + jitter
            val point = Offset(
                x = from.x + (to.x - from.x) * t + inward.x * offset,
                y = from.y + (to.y - from.y) * t + inward.y * offset,
            )
            if (first) {
                path.moveTo(point.x, point.y)
                first = false
            } else {
                path.lineTo(point.x, point.y)
            }
        }
    }
    path.close()
    return path
}

private const val FOOTER_INK_ALPHA = 0.7f
private const val RIM_ALPHA = 0.7f
private const val FIBER_ALPHA = 0.06f
private const val FIBER_COUNT = 40
private const val FIBER_SEED_OFFSET = 7919
private const val WAVES = 2.5f
private const val WAVE_SHARE = 0.55f
private val SLIP_PADDING_X: Dp = 20.dp
private val SLIP_PADDING_Y: Dp = 14.dp
private val NOTE_PADDING_Y: Dp = 10.dp
private val DOT_GAP: Dp = 6.dp
private val DOT_SIZE: Dp = 10.dp
private val DOT_RIM: Dp = 0.8.dp
private val TORN_STEP: Dp = 7.dp
private val TORN_DEPTH: Dp = 3.dp
private val RIM_WIDTH: Dp = 1.5.dp
private val FIBER_MARGIN: Dp = 10.dp
private val FIBER_MIN: Dp = 6.dp
private val FIBER_MAX: Dp = 22.dp
private val FIBER_WIDTH: Dp = 0.8.dp
private val SHADOW_LAYERS = listOf(
    Triple(1f, 2f, 0.06f),
    Triple(2f, 4f, 0.05f),
    Triple(3f, 6f, 0.04f),
)
