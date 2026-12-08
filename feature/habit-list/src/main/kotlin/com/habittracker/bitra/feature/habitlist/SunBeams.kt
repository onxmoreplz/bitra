package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform

/** 빛줄기 하나: 윗변 가운데의 가로 위치와 너비(화면 너비 비율), 세기(0~1). */
private data class Beam(val center: Float, val width: Float, val strength: Float)

private val Beams = listOf(Beam(0.06f, 0.2f, 1f), Beam(0.36f, 0.11f, 0.7f), Beam(0.62f, 0.22f, 0.85f))

/** 먼지 알갱이: 화면 비율 위치(x, y)와 크기(dp). 빛줄기 안에서 반짝이는 것처럼 보인다. */
private data class Mote(val x: Float, val y: Float, val radius: Float)

private val Motes = listOf(
    Mote(0.16f, 0.1f, 1.6f), Mote(0.24f, 0.22f, 1.1f), Mote(0.12f, 0.31f, 1.4f), Mote(0.3f, 0.42f, 1f),
    Mote(0.4f, 0.18f, 1.2f), Mote(0.46f, 0.34f, 1.7f), Mote(0.58f, 0.12f, 1f), Mote(0.66f, 0.28f, 1.5f),
    Mote(0.74f, 0.44f, 1.1f), Mote(0.82f, 0.2f, 1.3f), Mote(0.5f, 0.52f, 1f), Mote(0.2f, 0.56f, 1.2f),
)

private val Sun = Color(0xFFFFDE9C)
private val Core = Color(0xFFFFF4D6)

/**
 * 창이 왼쪽 위에 있는 듯 비스듬히 들어오는 옅은 햇살. 책장 윗부분 안에만 그려 목록과 함께 스크롤된다
 * (화면에 고정하면 위의 날짜 글줄 아래에서 잘려 보인다). 눌러도 반응하지 않는다.
 * 모서리에 번지는 빛, 가장자리가 부드럽고 아래로 갈수록 옅어지는 빛줄기(밝은 속심 포함),
 * 그 안에서 떠다니는 먼지 알갱이로 빛이 공기 속을 지나는 느낌을 낸다.
 */
@Composable
internal fun SunBeams(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCornerGlow()
        Beams.forEach { drawBeam(it) }
        drawMotes()
    }
}

private fun DrawScope.drawCornerGlow() {
    val radius = size.width * GLOW_REACH
    drawRect(Brush.radialGradient(listOf(Sun.copy(alpha = GLOW_ALPHA), Color.Transparent), Offset.Zero, radius))
}

/** 빛줄기는 세운 직사각형을 기울여 그린다: 폭 방향으로 가장자리가 흐려지고, 길이 방향으로 옅어진다. */
private fun DrawScope.drawBeam(beam: Beam) {
    val width = size.width * beam.width
    val length = size.height * BEAM_LENGTH
    val top = Offset(size.width * beam.center, -size.height * BEAM_LIFT)
    val feather = Brush.horizontalGradient(
        0f to Color.Transparent,
        FEATHER_IN to Sun.copy(alpha = BEAM_ALPHA * beam.strength),
        BEAM_MIDDLE to Core.copy(alpha = BEAM_ALPHA * beam.strength * CORE_BOOST),
        1f - FEATHER_IN to Sun.copy(alpha = BEAM_ALPHA * beam.strength),
        1f to Color.Transparent,
        startX = -width / 2f,
        endX = width / 2f,
    )
    val fade = Brush.verticalGradient(
        0f to Color.White,
        FADE_HOLD to Color.White,
        1f to Color.Transparent,
        endY = length,
    )
    // 이 빛줄기만 따로 합성한다: 길이 방향 옅어짐(DstIn)이 다른 그림을 지우지 않도록
    drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint())
    withTransform({
        translate(top.x, top.y)
        rotate(BEAM_ANGLE, pivot = Offset.Zero)
    }) {
        drawRect(feather, topLeft = Offset(-width / 2f, 0f), size = Size(width, length))
        drawRect(fade, topLeft = Offset(-width / 2f, 0f), size = Size(width, length), blendMode = BlendMode.DstIn)
    }
    drawContext.canvas.restore()
}

private fun DrawScope.drawMotes() {
    Motes.forEach {
        val center = Offset(size.width * it.x, size.height * it.y)
        drawCircle(Core.copy(alpha = MOTE_ALPHA), it.radius * density, center)
        drawCircle(Core.copy(alpha = MOTE_HALO), it.radius * density * MOTE_HALO_SCALE, center)
    }
}

private const val GLOW_REACH = 1.0f
private const val GLOW_ALPHA = 0.14f
private const val BEAM_ANGLE = -24f
private const val BEAM_LENGTH = 1.15f
private const val BEAM_LIFT = 0.12f
private const val BEAM_ALPHA = 0.13f
private const val CORE_BOOST = 1.3f
private const val FEATHER_IN = 0.28f
private const val BEAM_MIDDLE = 0.5f
private const val FADE_HOLD = 0.25f
private const val MOTE_ALPHA = 0.45f
private const val MOTE_HALO = 0.12f
private const val MOTE_HALO_SCALE = 3.2f
