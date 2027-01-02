package com.habittracker.bitra.feature.hourglass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 목에서 떨어지는 모래 한 줄기 (2026-12-27 참고 사진): 고르지 않은 가는 줄이 내려올수록 성기어진다.
 * 줄기 그림(`sand_stream.webp`, 위아래로 이어지는 타일)을 아래로 흘려보내고, 꼭대기에 닿은 알갱이가 몇 알 튄다.
 */
internal class SandStream(private val scene: StillScene, art: StillArt) {
    private val zoom = scene.unit / PIXELS_PER_DP
    private val brush = ShaderBrush(ImageShader(art.stream, TileMode.Clamp, TileMode.Repeated))
    private val width = art.stream.width.toFloat()
    private val tile = art.stream.height.toFloat()

    /** [clock] 은 0~1 로 되풀이되고, [head] 는 줄기가 바닥까지 내려온 정도다. */
    fun DrawScope.drawStream(peak: Float, clock: Float, head: Float) {
        val top = scene.neck.y
        val bottom = top + (scene.y(peak) - top) * head
        val slice = (bottom - top) / SLICES
        repeat(SLICES) { i ->
            // 그림 자체를 clock 만큼 내린다: 조각마다 같은 그림의 이어지는 자리를 보인다
            val shift = (clock * tile - slice * i / zoom).mod(tile)
            withTransform({
                translate(scene.centreX - width * zoom / 2, top + slice * i)
                scale(zoom, zoom, Offset.Zero)
                translate(top = shift)
            }) {
                drawRect(
                    brush = brush,
                    topLeft = Offset(0f, -shift),
                    size = Size(width, slice / zoom + SEAM),
                    alpha = 1f - THINS * i / SLICES,
                )
            }
        }
        if (head >= 1f) drawHops(bottom, clock)
    }

    /** 꼭대기에서 튄 알갱이는 비탈을 따라 내려앉는다. */
    private fun DrawScope.drawHops(peak: Float, clock: Float) = repeat(HOPS) { i ->
        val seed = (i + 1) * GOLDEN % 1f
        val hop = (seed + clock * 2) % 1f
        val side = if (i % 2 == 0) 1f else -1f
        val away = side * (HOP_START + hop * (HOP_REACH + seed * HOP_REACH)) * scene.unit
        val up = sin(hop * PI.toFloat()) * HOP_HEIGHT * (HALF + seed) * scene.unit
        val at = Offset(scene.centreX + away, peak - up + abs(away) * SandShape.HEAP)
        drawCircle(Grain, GRAIN * scene.unit, at, alpha = 1f - hop * hop)
    }

    private companion object {
        val Grain = Color(0xFFB99E80)

        /** `render_hourglass_still.py` 의 `stream` 과 같다. */
        const val PIXELS_PER_DP = 3f
        const val SLICES = 14
        const val SEAM = 0.6f
        const val THINS = 0.45f
        const val GRAIN = 0.45f
        const val HOPS = 7
        const val HOP_START = 1.2f
        const val HOP_REACH = 8f
        const val HOP_HEIGHT = 4.5f
        const val HALF = 0.5f
        const val GOLDEN = 0.618034f
    }
}
