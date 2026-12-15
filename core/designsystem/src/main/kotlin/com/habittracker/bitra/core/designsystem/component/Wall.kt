package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/** 벽에 단 선반 판자가 양옆 화면 가장자리에서 떨어진 거리. */
private val WallShelfInset = 24.dp
private val CastDrop = 56.dp
private val CastShift = 44.dp
private const val CAST_FADE = 0.10f
private val WallTop = Color(0xFFFFFFFF)
private val WallBottom = Color(0xFFFFFFFF)
private val BrightWallTop = Color(0xFFFFFFFF)
private val BrightWallBottom = Color(0xFFFFFFFF)
private val LightBand = Color(0x2EFFFFFF)
private val ShadeBand = Color(0x066E503D)
private val PlankShape = RoundedCornerShape(6.dp)
private val PlankBackShade = Color(0x1F785A3C)
private val PlankTopWash = Color(0x59FFF8EC)
private val PlankFrontLight = Color(0x40FFFFFF)
private val PlankFrontFill = Color(0xFFCBB292)
private val PlankFrontEdgeLight = Color(0x66FFF4E0)
private val PlankEdge = Color(0x663A2412)
private const val PLANK_FRONT_GRAIN = 0.35f
private val CastShadow = Color(0xFF6E503D)

/**
 * 따뜻한 크림색 벽. 비스듬히 들어오는 빛줄기가 옅게 지나간다 (2026-12-10 시안).
 * 사진이 아니라 그라데이션과 도형이라, 화면 크기에 상관없이 늘 같은 느낌이다.
 * [bright] 는 메인 화면용으로 더 희게 한다 (2026-12-10 시안). 상세 화면은 크림색 그대로다.
 */
@Composable
fun WallBackdrop(modifier: Modifier = Modifier, bright: Boolean = false) {
    val colors = if (bright) listOf(BrightWallTop, BrightWallBottom) else listOf(WallTop, WallBottom)
    Box(
        modifier = modifier
            .background(Brush.verticalGradient(colors))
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
    Triple(0.10f, 0.22f, false),
    Triple(0.52f, 0.30f, false),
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
        WallPlank(modifier = Modifier.align(Alignment.BottomCenter))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 2.dp, top = 12.dp, bottom = PlankFace - 2.dp),
            verticalAlignment = Alignment.Bottom,
            content = content,
        )
    }
}

/**
 * 벽 선반 판자 (2026-12-15 시안): 위에서 비스듬히 본 두꺼운 밝은 오크 한 장.
 * 윗면은 뒤(위)가 살짝 어둡고 앞 모서리로 올수록 밝아지며, 그 앞 모서리에 가는 밝은 선이 있다.
 * 앞면은 윗면보다 한 단계 짙고 평평하며 아래 가장자리에 가는 어두운 선이 있다.
 * 높이는 [PlankHeight] 라 병·화분 자리는 그대로다.
 */
@Composable
private fun WallPlank(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(PlankHeight).clip(PlankShape)) {
        OakShelfTopImage(modifier = Modifier.fillMaxWidth().height(PlankFace))
        Box(modifier = Modifier.fillMaxWidth().height(PlankFace).background(PlankTopWash))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PlankFace)
                .background(Brush.verticalGradient(listOf(PlankBackShade, Color.Transparent, PlankFrontLight))),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(PlankFront)
                .background(PlankFrontFill),
        ) {
            OakShelfFrontImage(modifier = Modifier.matchParentSize().alpha(PLANK_FRONT_GRAIN))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(PlankFrontEdgeLight))
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(PlankEdge),
            )
        }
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
            colors = listOf(CastShadow.copy(alpha = CAST_FADE), Color.Transparent),
            startY = top,
            endY = top + drop,
        ),
    )
}

private val ShadowStart = 10.dp
