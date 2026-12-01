package com.habittracker.bitra.core.jarscene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.sin

/*
 * 풍경은 390 x 560 기준 좌표로 그리고, 화면 높이에 맞춰 늘린 뒤 가운데 정렬한다.
 * 3D 카메라의 세로 화각이 고정이라 창 구멍의 위치는 높이에 비례하기 때문이다.
 * 좌우로는 기준 폭보다 넓게 그려, 넓은 화면에서도 가장자리가 비지 않게 한다.
 */
private const val DESIGN_WIDTH = 390f
private const val DESIGN_HEIGHT = 560f
private const val BLEED = 400f
private const val SKY_FADE_END = 0.35f
private const val PATH_STEPS = 14
private const val PATH_WAVE = 3f

private val SkyTop = Color(0xFFDCE4E6)
private val SkyBottom = Color(0xFFE9EDEB)
private val Cloud = Color(0xCCFFFFFF)
private val FarHill = Color(0xFFC9CDB6)
private val NearHill = Color(0xFFB3B89C)
private val BeadPath = Color(0xFFF2EFE8)
private val Field = Color(0xFFD3D4BD)

/** 구름: 중심 x, 중심 y, 가로 반지름, 세로 반지름 */
private val CLOUDS = listOf(
    floatArrayOf(96f, 38f, 58f, 10f),
    floatArrayOf(126f, 31f, 30f, 8f),
    floatArrayOf(290f, 20f, 66f, 8f),
    floatArrayOf(318f, 15f, 32f, 7f),
)

/** 언덕 윤곽: 시작 y, 그다음 3차 베지어 (조절점1 x,y, 조절점2 x,y, 끝 x,y) 반복 */
private val FAR_HILL = floatArrayOf(
    140f,
    60f, 128f, 130f, 134f, 200f, 125f,
    260f, 118f, 330f, 127f, 390f, 122f,
)
private val NEAR_HILL = floatArrayOf(
    162f,
    50f, 155f, 110f, 159f, 160f, 152f,
    230f, 141f, 260f, 112f, 310f, 105f,
    350f, 100f, 375f, 103f, 390f, 107f,
)
private val FIELD = floatArrayOf(
    194f,
    120f, 189f, 260f, 191f, 390f, 186f,
)

/** 언덕을 오르는 구슬 길: 시작점, 이동량, 구슬 크기 */
private const val PATH_START_X = 272f
private const val PATH_START_Y = 109f
private const val PATH_RUN_X = 86f
private const val PATH_RUN_Y = 72f
private const val PATH_BEAD_RADIUS_X = 5f
private const val PATH_BEAD_SHRINK = 1.5f
private const val PATH_BEAD_RADIUS_Y = 1.6f

/**
 * 창 너머 풍경: 하늘, 구름, 두 겹의 언덕, 언덕을 오르는 흰 구슬 길, 들판.
 * 유리병 장면(TextureView) 뒤에 drawBehind로 깔린다. 3D 장면의 벽에 뚫린 창 구멍으로만 보인다 ([RoomRig]).
 */
internal fun DrawScope.drawWindowLandscape() {
    drawRect(Brush.verticalGradient(0f to SkyTop, SKY_FADE_END to SkyBottom))
    val factor = size.height / DESIGN_HEIGHT
    val left = (size.width - DESIGN_WIDTH * factor) / 2f
    withTransform({
        translate(left = left)
        scale(factor, factor, pivot = Offset.Zero)
    }) {
        CLOUDS.forEach { (x, y, rx, ry) ->
            drawOval(Cloud, topLeft = Offset(x - rx, y - ry), size = Size(rx * 2f, ry * 2f))
        }
        drawPath(hillPath(FAR_HILL), FarHill)
        drawPath(hillPath(NEAR_HILL), NearHill)
        drawBeadPath()
        drawPath(hillPath(FIELD), Field)
    }
}

private fun hillPath(outline: FloatArray): Path = Path().apply {
    val startY = outline[0]
    moveTo(-BLEED, startY)
    lineTo(0f, startY)
    var i = 1
    while (i < outline.size) {
        cubicTo(outline[i], outline[i + 1], outline[i + 2], outline[i + 3], outline[i + 4], outline[i + 5])
        i += 6
    }
    lineTo(DESIGN_WIDTH + BLEED, outline[outline.size - 1])
    lineTo(DESIGN_WIDTH + BLEED, DESIGN_HEIGHT)
    lineTo(-BLEED, DESIGN_HEIGHT)
    close()
}

private fun DrawScope.drawBeadPath() {
    for (i in 0 until PATH_STEPS) {
        val t = i / (PATH_STEPS - 1f)
        val x = PATH_START_X + t * PATH_RUN_X
        val y = PATH_START_Y + t * PATH_RUN_Y + sin(t * PATH_WAVE) * PATH_WAVE
        val rx = PATH_BEAD_RADIUS_X - t * PATH_BEAD_SHRINK
        drawOval(
            BeadPath,
            topLeft = Offset(x - rx, y - PATH_BEAD_RADIUS_Y),
            size = Size(rx * 2f, PATH_BEAD_RADIUS_Y * 2f),
        )
    }
}
