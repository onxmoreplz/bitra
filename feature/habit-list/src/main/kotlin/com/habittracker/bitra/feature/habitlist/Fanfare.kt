package com.habittracker.bitra.feature.habitlist

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** 팡파레 한 조각의 모양: 네모난 색종이, 구슬 같은 동그라미, 돌돌 말린 리본. */
internal enum class ScrapShape { PAPER, DOT, RIBBON }

/** 조각의 생김새. [size] 는 보통 크기에 견준 배율이다. */
internal class ScrapLook(val shape: ScrapShape, val color: Color, val size: Float)

/**
 * 터져 나온 색종이 한 조각. 자리와 속도는 그림의 폭을 1 로 본 값이고 아래가 +, 때는 초다.
 * [from] 에서 [speed] 로 솟았다가 공기에 막혀 느려지며, 마지막에는 천천히 흔들리며 내린다.
 */
internal class Scrap(
    val from: Offset,
    val speed: Offset,
    val start: Float,
    val phase: Float,
    val look: ScrapLook,
) {
    /** 터진 뒤 [seconds] 의 자리. 공기 저항이 있는 포물선이라 식 하나로 풀린다. */
    fun at(seconds: Float): Offset {
        val slowed = (1f - exp(-DRAG * seconds)) / DRAG
        val sway = sin((seconds * SWAY_TURNS + phase) * FULL_TURN) * SWAY * (1f - exp(-seconds))
        return Offset(
            x = from.x + speed.x * slowed + sway,
            y = from.y + speed.y * slowed + FALL_SPEED * (seconds - slowed),
        )
    }
}

/**
 * 나무가 다 자란 순간의 팡파레 (2026-12-31 사용자 요청 "다채롭게, 그러나 앱의 감도에 맞게").
 * 장면의 양쪽 아래에서 가운데 위로 두 번 터진다. 색은 이 방에 이미 있는 것뿐이다 ([ScrapColors]).
 */
internal fun fanfare(seed: Int): List<Scrap> {
    val random = Random(seed)
    return List(SCRAPS) { index ->
        val left = index % 2 == 0
        val second = index % VOLLEY_EVERY == VOLLEY_EVERY - 1
        val lean = LEAN_MIN + random.nextFloat() * LEAN_SPREAD
        val power = POWER_MIN + random.nextFloat() * POWER_SPREAD
        Scrap(
            from = Offset(if (left) -EDGE else 1f + EDGE, MUZZLE),
            speed = Offset(sin(lean) * (if (left) 1f else -1f), -cos(lean)) * power,
            start = (if (second) SECOND_VOLLEY else 0f) + random.nextFloat() * SCATTER,
            phase = random.nextFloat(),
            look = ScrapLook(
                shape = when (index % SHAPE_EVERY) {
                    0 -> ScrapShape.RIBBON
                    1, 2 -> ScrapShape.DOT
                    else -> ScrapShape.PAPER
                },
                color = ScrapColors[random.nextInt(ScrapColors.size)],
                size = SIZE_FROM + random.nextFloat() * SIZE_MORE,
            ),
        )
    }
}

/** 터진 지 [seconds] 뒤의 모습. 끝날 무렵에는 옅어진다. */
internal fun DrawScope.drawFanfare(scraps: List<Scrap>, seconds: Float) {
    val fading = ((FANFARE_SECONDS - seconds) / FADE_SECONDS).coerceIn(0f, 1f)
    if (seconds <= 0f || fading == 0f) return
    val curl = Path()
    scraps.forEach { scrap ->
        val age = seconds - scrap.start
        if (age <= 0f) return@forEach
        val at = scrap.at(age) * size.width
        // 마루에 닿을 즈음 옅어져, 아래 글과 버튼에는 내리지 않는다
        val settling = ((size.height - at.y) / SettleHeight.toPx()).coerceIn(0f, 1f)
        if (settling > 0f) drawScrap(scrap, at, age, curl, fading * settling * (age / APPEAR_SECONDS).coerceAtMost(1f))
    }
}

private fun DrawScope.drawScrap(scrap: Scrap, at: Offset, age: Float, curl: Path, alpha: Float) {
    // 처음에는 빠르게 돌다가 내려오면서 느긋해진다
    val turn = (scrap.phase + age * TUMBLE + (1f - exp(-DRAG * age)) * SPIN) * FULL_TURN
    val face = cos(turn)
    val look = scrap.look
    // 뒤집히며 빛을 받는 쪽은 밝고 등진 쪽은 짙다: 납작한 색이 아니라 종이로 보이게 한다
    val color = if (face > 0f) lerp(look.color, Color.White, face * LIT) else lerp(look.color, Shade, -face * LIT)
    val long = look.size * PaperLong.toPx()
    when (look.shape) {
        ScrapShape.DOT -> drawCircle(look.color, radius = long * DOT_SIZE, center = at, alpha = alpha)
        ScrapShape.PAPER -> rotate(degrees = turn * TILT_DEGREES + scrap.phase * HALF_CIRCLE, pivot = at) {
            scale(scaleX = 1f, scaleY = abs(face).coerceAtLeast(THIN), pivot = at) {
                val paper = Size(long, long * PAPER_WIDTH)
                drawRect(color, topLeft = at - Offset(paper.width / 2f, paper.height / 2f), size = paper, alpha = alpha)
            }
        }
        ScrapShape.RIBBON -> rotate(degrees = scrap.phase * HALF_CIRCLE + sin(turn / 2f) * TILT_DEGREES, pivot = at) {
            curl.asRibbon(at, long, turn)
            val stroke = Stroke(width = RibbonWidth.toPx() * look.size, cap = StrokeCap.Round)
            drawPath(curl, color, alpha = alpha, style = stroke)
        }
    }
}

/** 물결치는 리본. [turn] 에 따라 물결이 흘러 살아 움직인다. */
private fun Path.asRibbon(at: Offset, long: Float, turn: Float) {
    rewind()
    for (step in 0..RIBBON_STEPS) {
        val along = step.toFloat() / RIBBON_STEPS
        val x = at.x + (along - HALF) * long * RIBBON_LONG
        val y = at.y + sin(along * RIBBON_WAVES * FULL_TURN + turn) * long * RIBBON_DEEP
        if (step == 0) moveTo(x, y) else lineTo(x, y)
    }
}

/** 팡파레가 다 가라앉기까지. */
internal const val FANFARE_SECONDS = 5.2f

/** 방에 있는 색: 황동, 토분, 올리브 잎, 은빛 잎 뒷면, 크림색 종이, 마른 장미, 호두나무. */
private val ScrapColors = listOf(
    Color(0xFFC9A24B),
    Color(0xFFD9BC78),
    Color(0xFFB9674A),
    Color(0xFF6F8159),
    Color(0xFFAEBB9C),
    Color(0xFFF3E7D0),
    Color(0xFFCF9C8D),
    Color(0xFF7A543C),
)
private val Shade = Color(0xFF3A2A1E)

private const val FULL_TURN = 2f * PI.toFloat()
private const val HALF = 0.5f
private const val HALF_CIRCLE = 180f

private const val SCRAPS = 116
private const val VOLLEY_EVERY = 5
private const val SECOND_VOLLEY = 0.55f
private const val SCATTER = 0.14f
private const val SHAPE_EVERY = 7

/** 쏘는 자리: 양옆 화면 밖 조금, 장면의 아래쪽 (폭에 견준 값). */
private const val EDGE = 0.03f
private const val MUZZLE = 0.72f
private const val LEAN_MIN = 0.12f
private const val LEAN_SPREAD = 0.75f
private const val POWER_MIN = 1.1f
private const val POWER_SPREAD = 1.9f

private const val DRAG = 2.4f
private const val FALL_SPEED = 0.3f
private const val SWAY = 0.022f
private const val SWAY_TURNS = 0.45f
private const val TUMBLE = 0.55f
private const val SPIN = 1.6f
private const val TILT_DEGREES = 26f
private const val APPEAR_SECONDS = 0.06f
private const val FADE_SECONDS = 1.1f

private const val SIZE_FROM = 0.75f
private const val SIZE_MORE = 0.55f
private const val PAPER_WIDTH = 0.6f
private const val DOT_SIZE = 0.3f
private const val THIN = 0.12f
private const val LIT = 0.28f
private const val RIBBON_STEPS = 18
private const val RIBBON_WAVES = 1.5f
private const val RIBBON_LONG = 2.6f
private const val RIBBON_DEEP = 0.32f
private val PaperLong = 9.dp
private val RibbonWidth = 2.4.dp
private val SettleHeight = 40.dp
