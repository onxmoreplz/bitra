package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/** 벽에 단 선반 판자가 양옆 화면 가장자리에서 떨어진 거리. */
private val WallShelfInset = 36.dp
private val CastDrop = 46.dp
private val CastShift = 44.dp
private const val CastFade = 0.20f
private val WallTop = Color(0xFFF3EEE4)
private val WallBottom = Color(0xFFF7F3EB)
private val LightBand = Color(0x4DFFFFFF)
private val ShadeBand = Color(0x0F6E503D)
private val CastShadow = Color(0xFF6E503D)

/**
 * 따뜻한 크림색 벽. 비스듬히 들어오는 빛줄기가 옅게 지나간다 (2026-12-10 시안).
 * 사진이 아니라 그라데이션과 도형이라, 화면 크기에 상관없이 늘 같은 느낌이다.
 */
@Composable
fun WallBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(Brush.verticalGradient(listOf(WallTop, WallBottom)))
            .drawBehind { drawLightBands() },
    )
}

private fun DrawScope.drawLightBands() {
    val slope = size.height * BAND_SLOPE
    BANDS.forEach { (start, width, light) ->
        val x = size.width * start
        val w = size.width * width
        val path = Path().apply {
            moveTo(x, 0f)
            lineTo(x + w, 0f)
            lineTo(x + w + slope, size.height)
            lineTo(x + slope, size.height)
            close()
        }
        drawPath(path, if (light) LightBand else ShadeBand)
    }
}

/** (시작 위치 비율, 폭 비율, 밝은 줄이면 true). */
private val BANDS = listOf(
    Triple(-0.15f, 0.22f, true),
    Triple(0.12f, 0.10f, false),
    Triple(0.30f, 0.28f, true),
    Triple(0.62f, 0.14f, false),
    Triple(0.78f, 0.24f, true),
)
private const val BAND_SLOPE = 0.35f

/**
 * 벽에 달린 선반 한 줄: 기둥 없이 판자만 떠 있고, 판자 아래 오른쪽 벽에 비스듬한 그림자가 진다.
 * [content] 의 병은 판자 윗면 한가운데에 서도록 아래가 겹친다.
 */
@Composable
fun WallShelf(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = WallShelfInset)
            .drawBehind { drawCastShadow() },
    ) {
        Plank(modifier = Modifier.align(Alignment.BottomCenter))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = PlankFace - 2.dp),
            verticalAlignment = Alignment.Bottom,
            content = content,
        )
    }
}

/** 판자 아래 가장자리에서 오른쪽 아래로 비스듬히 번지는 그림자. 아래로 갈수록 옅다. */
private fun DrawScope.drawCastShadow() {
    val top = size.height
    val drop = CastDrop.toPx()
    val shift = CastShift.toPx()
    val inset = ShadowStart.toPx()
    val path = Path().apply {
        moveTo(inset, top)
        lineTo(size.width, top)
        lineTo(size.width + shift, top + drop)
        lineTo(inset + shift, top + drop)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(CastShadow.copy(alpha = CastFade), Color.Transparent),
            startY = top,
            endY = top + drop,
        ),
    )
}

private val ShadowStart = 10.dp
